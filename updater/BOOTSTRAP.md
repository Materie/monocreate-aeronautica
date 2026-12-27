# Entry bootstrap source contract

Original Materie/AI-assisted Java/PowerShell/generator work, 2026-12-06; MIT.
No copied upstream implementation. The original entry bootstrap is distinct
from the unchanged third-party packwiz bootstrap tool.

`entry-bootstrap.ps1` discovers installed 64-bit Java 21 without installing Java
or changing global Prism/account settings. `EntryBootstrap.java` selects the
matching companion/source generation using fixed transport and exact hashes.
Protocol 1 is embedded by `build.py` as `entry-bootstrap-protocol.mca`.
The pre-launch path uses the selected pair offline; disabled checking prevents
automatic pair refresh. Compatible tool refresh does not grant pack-update consent.
Unknown/tampered pairs or unsupported protocols refuse.

Generation activation retains the previous pair and an atomic active record;
it does not rewrite running tools, installed receipts or worlds, automatically
roll back a pack, or serialize unrelated game/server writers.
The two hooks and installed metadata remain subject to the bounded
PRISM-PLATFORM.md contract. PRISM-ONBOARDING.md specifies transport and handoff.

Canonical operator instructions, including exact previous-generation recovery and
the non-migration limitation for older direct hooks, are in the
[player bootstrap guide](https://github.com/Materie/monocreate-aeronautica/blob/main/docs/players/bootstrap.md).
Follow the bundled MAINTENANCE.txt for pack recovery; choosing an old bootstrap
pair must never clear pending pack state or trust mismatched bytes.
Synthetic/loopback activation is not actual Prism/game acceptance.
