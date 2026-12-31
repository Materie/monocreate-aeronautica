"""Task-07 comparison gate, separate from independent task-08 qualification."""
import argparse
import json
import os
from pathlib import Path
import tomllib

from check import verified_assets
from verify import fields, sha, unzip, verify_exports
import pack_source
import client_qol
import client_sort
import linear_bearings
import dh_ae2
import client_startup
import cobblestone_tuning
import gameplay_scripts
import red_white_hat
from verify_contract import verify_graphs, fields as strict_fields

# Independent documentation contract, not read from the builder/export mapping.
CURRENT_DOCUMENTS = {
    "LICENSE.md", "docs/players/README.md", "docs/players/install.md", "docs/players/bootstrap.md",
    "docs/players/entry-refresh.md", "docs/players/recovery.md",
    "docs/players/server.md", "docs/players/pack-fixes.md",
    "docs/reference/guarantees.md", "docs/reference/licenses.md",
}
SETUP_DOCUMENTS = CURRENT_DOCUMENTS | {
    "CHANGELOG.md", "HOSTED-COMPONENTS.json", "LICENSE-RELEASE-NOTES.txt", "RELEASE-NOTES.md", "RELEASING.md",
}
ROOT_GUIDES = {
    "BOOTSTRAP.md", "CHANGELOG.md", "CLIENT-RELOCATION.md", "DISTRIBUTION.md", "ENTRY-REFRESH.md",
    "INSTALL.md", "LICENSE-RELEASE-NOTES.txt", "PACK-FIXES.md", "README.md",
    "RECOVERY-SUPPORT.md", "RELEASING.md", "RELEASE-NOTES.md", "SERVER.md", "STREAMS.md",
    "TESTING-CANDIDATE.md", "UPDATE-SUCCESSOR.md",
}


def require(condition, message):
    if not condition:
        raise ValueError(message)


def verify_bindings(assets, current, old, delivery):
    """Direct archive contract, independent of builder code and BUILD-REPORT."""
    for name in ("target.mca", "envelope.mca", "updater.jar"):
        require(assets[name] == current[name], f"Top-level/nested pairing mismatch: {name}")
    for name in ("updater-source.zip", "pack-customization-source.zip"):
        require(assets[name] == current["sources/" + name], f"Source pairing mismatch: {name}")
    roles = ("client-integrated", "dedicated-server")
    graphs = {n[5:] for n in delivery if n.startswith(tuple("pack/" + r + "/" for r in roles))}
    expected = ({n for n in old if not n.startswith(tuple(r + "/" for r in roles))}
                | graphs | {"MODLIST.md"} | CURRENT_DOCUMENTS)
    require(set(current) == expected, "Release archive membership differs from baseline/source contract")
    for name in CURRENT_DOCUMENTS:
        require(current[name] == delivery[name], "Guide differs from canonical source: " + name)
    target = strict_fields(current["target.mca"], "MCA-TARGET-1")
    rows = [v.split("|") for k, v in target.items() if k.startswith("asset.")]
    require(all(len(r) == 7 for r in rows), "Malformed descriptor row")
    bundled = [r[0] for r in rows if r[5] == "release"]
    require(len(bundled) == len(set(bundled)), "Duplicate bundled descriptor path")
    # Closure alone is insufficient: an internally consistent descriptor can omit
    # an entire indexed member, or misbind it to another existing member.
    require(set(bundled) & graphs == graphs, "Descriptor omits source graph members")
    envelope = strict_fields(assets["envelope.mca"], "MCA-ENVELOPE-1")
    channel = strict_fields(assets["channel.mca"], "MCA-CHANNEL-1")
    require(target["release"] == envelope["release"] == channel["release"], "Release identity mismatch")
    require(target["pack"] == envelope["pack"] == channel["pack"], "Pack identity mismatch")
    require(envelope["descriptor-sha256"] == sha(assets["target.mca"]), "Descriptor binding mismatch")
    require(channel["envelope-sha256"] == sha(assets["envelope.mca"]), "Envelope binding mismatch")

