# Testing successor — test-2026.12.06-rc2

Original Materie/AI-assisted release guidance, 2026-12-06; scoped MIT.
Publisher/support: Materie, contact@materie.dev. NOT promoted or runtime accepted.

This successor declares the exact published test-2026.12.06-rc1 descriptor as a supported
predecessor. Both roles retain every mod/resource destination, payload hash, policy
and component/source identity. Only the official NeoForge loader changes from
21.1.265 to 21.1.266, with original bounded client/server adapter support and updated
updater/source archives. No dependency JAR is mirrored.

## Explicit maintenance prerequisite for existing rc1 entries

The older entry rejects 266 during preview; its B child does not self-update the
stable entry. With Minecraft and this instance's companion/maintenance tools
stopped, back up .minecraft/.mca/entry/companion.jar and updater-source.zip.
Use the separately hash-verified updater.jar and updater-source.zip from this
exact release to refresh those two entry files. Keep both Prism hooks, the channel,
instance.cfg, Java/memory choices, saves and all installation receipts unchanged.
This is the explicit manual-maintenance fallback, not a normal automated stable
entry update or permission to clear failed/pending installation state.
An older standalone server admin entry likewise needs the reviewed exact updater
and source/tool refresh before it can prepare 266. Server runtime remains untested.

After the entry refresh, launch the SAME Prism instance, enable testing checks,
review Update now and the exact target/platform/settings preview, confirm stopped
processes and consent. The update must back up platform/state and pass the quiet
post-resolution guard before continuing into the game. Reopen the same solo world.
No old instance/world import, world migration, routine solo backup prompt or reset.
This successor has NO payload removals/renames: those retained checks remain
synthetic evidence, not invented production history.

Use already suitable Java 21 and a tested 8192 MiB maximum client heap, with enough
available system memory. Inherited 4096 MiB failed during this pack's solo trial.
This recommendation is bounded trial evidence, not a universal performance claim.

New setup uses Prism-Setup-Testing.zip in existing normal Prism 12.0.0.
Its 265 bootstrap metadata is transitioned to the accepted 266 target in Pre-Load,
before platform resolution. No accounts/global settings/personal paths are bundled.

Publication needs separate exact approval. Proposed destination:
https://github.com/Materie/monocreate-aeronautica/releases/tag/test-2026.12.06-rc2
Publish only as a prerelease, make_latest=false; preserve rc1 assets/tag/source.
Move ONLY the separate testing-channel discovery asset after rc2 verification.
Normal stable/latest discovery must remain unchanged. No promotion is implied.
Required official downloads still block installation if denied/missing/hash-mismatched.
All existing scoped notices and matching GPL/MPL component/tool source remain.
Sensor Lamp is separately reviewed, not newly remediated or cleared here.
