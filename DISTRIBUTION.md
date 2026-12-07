# Distribution, source and license scopes

Original Materie/AI-assisted release guidance, 2026-12-06; MIT for this document only.
No blanket license applies to all pack material.

## Main project

The original updater, companion, two-hook generator and bounded platform/backup
logic use the scoped MIT license under updater/LICENSE. They compile with the
JDK alone: Swing/AWT, locally drawn vector graphics and JDK logical/system fonts
introduce no bundled UI library, font or external artwork.
Use Python 3.11+ and Temurin 21.0.13+9 for the measured byte-identical build:

```
python updater/build.py --jdk "<local JDK>" --output "<new directory outside updater>"
```

The corresponding updater-source.zip contains the same individually allowlisted
updater files, including build instructions and provenance. It has no third-party
Java dependency bodies. The bootstrap/installer are **unchanged upstream binaries**,
not locally authored bootstrap source. Their upstream versions, source URLs,
hashes and exact dependency scopes are in tool-notices/PROVENANCE.json.
bundled-tools.zip supplies ONLY bootstrap 0.0.3, installer 0.5.14 and scoped notices/
matching readable public-suffix source. It is a generator input, not an installer
to run by itself. Keep the entire reviewed notice/source set with both tools.
MIT own-code notices do not replace Apache/BSD/MPL/other dependency obligations.

The updater-source generator can reproduce a staged two-hook ZIP using that
bundle and its published SHA-256; see updater/PRISM-ONBOARDING.md. The generated
ZIP explicitly remains staged until a separately approved actual hosted candidate
and acceptance exist. Do not publish private rehearsal IDs, local-path maps,
synthetic histories or test outputs.

## Separate components

The original KubeJS customization source is in `pack/` and the release's
`pack-customization-source.zip`, with its own scoped MIT license/provenance.
KubeJS, Rhino and Better Advanced Tooltips remain unchanged official-download
references under their respective upstream licenses, not bundled or relicensed
dependency bodies. See `PACK-FIXES.md` and the pinned dependency record.

Publish the individually reviewed component runtime/source pairs together.
Create Food's GPL matching source must accompany its runtime download, not merely
link upstream. Both Tide gates and notes require their shared matching MPL source,
FILE-LICENSES and NOTICE. Preserve scoped Artifacts, Expanded Delight, Nature's
Spirit and other notices/provenance; local MIT does not relicense their material.
Keep the exact source archive with the exact runtime artifact, without repacking.

The exact selected Villages 1.6.12 pair review identified independent compatibility/
policy code and no adapted CTOV material blocker. This is not clearance for
historical/future outputs, copied world structures or an unreviewed fork.
Chef's Delight/historical Dynamic Village missing exact-material evidence limits
copying/forking; those dependency bodies are not mirrored here.

## Publication boundaries

Only individual allowlisted files/assets are proposed, never the instance,
development tools, build/staging parents or private planning/evidence.
Game/NeoForge/mod/shader dependencies use declared official download references,
not an arbitrary rehosting grant. Sensor Lamp remains outside remediation.
No game/loader libraries, extracted dependency trees, captures, player/world data,
credentials, private fixtures, historical uncleared builds or backups ship.

Component destinations, testing uploads and final promotion are separate approvals.
Proposed repository names are not operational source offers. Keep preferred source
and required notices accessible beside covered runtime downloads when publication
is approved. Publisher contact is contact@materie.dev; branding is approved. Main upload approval remains separate.
