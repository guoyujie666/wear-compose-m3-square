"""Offline release contract tests. No live credentials, keys or Central deployments."""
from email.parser import BytesParser
from io import BytesIO
import hashlib
import json
import os
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch
from urllib.error import HTTPError, URLError
from zipfile import ZipFile

import central_release as r


class ReleaseTests(unittest.TestCase):
    version = "8.7.6"
    id = "6b63a2b1-118d-459c-a321-f121755eacaa"

    def test_version(self):
        self.assertEqual(r.version_from("x=y\nlibraryVersion=8.7.6\n"), self.version)
        for prop in ["", "libraryVersion=8.7.6-SNAPSHOT", "libraryVersion=08.7.6",
                     "libraryVersion=8.7.6\nlibraryVersion=8.7.7"]:
            with self.subTest(prop=prop), self.assertRaises(ValueError):
                r.version_from(prop)

    def test_tag(self):
        r.tag_version("refs/tags/v8.7.6", self.version)
        for ref in (None, "refs/heads/main", "refs/heads/v8.7.6", "refs/tags/v8.7.7", "refs/tags/v8.7.6-rc1"):
            with self.subTest(ref=ref), self.assertRaises(ValueError):
                r.tag_version(ref, self.version)

    def test_duplicate_and_unavailable_fail_closed(self):
        for response in (200, 301, 401, 403, 429, 500):
            with self.subTest(response=response), self.assertRaises((ValueError, HTTPError)):
                def req(_):
                    if response != 200:
                        raise HTTPError("test", response, "test", {}, None)
                    return 200, b""
                r.check_unpublished(self.version, req)
        def missing(req):
            self.assertEqual(req.method, "HEAD")
            self.assertIsNone(req.headers.get("Authorization"))
            self.assertEqual(req.host, "repo.maven.apache.org")
            raise HTTPError("test", 404, "missing", {}, None)
        r.check_unpublished(self.version, missing)

    def draft(self, z, mode):
        for n in r.members(self.version):
            data = n.encode()
            z.writestr(n, data)
            for h in r.CHECKSUMS:
                if mode == "missing" and n.endswith(".pom") and h == "md5":
                    continue
                z.writestr(n + "." + h, "bad" if mode == "tamper" else hashlib.new(h, data).hexdigest())
        if mode == "extra":
            z.writestr("../../something-else", b"extra")

    def test_draft_is_exact_and_checksums_verified(self):
        for mode in ("ok", "missing", "tamper", "extra"):
            with self.subTest(mode=mode), tempfile.TemporaryDirectory() as d:
                stream = BytesIO()
                with ZipFile(stream, "w") as z:
                    self.draft(z, mode)
                stream.seek(0)
                if mode == "ok":
                    r.unpack_draft(stream, Path(d), self.version)
                    for n in r.members(self.version):
                        self.assertEqual((Path(d)/n).read_bytes(), n.encode())
                else:
                    with self.assertRaises(ValueError):
                        r.unpack_draft(stream, Path(d), self.version)

    def test_automatic_upload_multipart(self):
        def req(q):
            self.assertEqual(q.host, "central.sonatype.com")
            self.assertIn("publishingType=AUTOMATIC", q.full_url)
            self.assertEqual(q.method, "POST")
            self.assertEqual(q.headers["Authorization"], "Bearer TEST")
            with_header = ("Content-Type: " + q.headers["Content-type"] + "\r\n\r\n").encode() + q.data
            parts = BytesParser().parsebytes(with_header).get_payload()
            self.assertEqual(len(parts), 1)
            self.assertEqual(parts[0].get_param("name", header="Content-Disposition"), "bundle")
            self.assertEqual(parts[0].get_content_type(), "application/octet-stream")
            self.assertEqual(parts[0].get_payload(decode=True), b"example")
            return 201, self.id.encode()
        with tempfile.TemporaryDirectory() as d:
            b = Path(d)/"bundle.zip"; b.write_bytes(b"example")
            self.assertEqual(r.upload(b,self.version,"TEST",req),self.id)

    def status(self, state, purls=True):
        return 200, json.dumps({"deploymentId":self.id,"deploymentState":state,
            "purls":[f"pkg:maven/{r.GROUP}/{r.ARTIFACT}@{self.version}?type=aar"] if purls else []}).encode()

    def test_successful_poll_with_transient_error(self):
        statuses = iter([URLError("timeout"), self.status("PENDING"), self.status("VALIDATING"),
                         self.status("VALIDATED"), self.status("PUBLISHING"), self.status("PUBLISHED")])
        def req(q):
            self.assertEqual(q.method, "POST")
            self.assertTrue(q.full_url.endswith("/status?id="+self.id))
            item = next(statuses)
            if isinstance(item, Exception): raise item
            return item
        r.poll(self.id,self.version,"TEST",req,sleep=lambda _:None,attempts=6)

    def test_wrong_gav_failure_unknown_and_timeout(self):
        for state in ("FAILED", "UNKNOWN", "PUBLISHING", "PUBLISHED"):
            with self.subTest(state=state), self.assertRaises(ValueError):
                r.poll(self.id,self.version,"TEST",lambda _:self.status(state,False),lambda _:None,1)

    def test_missing_signing_secret_fails_before_gpg(self):
        with patch.dict(os.environ, {}, clear=True), self.assertRaisesRegex(ValueError,"MAVEN_SIGNING_KEY"):
            r.sign(Path("does-not-exist.zip"), Path("unsigned.zip"), self.version)


if __name__ == "__main__":
    unittest.main()
