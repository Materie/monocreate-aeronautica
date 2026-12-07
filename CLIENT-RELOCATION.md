# MonoCreate Aeronautica 1.2.3 - client installer rename fix

Original Materie/AI-assisted updater changes and release notes, 2026-12-07.
MIT for original work only; inherited third-party license scopes are unchanged.
Publisher/support: Materie, contact@materie.dev.

This is a Windows Prism client installer/launch-companion fix. Completed pack
instances may be renamed, moved or copied with their whole instance folder
without losing verified installation status. The companion verifies installed
files, the packwiz ledger and current Minecraft/NeoForge metadata at the new
location. Play does not rewrite installation records, settings or worlds.
Unknown/damaged installations now display a verification error, not "Not installed".

All mods, role graphs, managed settings, Minecraft 1.21.1 and NeoForge 21.1.266
are byte-for-byte unchanged from 1.2.2. Graph pack.toml version labels intentionally
remain v1.2.2 because gameplay content is unchanged; the companion target is v1.2.3.
No server update, restart, configuration change or world migration is required.
Clients using this fix can continue playing with the unchanged 1.2.2 server.
The retained Server-Setup.zip is unchanged from the previous release. Shared updater
source includes both roles, but dedicated entry/backup/loader logic is unchanged;
this release does not add server relocation support or automatic server updates.

Existing corrected bootstrap imports (1.2.1 or later): enable update checking and
launch normally while online. The bootstrap refreshes the pinned companion AND
matching source before it observes installation state. No new import or reinstall
is required for that refresh. A renamed complete instance should now be recognized.
Accepting the optional v1.2.3 pack target is still an explicit companion action.
If checking is disabled or the new companion has not yet been downloaded, the old
companion cannot fix the rename offline: restore the prior folder name, enable
checking, and launch online. Once refreshed, verified offline Play works normally.

Fresh setup: import this release's Prism-Setup.zip as a NEW instance in Windows
Prism 12.0.0, keep both hooks enabled, and use installed 64-bit Java 21. The bootstrap
detects Java but does not install it or alter global launcher/account settings.
Older direct-hook imports do not gain bootstrap hooks automatically; keep the
existing instance and use a reviewed entry refresh rather than deleting its records.
BOOTSTRAP.md describes the inherited bootstrap architecture; its 1.2.1 wording is
historical. STREAMS.md describes the unchanged 1.2.2 gameplay addition.

Only relocate a COMPLETED installation with the game and updater stopped.
Pending updates, recovery inventories, previews/consent and child handoffs remain
bound to their original location. Do not rename/move during an update or delete
pending/installed records to force installation. Preserve logs/backups and follow
MAINTENANCE.txt for interrupted/damaged state; restore the original location before
recovering an update that was interrupted before relocation.

Offline synthetic validation covers renamed/copied clients, offline Play, a
subsequent update, damage refusal, stale consent, interrupted-update recovery,
server regressions, matching-source rebuild and the real selected companion JAR
after pinned bootstrap refresh over loopback. Actual Prism rename/launch acceptance
remains to be tested; this is not new full-pack gameplay or worldgen certification.

Retain scoped notices and matching source/build instructions. Official dependency
references and reviewed tool notices/source are unchanged; no new upstream JAR,
artwork, code or world data is introduced. Sensor Lamp's separate review is unchanged.
