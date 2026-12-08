"""Original Materie/AI-assisted 1.2.7 patcher-only assembler, 2026-12-08; MIT.
Offline build/export only. No installation, game, Git mutation or publication.
"""
import argparse
import json
from pathlib import Path
import subprocess
import sys

import build as core

TAG, BASE, UPDATER = "v1.2.7", "v1.2.6", "2026.12.08.1"
NEW_SOURCE = ("release/patcher.py", "release/verify_patcher.py",
              "release/baseline-v1.2.6.sha256", "updater/tests/CompanionDiscoveryTest.java",
              "updater/tests/CompanionVersionTest.java")


def assemble(base_dir, output, jdk):
    output = output.resolve()
    if output.exists() or output == core.ROOT or output.is_relative_to(core.ROOT):
        raise ValueError("Choose a NEW external output directory")
    assets = {}
    for line in (core.HERE / "baseline-v1.2.6.sha256").read_text(encoding="ascii").splitlines():
        expected, name = line.split("  ", 1)
        raw = (base_dir / name).read_bytes()
        if core.sha(raw) != expected:
            raise ValueError("Wrong baseline asset: " + name)
        assets[name] = raw
    if core.fields(assets["channel.mca"])["release"] != BASE:
        raise ValueError("Wrong baseline release")
    core.EXTRA_SOURCE += NEW_SOURCE
    tree = core.source_tree()
    export = json.loads(tree["updater/PROVENANCE.json"])["export_allowlist"]
    sources = {n: tree["updater/" + n] for n in export}
    output.mkdir(parents=True, exist_ok=False)
    for name, raw in sources.items():
        p = output / "updater-source" / name
        p.parent.mkdir(parents=True, exist_ok=True)
        p.write_bytes(raw)
    subprocess.run([sys.executable, "-B", str(output / "updater-source/build.py"),
                    "--jdk", str(jdk), "--output", str(output / "build")], check=True)
    jar = (output / "build/updater.jar").read_bytes()
    provenance = json.loads(sources["PROVENANCE.json"])
    if core.sha(jar) != provenance["updater_jar_sha256"]:
        raise ValueError("Built JAR differs from recorded provenance")
    for name, expected in provenance["java_source_sha256"].items():
        if core.sha(sources[name]) != expected:
            raise ValueError("Java source provenance mismatch: " + name)
    source_zip = core.archive(sources)
    content = core.members(assets["release-files.zip"])
    before = dict(content)
    content["updater.jar"] = jar
    content["sources/updater-source.zip"] = source_zip
    for name, raw in tree.items():
        if "/" not in name and name.endswith((".md", ".txt", ".json")):
            content[name] = raw
    target = core.fields(before["target.mca"])
    old_id, new_id = target["updater"], "updater-" + UPDATER
    target.update(release=TAG, updater=new_id)
    target["asset." + new_id] = target.pop("asset." + old_id)
    for key, value in list(target.items()):
        if key.startswith("asset."):
            row = value.split("|")
            if row[6] != "-":
                row[6] = ",".join(new_id if dep == old_id else dep for dep in row[6].split(","))
            if row[5] == "release":
                row[1], row[4] = core.sha(content[row[0]]), str(len(content[row[0]]))
            target[key] = "|".join(row)
    content["target.mca"] = core.wire("MCA-TARGET-1", target)
    envelope = core.fields(before["envelope.mca"])
    starts = envelope["starts"].split(",")
    if BASE not in starts:
        starts.append(BASE)
    envelope.update(release=TAG, display="MonoCreate Aeronautica 1.2.7", updater=UPDATER,
                    starts=",".join(starts),
                    **{"start." + BASE: core.sha(before["target.mca"]),
                       "descriptor-sha256": core.sha(content["target.mca"])})
    content["envelope.mca"] = core.wire("MCA-ENVELOPE-1", envelope)
    for name, raw in before.items():
        if (name.startswith(("client-integrated/", "dedicated-server/", "tools/", "tool-notices/", "sources/"))
                and name != "sources/updater-source.zip") or name in ("selected-policy.mca", "graph-files.tsv"):
            if content[name] != raw:
                raise ValueError("Immutable gameplay/dependency member changed: " + name)
    prism = core.members(assets["Prism-Setup.zip"])
    prefix = ".minecraft/.mca/entry/"
    prism[prefix + "companion.jar"] = jar
    prism[prefix + "updater-source.zip"] = source_zip
    prism[prefix + "bootstrap-base.mca"] = (
        f"MCA-ENTRY-BOOTSTRAP-1\njar={core.sha(jar)}\nsource={core.sha(source_zip)}\n").encode()
    prism["README-SETUP.txt"] = tree["INSTALL.md"] + b"\n" + tree["RELEASE-NOTES.md"]
    prov = json.loads(prism.pop(prefix + "PROVENANCE.json"))
    prov["status"] = "1.2.7 patcher-only feedback fixes; gameplay graph unchanged from 1.2.6"
    prov["files"] = {n: core.sha(b) for n, b in sorted(prism.items())}
    prism[prefix + "PROVENANCE.json"] = core.js(prov)
    server = core.members(assets["Server-Setup.zip"])
    server.update({"updater.jar": jar, "updater-source.zip": source_zip,
                   "RELEASE-NOTES.md": tree["RELEASE-NOTES.md"]})
    assets.update({
        "updater.jar": jar, "updater-source.zip": source_zip,
        "RELEASE-NOTES.md": tree["RELEASE-NOTES.md"],
        "Prism-Setup.zip": core.archive(prism), "Server-Setup.zip": core.archive(server),
        "release-files.zip": core.archive(content),
        "target.mca": content["target.mca"], "envelope.mca": content["envelope.mca"],
        "channel.mca": core.wire("MCA-CHANNEL-1", {
            "pack": "monocreate-aeronautica", "channel": "stable", "release": TAG,
            "envelope-sha256": core.sha(content["envelope.mca"])})})
    assets["delivery-source.zip"] = core.archive({n: b for n, b in tree.items() if n != "SHA256SUMS"})
    assets["SHA256SUMS"] = "".join(f"{core.sha(b)}  {n}\n" for n, b in sorted(assets.items())).encode()
    tree["SHA256SUMS"] = assets["SHA256SUMS"]
    core.inspect(assets)
    for scope, files in (("candidate", content), ("release-assets", assets), ("repository", tree)):
        for name, raw in files.items():
            p = output / scope / name
            p.parent.mkdir(parents=True, exist_ok=True)
            p.write_bytes(raw)
    proposal = {
        "release": TAG, "destination": "Materie/monocreate-aeronautica",
        "source_files": {n: core.sha(b) for n, b in sorted(tree.items())},
        "source_archive_members": sorted(n for n in tree if n != "SHA256SUMS"),
        "release_assets": {n: {"sha256": core.sha(b), "bytes": len(b)} for n, b in sorted(assets.items())},
        "candidate_members": {n: core.sha(b) for n, b in sorted(content.items())},
        "runtime_acceptance": "Not claimed; no live installation/game/world operation",
        "publication": "Not performed by this builder"}
    (output / "PUBLICATION-ALLOWLIST.json").write_bytes(core.js(proposal))
    print(json.dumps({"stage": str(output), "release_assets": len(assets),
                      "source_members": len(tree), "updater_sha256": core.sha(jar)}, indent=2))


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--base-assets", type=Path, required=True)
    parser.add_argument("--output", type=Path, required=True)
    parser.add_argument("--jdk", type=Path, required=True)
    args = parser.parse_args()
    assemble(args.base_assets, args.output, args.jdk)
