"""Export boundary regressions; synthetic fixtures stay in external temp storage."""
import importlib.util
import io
import json
import os
from pathlib import Path
import subprocess
import sys
import tempfile
import unittest
from unittest.mock import patch
import zipfile

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
import build
from verify import unzip, verify_exports, sha


class ExportTests(unittest.TestCase):
    def test_explicit_documents_and_components(self):
        tree = build.source_tree()
        original = build.player_documents(tree)
        for name in ("UNRELATED.md", "REPOSITORY-SECRET.md", "AGENTS.md",
                     ".local-notes/notes.md", "docs/guide.md", "CONTRIBUTING.md"):
            tree[name] = b"not player documentation"
        self.assertEqual(build.player_documents(tree), original)
        tree["pack/UNRELATED.md"] = b"not corresponding source"
        pack = build.component_source(tree, "pack")
        self.assertNotIn("UNRELATED.md", pack)
        self.assertIn("jei-cleanup/LICENSE", pack)
        self.assertIn("tests/CompanionDiscoveryTest.java", build.component_source(tree, "updater"))

    def test_docs_planning_and_local_source_selection(self):
        with tempfile.TemporaryDirectory() as d:
            root = Path(d)
            names = ["docs/guide/nested.md", ".planning-archive/REPOSITORY-TASKS.md",
                     ".planning-archive/repository-tasks/03-packaging.md", "AGENTS.md",
                     "docs/AGENTS.md", "docs/.local-notes/private.md",
                     "private-inputs/secret.md", ".cache/cache.txt"]
            for n in names:
                p = root / n
                p.parent.mkdir(parents=True, exist_ok=True)
                p.write_bytes(b"fixture\r\n")
            selected = build.select_source(names, root)
            self.assertEqual(set(selected), {names[0]})
            self.assertEqual(selected["docs/guide/nested.md"], b"fixture\n")
            self.assertEqual(build.members(build.archive(selected)), selected)
            for n in ("UNRELATED.md", "unknown/file.md", "docs/input.zip",
                      "REPOSITORY-TASKS.md", "repository-tasks/03-packaging.md"):
                with self.subTest(n=n), self.assertRaises(ValueError):
                    build.select_source([n], root)

    def test_portable_local_checks_without_hosted_workflows(self):
        name = ".github/workflows/checks.yml"
        with tempfile.TemporaryDirectory() as d:
            root = Path(d)
            path = root / name
            path.parent.mkdir(parents=True)
            path.write_bytes(b"name: fixture\n")
            with self.assertRaises(ValueError):
                build.select_source([name], root)
            with self.assertRaises(ValueError):
                build.select_source([".github/unreviewed.yml"], root)
        tree = build.source_tree()
        self.assertFalse((build.ROOT / name).exists())
        self.assertFalse(any(n.startswith(".github/workflows/") for n in tree))
        for local in ("release/check.py", "release/acquire_check_inputs.py", "release/check-inputs.json"):
            self.assertIn(local, tree)
        original = build.player_documents(tree)
        tree[name] = b"name: fixture\n"
        self.assertEqual(build.player_documents(tree), original)
        for component in ("pack", "updater"):
            self.assertNotIn(name, build.component_source(tree, component))

    def test_png_assets_survive_source_and_archive_export_byte_exactly(self):
        with tempfile.TemporaryDirectory() as d:
            root = Path(d)
            name = "pack/hats/hat_texture_red.png"
            raw = (build.ROOT / name).read_bytes()
            self.assertTrue(raw.startswith(b"\x89PNG\r\n\x1a\n"))
            path = root / name
            path.parent.mkdir(parents=True)
            path.write_bytes(raw)
            selected = build.select_source([name], root)
            self.assertEqual(selected[name], raw)
            self.assertEqual(build.members(build.archive(selected))[name], raw)

    def test_git_ignores_even_force_tracked_files(self):
        with tempfile.TemporaryDirectory() as d:
            root = Path(d)
            subprocess.run(["git", "init", "-q", d], check=True)
            (root / ".gitignore").write_text("AGENTS.md\n.local-notes/\ncustom-private.md\n")
            for n in ("AGENTS.md", "custom-private.md", "CONTRIBUTING.md"):
                (root / n).write_text("fixture")
            subprocess.run(["git", "add", "-f", "."], cwd=root, check=True,
                           stdout=subprocess.PIPE, stderr=subprocess.PIPE)
            with patch.object(build, "ROOT", root), patch.object(build, "EXTRA_SOURCE", ()):
                self.assertEqual(set(build.source_tree()), {".gitignore", "CONTRIBUTING.md"})

    def test_unsafe_archives(self):
        for name in ("../escape", "/absolute", "a/../b", "a//b", "a\\b", "C:/x", "./x"):
            with self.subTest(name=name):
                raw = io.BytesIO()
                with zipfile.ZipFile(raw, "w") as z:
                    info = zipfile.ZipInfo("fixture")
                    info.filename = name  # Bypass Windows ZipInfo slash normalization.
                    z.writestr(info, b"x")
                with self.assertRaises(ValueError):
                    build.members(raw.getvalue())
                with self.assertRaises(AssertionError):
                    unzip(raw.getvalue())
                with self.assertRaises(ValueError):
                    build.archive({name: b"x"})
        for kind in ("alias", "file-directory-alias", "symlink", "unsafe-directory"):
            raw = io.BytesIO()
            with zipfile.ZipFile(raw, "w") as z:
                if kind == "alias":
                    z.writestr("Name", b"x")
                    z.writestr("name", b"y")
                elif kind == "file-directory-alias":
                    z.writestr("path", b"x")
                    z.writestr("path/member", b"y")
                else:
                    info = zipfile.ZipInfo("link" if kind == "symlink" else "../bad/")
                    info.create_system = 3
                    info.external_attr = (0o120777 if kind == "symlink" else 0o040755) << 16
                    z.writestr(info, b"target" if kind == "symlink" else b"")
            with self.subTest(kind=kind), self.assertRaises(ValueError):
                build.members(raw.getvalue())
            with self.subTest(kind=kind), self.assertRaises(AssertionError):
                unzip(raw.getvalue())
        with self.assertRaises(ValueError):
            build.archive({"Name": b"x", "name": b"y"})
        with self.assertRaises(ValueError):
            build.archive({"path": b"x", "path/member": b"y"})

    def test_component_allowlist_cannot_admit_local_or_unsafe(self):
        for name in ("AGENTS.md", "docs/.local-notes/x", "../escape",
                     "REPOSITORY-TASKS.md", "repository-tasks/x"):
            tree = {"updater/PROVENANCE.json": json.dumps({"export_allowlist": [name]}).encode()}
            with self.subTest(name=name), self.assertRaises(ValueError):
                build.component_source(tree, "updater")

    def test_nested_onboarding_export(self):
        spec = importlib.util.spec_from_file_location("onboarding", build.ROOT / "updater/prism_onboarding.py")
        module = importlib.util.module_from_spec(spec)
        spec.loader.exec_module(module)
        with tempfile.TemporaryDirectory() as d:
            root = Path(d)
            (root / "tests").mkdir()
            (root / "tests/probe.java").write_bytes(b"fixture")
            names = ["PROVENANCE.json", "tests/probe.java"]
            (root / "PROVENANCE.json").write_text(json.dumps({"export_allowlist": names}))
            self.assertEqual(set(module.source_export(root)), set(names))
            (root / "AGENTS.md").write_text("private")
            with self.assertRaises(ValueError):
                module.source_export(root)


