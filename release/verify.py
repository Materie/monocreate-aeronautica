"""Original Materie/AI-assisted independent 1.2.4 archive/graph checks; MIT.
Read-only verification. No game, installer, download, Git mutation or publication.
"""
import argparse
import hashlib
import io
import json
from pathlib import Path
import tomllib
import zipfile

CLIENT, SERVER = "client-integrated", "dedicated-server"
VIEWER = "kubejs/client_scripts/monocreate_jei_cleanup.js"
COCONUT = "kubejs/server_scripts/monocreate_coconut_milk.js"


def sha(raw):
    return hashlib.sha256(raw).hexdigest()


def unzip(raw):
    with zipfile.ZipFile(io.BytesIO(raw)) as z:
        names = z.namelist()
        assert len(names) == len(set(names))
        return {n: z.read(n) for n in names if not n.endswith("/")}


def fields(raw):
    return dict(line.split("=", 1) for line in raw.decode("ascii").splitlines()[1:])


def verify(stage, base):
    directory = stage / "release-assets"
    assets = {p.name: p.read_bytes() for p in directory.iterdir() if p.is_file()}
    sums = dict((name, value) for value, name in
                (line.split("  ", 1) for line in assets["SHA256SUMS"].decode().splitlines()))
    assert set(sums) == set(assets) - {"SHA256SUMS"}
    assert all(sha(assets[name]) == expected for name, expected in sums.items())
    proposal = json.loads((stage / "PUBLICATION-ALLOWLIST.json").read_bytes())
    assert set(assets) == set(proposal["release_assets"])
    assert all(sha(raw) == proposal["release_assets"][name]["sha256"] for name, raw in assets.items())
    content = unzip(assets["release-files.zip"])
    old = unzip((base / "release-files.zip").read_bytes())
    assert {n: sha(b) for n, b in content.items()} == proposal["candidate_members"]
    channel, envelope, target = (fields(assets[name]) for name in ("channel.mca", "envelope.mca", "target.mca"))
    assert channel["release"] == envelope["release"] == target["release"] == "v1.2.4"
    assert channel["envelope-sha256"] == sha(assets["envelope.mca"])
    assert envelope["descriptor-sha256"] == sha(assets["target.mca"])
    assert envelope["start.v1.2.3"] == sha(old["target.mca"])
    assert content["target.mca"] == assets["target.mca"]
    assert content["envelope.mca"] == assets["envelope.mca"]
    assert content["selected-policy.mca"] == old["selected-policy.mca"]
    descriptor = {k.removeprefix("asset."): v.split("|") for k, v in target.items() if k.startswith("asset.")}
    for row in descriptor.values():
        if row[5] == "release":
            assert sha(content[row[0]]) == row[1], row[0]
            assert len(content[row[0]]) == int(row[4]), row[0]
    graph_rows = {}
    for role in (CLIENT, SERVER):
        pack = tomllib.loads(content[role + "/pack.toml"].decode())
        assert pack["version"] == "v1.2.4"
        indexraw = content[role + "/index.toml"]
        assert sha(indexraw) == pack["index"]["hash"]
        index = tomllib.loads(indexraw.decode())
        rows = {}
        for entry in index["files"]:
            raw = content[role + "/" + entry["file"]]
            assert sha(raw) == entry["hash"]
            if entry["metafile"]:
                meta = tomllib.loads(raw.decode())
                assert meta["side"] in ("both", "client")
                assert role == CLIENT or meta["side"] == "both"
                name = str(Path(entry["file"]).parent / meta["filename"]).replace("\\", "/")
                pin = meta["download"]
                rows[name] = ({"sha1": "SHA-1", "sha256": "SHA-256", "sha512": "SHA-512"}[pin["hash-format"]],
                              pin["hash"])
            else:
                name = entry["file"]
                assert name.split("/")[0] in ("mods", "resourcepacks", "shaderpacks",
                                               "moonlight-global-datapacks") or name in (VIEWER, COCONUT)
                assert role == CLIENT or name != VIEWER
                rows[name] = ("SHA-256", sha(raw))
        expected = "".join(f"{name}\t{algo}\t{value}\n" for name, (algo, value) in sorted(rows.items())).encode()
        assert expected == content[role + "/payloads.tsv"]
        assert COCONUT in rows
        assert (VIEWER in rows) == (role == CLIENT)
        assert (role + "/mods/better-advanced-tooltips.pw.toml" in content) == (role == CLIENT)
        for slug in ("kubejs", "rhino"):
            assert role + "/mods/" + slug + ".pw.toml" in content
        graph_rows[role] = len(rows)
    recorded_graph = dict((n, value) for n, algorithm, value in
                          (line.split("\t") for line in content["graph-files.tsv"].decode().splitlines()))
    actual_graph = {n: sha(b) for n, b in content.items() if n.startswith((CLIENT + "/", SERVER + "/"))}
    assert recorded_graph == actual_graph
    sources = unzip(assets["updater-source.zip"])
    source_allowlist = json.loads(sources["PROVENANCE.json"])["export_allowlist"]
    assert set(sources) == set(source_allowlist)
    pack_source = unzip(assets["pack-customization-source.zip"])
    assert pack_source["recipe-fixes/monocreate_coconut_milk.js"] == content[CLIENT + "/" + COCONUT]
    assert content[CLIENT + "/" + COCONUT] == content[SERVER + "/" + COCONUT]
    assert pack_source["jei-cleanup/LICENSE"] == assets["LICENSE-pack-customization.txt"]
    assert assets["pack-customization-source.zip"] == content["sources/pack-customization-source.zip"]
    assert assets["updater-source.zip"] == content["sources/updater-source.zip"]
    for name, raw in old.items():
        if name.startswith(("sources/", "tool-notices/", "tools/")) and name != "sources/updater-source.zip":
            assert content[name] == raw, name
    delivery = unzip(assets["delivery-source.zip"])
    assert set(delivery) == set(proposal["source_archive_members"])
    assert {n: sha(b) for n, b in delivery.items()} == {
        n: value for n, value in proposal["source_files"].items() if n != "SHA256SUMS"}
    prism, server = unzip(assets["Prism-Setup.zip"]), unzip(assets["Server-Setup.zip"])
    old_prism, old_server = (unzip((base / n).read_bytes()) for n in ("Prism-Setup.zip", "Server-Setup.zip"))
    prefix = ".minecraft/.mca/entry/"
    assert prism[prefix + "companion.jar"] == server["updater.jar"] == assets["updater.jar"]
    assert prism[prefix + "updater-source.zip"] == server["updater-source.zip"] == assets["updater-source.zip"]
    base_record = fields(prism[prefix + "bootstrap-base.mca"])
    assert base_record["jar"] == sha(assets["updater.jar"])
    assert base_record["source"] == sha(assets["updater-source.zip"])
    for name in ("instance.cfg", "mmc-pack.json", prefix + "bootstrap.jar",
                 prefix + "entry-bootstrap.ps1", prefix + "channel.mca"):
        assert prism[name] == old_prism[name], name
    provenance_name = prefix + "PROVENANCE.json"
    prov = json.loads(prism[provenance_name])
    assert prov["files"] == {n: sha(b) for n, b in prism.items() if n != provenance_name}
    for name, raw in old_server.items():
        if name.startswith(("tools/", "tool-notices/")):
            assert server[name] == raw
    assert server["RELEASE-NOTES.md"] == assets["RELEASE-NOTES.md"]
    print(json.dumps({"verified": True, "release": target["release"],
                      "assets": len(assets), "source_members": len(delivery),
                      "payload_counts": graph_rows,
                      "gameplay_acceptance": "Not claimed"}, indent=2))


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--stage", type=Path, required=True)
    parser.add_argument("--base-assets", type=Path, required=True)
    args = parser.parse_args()
    verify(args.stage, args.base_assets)
