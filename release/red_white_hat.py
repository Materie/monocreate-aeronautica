"""Exact reviewed hat payloads, authored assets and scoped source membership."""
import hashlib
from pathlib import Path

FILES = {
    "kubejs/startup_scripts/monocreate_red_white_hat.js": (
        "hats/monocreate_red_white_hat.js",
        "3aadac5ae6315427a5bf33abd898e788953dfda9c15462e4651714182311b05f"),
    "kubejs/server_scripts/monocreate_hat_recipe.js": (
        "hats/monocreate_hat_recipe.js",
        "67d46d4d817a05af97d705ddf418a09f29c59b630e86f6699ed291103885244a"),
    "kubejs/assets/kubejs/models/item/red_white_hat_model.json": (
        "hats/red_white_hat_model.json",
        "a24dd6d0e1892da7acd19bb4ef88e999b6a7ac5b23226eb024da617164818e4f"),
    "kubejs/assets/kubejs/textures/item/hat_texture_red.png": (
        "hats/hat_texture_red.png",
        "15d06bc6305197a74a4a7316951877fe8a7cc7e2a9ab0209d546a7ff785b4114"),
}
SOURCE_ADDITIONS = {
    "hats/PROVENANCE.md",
    "hats/monocreate_red_white_hat.js",
    "hats/monocreate_hat_recipe.js",
    "hats/red_white_hat_model.json",
    "hats/hat_texture_red.png",
    "hats/tests/hat.cjs",
    "hats/tests/hat-fixture.js",
    "hats/tests/RhinoHatTest.java",
}


def definitions(root=None):
    root = root or Path(__file__).resolve().parents[1]
    result = {}
    for destination, (source, digest) in FILES.items():
        raw = (root / "pack" / source).read_bytes()
        if not source.endswith(".png"):
            raw = raw.replace(b"\r\n", b"\n")
        if hashlib.sha256(raw).hexdigest() != digest:
            raise ValueError("Reviewed hat payload changed: " + source)
        result[destination] = raw
    return result


def payload_rows():
    return [f"{destination}\tSHA-256\t{digest}\n".encode()
            for destination, (_, digest) in FILES.items()]
