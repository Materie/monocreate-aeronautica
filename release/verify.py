"""Original Materie/AI-assisted independent 1.2.4 archive/graph checks; MIT.
Read-only verification. No game, installer, download, Git mutation or publication.
"""
import argparse
import hashlib
import io
import json
import os
from pathlib import Path, PurePosixPath
import tomllib
import zipfile

CLIENT, SERVER = "client-integrated", "dedicated-server"
VIEWER = "kubejs/client_scripts/monocreate_jei_cleanup.js"
COCONUT = "kubejs/server_scripts/monocreate_coconut_milk.js"


def sha(raw):
    return hashlib.sha256(raw).hexdigest()


def require_unoptimized():
    """Historical assertions must never silently become no-ops, including imports."""
    if not __debug__ or os.environ.get("PYTHONOPTIMIZE"):
        raise ValueError("Optimized Python is unsupported: verification assertions are required")


def archive_require(condition, message):
    # Keep the historical exception contract without removable assert statements.
    if not condition:
        raise AssertionError(message)


def unzip(raw):
    with zipfile.ZipFile(io.BytesIO(raw)) as z:
        names = z.namelist()
        archive_require(len(names) == len({n.casefold() for n in names}), "Aliased archive members")
        files = {n.casefold() for n in names if not n.endswith("/")}
        archive_require(not any(n[:i] in files for n in files for i, c in enumerate(n) if c == "/"),
                        "File/directory archive alias")
        for info in z.infolist():
            archive_require(info.orig_filename == info.filename, "Truncated archive member")
            n = info.filename.removesuffix("/") if info.is_dir() else info.filename
            archive_require(n and not PurePosixPath(n).is_absolute() and "\\" not in n and ":" not in n,
                            "Unsafe archive member")
            archive_require(all(p not in ("", ".", "..") for p in n.split("/")), "Unsafe archive path")
            archive_require((info.external_attr >> 16) & 0o170000 != 0o120000, "Linked archive member")
        return {n: z.read(n) for n in names if not n.endswith("/")}


def verify_exports(assets):
    """Independent boundary checks, also valid for the published baseline."""
    require_unoptimized()
    documents = {
        "BOOTSTRAP.md", "CHANGELOG.md", "CLIENT-RELOCATION.md", "DISTRIBUTION.md",
        "ENTRY-REFRESH.md", "HOSTED-COMPONENTS.json", "INSTALL.md",
        "LICENSE-RELEASE-NOTES.txt", "OFFICIAL-TUNING-REFERENCES.json",
        "PACK-FIXES.md", "README.md", "RECOVERY-SUPPORT.md", "RELEASE-NOTES.md",
        "RELEASING.md", "SERVER.md", "STREAMS.md", "TESTING-CANDIDATE.md", "UPDATE-SUCCESSOR.md"
    }
    delivery = unzip(assets["delivery-source.zip"])
    content = unzip(assets["release-files.zip"])
    for n in delivery:
        parts = PurePosixPath(n).parts
        assert (n in documents | {".gitattributes", ".gitignore", "CONTRIBUTING.md", "LICENSE.md", "MODLIST.md"}
                or len(parts) > 1 and parts[0] in
                {"docs", "entry-refresh", "pack", "release", "tool-notices", "updater"}), n
        assert not n.endswith((".jar", ".zip", ".class", ".pyc")), n
    operational = {"updater.jar", "target.mca", "envelope.mca", "selected-policy.mca",
                   "graph-files.tsv", "LICENSE-pack-customization.txt", "LICENSE-updater.txt",
                   "MAINTENANCE.txt", "SERVER-ENTRY.md", "TUNING.md", "update-server.cmd"}
    # Historical releases retain their exact document contract. New assembly adds
    # only the explicitly derived inventory, checked against its exported source.
    generated = {"MODLIST.md"} if "MODLIST.md" in content else set()
    license_entry = {"LICENSE.md"} if "LICENSE.md" in content else set()
    assert {n for n in content if "/" not in n} == documents | operational | generated | license_entry
    for n in license_entry:
        assert content[n] == delivery[n], n
    if generated:
        import mod_list
        mod_list.check(delivery)
        assert content["MODLIST.md"] == mod_list.render(delivery, release=fields(content["target.mca"])["release"])
    for n in documents:
        assert content[n] == delivery[n], n

    def public(files, component=False):
        for n, raw in files.items():
            parts = [p.casefold() for p in PurePosixPath(n).parts]
            assert not set(parts) & {"agents.md", ".local-notes", "private-inputs",
                                     ".cache", "dependency-cache", ".git", "__pycache__", "staging", "build"}, n
            if component:
                assert ".github" not in parts, n
                assert not any(p.startswith("repository-") and p.endswith(".md")
                               or p == "repository-tasks" for p in parts), n
            if n.endswith((".zip", ".jar")):
                public(unzip(raw), component)

    public(delivery)
    for n in ("release-files.zip", "Prism-Setup.zip", "Server-Setup.zip",
              "updater-source.zip", "pack-customization-source.zip"):
        public(unzip(assets[n]), component=True)
    source = unzip(assets["updater-source.zip"])
    assert content["sources/updater-source.zip"] == assets["updater-source.zip"]
    provenance = json.loads(source["PROVENANCE.json"])
    assert set(source) == set(provenance["export_allowlist"])
    assert sha(assets["updater.jar"]) == provenance["updater_jar_sha256"]
    for n, h in provenance["java_source_sha256"].items():
        assert sha(source[n]) == h, n


def fields(raw):
    return dict(line.split("=", 1) for line in raw.decode("ascii").splitlines()[1:])


def verify(stage, base):
    require_unoptimized()
    directory = stage / "release-assets"
    assets = {p.name: p.read_bytes() for p in directory.iterdir() if p.is_file()}
    verify_exports(assets)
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
