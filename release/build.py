"""Original Materie/AI-assisted v1.2.4 assembler, 2026-12-07; scoped MIT.

Offline build/export only. No installation, game launch, git mutation or publication.
Requires the pinned published v1.2.3 assets and official dependency downloads.
"""
import argparse
import importlib.util
import io
import json
from pathlib import Path, PurePosixPath
import re
import subprocess
import sys
import tomllib
import zipfile
import hashlib

ROOT = Path(__file__).resolve().parents[1]
HERE = Path(__file__).resolve().parent
TAG = "v1.2.4"
UPDATER = "2026.12.07.2"
ROLES = ("client-integrated", "dedicated-server")
EXTRA_SOURCE = ("PACK-FIXES.md", "release/build.py", "release/verify.py", "release/README.md",
                "release/export-rules.json",
                "release/ReleaseProbe.java", "release/BootstrapProbe.java",
                "release/baseline-v1.2.3.sha256")


def sha(raw):
    return hashlib.sha256(raw).hexdigest()


def js(value):
    return (json.dumps(value, indent=2, sort_keys=True) + "\n").encode()


def safe(name):
    if (not name or PurePosixPath(name).is_absolute() or "\\" in name or ":" in name
            or any(p in ("", ".", "..") for p in name.split("/"))):
        raise ValueError("Unsafe archive member: " + name)


def members(raw):
    with zipfile.ZipFile(io.BytesIO(raw)) as z:
        result = {}
        folded = set()
        for info in z.infolist():
            if info.orig_filename != info.filename:
                raise ValueError("Normalized/unsafe archive member")
            safe(info.filename.removesuffix("/") if info.is_dir() else info.filename)
            if (info.external_attr >> 16) & 0o170000 == 0o120000:
                raise ValueError("Archive symlink")
            if info.is_dir():
                continue
            safe(info.filename)
            if info.filename.casefold() in folded:
                raise ValueError("Duplicate/aliased archive member")
            if (info.external_attr >> 16) & 0o170000 == 0o120000:
                raise ValueError("Archive symlink")
            folded.add(info.filename.casefold())
            result[info.filename] = z.read(info)
        if any(n[:i] in folded for n in folded for i, c in enumerate(n) if c == "/"):
            raise ValueError("Archive file/directory alias")
        return result


def archive(files):
    if len(files) != len({n.casefold() for n in files}):
        raise ValueError("Duplicate/aliased archive member")
    folded = {n.casefold() for n in files}
    if any(n[:i] in folded for n in folded for i, c in enumerate(n) if c == "/"):
        raise ValueError("Archive file/directory alias")
    out = io.BytesIO()
    with zipfile.ZipFile(out, "w") as z:
        for name, raw in sorted(files.items()):
            safe(name)
            info = zipfile.ZipInfo(name, (2026, 12, 7, 0, 0, 0))
            info.create_system = 3
            info.external_attr = 0o100644 << 16
            z.writestr(info, raw, compress_type=zipfile.ZIP_DEFLATED, compresslevel=9)
    return out.getvalue()


def fields(raw):
    lines = raw.decode("ascii").splitlines()
    values = [line.split("=", 1) for line in lines[1:]]
    if len(dict(values)) != len(values):
        raise ValueError("Duplicate wire field")
    return dict(values)


def wire(magic, values):
    return (magic + "\n" + "".join(f"{k}={v}\n" for k, v in sorted(values.items()))).encode("ascii")


def export_rules():
    return json.loads((HERE / "export-rules.json").read_bytes())


def local_member(name):
    parts = [p.casefold() for p in PurePosixPath(name).parts]
    return any(p in ("agents.md", ".local-notes", ".planning-archive", ".git", ".cache", "dependency-cache",
                     "private-inputs", "build", "staging", "__pycache__") for p in parts)


def select_source(names, root):
    rules = export_rules()
    result = {}
    folded = set()
    for name in sorted(names):
        safe(name)
        if name.casefold() in folded:
            raise ValueError("Duplicate/aliased source member: " + name)
        folded.add(name.casefold())
        if local_member(name):
            continue
        parts = PurePosixPath(name).parts
        allowed = (name in rules["repository_root_files"] + rules["player_documents"]
                   or (len(parts) > 1 and parts[0] in rules["repository_roots"]))
        if not allowed or name.endswith((".jar", ".zip", ".class", ".pyc")):
            raise ValueError("Unreviewed source-export member: " + name)
        path = root / name
        if any(p.is_symlink() for p in (path, *path.parents)) or not path.resolve().is_relative_to(root.resolve()):
            raise ValueError("Source symlink/outside root: " + name)
        raw = path.read_bytes()
        # PNG signatures and compressed image data contain meaningful CRLF bytes.
        result[name] = raw if path.suffix.lower() == ".png" else raw.replace(b"\r\n", b"\n")
    return result


