"""The routine command must propagate failures rather than report a false pass."""
import importlib.util
from pathlib import Path
import subprocess
import sys
import tempfile
import unittest
from unittest.mock import patch

spec = importlib.util.spec_from_file_location("routine_check", Path(__file__).resolve().parents[1] / "check.py")
check = importlib.util.module_from_spec(spec)
spec.loader.exec_module(check)


class RunnerTests(unittest.TestCase):
    def test_subprocess_failure_is_fatal(self):
        with self.assertRaises(subprocess.CalledProcessError) as failure:
            check.run([sys.executable, "-B", "-c", "raise SystemExit(23)"])
        self.assertEqual(failure.exception.returncode, 23)

    def test_repository_staging_is_refused(self):
        with self.assertRaisesRegex(ValueError, "outside"):
            check.external(check.ROOT, "fixture")

    def test_optimized_python_is_refused(self):
        result = subprocess.run([sys.executable, "-O", "-B", str(check.ROOT / "release/check.py")],
                                capture_output=True, text=True)
        self.assertNotEqual(result.returncode, 0)
        self.assertIn("without -O", result.stderr)

    def test_missing_test_inputs_are_fatal_without_network(self):
        with tempfile.TemporaryDirectory() as d, patch.object(check.urllib.request, "urlopen") as network:
            with self.assertRaisesRegex(ValueError, "Missing test input"):
                check.fixture_inputs(Path(d))
            network.assert_not_called()

    def test_corrupt_cached_input_is_not_repaired_or_executed(self):
        with tempfile.TemporaryDirectory() as d, patch.object(check.urllib.request, "urlopen") as network:
            path = Path(d) / "test-inputs/rhino-2101.2.7-build.85.jar"
            path.parent.mkdir()
            path.write_bytes(b"corrupt input")
            with self.assertRaisesRegex(ValueError, "Cached test-input checksum mismatch"):
                check.fixture_inputs(Path(d), fetch=True)
            self.assertEqual(path.read_bytes(), b"corrupt input")
            network.assert_not_called()


if __name__ == "__main__":
    unittest.main()