@unittest.skipUnless(os.environ.get("MCA_BASELINE_CACHE") and os.environ.get("MCA_TEST_JDK"),
                     "set MCA_BASELINE_CACHE and MCA_TEST_JDK for baseline packaging smoke")
class BaselineSmoke(unittest.TestCase):
    def test_disposable_patcher_assembly(self):
        cache = Path(os.environ["MCA_BASELINE_CACHE"])
        baseline = {p.name: p.read_bytes() for p in (cache / "v1.2.7").iterdir()}
        sums = dict((n, h) for h, n in (s.split("  ", 1) for s in
                    (build.ROOT / "release/baseline-v1.2.7.sha256").read_text().splitlines()))
        self.assertEqual(set(baseline), set(sums) | {"SHA256SUMS"})
        self.assertTrue(all(build.sha(baseline[n]) == h for n, h in sums.items()))
        verify_exports(baseline)
        for kind in ("runtime", "source-java"):
            with self.subTest(pairing=kind):
                bad = dict(baseline)
                if kind == "runtime":
                    bad["updater.jar"] += b"mismatched runtime fixture"
                else:
                    source = unzip(bad["updater-source.zip"])
                    provenance = json.loads(source["PROVENANCE.json"])
                    java = next(iter(provenance["java_source_sha256"]))
                    source[java] += b"\n// Mismatched corresponding source fixture.\n"
                    bad["updater-source.zip"] = build.archive(source)
                    content = unzip(bad["release-files.zip"])
                    content["sources/updater-source.zip"] = bad["updater-source.zip"]
                    bad["release-files.zip"] = build.archive(content)
                with self.assertRaises(AssertionError):
                    verify_exports(bad)
        for bundle, name in (("release-files.zip", "UNRELATED.md"),
                             ("release-files.zip", ".github/workflows/checks.yml"),
                             ("release-files.zip", "REPOSITORY-TASKS.md"),
                             ("updater-source.zip", "AGENTS.md"),
                             ("delivery-source.zip", "docs/.local-notes/private.md"),
                             ("delivery-source.zip", "unknown/file.md"),
                             ("delivery-source.zip", ".github/unreviewed.yml")):
            with self.subTest(bundle=bundle, name=name):
                bad = dict(baseline)
                files = unzip(bad[bundle])
                files[name] = b"Must be rejected by independent inspection.\n"
                bad[bundle] = build.archive(files)
                with self.assertRaises(AssertionError):
                    verify_exports(bad)
        with tempfile.TemporaryDirectory() as d:
            root = Path(d) / "checkout"
            root.mkdir()
            # Include pending public changes without changing the real Git index.
            for n in build.working_source_names(include_untracked=True):
                p = root / n
                p.parent.mkdir(parents=True, exist_ok=True)
                p.write_bytes((build.ROOT / n).read_bytes())
            # Keep the historical patcher's exact published document contract.
            # Current canonical guides are exercised by complete-source assembly.
            historical = unzip(baseline["release-files.zip"])
            for name in build.export_rules()["player_documents"]:
                (root / name).write_bytes(historical[name])
            (root / "docs/guide").mkdir(parents=True)
            (root / "docs/guide/nested.md").write_text("Harmless documentation fixture.\n")
            (root / "AGENTS.md").write_text("Local instructions must not ship.\n")
            subprocess.run(["git", "init", "-q", str(root)], check=True)
            subprocess.run(["git", "add", "."], cwd=root, check=True, stdout=subprocess.PIPE,
                           stderr=subprocess.PIPE)
            stage = Path(d) / "stage"
            subprocess.run([sys.executable, "-B", str(root / "release/patcher.py"),
                            "--base-assets", str(cache / "v1.2.6"), "--output", str(stage),
                            "--jdk", os.environ["MCA_TEST_JDK"]], check=True)
            subprocess.run([sys.executable, "-B", str(root / "release/verify_patcher.py"),
                            "--stage", str(stage), "--base-assets", str(cache / "v1.2.6")], check=True)
            assets = {p.name: p.read_bytes() for p in (stage / "release-assets").iterdir()}
            verify_exports(assets)
            # Owner-approved unreleased launch warning changes the updater only.
            # Keep exact archive/member expectations, now including its paired runtime.
            provenance = json.loads(unzip(assets["updater-source.zip"])["PROVENANCE.json"])
            self.assertEqual(sha(assets["updater.jar"]), provenance["updater_jar_sha256"])
            self.assertNotEqual(assets["updater.jar"], baseline["updater.jar"])
            old, new = (unzip(a["release-files.zip"]) for a in (baseline, assets))
            self.assertEqual(set(new), set(old))
            self.assertEqual({n for n in new if new[n] != old[n]},
                              {"updater.jar", "sources/updater-source.zip", "target.mca", "envelope.mca"})
            for bundle, changed in (
                ("Prism-Setup.zip", {".minecraft/.mca/entry/" + n for n in
                                    ("companion.jar", "updater-source.zip", "bootstrap-base.mca", "PROVENANCE.json")}),
                ("Server-Setup.zip", {"updater.jar", "updater-source.zip"}),
            ):
                previous, current = (unzip(a[bundle]) for a in (baseline, assets))
                self.assertEqual(set(current), set(previous))
                self.assertEqual({n for n in current if current[n] != previous[n]}, changed)
            delivery = unzip(assets["delivery-source.zip"])
            customization = unzip(assets["pack-customization-source.zip"])
            for role in ("client-integrated", "dedicated-server"):
                for path in (root / "pack" / role).rglob("*"):
                    if path.is_file():
                        name = path.relative_to(root).as_posix()
                        self.assertEqual(delivery[name], path.read_bytes())
                        self.assertNotIn(name.removeprefix("pack/"), customization)
            self.assertEqual(delivery["pack/selected-policy.mca"],
                             (root / "pack/selected-policy.mca").read_bytes())
            self.assertNotIn("selected-policy.mca", customization)
            self.assertIn("docs/guide/nested.md", delivery)
            self.assertNotIn("REPOSITORY-TASKS.md", delivery)
            self.assertFalse(any(n.startswith((".planning-archive/", "repository-tasks/"))
                                 for n in delivery))
            self.assertNotIn("AGENTS.md", delivery)
            # Unreviewed root files fail closed rather than silently joining a bundle.
            (root / "UNRELATED.md").write_text("Not player documentation.\n")
            subprocess.run(["git", "add", "UNRELATED.md"], cwd=root, check=True)
            result = subprocess.run([sys.executable, "-B", str(root / "release/patcher.py"),
                                     "--base-assets", str(cache / "v1.2.6"),
                                     "--output", str(Path(d) / "refused"),
                                     "--jdk", os.environ["MCA_TEST_JDK"]],
                                    capture_output=True, text=True)
            self.assertNotEqual(result.returncode, 0)
            self.assertIn("Unreviewed source-export member: UNRELATED.md", result.stderr)
            self.assertFalse((Path(d) / "refused").exists())


if __name__ == "__main__":
    unittest.main()
