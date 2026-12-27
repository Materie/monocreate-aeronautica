#!/usr/bin/env python3
"""Generate the browsable mod inventory from indexed packwiz source; no network."""
import argparse
import hashlib
import html
from pathlib import Path, PurePosixPath
import re
import sys
import tomllib
from urllib.parse import quote, urlsplit

ROOT = Path(__file__).resolve().parents[1]
ROLES = ("client-integrated", "dedicated-server")
LABELS = dict(zip(ROLES, ("Client", "Server")))


def require(condition, message):
    if not condition:
        raise ValueError(message)


def safe(name):
    require(isinstance(name, str) and name and "\\" not in name and ":" not in name
            and all(p not in ("", ".", "..") for p in name.split("/"))
            and not PurePosixPath(name).is_absolute(), "Unsafe inventory path")
    return name


def sha(raw):
    return hashlib.sha256(raw).hexdigest()


def url(value):
    if not isinstance(value, str):
        return None
    parsed = urlsplit(value)
    if parsed.scheme != "https" or not parsed.netloc or parsed.username or parsed.password:
        return None
    return quote(value, safe="/:?#=&%+@,~.-_")


def links(meta):
    """Only source-provided URLs or documented provider-ID routes, never slug guesses."""
    result = set()
    update = meta.get("update", {})
    modrinth = update.get("modrinth", {})
    project, version = modrinth.get("mod-id"), modrinth.get("version")
    if isinstance(project, str) and re.fullmatch(r"[A-Za-z0-9]+", project):
        result.add(("Modrinth project", f"https://modrinth.com/mod/{project}"))
        if isinstance(version, str) and re.fullmatch(r"[A-Za-z0-9]+", version):
            result.add(("Modrinth version " + version,
                        f"https://modrinth.com/mod/{project}/version/{version}"))
    curseforge = update.get("curseforge", {})
    project, version = curseforge.get("project-id"), curseforge.get("file-id")
    if type(project) is int and project > 0:
        result.add(("CurseForge project", f"https://www.curseforge.com/projects/{project}"))
        if type(version) is int and version > 0:
            result.add((f"CurseForge file {version}",
                        f"https://www.curseforge.com/projects/{project}/files/{version}"))
    download = url(meta.get("download", {}).get("url"))
    if download:
        result.add(("Exact download", download))
    return result


def inventory(tree):
    """Merge identical filename/hash identities across roles, not by display name."""
    rows = {}
    for role in ROLES:
        prefix = f"pack/{role}/"
        pack = tomllib.loads(tree[prefix + "pack.toml"].decode())
        index_raw = tree[prefix + "index.toml"]
        require(pack["index"]["file"] == "index.toml"
                and pack["index"]["hash-format"] == "sha256"
                and pack["index"]["hash"] == sha(index_raw), f"{role}: pack/index mismatch")
        index = tomllib.loads(index_raw.decode())
        require(index["hash-format"] == "sha256", f"{role}: unsupported index hash")
        indexed, identities, filenames = set(), set(), set()
        for entry in index["files"]:
            name = safe(entry["file"])
            require(name not in indexed, f"{role}: duplicate index entry: {name}")
            indexed.add(name)
            if not name.startswith("mods/"):
                continue
            require(entry["metafile"] is True and name.endswith(".pw.toml"),
                    f"{role}: mod is not a packwiz metafile: {name}")
            raw = tree[prefix + name]
            require(sha(raw) == entry["hash"], f"{role}: metafile hash mismatch: {name}")
            meta = tomllib.loads(raw.decode())
            filename = safe(meta["filename"])
            require("/" not in filename, "Nested mod filename")
            download = meta["download"]
            algorithm, digest = download["hash-format"], download["hash"]
            lengths = {"sha1": 40, "sha256": 64, "sha512": 128}
            require(algorithm in lengths and isinstance(digest, str)
                    and re.fullmatch(r"[0-9a-f]{" + str(lengths[algorithm]) + "}", digest),
                    f"{role}: invalid artifact hash: {name}")
            identity = (filename, algorithm, digest)
            require(identity not in identities, f"{role}: duplicate artifact identity: {filename}")
            require(filename.casefold() not in filenames, f"{role}: duplicate installed filename: {filename}")
            identities.add(identity)
            filenames.add(filename.casefold())
            row = rows.setdefault(identity, {"identity": identity, "names": set(), "roles": set(),
                                             "links": set(), "definitions": set()})
            display = meta.get("name")
            row["names"].add(display if isinstance(display, str) and display.strip()
                             else "Name unavailable")
            row["roles"].add(role)
            row["links"].update(links(meta))
            row["definitions"].add(prefix + name)
        modfiles = {n[len(prefix):] for n in tree if n.startswith(prefix + "mods/")
                    and n.endswith(".pw.toml")}
        require(modfiles <= indexed, f"{role}: unindexed mod metafile")
    return sorted(rows.values(), key=lambda row: (
        tuple(sorted(n.casefold() for n in row["names"])), row["identity"]))


