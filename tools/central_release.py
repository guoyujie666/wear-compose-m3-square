#!/usr/bin/env python3
"""Validate release inputs, sign a tested draft, or publish through the Central Portal."""
import argparse
import base64
import hashlib
import json
import os
from pathlib import Path
import re
import secrets
import subprocess
import sys
import tempfile
import time
from urllib.error import HTTPError, URLError
from urllib.parse import urlencode
from urllib.request import HTTPRedirectHandler, Request, build_opener
from uuid import UUID
from zipfile import ZipFile

from central_bundle import ARTIFACT, GROUP, VERSION, package, require, version_from

ROOT = Path(__file__).resolve().parents[1]
API = "https://central.sonatype.com/api/v1/publisher/"
CHECKSUMS = ("md5", "sha1", "sha256", "sha512")
FINGERPRINT = "6354BBF5C9B7C4DC8A45DA474968CB0C3F44785A"


def tag_version(ref, version):
    require(ref == "refs/tags/v" + version and re.fullmatch(VERSION, version),
            "Tag must be vX.Y.Z and match libraryVersion exactly")


def members(version):
    require(re.fullmatch(VERSION, version), "Invalid version")
    prefix = "/".join((*GROUP.split("."), ARTIFACT, version, ARTIFACT + "-" + version))
    return [prefix + ending for ending in (".aar", ".pom", ".module", "-sources.jar", "-javadoc.jar")]


def unpack_draft(archive, root, version):
    expected = {name + ext for name in members(version) for ext in ("", *("." + h for h in CHECKSUMS))}
    with ZipFile(archive) as z:
        require(len(z.namelist()) == len(expected) and set(z.namelist()) == expected,
                "Not the exact five-file unsigned Maven publication and checksums")
        for name in members(version):
            data = z.read(name)
            for algo in CHECKSUMS:
                require(hashlib.new(algo, data).hexdigest() == z.read(name + "." + algo).decode().strip(),
                        "Draft checksum mismatch: " + name)
            path = root / name
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_bytes(data)


class NoRedirect(HTTPRedirectHandler):
    # Do not forward a Central bearer token to another host.
    def redirect_request(self, *args):
        return None


def http(req):
    with build_opener(NoRedirect()).open(req, timeout=30) as response:
        return response.status, response.read(1024 * 1024)


def check_unpublished(version, request=http):
    url = "https://repo.maven.apache.org/maven2/" + members(version)[1]
    try:
        status, _ = request(Request(url, method="HEAD"))
    except HTTPError as exc:
        if exc.code == 404:
            return
        raise
    raise ValueError(f"Publication preflight did not return 404 (HTTP {status}); refusing upload")


def secret(name):
    value = os.environ.pop(name, "")
    require(value, f"Missing release environment secret: {name}")
    return value


def sign(draft, bundle, version):
    private_key, password = secret("MAVEN_SIGNING_KEY"), secret("MAVEN_SIGNING_PASSWORD")
    with tempfile.TemporaryDirectory() as d:
        root = Path(d) / "publication"
        home = Path(d) / "keyring"
        home.mkdir(mode=0o700)
        unpack_draft(draft, root, version)
        cmd = ["gpg", "--batch", "--no-tty", "--homedir", str(home)]
        try:
            subprocess.run(cmd + ["--import"], input=private_key.encode(), check=True, stdout=subprocess.DEVNULL)
            keys = subprocess.check_output(cmd + ["--with-colons", "--fingerprint", "--list-secret-keys"]).decode()
            require("fpr:::::::::" + FINGERPRINT + ":" in keys, "Unexpected project signing key")
            for name in members(version):
                path = root / name
                subprocess.run(cmd + ["--pinentry-mode", "loopback", "--passphrase-fd", "0",
                                      "--local-user", FINGERPRINT, "--digest-algo", "SHA256", "--armor",
                                      "--detach-sign", "--output", str(path) + ".asc", str(path)],
                               input=(password + "\n").encode(), check=True)
            # central_bundle verifies every signature using this isolated public keyring.
            previous = os.environ.get("GNUPGHOME")
            os.environ["GNUPGHOME"] = str(home)
            try:
                package(root, version, bundle, True)
            finally:
                if previous is None:
                    os.environ.pop("GNUPGHOME", None)
                else:
                    os.environ["GNUPGHOME"] = previous
        finally:
            subprocess.run(["gpgconf", "--homedir", str(home), "--kill", "gpg-agent"], check=False)


