"""Cheap tests for full qualification's comparison/refusal gates."""
from pathlib import Path
import sys
import tempfile
import unittest

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
import qualify


class QualificationTests(unittest.TestCase):
    def test_compare_refuses_added_missing_and_changed_files(self):
        qualify.compare({"a": "hash"}, {"a": "hash"}, "fixture")
        for other in ({}, {"a": "hash", "extra": "x"}, {"a": "wrong"}):
            with self.subTest(other=other), self.assertRaisesRegex(ValueError, "fixture"):
                qualify.compare({"a": "hash"}, other, "fixture")

    def test_inventory_binds_paths_and_bytes(self):
        with tempfile.TemporaryDirectory() as d:
            root = Path(d)
            (root / "nested").mkdir()
            (root / "nested/source.txt").write_bytes(b"fixture")
            before = qualify.inventory(root)
            self.assertEqual(set(before), {"nested/source.txt"})
            (root / "nested/source.txt").write_bytes(b"changed")
            self.assertNotEqual(before, qualify.inventory(root))
