"""Exact reviewed both-role gameplay scripts and their scoped source additions."""
import hashlib
from pathlib import Path

SCRIPTS = {
    "kubejs/server_scripts/monocreate_seamless_ores.js": (
        "recipe-fixes/monocreate_seamless_ores.js",
        "4ae43d2f11cc6489699292ef672f582af30842de924a472c924d73035a5f6d53"),
    "kubejs/startup_scripts/monocreate_tool_repairs.js": (
        "tool-repairs/monocreate_tool_repairs.js",
        "8b91a82805a832f403bac9276f235f0e5278774c8651ecb69e9920577c53d28a"),
}
SOURCE_ADDITIONS = {
    "recipe-fixes/monocreate_seamless_ores.js",
    "recipe-fixes/tests/seamless-fixture.js",
    "recipe-fixes/tests/seamless.cjs",
    "recipe-fixes/tests/RhinoSeamlessTest.java",
    "tool-repairs/README.md", "tool-repairs/PROVENANCE.md",
    "tool-repairs/monocreate_tool_repairs.js",
    "tool-repairs/tests/repair-fixture.js",
    "tool-repairs/tests/repair.cjs",
    "tool-repairs/tests/RhinoRepairTest.java",
}


def definitions(root=None):
    root = root or Path(__file__).resolve().parents[1]
    result = {}
    for destination, (source, digest) in SCRIPTS.items():
        raw = (root / "pack" / source).read_bytes().replace(b"\r\n", b"\n")
        if hashlib.sha256(raw).hexdigest() != digest:
            raise ValueError("Reviewed gameplay script changed: " + source)
        result[destination] = raw
    return result


def payload_rows():
    return [f"{destination}\tSHA-256\t{digest}\n".encode()
            for destination, (_, digest) in SCRIPTS.items()]
