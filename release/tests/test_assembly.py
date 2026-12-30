"""Focused normal-builder regressions; no network or live installation."""
import json
import io
import os
from pathlib import Path
import subprocess
import sys
import tempfile
import unittest
import zipfile
from unittest.mock import patch

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
import assemble
import build
import import_build_inputs
import mod_list
from verify_assembly import verify, verify_archives
from verify import fields, unzip


def candidate():
    return build.select_source(build.working_source_names(include_untracked=True), build.ROOT)


class AssemblyTests(unittest.TestCase):
    def test_future_release_keeps_all_exact_predecessor_bindings(self):
        tree = candidate()
        config = assemble.read_json(tree, "release.json")
        config.update(release="fixture-successor", display="Fixture successor")
        envelope = assemble.release_envelope(tree, {"target.mca": b"fixture"}, config)
        compatibility = assemble.read_json(tree, "inputs/compatibility.json")
        for k, v in compatibility.items():
            self.assertEqual(envelope[k], v)
        self.assertIn("v1.2.7", envelope["starts"].split(","))
        self.assertEqual(envelope["start.v1.2.9"],
                         "3e5abbf01480a5269b53834ae68f632142af818d1455fb8543a5a4b19730da5f")
        config["release"] = "v1.2.7"
        envelope = assemble.release_envelope(tree, {"target.mca": b"fixture"}, config)
        self.assertNotIn("v1.2.7", envelope["starts"].split(","))
        self.assertNotIn("start.v1.2.7", envelope)

    def test_optimized_verifier_refused(self):
        result = subprocess.run([sys.executable, "-O", "-B", str(build.HERE / "verify_assembly.py"),
                                 "--stage", "not-read", "--cache", "not-read"],
                                stdout=subprocess.PIPE, stderr=subprocess.PIPE, text=True)
        self.assertNotEqual(result.returncode, 0)
        self.assertIn("Optimized Python is unsupported", result.stderr)

    def test_verified_cache_refuses_corruption_and_links(self):
        with tempfile.TemporaryDirectory() as d:
            cache = Path(d)
            pin = {"sha256": build.sha(b"fixture"), "bytes": 7}
            (cache / pin["sha256"]).write_bytes(b"fixture")
            self.assertEqual(assemble.cached(cache, pin), b"fixture")
            (cache / pin["sha256"]).write_bytes(b"corrupt")
            with self.assertRaises(ValueError):
                assemble.cached(cache, pin)
            with patch("assemble.download", side_effect=AssertionError("must not repair")):
                tree = {"release/inputs/cache.json": build.js({"fixture": pin})}
                with self.assertRaises(ValueError):
                    assemble.acquire(tree, cache)

    def test_provider_locator_not_a_guessed_mirror(self):
        self.assertEqual(assemble.locator({
            "download": {"mode": "metadata:curseforge"},
            "update": {"curseforge": {"project-id": 123, "file-id": 456}}}), "curseforge:123:456")
        self.assertEqual(assemble.locator({"download": {"url": "https://example.org/exact.jar"}}),
                         "https://example.org/exact.jar")

    def test_snapshot_pin_and_inventory(self):
        with tempfile.TemporaryDirectory() as d:
            path = Path(d) / "source.zip"
            tree = {"release/example.py": b"fixture\n"}
            info = {"files": {n: build.sha(b) for n, b in tree.items()}}
            raw = build.archive({"snapshot.json": build.js(info), "source/release/example.py": b"fixture\n"})
            path.write_bytes(raw)
            self.assertEqual(assemble.load_snapshot(path, build.sha(raw)), (tree, info))
            with self.assertRaises(ValueError):
                assemble.load_snapshot(path, "0" * 64)
            path.write_bytes(build.archive({"snapshot.json": build.js(info),
                                           "source/release/example.py": b"changed\n"}))
            with self.assertRaises(ValueError):
                assemble.load_snapshot(path, build.sha(path.read_bytes()))

    def test_exported_source_snapshot_needs_no_git_and_refuses_tamper(self):
        with tempfile.TemporaryDirectory() as d:
            root = Path(d)
            archive = root / "delivery-source.zip"
            archive.write_bytes(build.archive({"README.md": b"exported\n"}))
            digest = build.sha(archive.read_bytes())
            with patch("assemble.subprocess.check_output", side_effect=AssertionError("No Git")):
                assemble.snapshot(root / "snapshot.zip", source_archive=archive, digest=digest)
            tree, info = assemble.load_snapshot(root / "snapshot.zip", build.sha((root / "snapshot.zip").read_bytes()))
            self.assertEqual(tree, {"README.md": b"exported\n"})
            self.assertEqual(info["mode"], "exported-source")
            self.assertEqual(info["source_archive_sha256"], digest)
            with self.assertRaisesRegex(ValueError, "SHA-256 mismatch"):
                assemble.snapshot(root / "wrong.zip", source_archive=archive, digest="0" * 64)
            archive.write_bytes(build.archive({"README.md": b"exported\n", "AGENTS.md": b"private"}))
            with self.assertRaisesRegex(ValueError, "excluded"):
                assemble.snapshot(root / "private.zip", source_archive=archive, digest=build.sha(archive.read_bytes()))

    def test_missing_graph_cannot_fall_back_to_a_predecessor(self):
        tree = candidate()
        content = {n[5:]: b for n, b in tree.items() if n.startswith(
            ("pack/client-integrated/", "pack/dedicated-server/"))}
        # A complete tree is required before descriptor construction; old packs
        # are not accepted as an alternate argument or fallback.
        graph = {n[len("client-integrated/"):]: b for n, b in content.items()
                 if n.startswith("client-integrated/")}
        del graph["mods/kubejs.pw.toml"]
        with self.assertRaises(ValueError):
            assemble.pack_source.graph(graph)

    def test_provider_id_drift_cannot_reuse_payload_pin(self):
        tree = candidate()
        pins = assemble.read_json(tree, "inputs/payloads.json")
        raw = tree["pack/client-integrated/mods/kubejs.pw.toml"]
        self.assertIn(build.sha(raw), pins)
        self.assertNotIn(build.sha(raw + b"\n# changed metadata\n"), pins)

    def test_existing_or_internal_output_refused(self):
        with tempfile.TemporaryDirectory() as d:
            with self.assertRaises(ValueError):
                assemble.new_external(Path(d))
        with self.assertRaises(ValueError):
            assemble.new_external(build.ROOT / "never-create")

    def test_snapshot_reads_committed_not_dirty_bytes(self):
        with tempfile.TemporaryDirectory() as d:
            root, out = Path(d) / "repo", Path(d) / "source.zip"
            root.mkdir()
            subprocess.run(["git", "init", "-q", root], check=True)
            (root / "README.md").write_bytes(b"committed\n")
            subprocess.run(["git", "add", "."], cwd=root, check=True)
            subprocess.run(["git", "-c", "user.name=Fixture", "-c", "user.email=fixture@example.invalid",
                            "commit", "-qm", "fixture"], cwd=root, check=True)
            (root / "README.md").write_bytes(b"dirty\n")
            with patch.object(assemble, "ROOT", root):
                assemble.snapshot(out, "HEAD")
            tree, info = assemble.load_snapshot(out, build.sha(out.read_bytes()))
            self.assertEqual(tree["README.md"], b"committed\n")
            self.assertEqual(info["mode"], "git-commit")


