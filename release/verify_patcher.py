"""Original Materie/AI-assisted independent 1.2.7 checks, 2026-12-08; MIT.
Read-only archive/graph/source verification. No game, installer or publication.
"""
import argparse
import json
from pathlib import Path
import tomllib

from verify import fields, sha, unzip, verify_exports, require_unoptimized

TAG, BASE = "v1.2.7", "v1.2.6"


def verify(stage, base):
    require_unoptimized()
    assets = {p.name: p.read_bytes() for p in (stage / "release-assets").iterdir()}
    verify_exports(assets)
    baseline = {p.name: p.read_bytes() for p in base.iterdir()}
    lock = dict((name, h) for h, name in (line.split("  ", 1) for line in
                Path(__file__).with_name("baseline-v1.2.6.sha256").read_text().splitlines()))
    assert set(baseline) == set(lock) | {"SHA256SUMS"}
    assert all(sha(baseline[n]) == h for n, h in lock.items())
    sums = dict((name, h) for h, name in (line.split("  ", 1) for line in assets["SHA256SUMS"].decode().splitlines()))
    assert set(sums) == set(assets) - {"SHA256SUMS"}
    assert all(sha(assets[n]) == h for n, h in sums.items())
    proposal = json.loads((stage / "PUBLICATION-ALLOWLIST.json").read_bytes())
    assert proposal["release"] == TAG and proposal["destination"] == "Materie/monocreate-aeronautica"
    assert set(assets) == set(proposal["release_assets"]) == set(baseline)
    assert all(sha(raw) == proposal["release_assets"][n]["sha256"]
               and len(raw) == proposal["release_assets"][n]["bytes"] for n, raw in assets.items())
    changed_assets = {n for n in assets if assets[n] != baseline[n]}
    assert changed_assets == {"updater.jar", "updater-source.zip", "RELEASE-NOTES.md", "Prism-Setup.zip",
                              "Server-Setup.zip", "release-files.zip", "target.mca", "envelope.mca",
                              "channel.mca", "delivery-source.zip", "SHA256SUMS"}
    content, old = (unzip(a["release-files.zip"]) for a in (assets, baseline))
    assert {n: sha(b) for n, b in content.items()} == proposal["candidate_members"]
    for n, raw in old.items():
        if (n.startswith(("client-integrated/", "dedicated-server/", "tools/", "tool-notices/", "sources/"))
                and n != "sources/updater-source.zip") or n in ("selected-policy.mca", "graph-files.tsv"):
            assert content[n] == raw, n
    assert {n for n in content if n.startswith(("client-integrated/", "dedicated-server/"))} == {
        n for n in old if n.startswith(("client-integrated/", "dedicated-server/"))}
    channel, envelope, target = (fields(assets[n]) for n in ("channel.mca", "envelope.mca", "target.mca"))
    assert channel["release"] == envelope["release"] == target["release"] == TAG
    assert channel["channel"] == "stable" and channel["envelope-sha256"] == sha(assets["envelope.mca"])
    assert envelope["descriptor-sha256"] == sha(assets["target.mca"])
    assert envelope["start." + BASE] == sha(old["target.mca"])
    old_env, old_target = fields(old["envelope.mca"]), fields(old["target.mca"])
    assert set(envelope["starts"].split(",")) == set(old_env["starts"].split(",")) | {BASE}
    for key, value in old_env.items():
        if key not in ("release", "display", "updater", "starts", "descriptor-sha256"):
            assert envelope[key] == value, key
    assert envelope["updater"] == "2026.12.08.1"
    assert target["updater"] == "updater-" + envelope["updater"]
    for n in ("target.mca", "envelope.mca", "updater.jar"):
        assert content[n] == assets[n]
    assert content["sources/updater-source.zip"] == assets["updater-source.zip"]
    rows = {k[6:]: v.split("|") for k, v in target.items() if k.startswith("asset.")}
    for row in rows.values():
        if row[5] == "release":
            assert sha(content[row[0]]) == row[1] and len(content[row[0]]) == int(row[4]), row[0]
        else:
            assert row in [v.split("|") for k, v in old_target.items() if k.startswith("asset.")], row[0]
    # Independent pack/index/member pin checks for both unchanged gameplay graphs.
    for role in ("client-integrated", "dedicated-server"):
        pack = tomllib.loads(content[role + "/pack.toml"].decode())
        index = content[role + "/index.toml"]
        assert sha(index) == pack["index"]["hash"]
        for row in tomllib.loads(index.decode())["files"]:
            assert sha(content[role + "/" + row["file"]]) == row["hash"]
    source = unzip(assets["updater-source.zip"])
    old_source = unzip(baseline["updater-source.zip"])
    assert {n for n in source if n.endswith(".java") and not n.startswith("tests/")
            and source[n] != old_source.get(n)} == {
                "CompanionController.java", "CompanionWindow.java", "InstallState.java",
                "ToolMaintenance.java", "PrismOnboarding.java", "ConfigPolicy.java", "RequiredToml.java",
                "PracticalUpdate.java"}
    provenance = json.loads(source["PROVENANCE.json"])
    assert set(source) == set(provenance["export_allowlist"])
    assert sha(assets["updater.jar"]) == provenance["updater_jar_sha256"]
    for n, h in provenance["java_source_sha256"].items():
        assert sha(source[n]) == h, n
    for n in ("tests/CompanionDiscoveryTest.java", "tests/CompanionVersionTest.java"):
        assert n in source
    delivery = unzip(assets["delivery-source.zip"])
    assert set(delivery) == set(proposal["source_archive_members"])
    assert {n: sha(b) for n, b in delivery.items()} == {
        n: h for n, h in proposal["source_files"].items() if n != "SHA256SUMS"}
    assert all(delivery["updater/" + n] == raw for n, raw in source.items())
    prism, server = (unzip(assets[n]) for n in ("Prism-Setup.zip", "Server-Setup.zip"))
    old_prism, old_server = (unzip(baseline[n]) for n in ("Prism-Setup.zip", "Server-Setup.zip"))
    prefix = ".minecraft/.mca/entry/"
    assert {n for n in prism if prism[n] != old_prism.get(n)} == {
        prefix + n for n in ("companion.jar", "updater-source.zip", "bootstrap-base.mca", "PROVENANCE.json")
    } | {"README-SETUP.txt"}
    assert set(prism) == set(old_prism)
    assert {n for n in server if server[n] != old_server.get(n)} == {
        "updater.jar", "updater-source.zip", "RELEASE-NOTES.md"}
    assert set(server) == set(old_server)
    assert prism[prefix + "companion.jar"] == server["updater.jar"] == assets["updater.jar"]
    assert prism[prefix + "updater-source.zip"] == server["updater-source.zip"] == assets["updater-source.zip"]
    record = fields(prism[prefix + "bootstrap-base.mca"])
    assert record == {"jar": sha(assets["updater.jar"]), "source": sha(assets["updater-source.zip"])}
    prov = json.loads(prism[prefix + "PROVENANCE.json"])
    assert prov["files"] == {n: sha(b) for n, b in prism.items() if n != prefix + "PROVENANCE.json"}
    assert server["RELEASE-NOTES.md"] == assets["RELEASE-NOTES.md"] == delivery["RELEASE-NOTES.md"]
    # Candidate has no undeclared changed operational files.
    for n, raw in content.items():
        if raw != old.get(n):
            assert n in ("updater.jar", "sources/updater-source.zip", "target.mca", "envelope.mca") or (
                "/" not in n and n in delivery and raw == delivery[n]), n
    print(json.dumps({"verified": True, "release": TAG, "assets": len(assets),
                      "gameplay_graphs": "byte-identical to " + BASE,
                      "source_members": len(delivery), "live_gameplay": "Not claimed"}, indent=2))


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--stage", type=Path, required=True)
    parser.add_argument("--base-assets", type=Path, required=True)
    args = parser.parse_args()
    verify(args.stage, args.base_assets)
