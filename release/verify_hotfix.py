"""Original Materie/AI-assisted independent 1.2.5 checks, 2026-12-08; MIT.
Read-only archive/graph verification; no installation, game or publication.
"""
import argparse
import hashlib
import io
import json
from pathlib import Path
import tomllib
import zipfile

from verify import verify_exports, require_unoptimized


def sha(raw):
    return hashlib.sha256(raw).hexdigest()


def unzip(raw):
    require_unoptimized()
    with zipfile.ZipFile(io.BytesIO(raw)) as z:
        assert len(z.namelist()) == len(set(z.namelist()))
        return {n: z.read(n) for n in z.namelist() if not n.endswith("/")}


def fields(raw):
    return dict(line.split("=", 1) for line in raw.decode("ascii").splitlines()[1:])


def verify(stage, base, release="v1.2.5", predecessor="v1.2.4"):
    require_unoptimized()
    assets = {p.name: p.read_bytes() for p in (stage / "release-assets").iterdir() if p.is_file()}
    verify_exports(assets)
    proposal = json.loads((stage / "PUBLICATION-ALLOWLIST.json").read_bytes())
    assert set(assets) == set(proposal["release_assets"])
    assert all(sha(raw) == proposal["release_assets"][name]["sha256"] for name, raw in assets.items())
    sums = dict((name, expected) for expected, name in
                (line.split("  ", 1) for line in assets["SHA256SUMS"].decode().splitlines()))
    assert set(sums) == set(assets) - {"SHA256SUMS"}
    assert all(sha(assets[name]) == expected for name, expected in sums.items())
    immutable = {"BOOTSTRAP.md", "CLIENT-RELOCATION.md", "LICENSE-pack-customization.txt",
                 "MAINTENANCE.txt", "Prism-Setup.zip", "SERVER-ENTRY.md", "STREAMS.md",
                 "Server-Setup.zip", "bundled-tools.zip", "update-server.cmd",
                 "updater-source.zip", "updater.jar"}
    for name in immutable:
        assert assets[name] == (base / name).read_bytes(), name
    content, previous = unzip(assets["release-files.zip"]), unzip((base / "release-files.zip").read_bytes())
    assert {n: sha(raw) for n, raw in content.items()} == proposal["candidate_members"]
    changed_graph = {n for n in content if n.startswith(("client-integrated/", "dedicated-server/"))
                     and content[n] != previous[n]}
    assert changed_graph == {
        "client-integrated/pack.toml", "client-integrated/index.toml",
        "client-integrated/payloads.tsv",
        "client-integrated/kubejs/client_scripts/monocreate_jei_cleanup.js"}
    for name, raw in previous.items():
        if name.startswith(("dedicated-server/", "tools/", "tool-notices/", "sources/")):
            if name != "sources/pack-customization-source.zip":
                assert content[name] == raw, name
    assert content["selected-policy.mca"] == previous["selected-policy.mca"]
    assert content["updater.jar"] == assets["updater.jar"]
    channel, envelope, target = (fields(assets[n]) for n in ("channel.mca", "envelope.mca", "target.mca"))
    old_envelope, old_target = fields(previous["envelope.mca"]), fields(previous["target.mca"])
    assert channel["release"] == envelope["release"] == target["release"] == release
    assert envelope["updater"] == old_envelope["updater"]
    assert target["updater"] == old_target["updater"]
    assert envelope["start." + predecessor] == sha(previous["target.mca"])
    assert channel["envelope-sha256"] == sha(assets["envelope.mca"])
    assert envelope["descriptor-sha256"] == sha(assets["target.mca"])
    assert content["envelope.mca"] == assets["envelope.mca"]
    assert content["target.mca"] == assets["target.mca"]
    for key, value in target.items():
        if key.startswith("asset."):
            row = value.split("|")
            if row[5] == "release":
                assert sha(content[row[0]]) == row[1], row[0]
                assert len(content[row[0]]) == int(row[4]), row[0]
            else:
                assert value == old_target[key], key
    for role in ("client-integrated", "dedicated-server"):
        pack = tomllib.loads(content[role + "/pack.toml"].decode())
        indexraw = content[role + "/index.toml"]
        assert sha(indexraw) == pack["index"]["hash"]
        assert pack["version"] == (release if role == "client-integrated" else
            tomllib.loads(previous[role + "/pack.toml"].decode())["version"])
        rows = {}
        for entry in tomllib.loads(indexraw.decode())["files"]:
            raw = content[role + "/" + entry["file"]]
            assert sha(raw) == entry["hash"]
            if entry["metafile"]:
                meta = tomllib.loads(raw.decode())
                name = str(Path(entry["file"]).parent / meta["filename"]).replace("\\", "/")
                pin = meta["download"]
                rows[name] = ({"sha1": "SHA-1", "sha256": "SHA-256", "sha512": "SHA-512"}[pin["hash-format"]],
                              pin["hash"])
            else:
                rows[entry["file"]] = ("SHA-256", sha(raw))
        expected = "".join(f"{n}\t{a}\t{h}\n" for n, (a, h) in sorted(rows.items())).encode()
        assert expected == content[role + "/payloads.tsv"]
    graph = dict((n, h) for n, algorithm, h in
                 (line.split("\t") for line in content["graph-files.tsv"].decode().splitlines()))
    assert graph == {n: sha(raw) for n, raw in content.items()
                     if n.startswith(("client-integrated/", "dedicated-server/"))}
    pack_source = unzip(assets["pack-customization-source.zip"])
    if release == "v1.2.6":
        script_path = "client-integrated/kubejs/client_scripts/monocreate_jei_cleanup.js"
        label = pack_source["jei-label-fixes/client-script.js"]
        assert content[script_path] == previous[script_path] + b"\n" + label
        assert b"ClientEvents.lang('en_us'" in label
        assert b"'farmersdelight', 'farmersdelight.jei.cooking', 'Copper Pot Cooking'" in label
        assert b"'jei.farmersdelight.cooking'" not in label
    assert content["sources/pack-customization-source.zip"] == assets["pack-customization-source.zip"]
    assert pack_source["recipe-fixes/monocreate_coconut_milk.js"] == content[
        "dedicated-server/kubejs/server_scripts/monocreate_coconut_milk.js"]
    assert pack_source["jei-cleanup/LICENSE"] == assets["LICENSE-pack-customization.txt"]
    delivery = unzip(assets["delivery-source.zip"])
    assert set(delivery) == set(proposal["source_archive_members"])
    assert {n: sha(raw) for n, raw in delivery.items()} == {
        n: h for n, h in proposal["source_files"].items() if n != "SHA256SUMS"}
    print(json.dumps({"verified": True, "release": release, "assets": len(assets),
                      "source_members": len(delivery), "server_and_tools_unchanged": True,
                      "gameplay_acceptance": "Owner live test pending"}, indent=2))


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--stage", type=Path, required=True)
    parser.add_argument("--base-assets", type=Path, required=True)
    parser.add_argument("--release", choices=("v1.2.5", "v1.2.6"), default="v1.2.5")
    args = parser.parse_args()
    verify(args.stage, args.base_assets, args.release,
           "v1.2.5" if args.release == "v1.2.6" else "v1.2.4")