@unittest.skipUnless(os.environ.get("MCA_BASELINE_CACHE") and os.environ.get("MCA_TEST_JDK"),
                     "set routine-check baseline cache/JDK for full assembly")
class AssemblyIntegration(unittest.TestCase):
    def test_complete_offline_assembly_without_predecessor_archives(self):
        cache = Path(os.environ["MCA_BASELINE_CACHE"])
        # Independently reimport metadata in memory to check the one-time pins.
        for n, raw in import_build_inputs.capture(cache).items():
            current = (build.HERE / "inputs" / n).read_bytes()
            if n == "compatibility.json":
                # Preserve the original import, plus the independently reviewed
                # published 1.2.8 descriptor admitted by this hotfix.
                current = json.loads(current)
                self.assertEqual(current.pop("start.v1.2.9"),
                                 "3e5abbf01480a5269b53834ae68f632142af818d1455fb8543a5a4b19730da5f")
                self.assertTrue(current["starts"].endswith(",v1.2.9"))
                current["starts"] = current["starts"].removesuffix(",v1.2.9")
                self.assertEqual(current.pop("start.v1.2.8"),
                                 "f1f3dbd5617246c189daf00cf7c9868adba794f603f1114dd7e19ce1bf242f9d")
                self.assertTrue(current["starts"].endswith(",v1.2.8"))
                current["starts"] = current["starts"].removesuffix(",v1.2.8")
                self.assertEqual(current, json.loads(raw), n)
            else:
                self.assertEqual(current, raw, n)
        with tempfile.TemporaryDirectory(dir=cache, prefix="normal-build-") as d:
            root = Path(d)
            inputs = root / "inputs"
            inputs.mkdir()
            baseline = build.members((cache / "v1.2.7/release-files.zip").read_bytes())
            for n, pin in json.loads((build.HERE / "inputs/cache.json").read_bytes()).items():
                raw = baseline[n]
                assemble.verified(raw, pin)
                (inputs / pin["sha256"]).write_bytes(raw)
            # Nothing here contains a predecessor ZIP, target, graph or config.
            self.assertEqual(len(list(inputs.iterdir())), 14)
            snapshot = root / "source.zip"
            assemble.snapshot(snapshot)
            digest = build.sha(snapshot.read_bytes())
            stage = root / "stage"
            subprocess.run([sys.executable, "-B", str(build.HERE / "assemble.py"), "build",
                            "--snapshot", str(snapshot), "--sha256", digest,
                            "--cache", str(inputs), "--jdk", os.environ["MCA_TEST_JDK"],
                            "--output", str(stage)], check=True)
            result = verify(stage, cache)
            self.assertEqual(result["converted_payload_occurrences"], 24)
            # Corrupt the actual new archives, repinning outer metadata/checksums.
            # No builder report can rescue these independently invalid releases.
            assets = {p.name: p.read_bytes() for p in (stage / "release-assets").iterdir()}
            published = {p.name: p.read_bytes() for p in (cache / "v1.2.7").iterdir()}
            delivery = unzip(assets["delivery-source.zip"])
            current = unzip(assets["release-files.zip"])
            release = json.loads(delivery["release/release.json"])["release"]
            self.assertEqual(delivery["MODLIST.md"], mod_list.render(delivery))
            self.assertEqual(current["MODLIST.md"], mod_list.render(delivery, release=release))
            self.assertIn(b"](MODLIST.md)", current["README.md"])
            def archive(files):
                buffer = io.BytesIO()
                with zipfile.ZipFile(buffer, "w", zipfile.ZIP_DEFLATED) as z:
                    for name, raw in files.items():
                        z.writestr(name, raw)
                return buffer.getvalue()
            def wire(magic, values):
                return (magic + "\n" + "".join(f"{k}={v}\n" for k, v in values.items())).encode()
            for corruption in ("cycle", "external-size", "missing-notice", "missing-source",
                               "planning", "private", "metafile", "prism-extra", "tool-notice",
                                "missing-modlist", "stale-modlist", "stale-source-modlist",
                                "missing-guide", "stale-guide", "prism-guide", "server-guide"):
                bad = dict(assets)
                nested = unzip(bad["release-files.zip"])
                if corruption in ("cycle", "external-size"):
                    target = fields(nested["target.mca"])
                    key = ("asset." + target["client-integrated"] if corruption == "cycle" else
                           next(k for k, v in target.items() if k.startswith("asset.")
                                and v.split("|")[5] != "release"))
                    row = target[key].split("|")
                    if corruption == "cycle":
                        row[6] += "," + key[6:]
                    else:
                        row[4] = str(int(row[4]) + 1)
                    target[key] = "|".join(row)
                    bad["target.mca"] = nested["target.mca"] = wire("MCA-TARGET-1", target)
                elif corruption == "missing-notice":
                    del nested[next(n for n in nested if n.startswith("tool-notices/"))]
                elif corruption == "missing-source":
                    source = unzip(bad["updater-source.zip"])
                    del source["EntryBootstrap.java"]
                    bad["updater-source.zip"] = nested["sources/updater-source.zip"] = archive(source)
                elif corruption == "planning":
                    nested["repository-tasks/leak.md"] = b"Planning must not ship"
                elif corruption == "private":
                    nested["docs/.local-notes/leak.md"] = b"Private notes must not ship"
                elif corruption == "metafile":
                    nested["client-integrated/mods/kubejs.pw.toml"] += b"\n# altered\n"
                elif corruption == "missing-modlist":
                    del nested["MODLIST.md"]
                elif corruption == "stale-modlist":
                    nested["MODLIST.md"] += b"\nManual edit must fail\n"
                elif corruption == "stale-source-modlist":
                    source = unzip(bad["delivery-source.zip"])
                    source["MODLIST.md"] += b"\nManual edit must fail\n"
                    bad["delivery-source.zip"] = archive(source)
                elif corruption == "missing-guide":
                    del nested["docs/players/install.md"]
                elif corruption == "stale-guide":
                    nested["docs/players/install.md"] += b"\nStale instructions must fail\n"
                elif corruption in ("prism-guide", "server-guide"):
                    name = "Prism-Setup.zip" if corruption == "prism-guide" else "Server-Setup.zip"
                    bundle = unzip(bad[name])
                    prefix = ".minecraft/.mca/entry/" if corruption == "prism-guide" else ""
                    del bundle[prefix + "docs/players/recovery.md"]
                    bad[name] = archive(bundle)
                else:
                    name = "Prism-Setup.zip" if corruption == "prism-extra" else "bundled-tools.zip"
                    bundle = unzip(bad[name])
                    if corruption == "prism-extra":
                        bundle["extra.txt"] = b"Unexpected setup member"
                    else:
                        del bundle[next(n for n in bundle if n.startswith("tool-notices/"))]
                    bad[name] = archive(bundle)
                envelope = fields(nested["envelope.mca"])
                envelope["descriptor-sha256"] = build.sha(nested["target.mca"])
                bad["envelope.mca"] = nested["envelope.mca"] = wire("MCA-ENVELOPE-1", envelope)
                channel = fields(bad["channel.mca"])
                channel["envelope-sha256"] = build.sha(bad["envelope.mca"])
                bad["channel.mca"] = wire("MCA-CHANNEL-1", channel)
                bad["release-files.zip"] = archive(nested)
                bad["SHA256SUMS"] = "".join(f"{build.sha(raw)}  {n}\n" for n, raw in sorted(bad.items())
                                           if n != "SHA256SUMS").encode()
                with self.subTest(corruption=corruption), self.assertRaises((AssertionError, ValueError, KeyError)):
                    verify_archives(bad, published)
            content = build.members((stage / "release-assets/release-files.zip").read_bytes())
            tree = candidate()
            config = assemble.read_json(tree, "release.json")
            for change in ("missing-source", "repinned-metadata"):
                broken = dict(content)
                if change == "missing-source":
                    del broken["client-integrated/mods/kubejs.pw.toml"]
                    error = ValueError
                else:
                    role = {n[len("client-integrated/"):]: b for n, b in broken.items()
                            if n.startswith("client-integrated/")}
                    role["mods/kubejs.pw.toml"] += b"\n# Unreviewed metadata change.\n"
                    role = assemble.pack_source.refreshed(role)
                    broken.update({"client-integrated/" + n: b for n, b in role.items()})
                    error = KeyError
                with self.subTest(change=change), self.assertRaises(error):
                    assemble.descriptor(tree, broken, config)
            # Exercise the actual newly built bootstrap with source-pair transport.
            jdk = Path(os.environ["MCA_TEST_JDK"])
            suffix = ".exe" if os.name == "nt" else ""
            classes = root / "classes"
            classes.mkdir()
            jar = stage / "release-assets/updater.jar"
            subprocess.run([str(jdk / "bin" / ("javac" + suffix)), "--release", "21",
                             "-encoding", "UTF-8", "-cp", str(jar), "-d", str(classes),
                             str(build.HERE / "BootstrapProbe.java"),
                             str(build.HERE / "tests/SafetyProbe.java"),
                             str(build.HERE / "tests/BackendProbe.java"),
                             str(build.HERE / "tests/AssemblyProbe.java")], check=True)
            subprocess.run([str(jdk / "bin" / ("java" + suffix)), "-cp",
                            os.pathsep.join(map(str, (classes, jar))),
                            "dev.materie.monocreate.setup.BootstrapProbe",
                             str(stage), str(stage / "release-assets"), str(root / "bootstrap"), release],
                           check=True)
            for name, arguments in (
                    ("AssemblyProbe", [str(stage / "candidate")]),
                    ("BackendProbe", [str(root / "backend"), str(stage / "candidate/envelope.mca")])):
                subprocess.run([str(jdk / "bin" / ("java" + suffix)), "-cp",
                                os.pathsep.join(map(str, (classes, jar))),
                                "dev.materie.monocreate.setup." + name, *arguments], check=True)
