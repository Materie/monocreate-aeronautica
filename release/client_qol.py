"""Exact reviewed client-only additions over v1.2.7; no baseline repinning."""
import base64
import json

# Minecraft 1.21.1 / NeoForge. GUI 0.5.5 requires MezzConfig >=0.6.3;
# the existing 0.6.11 satisfies it. Both Xaero artifacts bundle XaeroLib 1.7.3.
MODS = (
    ("xaeros-minimap", "Xaero's Minimap", "1bokaNcj", "irjR7dHk",
     "xaerominimap-neoforge-1.21.1-26.6.0.jar",
     "d56b93ddb921285624b491d6a85aba23748bec9974867399c881c257eb25a746df92a735473adf3a6875e0928a56ff78245d5238eb9207b0e45c3fec20c896dc"),
    ("xaeros-world-map", "Xaero's World Map", "NcUtCpym", "SnQ4SoDe",
     "xaeroworldmap-neoforge-1.21.1-1.47.0.jar",
     "4d2d78bc85afa002f682ef344b7284cf1baa4903cc5a11cd1d7bd260ac63952580ae717bab47079540ead633cdd5d8e4fdf230dc99a68bcb7a269500e7dada13"),
    ("mezzconfiggui", "MezzConfig GUI", "BOHUKqOz", "uhiOElAu",
     "mezz_config_gui-1.21.1-neoforge-mc1.21.1-0.5.5.jar",
     "89eeec7bee433daa6181d76bccb7cc6f768ca3e95224a6532476c87b2f415962772838d7d4cd3f66da2217b4927314ae23b40c674abbd8976ec3ea7cd994bc43"),
)
BINARY_PINS = (
    ("d3398221b2262abfe2d394b588122e5b3fd2e4d8c4bf66a5fd357352fcf51b2e", 2186351),
    ("6a42b6f01bd96b496e5fcc07d4541bad1a699d9ec8ad58ad40d5dcfe23a7d4c7", 1427078),
    ("a8811c08b4283be65b9623d66776a45064ff7b5213295d5e3a31f1f3453b140f", 741784),
)
DH_SETTINGS = (b"[client.advanced.autoUpdater]\n"
               b"enableAutoUpdater = false\n"
               b"enableSilentUpdates = false\n")
POLICY_ADDITION = (
    "file.dh-updater=client-integrated|mixed|config/DistantHorizons.toml|toml|"
    + base64.urlsafe_b64encode(DH_SETTINGS).decode().rstrip("=") + "|-|-\n"
).encode()


def definitions():
    result = {}
    for slug, name, project, version, filename, digest in MODS:
        result[f"mods/{slug}.pw.toml"] = (
            f"name = {json.dumps(name)}\nfilename = {json.dumps(filename)}\n"
            'side = "client"\n\n[download]\nhash-format = "sha512"\n'
            f'hash = "{digest}"\nmode = "url"\n'
            f'url = "https://cdn.modrinth.com/data/{project}/versions/{version}/{filename}"\n'
            f'\n[update.modrinth]\nmod-id = "{project}"\nversion = "{version}"\n'
        ).encode()
    return result


def payload_rows():
    return [f"mods/{filename}\tSHA-512\t{digest}\n".encode()
            for _, _, _, _, filename, digest in MODS]


def binary_inputs():
    """Keys bind exact metafile bytes; SHA-256/size verified against SHA-512 downloads."""
    import hashlib
    return {
        hashlib.sha256(raw).hexdigest(): {
            "sha256": digest, "bytes": size,
            "locator": f"https://cdn.modrinth.com/data/{project}/versions/{version}/{filename}"}
        for raw, (_, _, project, version, filename, _), (digest, size)
        in zip(definitions().values(), MODS, BINARY_PINS)
    }
