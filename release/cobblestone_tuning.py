"""Reviewed shared Create Cobblestone output tuning; other settings stay untouched."""
import base64

SETTINGS = b"[common]\noutputPerSecondPerRpm = 0.03\n"
PATH = "config/createcobblestone-common.toml"
POLICY_ADDITION = (
    f"file.cobblestone-output=shared|mixed|{PATH}|toml|"
    + base64.urlsafe_b64encode(SETTINGS).decode().rstrip("=") + "|-|-\n"
).encode()
