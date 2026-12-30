"""Exact both-role Linear Bearing additions; existing dependencies stay pinned."""
import hashlib
import json

MODS = (
    ("linear-bearing", "Create: Linear Bearing", "ZTwCjE7O", "8SJdnoXS",
     "linearbearing-1.3.5.jar",
     "c9862f34cac34c09109dec8257056f88228d0d751cf1c4f57627eff4cecfecae4c6685f8a06786b7a17f6ed21164a285b4b7242fd68dba0e22d2ad53d35eed78"),
    ("linear-bearings-fix", "Linear Bearings Fix", "xLxyRluH", "MQ6XuOMQ",
     "linearbearingsfix-1.0.3.jar",
     "a468de73f1cd009cd7ad522e7c998d68ad2cdb397359e42e9872a172a1dbcbd0117c712d6ed7ed6fc94b6a9f5788e5cb9234b553f0f018269855844e1c2b00e9"),
)
# Measured only after verifying the official Modrinth artifacts against SHA-512.
BINARY_PINS = (
    ("29563cdb52a82ac7d8b3aca823cd47a15c443e06314df06ca1a635ae9e91a253", 203626),
    ("04afaaaf62951fc4cccfbb4468572fea2a876a6b5e872a6c60545d171fb21976", 28688),
)


def definitions():
    return {
        f"mods/{slug}.pw.toml": (
            f"name = {json.dumps(name)}\nfilename = {json.dumps(filename)}\n"
            'side = "both"\n\n[download]\nhash-format = "sha512"\n'
            f'hash = "{digest}"\nmode = "url"\n'
            f'url = "https://cdn.modrinth.com/data/{project}/versions/{version}/{filename}"\n'
            f'\n[update.modrinth]\nmod-id = "{project}"\nversion = "{version}"\n'
        ).encode()
        for slug, name, project, version, filename, digest in MODS
    }


def payload_rows():
    return [f"mods/{filename}\tSHA-512\t{digest}\n".encode()
            for _, _, _, _, filename, digest in MODS]


def binary_inputs():
    return {
        hashlib.sha256(raw).hexdigest(): {
            "sha256": digest, "bytes": size,
            "locator": f"https://cdn.modrinth.com/data/{project}/versions/{version}/{filename}"}
        for raw, (_, _, project, version, filename, _), (digest, size)
        in zip(definitions().values(), MODS, BINARY_PINS)
    }