def verify_updater_revision(assets, baseline, delivery):
    """Reviewed launch, INI and exact gameplay-script paths, with source/runtime bounds.
    Keep original baseline pins; never treat arbitrary updater changes as cleanup."""
    source, old_source = (unzip(a["updater-source.zip"]) for a in (assets, baseline))
    changed = {n for n in source if n.endswith(".java") and not n.startswith("tests/")
               and source[n] != old_source.get(n)}
    require(changed == {"CompanionController.java", "CompanionWindow.java", "InstallState.java",
                         "ToolMaintenance.java", "PrismOnboarding.java", "ConfigPolicy.java",
                         "RequiredToml.java", "PracticalUpdate.java"}, "Unexpected updater source delta")
    provenance = json.loads(source["PROVENANCE.json"])
    require(set(source) == set(provenance["export_allowlist"]), "Updater source membership mismatch")
    require(sha(assets["updater.jar"]) == provenance["updater_jar_sha256"], "Updater runtime pin mismatch")
    for name, digest in provenance["java_source_sha256"].items():
        require(sha(source[name]) == digest, "Updater Java source pin mismatch: " + name)
        require(source[name] == delivery["updater/" + name], "Updater source export mismatch: " + name)


def verify_archives(assets, baseline):
    """Check archive bytes without a builder report or generated publication index."""
    if not __debug__ or os.environ.get("PYTHONOPTIMIZE"):
        raise ValueError("Optimized Python is unsupported: verification assertions are required")
    assert set(assets) == set(baseline)
    verify_exports(assets)
    sums = dict((n, h) for h, n in (line.split("  ", 1)
                for line in assets["SHA256SUMS"].decode().splitlines()))
    assert set(sums) == set(assets) - {"SHA256SUMS"}
    assert all(sha(assets[n]) == h for n, h in sums.items())
    current, old = (unzip(a["release-files.zip"]) for a in (assets, baseline))
    delivery = unzip(assets["delivery-source.zip"])
    import doc_links
    doc_links.check(current, delivery)
    verify_bindings(assets, current, old, delivery)
    verify_updater_revision(assets, baseline, delivery)
    verify_graphs(current)
    descriptor = fields(current["target.mca"])
    old_descriptor = fields(old["target.mca"])
    rows = {k[6:]: v.split("|") for k, v in descriptor.items() if k.startswith("asset.")}
    old_rows = {k[6:]: v.split("|") for k, v in old_descriptor.items() if k.startswith("asset.")}
    paths = [r[0].casefold() for r in rows.values()]
    assert len(paths) == len(set(paths))
    for row in rows.values():
        assert len(row) == 7
        if row[5] == "release":
            assert sha(current[row[0]]) == row[1] and len(current[row[0]]) == int(row[4]), row[0]
    reachable = set()

    def walk(key, role, stack):
        assert key not in stack, key
        row = rows[key]
        assert row[3] in ("shared", role)
        reachable.add(key)
        for dep in ([] if row[6] == "-" else row[6].split(",")):
            walk(dep, role, stack | {key})

    payload_counts = {}
    for role in ("client-integrated", "dedicated-server"):
        walk(descriptor[role], role, set())
        graph = {n[len(role) + 1:]: b for n, b in current.items() if n.startswith(role + "/")}
        before = {n[len(role) + 1:]: b for n, b in old.items() if n.startswith(role + "/")}
        payloads = pack_source.graph(graph)[1]
        expected_payloads = pack_source.graph(before)[1]
        for name, raw in (gameplay_scripts.definitions() | red_white_hat.definitions()).items():
            assert graph[name] == raw, name
            expected_payloads[name] = ("sha256", sha(raw))
        assert before[dh_ae2.DH_PATH] == dh_ae2.OLD_DH_DEFINITION
        assert expected_payloads.pop("mods/" + dh_ae2.OLD_DH_FILENAME) == (
            "sha512", dh_ae2.OLD_DH_SHA512)
        for _, _, _, _, filename, digest in dh_ae2.MODS:
            expected_payloads["mods/" + filename] = ("sha512", digest)
        for name, raw in dh_ae2.definitions().items():
            assert graph[name] == raw, name
        for _, _, _, _, filename, digest in linear_bearings.MODS:
            expected_payloads["mods/" + filename] = ("sha512", digest)
        for name, raw in linear_bearings.definitions().items():
            assert graph[name] == raw, name
        if role == "client-integrated":
            for _, _, _, _, filename, digest in client_qol.MODS:
                expected_payloads["mods/" + filename] = ("sha512", digest)
            expected_payloads["mods/" + client_sort.FILENAME] = ("sha512", client_sort.SHA512)
            for name, raw in (client_qol.definitions() | client_sort.definitions()).items():
                assert graph[name] == raw, name
        assert payloads == expected_payloads
        payload_counts[role] = len(payloads)
        assert graph == {n[len("pack/" + role) + 1:]: b for n, b in delivery.items()
                         if n.startswith("pack/" + role + "/")}
        for name, raw in before.items():
            if name == "payloads.tsv":
                remaining = graph[name].splitlines(keepends=True)
                new_dh_row = dh_ae2.payload_rows()[0]
                assert remaining.count(new_dh_row) == 1 and dh_ae2.OLD_DH_ROW not in remaining
                remaining[remaining.index(new_dh_row)] = dh_ae2.OLD_DH_ROW
                added_rows = linear_bearings.payload_rows() + (
                    client_qol.payload_rows() + client_sort.payload_rows()
                    if role == "client-integrated" else [])
                added_rows += dh_ae2.payload_rows()[1:] + gameplay_scripts.payload_rows() + red_white_hat.payload_rows()
                for row in added_rows:
                    assert remaining.count(row) == 1
                    remaining.remove(row)
                assert b"".join(remaining) == raw
            elif name == dh_ae2.DH_PATH:
                assert raw == dh_ae2.OLD_DH_DEFINITION
                assert graph[name] == dh_ae2.definitions()[name]
            elif name not in ("index.toml", "pack.toml") and not name.endswith((".jar", ".zip")):
                assert graph[name] == raw, name
        old_pack, new_pack = (tomllib.loads(g["pack.toml"].decode()) for g in (before, graph))
        old_pack["index"]["hash"] = new_pack["index"]["hash"]
        assert old_pack == new_pack
    for key in ("policy", "updater", "bootstrap", "installer", "loader", "sources", "notices"):
        for root in descriptor[key].split(","):
            walk(root, "shared", set())
    assert reachable == set(rows)
    # Preserve every remote identity except the exact reviewed DH replacement.
    # The 24 body-to-reference conversions do not silently mirror dependencies.
    def external(row):
        return tuple(row[i] for i in (1, 2, 3, 4, 5))
    original = {external(r) for r in old_rows.values() if r[5] != "release"}
    old_dh = dh_ae2.OLD_DH_BINARY
    for role in ("client-integrated", "dedicated-server"):
        original.remove((old_dh["sha256"], "payload", role,
                         str(old_dh["bytes"]), old_dh["locator"]))
    actual = {external(r) for r in rows.values() if r[5] != "release"}
    assert original <= actual
    converted = set()
    for role in ("client-integrated", "dedicated-server"):
        for n, raw in old.items():
            if n.startswith(role + "/") and n.endswith((".jar", ".zip")):
                matches = [r for r in rows.values() if r[1] == sha(raw)
                           and r[3] == role and r[4] == str(len(raw)) and r[5] != "release"]
                assert len(matches) == 1, n
                converted.add(external(matches[0]))
    additions = {(p["sha256"], "payload", "client-integrated", str(p["bytes"]), p["locator"])
                 for p in (client_qol.binary_inputs() | client_sort.binary_inputs()).values()}
    additions.update((p["sha256"], "payload", role, str(p["bytes"]), p["locator"])
                     for role in ("client-integrated", "dedicated-server")
                     for p in (linear_bearings.binary_inputs() | dh_ae2.binary_inputs()).values())
    assert actual == original | converted | additions
    assert current["selected-policy.mca"] == old["selected-policy.mca"].replace(
        b"profile=selected-tuning-v1\n",
        b"profile=selected-tuning-v1\n" + cobblestone_tuning.POLICY_ADDITION
        + client_startup.POLICY_ADDITION + client_qol.POLICY_ADDITION)
    for name, source in {
        "MAINTENANCE.txt": "updater/MAINTENANCE.txt", "TUNING.md": "updater/TUNING.md",
        "SERVER-ENTRY.md": "updater/SERVER-ENTRY.md", "update-server.cmd": "updater/update-server.cmd",
        "LICENSE-updater.txt": "updater/LICENSE",
        "LICENSE-pack-customization.txt": "pack/jei-cleanup/LICENSE",
    }.items():
        assert current[name] == delivery[source], name
    unchanged_non_graph = set(old) & set(current) - {
        "target.mca", "envelope.mca", "graph-files.tsv", "MAINTENANCE.txt", "TUNING.md",
        "updater.jar", "selected-policy.mca",
        "sources/updater-source.zip", "sources/pack-customization-source.zip"} - ROOT_GUIDES
    for name in ROOT_GUIDES:
        require(current[name] == delivery[name], "Root guide differs from canonical source: " + name)
    for n in unchanged_non_graph:
        if not n.startswith(("client-integrated/", "dedicated-server/")):
            assert current[n] == old[n], n
    for n in old:
        if n.startswith(("tools/", "tool-notices/", "sources/")) and n not in (
                "sources/updater-source.zip", "sources/pack-customization-source.zip"):
            assert current[n] == old[n], n
    graph_paths = sorted(n for n in current if n.startswith(("client-integrated/", "dedicated-server/")))
    assert current["graph-files.tsv"] == "".join(f"{n}\tSHA-256\t{sha(current[n])}\n" for n in graph_paths).encode()
    envelope = fields(current["envelope.mca"])
    previous = fields(old["envelope.mca"])
    expected_starts = {k: v for k, v in previous.items() if k.startswith("start.")}
    expected_inventory = previous["starts"]
    if envelope["release"] != "v1.2.7":
        expected_starts["start.v1.2.7"] = sha(old["target.mca"])
        expected_inventory += ",v1.2.7"
    if envelope["release"] not in ("v1.2.7", "v1.2.8"):
        expected_starts["start.v1.2.8"] = "f1f3dbd5617246c189daf00cf7c9868adba794f603f1114dd7e19ce1bf242f9d"
        expected_inventory += ",v1.2.8"
    if envelope["release"] not in ("v1.2.7", "v1.2.8", "v1.2.9"):
        expected_starts["start.v1.2.9"] = "3e5abbf01480a5269b53834ae68f632142af818d1455fb8543a5a4b19730da5f"
        expected_inventory += ",v1.2.9"
    assert {k: v for k, v in envelope.items() if k.startswith("start.")} == expected_starts
    assert envelope["starts"] == expected_inventory
    config = json.loads(delivery["release/release.json"])
    assert envelope["release"] == config["release"]
    assert envelope["display"] == config["display"] and envelope["updater"] == config["updater"]
    assert envelope["descriptor-sha256"] == sha(current["target.mca"])
    channel = fields(assets["channel.mca"])
    assert channel["release"] == config["release"]
    assert channel["envelope-sha256"] == sha(current["envelope.mca"])
    tools = {n: raw for n, raw in current.items() if n.startswith(("tools/", "tool-notices/"))}
    require(unzip(assets["bundled-tools.zip"]) == tools, "Tool bundle membership/bytes mismatch")
    for name, component in (("pack-customization-source.zip", "pack"), ("updater-source.zip", "updater")):
        source = unzip(assets[name])
        additions = gameplay_scripts.SOURCE_ADDITIONS | red_white_hat.SOURCE_ADDITIONS if component == "pack" else set()
        require(set(source) == set(unzip(baseline[name])) | additions,
                "Component source scope changed: " + name)
        require(all(raw == delivery[component + "/" + n] for n, raw in source.items()),
                "Component source differs from full source export: " + name)
    prism, old_prism = (unzip(a["Prism-Setup.zip"]) for a in (assets, baseline))
    prefix = ".minecraft/.mca/entry/"
    require(set(prism) == set(old_prism) | {prefix + n for n in SETUP_DOCUMENTS},
            "Prism archive membership mismatch")
    require(all(prism[prefix + n] == delivery[n] for n in SETUP_DOCUMENTS),
            "Prism guide differs from canonical source")
    doc_links.check({n: prism[prefix + n] for n in SETUP_DOCUMENTS}, delivery)
    require(prism["README-SETUP.txt"] == delivery["docs/players/install.md"]
            + b"\n" + delivery["RELEASE-NOTES.md"], "Prism setup instructions mismatch")
    for name in ("BOOTSTRAP.md", "CLIENT-RELOCATION.md", "PACK-FIXES.md"):
        require(prism[prefix + name] == delivery[name], "Prism redirect mismatch: " + name)
    require(prism[prefix + "updater-source.zip"] == assets["updater-source.zip"], "Prism source mismatch")
    require(all(prism[prefix + n] == raw for n, raw in tools.items()), "Prism tools/notices mismatch")
    for n in ("instance.cfg", "mmc-pack.json", prefix + "entry-bootstrap.ps1", prefix + "channel.mca"):
        assert prism[n] == old_prism[n], n
    assert prism[prefix + "bootstrap.jar"] == prism[prefix + "companion.jar"] == assets["updater.jar"]
    assert fields(prism[prefix + "bootstrap-base.mca"]) == {
        "jar": sha(assets["updater.jar"]), "source": sha(assets["updater-source.zip"])}
    provenance = json.loads(prism[prefix + "PROVENANCE.json"])
    assert provenance["authorship"] == json.loads(old_prism[prefix + "PROVENANCE.json"])["authorship"]
    assert provenance["files"] == {n: sha(b) for n, b in prism.items() if n != prefix + "PROVENANCE.json"}
    server = unzip(assets["Server-Setup.zip"])
    assert set(server) == set(unzip(baseline["Server-Setup.zip"])) | SETUP_DOCUMENTS
    doc_links.check(server, delivery)
    assert server["updater.jar"] == assets["updater.jar"]
    assert server["updater-source.zip"] == assets["updater-source.zip"]
    require(all(raw == (assets["updater-source.zip"] if n == "updater-source.zip" else current[n])
                for n, raw in server.items()), "Server setup member differs from canonical release member")
    changed = sorted(n for n in assets if assets[n] != baseline[n])
    return {"changed_assets": changed, "converted_payload_occurrences": len(converted),
            "external_rows": sum(r[5] != "release" for r in rows.values()),
            "payloads": payload_counts}


