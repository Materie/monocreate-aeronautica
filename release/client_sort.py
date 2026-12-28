"""Exact client-only ClientSort addition; no server acceleration or config ownership."""
import hashlib

FILENAME = "clientsort-neoforge-3.89.2+1.21.1.jar"
SHA512 = ("64fbd0f381e01c698569c1e292c6aa0699c3c685eca824124f674d03aaebc55b"
          "da5c879864061809dfdbc89fd2203c166f719edcb811a6b3cf71a9480647b589")
URL = f"https://cdn.modrinth.com/data/K0AkAin6/versions/2c4hM8Ut/{FILENAME}"
DEFINITION = (
    f'name = "ClientSort"\nfilename = "{FILENAME}"\nside = "client"\n\n'
    f'[download]\nhash-format = "sha512"\nhash = "{SHA512}"\nmode = "url"\n'
    f'url = "{URL}"\n\n[update.modrinth]\nmod-id = "K0AkAin6"\nversion = "2c4hM8Ut"\n'
).encode()


def definitions():
    return {"mods/clientsort.pw.toml": DEFINITION}


def payload_rows():
    return [f"mods/{FILENAME}\tSHA-512\t{SHA512}\n".encode()]


def binary_inputs():
    # Measured from the official artifact only after verifying its Modrinth SHA-512.
    return {hashlib.sha256(DEFINITION).hexdigest(): {
        "sha256": "de14d1671e25b5446b7a9cd17f3693202ddb78351675d166e2723cbeef7c27e7",
        "bytes": 353091, "locator": URL}}
