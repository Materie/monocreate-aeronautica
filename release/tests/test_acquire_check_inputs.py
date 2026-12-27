"""Local-check acquisition verifies bytes and never overwrites an existing bad cache."""
import hashlib
import io
from pathlib import Path
import sys
import tempfile
import unittest
from unittest.mock import patch

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from acquire_check_inputs import acquire


class AcquisitionTests(unittest.TestCase):
    def test_verified_download_and_offline_reuse(self):
        raw = b"public synthetic input"
        digest = hashlib.sha256(raw).hexdigest()
        with tempfile.TemporaryDirectory() as temp:
            path = Path(temp) / "fixture"
            response = io.BytesIO(raw)
            response.url = "https://example.invalid/input"
            with patch("urllib.request.urlopen", return_value=response) as fetch:
                acquire(response.url, path, digest)
                fetch.assert_called_once()
            with patch("urllib.request.urlopen", side_effect=AssertionError("must stay offline")):
                acquire("https://example.invalid/input", path, digest)
            self.assertEqual(path.read_bytes(), raw)
            self.assertEqual(list(Path(temp).iterdir()), [path])

    def test_corrupt_cache_not_repaired(self):
        with tempfile.TemporaryDirectory() as temp:
            path = Path(temp) / "fixture"
            path.write_bytes(b"corrupt")
            with patch("urllib.request.urlopen", side_effect=AssertionError("must not fetch")):
                with self.assertRaisesRegex(ValueError, "not overwritten"):
                    acquire("https://example.invalid/input", path, "0" * 64)
            self.assertEqual(path.read_bytes(), b"corrupt")

    def test_bad_download_never_promoted(self):
        for url, message in (("https://example.invalid/input", "checksum mismatch"),
                             ("http://example.invalid/input", "away from HTTPS")):
            with self.subTest(url=url), tempfile.TemporaryDirectory() as temp:
                response = io.BytesIO(b"wrong bytes")
                response.url = url
                path = Path(temp) / "fixture"
                with patch("urllib.request.urlopen", return_value=response):
                    with self.assertRaisesRegex(ValueError, message):
                        acquire("https://example.invalid/input", path, "0" * 64)
                self.assertEqual(list(Path(temp).iterdir()), [])
