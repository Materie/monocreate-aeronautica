#!/usr/bin/env python3
"""Acquire public, hash-pinned local-check inputs outside the checkout; never repair corruption."""
import argparse
import hashlib
from pathlib import Path
import shutil
import sys
import tempfile
import urllib.parse
import urllib.request

from check import BASELINES, ROOT, external, fixture_inputs, verified_assets


def acquire(url, path, digest):
    if path.is_symlink():
        raise ValueError(f"Input must not be a symlink: {path.name}")
    if not path.exists():
        with tempfile.TemporaryDirectory(prefix="acquire-", dir=path.parent) as temp:
            staged = Path(temp) / "input.part"
            with urllib.request.urlopen(url, timeout=120) as source, staged.open("xb") as dest:
                if not source.url.startswith("https://"):
                    raise ValueError("Input redirected away from HTTPS")
                while chunk := source.read(1024 * 1024):
                    dest.write(chunk)
            with staged.open("rb") as source:
                if hashlib.file_digest(source, "sha256").hexdigest() != digest:
                    raise ValueError(f"Downloaded checksum mismatch: {path.name}")
            with path.open("xb") as dest, staged.open("rb") as source:
                shutil.copyfileobj(source, dest)
    with path.open("rb") as source:
        if hashlib.file_digest(source, "sha256").hexdigest() != digest:
            raise ValueError(f"Cached checksum mismatch: {path.name}; not overwritten")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--cache", required=True, type=Path)
    args = parser.parse_args()
    # Resolve/validate before creating anything inside the requested location.
    cache = args.cache.resolve()
    if cache == ROOT or cache.is_relative_to(ROOT):
        parser.error("Cache must be outside the checkout")
    cache.mkdir(parents=True, exist_ok=True)
    cache = external(cache, "Check input cache")
    for tag, lock, checksum_pin in BASELINES:
        directory = cache / tag
        if directory.is_symlink():
            raise ValueError("Baseline directory must not be a symlink")
        directory.mkdir(exist_ok=True)
        pins = dict((name, digest) for digest, name in
                    (line.split("  ", 1) for line in lock.read_text().splitlines()))
        pins["SHA256SUMS"] = checksum_pin
        for name, digest in pins.items():
            url = ("https://github.com/Materie/monocreate-aeronautica/releases/download/"
                   + tag + "/" + urllib.parse.quote(name, safe=""))
            acquire(url, directory / name, digest)
    verified_assets(cache)
    fixture_inputs(cache, fetch=True)
    print("PASS pinned public check inputs verified; no release or installation created.")


if __name__ == "__main__":
    try:
        main()
    except (OSError, ValueError) as error:
        print(f"FAIL: {error}", file=sys.stderr)
        sys.exit(1)
