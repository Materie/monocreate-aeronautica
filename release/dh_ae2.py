"""Exact coordinated DH upgrade and AE2 Utility addition for both roles."""
import hashlib
import json

MODS = (
    ("distanthorizons", "Distant Horizons", "uCdwusMi", "tEprc6zx",
     "DistantHorizons-3.5.0-1.21.1-fabric-neoforge.jar",
     "0d939a77f8431c2c609617633b13c7fd9bc407c2a1c5fd73b8362e55c64705544e7bd2d0944f5c2069fce7cd081f7334f4e5a231cdc5cdaf156b7420e83e130b"),
    ("ae2utility", "AE2 Utility", "kJXRtOkZ", "Ck0YB8pj",
     "ae2utility-1.8.1.jar",
     "d653d90a3568af5aeb56c2960e68996b0cf35904602dc0ab4c7c42011c5785c0e7ceefaf4120fbdf942a9e687b823257122ece57297cf3f5d3fcc697fa24aac6"),
)
# Measured after verifying the official Modrinth downloads against SHA-512.
BINARY_PINS = (
    ("527a083f9b5e4a1c80409321ac05274fff4c47a0cd30e33ffb9172d9481e0a81", 30336220),
    ("e54bc2c2093502115d2bc0e72a2100c75a4fa9789e83a97336e643a32a36acca", 718720),
)
DH_PATH = "mods/distanthorizons.pw.toml"
OLD_DH_FILENAME = "DistantHorizons-3.4.0-1.21.1-fabric-neoforge.jar"
OLD_DH_SHA512 = ("e2b075a4f5279c15bd221ec4ed146b62e1c71977af653706a6891dddd36448647"
                 "79603cafda6f93be97ec9d7e274b6dcc224e5b0a9ba8774b55ad0ae58e281a6")
OLD_DH_URL = f"https://cdn.modrinth.com/data/uCdwusMi/versions/NDESCE0g/{OLD_DH_FILENAME}"
OLD_DH_DEFINITION = (
    f'name = "Distant Horizons"\nfilename = "{OLD_DH_FILENAME}"\nside = "both"\n\n'
    f'[download]\nhash = "{OLD_DH_SHA512}"\nhash-format = "sha512"\nmode = "url"\n'
    f'url = "{OLD_DH_URL}"\n\n[update.modrinth]\nmod-id = "uCdwusMi"\nversion = "NDESCE0g"\n'
).encode()
OLD_DH_ROW = f"mods/{OLD_DH_FILENAME}\tSHA-512\t{OLD_DH_SHA512}\n".encode()
OLD_DH_BINARY = {
    "sha256": "f7fb18da888cd0cdb7130f7e654a6544ef35f788ccf2279f2cbc280d82596730",
    "bytes": 31246038, "locator": OLD_DH_URL,
}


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