def text(value):
    value = html.escape(value, quote=True).replace("\n", " ").replace("\r", " ")
    return re.sub(r"([\\`*_\[\]{}|])", r"\\\1", value)


def code(value):
    return "<code>" + html.escape(value, quote=True).replace("|", "&#124;") + "</code>"


def render(tree, release=None):
    rows = inventory(tree)
    heading = "# Mod list\n\n"
    if release is None:
        context = ("**Development checkout inventory — not a list of the latest published release.**\n"
                   "For published downloads and version-specific changes, see "
                   "[Releases](https://github.com/Materie/monocreate-aeronautica/releases).\n")
    else:
        context = ("**Release build inventory: " + code(release) + ".**\n"
                   "Describes this assembled source snapshot, not proof of publication or runtime acceptance.\n")
    counts = ", ".join(f"{LABELS[r]}: {sum(r in row['roles'] for row in rows)}" for r in ROLES)
    result = heading + (
        "<!-- Generated by release/mod_list.py. Do not edit by hand. -->\n\n"
        + context + "\n"
        "Generated from both roles' indexed <code>mods/*.pw.toml</code> definitions, without downloading binaries.\n"
        "Regenerate in source with `python -B release/mod_list.py`; check with "
        "`python -B release/mod_list.py --check`.\n\n"
        "**Distribution** means included in the client-integrated pack, dedicated-server pack, or both;\n"
        "it is not an upstream compatibility claim and is not inferred from packwiz's `side` field.\n"
        "Only mods are listed (not resource packs, shaders, datapacks, scripts or the loader).\n"
        "Exact artifact identities are filenames plus recorded download hashes. Semantic versions are not guessed.\n"
        "Provider version/file IDs are opaque upstream identities, not semantic versions.\n"
        "Missing names or upstream links are marked unavailable; no remote metadata is fetched.\n\n"
        f"{len(rows)} distinct artifact identities ({counts}). Different artifacts with the same name remain separate.\n\n"
        "| Mod | Distribution | Exact artifact | Upstream / download | Definitions |\n"
        "| --- | --- | --- | --- | --- |\n")
    for row in rows:
        filename, algorithm, digest = row["identity"]
        names = "<br>".join(text(n) for n in sorted(row["names"]))
        roles = " + ".join(LABELS[r] for r in ROLES if r in row["roles"])
        upstream = "<br>".join(f"[{text(label)}]({target})" for label, target in sorted(row["links"]))
        if not upstream:
            upstream = "Unavailable"
        elif not any("project" in label.lower() for label, _ in row["links"]):
            upstream = "Project metadata unavailable<br>" + upstream
        definitions = "<br>".join(
            f"[{LABELS[n.split('/')[1]]}]({quote(n if release is None else n[5:], safe='/.-_')})"
            for n in sorted(row["definitions"]))
        result += (f"| {names} | {roles} | {code(filename)}<br>{algorithm}: {code(digest)}"
                   f" | {upstream} | {definitions} |\n")
    return result.encode("utf-8")


def check(tree):
    require(tree.get("MODLIST.md") == render(tree),
            "MODLIST.md is missing or stale; run python -B release/mod_list.py")


def source(root):
    tree = {}
    for role in ROLES:
        directory = root / "pack" / role
        require(directory.is_dir() and not directory.is_symlink(), "Missing/linked role source")
        for path in directory.rglob("*"):
            require(not path.is_symlink(), "Linked pack source refused")
            if path.is_file() and (path.name in ("pack.toml", "index.toml")
                                   or path.suffixes[-2:] == [".pw", ".toml"]):
                tree[path.relative_to(root).as_posix()] = path.read_bytes()
    return tree


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true", help="fail if MODLIST.md is missing/stale; do not write")
    args = parser.parse_args()
    tree = source(ROOT)
    output = ROOT / "MODLIST.md"
    require(not output.is_symlink(), "Linked MODLIST.md refused")
    if args.check:
        if output.exists():
            tree["MODLIST.md"] = output.read_bytes().replace(b"\r\n", b"\n")
        check(tree)
        print("PASS mod list freshness")
    else:
        output.write_bytes(render(tree))
        print("Generated MODLIST.md")


if __name__ == "__main__":
    try:
        main()
    except (OSError, ValueError, KeyError, TypeError) as error:
        print(f"FAIL: {error}", file=sys.stderr)
        sys.exit(1)