def component_source(tree, component):
    rules = export_rules()
    names = (rules["pack_source"] if component == "pack" else
             json.loads(tree["updater/PROVENANCE.json"])["export_allowlist"])
    if len(names) != len({n.casefold() for n in names}):
        raise ValueError("Aliased component source allowlist")
    result = {}
    for name in names:
        safe(name)
        if local_member(name) or any(p.startswith("REPOSITORY-") or p == "repository-tasks"
                                     for p in PurePosixPath(name).parts):
            raise ValueError("Local/planning component source: " + name)
        result[name] = tree[component + "/" + name]
    return result


def player_documents(tree):
    return {n: tree[n] for n in export_rules()["player_documents"]}


def working_source_names(include_untracked=False):
    args = ["git", "ls-files", "--cached"]
    if include_untracked:
        args += ["--others", "--exclude-standard"]
    names = subprocess.check_output([*args, "-z"], cwd=ROOT).decode().split("\0")
    deleted = subprocess.check_output(["git", "ls-files", "--deleted", "-z"],
                                      cwd=ROOT).decode().split("\0")
    return set(names) - set(deleted) - {""}


def source_tree():
    names = working_source_names() | set(EXTRA_SOURCE)
    ignored = subprocess.run(
        ["git", "check-ignore", "--no-index", "-z", "--stdin"], cwd=ROOT,
        input=("\0".join(sorted(names)) + "\0").encode(), stdout=subprocess.PIPE, check=False)
    if ignored.returncode not in (0, 1):
        raise ValueError("Cannot determine ignored source paths")
    names -= set(ignored.stdout.decode().split("\0"))
    return select_source(names, ROOT)


def inspect(files, prefix=""):
    for name, raw in files.items():
        safe(name)
        if name.endswith((".md", ".txt", ".json", ".java", ".py", ".ps1", ".js", ".in", ".tsv", ".toml", ".mca")):
            for private in (b"C:\\Users\\materie", b"C:\\dev\\minecraft", b"AppData\\Roaming\\PrismLauncher\\instances"):
                if private in raw:
                    raise ValueError("Private local path in export: " + prefix + name)
        if name.endswith((".zip", ".jar")):
            inspect(members(raw), prefix + name + "!")


