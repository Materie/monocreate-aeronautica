"""Independent verifier negative fixtures; no builder-generated report or cache."""
import copy
import io
import json
from pathlib import Path
import subprocess
import sys
import unittest
import zipfile

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from verify import sha
from verify_assembly import CURRENT_DOCUMENTS, verify_bindings, verify_updater_revision
from verify_contract import verify_graphs


def wire(header, values):
    return (header + "\n" + "".join(f"{k}={v}\n" for k, v in values.items())).encode()


class VerificationTests(unittest.TestCase):
    def test_local_launch_updater_revision_is_exact_and_pinned(self):
        names = ("CompanionController.java", "CompanionWindow.java", "InstallState.java",
                 "ToolMaintenance.java", "PrismOnboarding.java", "ConfigPolicy.java", "RequiredToml.java",
                 "PracticalUpdate.java")
        def archive(files):
            out = io.BytesIO()
            with zipfile.ZipFile(out, "w") as z:
                for name, raw in sorted(files.items()):
                    z.writestr(name, raw)
            return out.getvalue()
        old = {n: b"previous" for n in (*names, "Unchanged.java")}
        source = {**old, **{n: b"current " + n.encode() for n in names}}
        source["PROVENANCE.json"] = json.dumps({
            "export_allowlist": [*source, "PROVENANCE.json"],
            "java_source_sha256": {n: sha(raw) for n, raw in source.items()},
            "updater_jar_sha256": sha(b"current runtime")}).encode()
        baseline = {"updater-source.zip": archive(old)}
        assets = {"updater-source.zip": archive(source), "updater.jar": b"current runtime"}
        delivery = {"updater/" + n: raw for n, raw in source.items()}
        verify_updater_revision(assets, baseline, delivery)
        for fault in ("runtime", "source-pin", "extra-change", "missing-change", "membership", "export"):
            broken, files, exported = copy.deepcopy(assets), copy.deepcopy(source), copy.deepcopy(delivery)
            if fault == "runtime":
                broken["updater.jar"] = b"unapproved runtime"
            elif fault == "source-pin":
                files[names[0]] += b"unexpected"
            elif fault == "extra-change":
                files["Unchanged.java"] += b"unexpected"
            elif fault == "missing-change":
                files[names[0]] = old[names[0]]
            elif fault == "membership":
                files["extra.txt"] = b"extra"
            else:
                exported["updater/" + names[0]] = b"wrong export"
            broken["updater-source.zip"] = archive(files)
            with self.subTest(fault=fault), self.assertRaises(ValueError):
                verify_updater_revision(broken, baseline, exported)

    def fixture(self):
        graph = "client-integrated/pack.toml"
        target = wire("MCA-TARGET-1", {
            "pack": "fixture", "release": "fixture",
            "asset.pack": f"{graph}|{sha(b'graph')}|pack|client-integrated|5|release|-"})
        envelope = wire("MCA-ENVELOPE-1", {
            "pack": "fixture", "release": "fixture", "descriptor-sha256": sha(target)})
        channel = wire("MCA-CHANNEL-1", {
            "pack": "fixture", "release": "fixture", "envelope-sha256": sha(envelope)})
        current = {graph: b"graph", "target.mca": target, "envelope.mca": envelope,
                   "updater.jar": b"runtime", "sources/updater-source.zip": b"source",
                   "sources/pack-customization-source.zip": b"pack source"}
        old = {**current, "client-integrated/old.jar": b"historical body"}
        assets = {**current, "channel.mca": channel, "updater-source.zip": b"source",
                  "pack-customization-source.zip": b"pack source"}
        current["MODLIST.md"] = b"generated inventory"
        current.update({n: b"canonical guide\n" for n in CURRENT_DOCUMENTS})
        return assets, current, old, {
            "pack/" + graph: b"graph", **{n: current[n] for n in CURRENT_DOCUMENTS}}

    def test_direct_contract_without_build_report(self):
        verify_bindings(*self.fixture())

    def test_corruption_refused_even_without_report_or_checksum_oracle(self):
        for kind in ("top-target", "nested-source", "unlisted-member", "missing-member",
                     "descriptor-omission", "duplicate-path", "release-id", "pack-id",
                      "duplicate-envelope", "duplicate-channel", "missing-modlist",
                      "missing-guide", "changed-guide"):
            assets, current, old, delivery = copy.deepcopy(self.fixture())
            with self.subTest(kind=kind):
                if kind == "top-target":
                    assets["target.mca"] += b"# corrupt\n"
                elif kind == "nested-source":
                    current["sources/updater-source.zip"] = b"different source"
                elif kind == "unlisted-member":
                    current["unlisted/extra.txt"] = b"unexpected"
                elif kind == "missing-member":
                    del current["client-integrated/pack.toml"]
                elif kind == "missing-modlist":
                    del current["MODLIST.md"]
                elif kind == "missing-guide":
                    del current["docs/players/install.md"]
                elif kind == "changed-guide":
                    current["docs/players/install.md"] = b"stale or corrupt guide"
                elif kind in ("descriptor-omission", "duplicate-path"):
                    raw = current["target.mca"]
                    if kind == "descriptor-omission":
                        raw = b"\n".join(raw.splitlines()[:3]) + b"\n"
                    else:
                        raw += raw.splitlines()[-1].replace(b"asset.pack=", b"asset.other=") + b"\n"
                    assets["target.mca"] = current["target.mca"] = raw
                elif kind in ("duplicate-envelope", "duplicate-channel"):
                    name = "envelope.mca" if kind == "duplicate-envelope" else "channel.mca"
                    assets[name] += b"pack=fixture\n"
                    if name == "envelope.mca":
                        current[name] = assets[name]
                else:
                    key = "release" if kind == "release-id" else "pack"
                    assets["channel.mca"] = assets["channel.mca"].replace(
                        (key + "=fixture").encode(), (key + "=wrong").encode())
                with self.assertRaises(ValueError):
                    verify_bindings(assets, current, old, delivery)

    def test_historical_entry_points_refuse_optimization_before_io(self):
        calls = ("import verify; verify.verify(None, None)",
                 "import verify; verify.verify_exports({})",
                 "import verify_patcher; verify_patcher.verify(None, None)",
                 "import verify_hotfix; verify_hotfix.verify(None, None)",
                 "import verify_hotfix; verify_hotfix.unzip(b'')")
        for mode in ("-O", "-OO"):
            for code in calls:
                with self.subTest(mode=mode, code=code):
                    result = subprocess.run([sys.executable, mode, "-B", "-c", code],
                                            cwd=Path(__file__).resolve().parents[1],
                                            capture_output=True, text=True)
                    self.assertNotEqual(result.returncode, 0)
                    self.assertIn("Optimized Python is unsupported", result.stderr)

    def test_archive_path_validation_survives_optimization(self):
        raw = io.BytesIO()
        with zipfile.ZipFile(raw, "w") as archive:
            archive.writestr("../escape", b"unsafe")
        code = f"from verify import unzip; unzip({raw.getvalue()!r})"
        for mode in ("-O", "-OO"):
            result = subprocess.run([sys.executable, mode, "-B", "-c", code],
                                    cwd=Path(__file__).resolve().parents[1],
                                    capture_output=True, text=True)
            self.assertNotEqual(result.returncode, 0)
            self.assertIn("Unsafe archive path", result.stderr)