def verify(stage, cache):
    if not __debug__ or os.environ.get("PYTHONOPTIMIZE"):
        raise ValueError("Optimized Python is unsupported: verification assertions are required")
    verified_assets(cache)
    assets = {p.name: p.read_bytes() for p in (stage / "release-assets").iterdir()}
    baseline = {p.name: p.read_bytes() for p in (cache / "v1.2.7").iterdir()}
    result = verify_archives(assets, baseline)
    current = unzip(assets["release-files.zip"])
    delivery = unzip(assets["delivery-source.zip"])
    # The report describes output, but is never its correctness oracle.
    report = json.loads((stage / "BUILD-REPORT.json").read_bytes())
    assert report["candidate_members"] == {n: sha(b) for n, b in current.items()}
    assert report["release_assets"] == {n: {"sha256": sha(b), "bytes": len(b)} for n, b in assets.items()}
    assert report["source_archive_members"] == sorted(delivery)
    assert {n: h for n, h in report["source_files"].items() if n != "SHA256SUMS"} == {
        n: sha(b) for n, b in delivery.items()}
    return result


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--stage", type=Path, required=True)
    parser.add_argument("--cache", type=Path, required=True)
    args = parser.parse_args()
    print(json.dumps(verify(args.stage, args.cache), indent=2))
