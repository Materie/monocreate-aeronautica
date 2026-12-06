# Testing repair — test-2026.12.06-rc3

Original Materie/AI-assisted release guidance, 2026-12-06; scoped MIT.
Publisher/support: Materie, contact@materie.dev. NOT promoted/runtime accepted.

rc2 reached NeoForge 266 but failed discovery because seven custom JARs still
declared exactly NeoForge 265. This candidate replaces those seven components
with newly versioned runtime/source pairs declaring [21.1.265,21.1.266].
All their production classes and gameplay resources are byte-identical to the
published parents; matching exported sources rebuild the new archives exactly.
Metadata admission is NOT proof of actual 266 gameplay compatibility.

Supported starts are fresh/same-target and exact published rc1/rc2 descriptors.
Remain in the SAME testing instance/world. rc2 users need no further companion
refresh. rc1 users need the explicit reviewed manual entry/source refresh to this
release's unchanged rc2-era updater before the 265->266 platform preview.
Never disable dependency checks, edit installed JARs or rewrite installation receipts.
Review/consent to the seven old-name removals/new-name additions and affected files.
Keep personal settings, extras, saved worlds, Java and memory choices.

Use suitable Java 21 and a tested 8192 MiB maximum client heap with enough available
system memory. 4096 MiB failed during this pack's solo trial. Continue the retained
solo world after update; save/quit normally and check the next-launch companion.
Actual dedicated setup/update/backup/server/gameplay acceptance remains separate.

All existing scoped licenses/notices and matching source are retained. Sensor Lamp
is excluded from this repair. No external dependency JAR is bundled/rehosted.
HOSTED-COMPONENTS.json records exact proposed version/source routes and hashes;
new component assets must be published/verified BEFORE this candidate is exposed.

Proposed publication: Materie/monocreate-aeronautica, tag test-2026.12.06-rc3, prerelease
make_latest=false, plus ONLY the separate testing-channel/channel.mca pointer.
Preserve all rc1/rc2 and older component source/tags/assets. No stable/latest
promotion, world migration/reset or live-server access is implied.