class GraphOracleTests(unittest.TestCase):
    def fixture(self):
        content = {"graph-files.tsv": b"fixture"}
        target = {"pack": "fixture", "release": "fixture"}
        def add(key, name, kind, role, raw, deps="-", locator="release"):
            if locator == "release":
                content[name] = raw
            target["asset." + key] = "|".join(
                (name, sha(raw), kind, role, str(len(raw)), locator, deps))
        add("graph", "graph-files.tsv", "metadata", "shared", b"fixture")
        for number, role in enumerate(("client-integrated", "dedicated-server")):
            prefix = str(number)
            metafile = (f'filename = "fixture.jar"\nside = "both"\n[download]\n'
                        f'url = "https://example.org/{prefix}.jar"\nhash-format = "sha256"\n'
                        f'hash = "{sha(b"original")}"\n').encode()
            index = (f'hash-format = "sha256"\n[[files]]\nfile = "mods/fixture.pw.toml"\n'
                     f'hash = "{sha(metafile)}"\nmetafile = true\n').encode()
            pack = (f'name = "fixture"\n[index]\nfile = "index.toml"\nhash-format = "sha256"\n'
                    f'hash = "{sha(index)}"\n').encode()
            add(prefix + "-remote", "official/" + prefix, "payload", role, b"original",
                locator=f"https://example.org/{prefix}.jar")
            add(prefix + "-meta", role + "/mods/fixture.pw.toml", "metadata", role, metafile,
                prefix + "-remote")
            add(prefix + "-index", role + "/index.toml", "index", role, index, prefix + "-meta")
            add(prefix + "-manifest", role + "/payloads.tsv", "metadata", role,
                f"mods/fixture.jar\tSHA-256\t{sha(b'original')}\n".encode())
            add(prefix + "-pack", role + "/pack.toml", "pack", role, pack,
                prefix + "-index," + prefix + "-manifest,graph")
            target[role] = prefix + "-pack"
        for root in ("policy", "updater", "bootstrap", "installer", "loader", "sources", "notices"):
            add(root, "shared/" + root, {"sources": "source", "notices": "notice"}.get(root, root),
                "shared", b"original")
            target[root] = root
        content["target.mca"] = wire("MCA-TARGET-1", target)
        return content, target

    def test_independent_graph_oracle(self):
        content, _ = self.fixture()
        self.assertEqual(verify_graphs(content)["descriptor_rows"], 18)

    def test_corrupt_closure_reference_hash_size_and_source(self):
        variants = ("missing-dependency", "cycle", "cross-role", "unreferenced", "hash", "size",
                    "locator", "remote-hash", "index-edge", "pack-edge", "missing-source",
                    "unindexed-source", "duplicate-field", "header", "wrong-kind", "wrong-root")
        for kind in variants:
            content, target = self.fixture()
            def change(key, column, value):
                row = target["asset." + key].split("|")
                row[column] = value
                target["asset." + key] = "|".join(row)
            with self.subTest(kind=kind):
                if kind == "missing-dependency":
                    change("0-meta", 6, "absent")
                elif kind == "cycle":
                    change("0-meta", 6, "0-index")
                elif kind == "cross-role":
                    change("0-meta", 6, "1-remote")
                elif kind == "unreferenced":
                    target["asset.orphan"] = "orphan|" + sha(b"x") + "|payload|shared|1|https://example.org/x|-"
                elif kind in ("hash", "size"):
                    change("policy", 1 if kind == "hash" else 4, "0" * 64 if kind == "hash" else "1")
                elif kind == "locator":
                    change("0-remote", 5, "https://example.org/wrong.jar")
                elif kind == "remote-hash":
                    change("0-remote", 1, "0" * 64)
                elif kind == "index-edge":
                    change("0-index", 6, "0-meta,0-manifest")
                elif kind == "pack-edge":
                    change("0-pack", 6, "0-index,0-manifest")
                elif kind == "missing-source":
                    del content["client-integrated/mods/fixture.pw.toml"]
                elif kind == "unindexed-source":
                    content["client-integrated/extra"] = b"unexpected"
                elif kind == "wrong-kind":
                    change("0-meta", 2, "payload")
                elif kind == "wrong-root":
                    target["client-integrated"] = "0-index"
                content["target.mca"] = wire("MCA-TARGET-1", target)
                if kind == "duplicate-field":
                    content["target.mca"] += b"pack=fixture\n"
                elif kind == "header":
                    content["target.mca"] = content["target.mca"].replace(b"MCA-TARGET-1", b"WRONG", 1)
                with self.assertRaises((ValueError, KeyError)):
                    verify_graphs(content)
