"""Original Materie/AI-assisted overlay tests, 2026-12-08; MIT."""
import hashlib
import importlib.util
import json
from pathlib import Path
import tempfile
import tomllib
import unittest
from unittest.mock import patch
import zipfile

SOURCE = Path(__file__).resolve().parents[1] / "build.py"
spec = importlib.util.spec_from_file_location("label_overlay", SOURCE)
overlay = importlib.util.module_from_spec(spec)
spec.loader.exec_module(overlay)


class OverlayTest(unittest.TestCase):
    def fixture(self, root):
        old_script = b"// pinned baseline fixture\n"
        files = {}
        for role in ("client-integrated", "dedicated-server"):
            name = overlay.SCRIPT if role == "client-integrated" else "config/example.txt"
            data = old_script if role == "client-integrated" else b"server unchanged\n"
            index = (f'[[files]]\nfile = "{name}"\nhash = "{overlay.sha(data)}"\n'
                     'metafile = false\n').encode()
            files[f"{role}/{name}"] = data
            files[f"{role}/index.toml"] = index
            files[f"{role}/pack.toml"] = (
                f'version = "v1.2.5"\n[index]\nhash = "{overlay.sha(index)}"\n').encode()
            files[f"{role}/payloads.tsv"] = f"{name}\tSHA-256\t{overlay.sha(data)}\n".encode()
        files["target.mca"] = b"must not ship stale release metadata"
        archive = root / "base.zip"
        with zipfile.ZipFile(archive, "w") as z:
            for name, raw in files.items():
                z.writestr(name, raw)
        return archive, files, old_script

    def test_overlay_closure_and_unchanged_server(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            archive, before, old_script = self.fixture(root)
            output = root / "stage"
            with patch.object(overlay, "BASE_SHA256", overlay.sha(archive.read_bytes())), \
                    patch.object(overlay, "SCRIPT_SHA256", overlay.sha(old_script)):
                result = overlay.build(archive, output)
                with self.assertRaises(ValueError):
                    overlay.build(archive, output)
            self.assertEqual(len(result["changed_paths"]), 4)
            for name, raw in before.items():
                if name.startswith("dedicated-server/"):
                    self.assertEqual((output / name).read_bytes(), raw)
            self.assertFalse((output / "target.mca").exists())
            script = (output / overlay.PREFIX / overlay.SCRIPT).read_bytes()
            self.assertTrue(script.startswith(old_script + b"\n"))
            self.assertEqual(script.count(b"ClientEvents.lang("), 1)
            for role in ("client-integrated", "dedicated-server"):
                pack = tomllib.loads((output / role / "pack.toml").read_text())
                index = (output / role / "index.toml").read_bytes()
                self.assertEqual(pack["index"]["hash"], overlay.sha(index))
                for row in tomllib.loads(index.decode())["files"]:
                    self.assertEqual(row["hash"], overlay.sha((output / role / row["file"]).read_bytes()))
                for line in (output / role / "payloads.tsv").read_text().splitlines():
                    name, algorithm, digest = line.split("\t")
                    self.assertEqual(algorithm, "SHA-256")
                    self.assertEqual(digest, hashlib.sha256((output / role / name).read_bytes()).hexdigest())
            self.assertEqual(json.loads((output / "STAGE.json").read_text()), result)

    def test_wrong_baseline_refused_without_output(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            archive, _, _ = self.fixture(root)
            with self.assertRaisesRegex(ValueError, "pinned published"):
                overlay.build(archive, root / "stage")
            self.assertFalse((root / "stage").exists())

    def test_bad_graph_pin_refused_without_output(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            archive, files, old_script = self.fixture(root)
            files["dedicated-server/index.toml"] += b"\n# changed\n"
            with zipfile.ZipFile(archive, "w") as z:
                for name, raw in files.items():
                    z.writestr(name, raw)
            with patch.object(overlay, "BASE_SHA256", overlay.sha(archive.read_bytes())), \
                    patch.object(overlay, "SCRIPT_SHA256", overlay.sha(old_script)):
                with self.assertRaisesRegex(ValueError, "index pin mismatch"):
                    overlay.build(archive, root / "stage")
            self.assertFalse((root / "stage").exists())


if __name__ == "__main__":
    unittest.main()
