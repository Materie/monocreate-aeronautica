"""Exact v1.2.9 client startup workaround; no dependency or role-graph changes."""
import base64

SETTINGS = b"[integrations]\nenableNativeConfigDiscovery = false\n"
PATHS = (
    "config/mezz_config_gui/client/default/mezz_config_gui.ini",
    "config/mezz_config_gui/client/mezz_config_gui.ini",
)
POLICY_ADDITION = "".join(
    f"file.mezz-discovery-{name}=client-integrated|mixed|{path}|mezz-ini|"
    + base64.urlsafe_b64encode(SETTINGS).decode().rstrip("=") + "|-|-\n"
    for name, path in zip(("default", "personal"), PATHS)
).encode()
