#!/usr/bin/env python3
"""Validate a locally staged Maven publication and package it for manual upload.

Without --signed the output is a development bundle, NOT valid for Central upload.
The script never signs, uploads, publishes or transmits any file.
"""
import argparse
import hashlib
import io
import json
from pathlib import Path
import re
import subprocess
import sys
import xml.etree.ElementTree as ET
from zipfile import ZipFile, ZIP_DEFLATED

GROUP = "io.github.guoyujie666"
ARTIFACT = "wear-compose-m3-square"


VERSION = r"(?:0|[1-9][0-9]*)(?:\.(?:0|[1-9][0-9]*)){2}"


def version_from(properties):
    versions = re.findall(r"^libraryVersion=(.+)$", properties, re.M)
    require(len(versions) == 1 and re.fullmatch(VERSION, versions[0]), "Invalid libraryVersion")
    return versions[0]


def require(condition, reason):
    if not condition:
        raise ValueError(reason)


def package(repository: Path, version: str, output: Path, signed: bool) -> None:
    require(re.fullmatch(r"[0-9]+\.[0-9]+\.[0-9]+", version), "Expected a stable x.y.z version")
    rel = Path(*GROUP.split("."), ARTIFACT, version)
    directory = repository / rel
    stem = f"{ARTIFACT}-{version}"
    files = [f"{stem}.{ext}" for ext in ("aar", "pom", "module")]
    files += [f"{stem}-{suffix}.jar" for suffix in ("sources", "javadoc")]
    for name in files:
        p = directory / name
        require(p.is_file() and p.stat().st_size > 0 and not p.is_symlink(), f"Missing artifact {name}")
    ns = {"m": "http://maven.apache.org/POM/4.0.0"}
    pom = ET.parse(directory / f"{stem}.pom").getroot()

    def value(path):
        return pom.findtext(path, namespaces=ns)

    require(value("m:groupId") == GROUP and value("m:artifactId") == ARTIFACT
            and value("m:version") == version and value("m:packaging") == "aar", "Incorrect GAV or packaging")
    for field in ("name", "description", "url", "licenses/license/name", "licenses/license/url",
                  "developers/developer/id", "scm/connection", "scm/developerConnection", "scm/url"):
        path = "/".join("m:" + element for element in field.split("/"))
        require(value(path), f"Missing POM metadata {field}")
    deps = {d.findtext("m:artifactId", namespaces=ns)
            for d in pom.findall("m:dependencies/m:dependency", namespaces=ns)}
    require({"compose-foundation", "compose-material3", "foundation"} <= deps,
            "POM does not declare its public Android dependencies")
    module = json.loads((directory / f"{stem}.module").read_text())
    require(module["component"].get("group") == GROUP
            and module["component"].get("module") == ARTIFACT
            and module["component"].get("version") == version, "Incorrect Gradle module metadata")
    variants = module["variants"]
    require(any(v["attributes"].get("org.gradle.usage") == "java-api" for v in variants),
            "No API variant in Gradle metadata")
    require(any(v["attributes"].get("org.gradle.usage") == "java-runtime" for v in variants),
            "No runtime variant in Gradle metadata")
    require(any(f.get("url") == f"{stem}.aar" for v in variants for f in v.get("files", [])),
            "No AAR in Gradle metadata")
    for suffix in ("sources", "javadoc"):
        with ZipFile(directory / f"{stem}-{suffix}.jar") as jar:
            names = jar.namelist()
            require(jar.testzip() is None, f"Corrupt {suffix} jar")
            require({"META-INF/LICENSE", "META-INF/NOTICE"} <= set(names),
                    f"Missing license/notice in {suffix} jar")
            require(any(n.endswith(".kt") for n in names) if suffix == "sources" else
                    "index.html" in names, f"Incomplete {suffix} jar")
    with ZipFile(directory / f"{stem}.aar") as aar:
        require(aar.testzip() is None and {"AndroidManifest.xml", "classes.jar"} <= set(aar.namelist()), "Invalid AAR")
        with ZipFile(io.BytesIO(aar.read("classes.jar"))) as jar:
            require({"META-INF/LICENSE-wear-square.txt", "META-INF/NOTICE-wear-square.txt"}
                    <= set(jar.namelist()), "Missing license/notice in AAR")

    output.parent.mkdir(parents=True, exist_ok=True)
    if signed:
        for name in files:
            path = directory / name
            asc = path.with_name(name + ".asc")
            require(asc.is_file() and not asc.is_symlink(), f"Missing detached signature {asc.name}")
            # Verify actual signatures against the signer's configured GPG keyring.
            subprocess.run(["gpg", "--batch", "--no-auto-key-retrieve", "--verify", str(asc), str(path)], check=True)
    else:
        require(not any((directory / (name + ".asc")).exists() for name in files),
                "Staging has signatures; clean staging or choose --signed to avoid a mixed bundle")
    with ZipFile(output, "w", compression=ZIP_DEFLATED) as bundle:
        for name in files:
            path = directory / name
            data = path.read_bytes()
            bundle.writestr(str(rel / name), data)
            # Never reuse checksums left from a previous build.
            for algo in ("md5", "sha1", "sha256", "sha512"):
                digest = hashlib.new(algo, data).hexdigest()
                bundle.writestr(str(rel / (name + "." + algo)), digest + "\n")
            if signed:
                bundle.write(directory / (name + ".asc"), str(rel / (name + ".asc")))
    with ZipFile(output) as bundle:
        require(bundle.testzip() is None, "Bundle integrity check failed")
    print(f"{'Signed' if signed else 'UNSIGNED DEVELOPMENT'} bundle: {output}")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--repository", type=Path, default=Path("build/central-staging"))
    parser.add_argument("--version", default=version_from((Path(__file__).resolve().parents[1] / "gradle.properties").read_text()))
    parser.add_argument("--output", type=Path)
    parser.add_argument("--signed", action="store_true", help="Require all five verified GPG signatures")
    args = parser.parse_args()
    mode = "signed" if args.signed else "unsigned"
    output = args.output or Path(f"build/central/{ARTIFACT}-{args.version}-{mode}.zip")
    try:
        package(args.repository, args.version, output, args.signed)
    except (OSError, ValueError, KeyError, ET.ParseError, subprocess.CalledProcessError) as exc:
        print(f"Bundle validation failed: {exc}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