def assemble(base_dir, dependency_cache, output, jdk):
    output = output.resolve()
    if output.exists() or output == ROOT or output.is_relative_to(ROOT):
        raise ValueError("Choose a NEW output directory outside the repository")
    assets = {}
    for line in (HERE / "baseline-v1.2.3.sha256").read_text(encoding="ascii").splitlines():
        expected, name = line.split("  ", 1)
        raw = (base_dir / name).read_bytes()
        if sha(raw) != expected:
            raise ValueError("Wrong baseline asset: " + name)
        assets[name] = raw
    if fields(assets["channel.mca"])["release"] != "v1.2.3":
        raise ValueError("Wrong base release")
    tree = source_tree()
    # Existing script source and checked-in license are the corresponding source.
    pack_source = component_source(tree, "pack")
    pack_source_zip = archive(pack_source)
    updater_source = component_source(tree, "updater")
    updater_source_zip = archive(updater_source)
    output.mkdir(parents=True, exist_ok=False)
    for name, raw in updater_source.items():
        p = output / "updater-source" / name
        p.parent.mkdir(parents=True, exist_ok=True)
        p.write_bytes(raw)
    subprocess.run([sys.executable, "-B", str(output / "updater-source/build.py"),
                    "--jdk", str(jdk), "--output", str(output / "build")], check=True)
    jar = (output / "build/updater.jar").read_bytes()
    spec = importlib.util.spec_from_file_location("pack_overlay", ROOT / "pack/jei-cleanup/build.py")
    overlay = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(overlay)
    overlay.build(base_dir / "release-files.zip", output / "overlay")
    content = members(assets["release-files.zip"])
    before = dict(content)
    for role in ROLES:
        for p in (output / "overlay" / role).rglob("*"):
            if p.is_file():
                content[p.relative_to(output / "overlay").as_posix()] = p.read_bytes()
        path = role + "/pack.toml"
        content[path] = re.sub(rb'^version = ".*"$', b'version = "v1.2.4"',
                               content[path], count=1, flags=re.M)
    content.update(player_documents(tree))
    content["updater.jar"] = jar
    content["sources/updater-source.zip"] = updater_source_zip
    content["sources/pack-customization-source.zip"] = pack_source_zip
    content["LICENSE-pack-customization.txt"] = tree["pack/jei-cleanup/LICENSE"]
    graph_paths = sorted(n for n in content if any(n.startswith(r + "/") for r in ROLES))
    content["graph-files.tsv"] = "".join(f"{n}\tSHA-256\t{sha(content[n])}\n" for n in graph_paths).encode()
    if content["selected-policy.mca"] != before["selected-policy.mca"]:
        raise ValueError("Unexpected settings policy change")
    for name, raw in before.items():
        if name.startswith("sources/") and name != "sources/updater-source.zip" and content[name] != raw:
            raise ValueError("Inherited corresponding source changed")
    target = fields(before["target.mca"])
    old_updater = target["updater"]
    target.update(release=TAG, updater="updater-" + UPDATER)
    target["asset." + target["updater"]] = target.pop("asset." + old_updater)
    lock = json.loads(tree["pack/jei-cleanup/dependencies.json"])
    private_sources = []

    def asset(key, path, kind, role="shared", locator="release", deps="-", raw=None):
        raw = content[path] if raw is None else raw
        target["asset." + key] = "|".join((path, sha(raw), kind, role, str(len(raw)), locator, deps))

    for role, prefix in zip(ROLES, ("c", "s")):
        new_ids = []
        for dep in lock["dependencies"]:
            if role == ROLES[1] and dep["side"] != "both":
                continue
            raw = (dependency_cache / dep["filename"]).read_bytes()
            if sha(raw) != dep["sha256"] or hashlib.sha512(raw).hexdigest() != dep["sha512"]:
                raise ValueError("Dependency bytes differ from reviewed official pin")
            meta_id, payload_id = prefix + "-fixes-meta-" + dep["slug"], prefix + "-fixes-payload-" + dep["slug"]
            path = "official/pack-fixes-" + prefix + "-" + dep["slug"] + ".bin"
            asset(payload_id, path, "payload", role, dep["url"], raw=raw)
            asset(meta_id, role + "/mods/" + dep["slug"] + ".pw.toml", "metadata", role, deps=payload_id)
            private_sources.append(path + "\t" + str((dependency_cache / dep["filename"]).resolve()))
            new_ids.append(meta_id)
        scripts = [overlay.RECIPE_SCRIPT] + ([overlay.SCRIPT] if role == ROLES[0] else [])
        for number, script in enumerate(scripts):
            key = prefix + "-fixes-script-" + str(number)
            asset(key, role + "/" + script, "payload", role)
            new_ids.append(key)
        index_key = "asset." + prefix + "-index"
        target[index_key] += "," + ",".join(new_ids)
    asset("pack-customization-source", "sources/pack-customization-source.zip", "source")
    target["sources"] += ",pack-customization-source"
    for key, path in (("pack-fixes-guide", "PACK-FIXES.md"),
                      ("pack-customization-license", "LICENSE-pack-customization.txt")):
        asset(key, path, "notice")
        target["notices"] += "," + key
    for key, value in list(target.items()):
        if key.startswith("asset."):
            row = value.split("|")
            if row[5] == "release":
                raw = content[row[0]]
                row[1], row[4] = sha(raw), str(len(raw))
                target[key] = "|".join(row)
    content["target.mca"] = wire("MCA-TARGET-1", target)
    envelope = fields(before["envelope.mca"])
    starts = envelope["starts"].split(",")
    if "v1.2.3" not in starts:
        starts.append("v1.2.3")
    envelope.update(release=TAG, display="MonoCreate Aeronautica 1.2.4", updater=UPDATER,
                    starts=",".join(starts),
                    **{"start.v1.2.3": sha(before["target.mca"]),
                       "descriptor-sha256": sha(content["target.mca"])})
    content["envelope.mca"] = wire("MCA-ENVELOPE-1", envelope)
    # Update fresh bundles; retain the corrected bootstrap/hooks and launcher defaults.
    prism = members(assets["Prism-Setup.zip"])
    entry = ".minecraft/.mca/entry/"
    prism[entry + "companion.jar"] = jar
    prism[entry + "updater-source.zip"] = updater_source_zip
    prism[entry + "bootstrap-base.mca"] = (
        f"MCA-ENTRY-BOOTSTRAP-1\njar={sha(jar)}\nsource={sha(updater_source_zip)}\n").encode()
    prism["README-SETUP.txt"] = tree["INSTALL.md"] + b"\n" + tree["RELEASE-NOTES.md"]
    prism[entry + "PACK-FIXES.md"] = tree["PACK-FIXES.md"]
    prism[entry + "LICENSE-pack-customization.txt"] = tree["pack/jei-cleanup/LICENSE"]
    provenance = json.loads(prism.pop(entry + "PROVENANCE.json"))
    provenance.update(status="1.2.4 combined recipe fixes; owner live gameplay test pending")
    provenance["files"] = {n: sha(b) for n, b in sorted(prism.items())}
    prism[entry + "PROVENANCE.json"] = js(provenance)
    old_prism = members(assets["Prism-Setup.zip"])
    for name in ("instance.cfg", "mmc-pack.json", entry + "bootstrap.jar", entry + "entry-bootstrap.ps1",
                 entry + "channel.mca"):
        if prism[name] != old_prism[name]:
            raise ValueError("Unexpected bootstrap/launcher change")
    server = members(assets["Server-Setup.zip"])
    server.update({"updater.jar": jar, "updater-source.zip": updater_source_zip,
                   "PACK-FIXES.md": tree["PACK-FIXES.md"],
                   "LICENSE-pack-customization.txt": tree["pack/jei-cleanup/LICENSE"]})
    for name in ("SERVER.md", "DISTRIBUTION.md", "RECOVERY-SUPPORT.md", "RELEASE-NOTES.md",
                 "LICENSE-RELEASE-NOTES.txt"):
        server[name] = tree[name]
    # Preserve all historical release assets; only create a new release's versions.
    assets.update({
        "updater.jar": jar, "updater-source.zip": updater_source_zip,
        "pack-customization-source.zip": pack_source_zip,
        "LICENSE-pack-customization.txt": tree["pack/jei-cleanup/LICENSE"],
        "PACK-FIXES.md": tree["PACK-FIXES.md"], "RELEASE-NOTES.md": tree["RELEASE-NOTES.md"],
        "Prism-Setup.zip": archive(prism), "Server-Setup.zip": archive(server),
        "release-files.zip": archive(content), "target.mca": content["target.mca"],
        "envelope.mca": content["envelope.mca"],
        "channel.mca": wire("MCA-CHANNEL-1", {"pack": "monocreate-aeronautica",
                                             "channel": "stable", "release": TAG,
                                             "envelope-sha256": sha(content["envelope.mca"])})})
    assets.pop("delivery-source.zip")
    assets["delivery-source.zip"] = archive({n: b for n, b in tree.items() if n != "SHA256SUMS"})
    assets["SHA256SUMS"] = "".join(f"{sha(b)}  {n}\n" for n, b in sorted(assets.items())).encode()
    tree["SHA256SUMS"] = assets["SHA256SUMS"]
    for dep in lock["dependencies"]:
        if any(dep["filename"] in members(raw) for raw in (assets["release-files.zip"], assets["Prism-Setup.zip"],
                                                          assets["Server-Setup.zip"])):
            raise ValueError("External dependency JAR unexpectedly bundled")
    inspect(assets)
    for scope, files in (("candidate", content), ("release-assets", assets), ("repository", tree)):
        for name, raw in files.items():
            p = output / scope / name
            p.parent.mkdir(parents=True, exist_ok=True)
            p.write_bytes(raw)
    result = {"release": TAG, "destination": "Materie/monocreate-aeronautica",
              "source_files": {n: sha(b) for n, b in sorted(tree.items())},
              "source_archive_members": sorted(n for n in tree if n != "SHA256SUMS"),
              "release_assets": {n: {"sha256": sha(b), "bytes": len(b)} for n, b in sorted(assets.items())},
              "candidate_members": {n: sha(b) for n, b in sorted(content.items())},
              "runtime_acceptance": "Owner live testing after publication; not claimed",
              "publication": "Not performed by this builder"}
    (output / "PUBLICATION-ALLOWLIST.json").write_bytes(js(result))
    (output / "PRIVATE-NEW-SOURCES.tsv").write_text("\n".join(private_sources) + "\n", encoding="utf-8")
    print(json.dumps({"stage": str(output), "release_assets": len(assets),
                      "source_members": len(tree), "updater_sha256": sha(jar)}, indent=2))


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--base-assets", type=Path, required=True)
    parser.add_argument("--dependency-cache", type=Path, required=True)
    parser.add_argument("--output", type=Path, required=True)
    parser.add_argument("--jdk", type=Path, required=True)
    args = parser.parse_args()
    assemble(args.base_assets, args.dependency_cache, args.output, args.jdk)