def upload(bundle, version, token, request=http):
    boundary = "central-" + secrets.token_hex(24)
    data = (f'--{boundary}\r\nContent-Disposition: form-data; name="bundle"; '
            f'filename="{ARTIFACT}-{version}.zip"\r\nContent-Type: application/octet-stream\r\n\r\n').encode()
    data += bundle.read_bytes() + f"\r\n--{boundary}--\r\n".encode()
    query = urlencode({"name": ARTIFACT + " " + version, "publishingType": "AUTOMATIC"})
    headers = {"Authorization": "Bearer " + token, "Content-Type": "multipart/form-data; boundary=" + boundary}
    # Never retry an upload: a lost response can still represent an accepted deployment.
    status, body = request(Request(API + "upload?" + query, data=data, headers=headers, method="POST"))
    require(status == 201, f"Unexpected upload response: HTTP {status}; inspect Portal before retrying")
    return str(UUID(body.decode().strip()))


def poll(deployment, version, token, request=http, sleep=time.sleep, attempts=120):
    url = API + "status?" + urlencode({"id": deployment})
    expected = f"pkg:maven/{GROUP}/{ARTIFACT}@{version}"
    for _ in range(attempts):
        try:
            _, body = request(Request(url, data=b"", headers={"Authorization": "Bearer " + token}, method="POST"))
        except HTTPError as exc:
            if exc.code not in (429, 500, 502, 503, 504):
                raise
        except (URLError, TimeoutError):
            pass
        else:
            result = json.loads(body)
            require(result.get("deploymentId") == deployment, "Portal returned a different deployment")
            state = result.get("deploymentState")
            require(state in {"PENDING", "VALIDATING", "VALIDATED", "PUBLISHING", "PUBLISHED", "FAILED"},
                    "Unknown Portal deployment state")
            print(f"Central deployment {deployment}: {state}", flush=True)
            require(state != "FAILED", f"Validation failed. Inspect deployment {deployment} in Central Portal")
            if state == "PUBLISHED":
                require(any(p.split("?")[0] == expected for p in result.get("purls", [])), "Published GAV mismatch")
                return
        sleep(15)
    raise ValueError(f"Timed out waiting for {deployment}. Check Portal; do not re-upload blindly")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("action", choices=["version", "check-tag", "preflight", "sign", "publish"])
    parser.add_argument("--draft", type=Path, default=Path("build/central/draft.zip"))
    parser.add_argument("--bundle", type=Path, default=Path("build/central/signed.zip"))
    args = parser.parse_args()
    version = version_from((ROOT / "gradle.properties").read_text())
    if args.action == "version":
        print(version)
        return
    tag_version(os.environ.get("GITHUB_REF"), version)
    if args.action == "preflight":
        check_unpublished(version)
    elif args.action == "sign":
        sign(args.draft, args.bundle, version)
    elif args.action == "publish":
        check_unpublished(version)
        token = base64.b64encode((secret("CENTRAL_TOKEN_USERNAME") + ":" + secret("CENTRAL_TOKEN_PASSWORD")).encode()).decode()
        deployment = upload(args.bundle, version, token)
        print("Accepted Central deployment:", deployment, flush=True)
        poll(deployment, version, token)


if __name__ == "__main__":
    try:
        main()
    except (ValueError, KeyError, OSError, subprocess.CalledProcessError) as exc:
        sys.exit(f"Release failed: {exc}")
