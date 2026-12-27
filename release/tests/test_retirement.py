"""Retirement boundaries supplement, rather than replace, historical regressions."""
from pathlib import Path
import subprocess
import sys
import tempfile
import unittest
from unittest.mock import patch

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
import build


ROOT = Path(__file__).resolve().parents[2]


class RetirementTests(unittest.TestCase):
    def test_working_selection_honors_unstaged_retirement_without_changing_index(self):
        with tempfile.TemporaryDirectory() as d:
            root = Path(d)
            subprocess.run(["git", "init", "-q", d], check=True)
            for name in ("README.md", "retired.py", ".gitignore"):
                (root / name).write_text("ignored.txt\n" if name == ".gitignore" else "fixture\n")
            subprocess.run(["git", "add", "."], cwd=root, check=True)
            before = (root / ".git/index").read_bytes()
            (root / "retired.py").unlink()
            (root / "CONTRIBUTING.md").write_text("pending public source\n")
            (root / "ignored.txt").write_text("not source\n")
            with patch.object(build, "ROOT", root), patch.object(build, "EXTRA_SOURCE", ()):
                self.assertEqual(build.working_source_names(), {"README.md", ".gitignore"})
                self.assertEqual(build.working_source_names(include_untracked=True),
                                 {"README.md", ".gitignore", "CONTRIBUTING.md"})
                self.assertEqual(set(build.source_tree()), {"README.md", ".gitignore"})
            self.assertEqual((root / ".git/index").read_bytes(), before)

    def test_one_off_label_assembler_is_not_a_current_command(self):
        self.assertFalse((ROOT / "release/label.py").exists())
        for name in ("release/README.md", "pack/jei-label-fixes/README.md"):
            text = (ROOT / name).read_text(encoding="utf-8")
            self.assertNotIn("python -B release/label.py", text)
            self.assertIn("release/BUILD.md" if name.startswith("pack/") else "BUILD.md", text)


if __name__ == "__main__":
    unittest.main()
