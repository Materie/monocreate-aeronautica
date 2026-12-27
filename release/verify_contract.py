"""Read-only graph oracle. Does not import assembly, pack-source or build helpers."""
from pathlib import PurePosixPath
import re
import tomllib

from verify import sha

ROLES = ("client-integrated", "dedicated-server")


def require(value, message):
    if not value:
        raise ValueError(message)


def fields(raw, magic):
    lines = raw.decode("ascii").splitlines()
    require(lines and lines[0] == magic, "Wrong wire header")
    result = {}
    for line in lines[1:]:
        require("=" in line, "Malformed wire field")
        key, value = line.split("=", 1)
        require(key and key not in result, "Duplicate/empty wire field")
        result[key] = value
    return result


def path(name):
    require(name and not PurePosixPath(name).is_absolute() and "\\" not in name and ":" not in name
            and all(p not in ("", ".", "..") for p in name.split("/")), "Unsafe descriptor/index path")


def verify_graphs(content):
    target = fields(content["target.mca"], "MCA-TARGET-1")
    rows = {k[6:]: v.split("|") for k, v in target.items() if k.startswith("asset.")}
    require(rows and all(len(r) == 7 for r in rows.values()), "Malformed descriptor row")
    by_path = {}
    for key, row in rows.items():
        name, digest, kind, role, size, locator, deps = row
        path(name)
        require(name.casefold() not in by_path, "Aliased descriptor path")
        by_path[name.casefold()] = key
        require(re.fullmatch("[0-9a-f]{64}", digest) and re.fullmatch(r"0|[1-9][0-9]{0,9}", size),
                "Invalid descriptor hash/size")
        require(role in (*ROLES, "shared"), "Invalid descriptor role")
        require(locator == "release" or locator.startswith("https://")
                or re.fullmatch(r"curseforge:[1-9][0-9]*:[1-9][0-9]*", locator), "Invalid locator")
        if locator == "release":
            require(name in content and sha(content[name]) == digest and len(content[name]) == int(size),
                    "Bundled descriptor hash/size mismatch: " + name)
    for name in by_path:
        require(not any(name[:i] in by_path for i, c in enumerate(name) if c == "/"),
                "Descriptor file/directory alias")

    def dependencies(key):
        require(key in rows, "Missing descriptor dependency")
        return [] if rows[key][6] == "-" else rows[key][6].split(",")

    reachable = set()
    def walk(key, role, stack):
        require(key in rows, "Missing descriptor dependency")
        require(key not in stack, "Cyclic descriptor dependency")
        require(rows[key][3] in ("shared", role), "Cross-role descriptor dependency")
        reachable.add(key)
        for dep in dependencies(key):
            walk(dep, rows[key][3] if rows[key][3] == "shared" else role, stack | {key})

    for role in ROLES:
        require(rows[target[role]][2:4] == ["pack", role], "Wrong role root")
        walk(target[role], role, set())
    for root in ("policy", "updater", "bootstrap", "installer", "loader", "sources", "notices"):
        for key in target[root].split(","):
            require(key in rows and rows[key][3] == "shared"
                    and rows[key][2] == {"sources": "source", "notices": "notice"}.get(root, root),
                    "Wrong shared root kind/role")
            walk(key, "shared", set())
    require(reachable == set(rows), "Unreferenced descriptor asset")

    def member(name, kind, role):
        require(name.casefold() in by_path, "Missing graph descriptor member")
        key = by_path[name.casefold()]
        require(rows[key][0] == name and rows[key][2:4] == [kind, role]
                and rows[key][5] == "release", "Wrong graph descriptor binding")
        return key

    for role in ROLES:
        graph = {n[len(role) + 1:]: raw for n, raw in content.items() if n.startswith(role + "/")}
        pack = tomllib.loads(graph["pack.toml"].decode())
        index = graph["index.toml"]
        require(pack["index"]["file"] == "index.toml" and pack["index"]["hash-format"] == "sha256"
                and pack["index"]["hash"] == sha(index), "Pack/index hash mismatch")
        manifest = graph["payloads.tsv"].decode().splitlines()
        expected_payloads, indexed = {}, []
        entries = tomllib.loads(index.decode())["files"]
        require(len(entries) == len({e["file"].casefold() for e in entries}), "Duplicate index entry")
        for entry in entries:
            name = entry["file"]
            path(name)
            require(name in graph, "Missing indexed source")
            raw = graph[name]
            require(sha(raw) == entry["hash"], "Index/member hash mismatch")
            key = member(role + "/" + name, "metadata" if entry["metafile"] else "payload", role)
            indexed.append(key)
            if entry["metafile"]:
                meta = tomllib.loads(raw.decode())
                filename = meta["filename"]
                require("/" not in filename and "\\" not in filename, "Unsafe installed filename")
                installed = str(PurePosixPath(name).parent / filename)
                download = meta["download"]
                algorithm = download["hash-format"]
                require(algorithm in ("sha1", "sha256", "sha512"), "Unknown payload hash format")
                expected_payloads[installed] = (
                    {"sha1": "SHA-1", "sha256": "SHA-256", "sha512": "SHA-512"}[algorithm], download["hash"])
                deps = dependencies(key)
                require(len(deps) == 1, "Metafile must bind exactly one payload")
                payload = rows[deps[0]]
                require(payload[2:4] == ["payload", role] and payload[5] != "release"
                        and not dependencies(deps[0]), "Wrong external payload binding")
                if download.get("mode", "url") == "metadata:curseforge":
                    ids = meta["update"]["curseforge"]
                    locator = f'curseforge:{ids["project-id"]}:{ids["file-id"]}'
                else:
                    locator = download["url"]
                require(payload[5] == locator, "Metafile/descriptor locator mismatch")
                if algorithm == "sha256":
                    require(payload[1] == download["hash"], "Metafile/descriptor hash mismatch")
            else:
                installed = name
                expected_payloads[installed] = ("SHA-256", sha(raw))
                require(not dependencies(key), "Bundled payload has unexpected dependencies")
        require(len(expected_payloads) == len(entries), "Duplicate installed payload")
        require(manifest == [f"{n}\t{a}\t{h}" for n, (a, h) in sorted(expected_payloads.items())],
                "Installed payload manifest mismatch")
        require(set(graph) == {"pack.toml", "index.toml", "payloads.tsv"} | {e["file"] for e in entries},
                "Unindexed graph member")
        index_key = member(role + "/index.toml", "index", role)
        require(set(dependencies(index_key)) == set(indexed)
                and len(dependencies(index_key)) == len(indexed), "Index descriptor edge mismatch")
        pack_key = member(role + "/pack.toml", "pack", role)
        payload_key = member(role + "/payloads.tsv", "metadata", role)
        graph_key = by_path["graph-files.tsv"]
        require(target[role] == pack_key and set(dependencies(pack_key)) == {index_key, payload_key, graph_key},
                "Pack descriptor edge mismatch")
    return {"descriptor_rows": len(rows), "bundled_rows": sum(r[5] == "release" for r in rows.values())}
