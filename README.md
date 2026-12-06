# MonoCreate Aeronautica 1.2.1 - corrected fresh Prism entry

Original Materie/AI-assisted work, 2026-12-06; MIT for original bootstrap and guidance.
Publisher/support: Materie, contact@materie.dev. Scoped upstream licenses unchanged.

Pack composition, settings, NeoForge 21.1.266 and gameplay bytes equal 1.2.
CTOV unchanged. This corrects fresh Windows Prism 12.0.0 onboarding.

Import Prism-Setup.zip as a NEW instance. The two hooks now invoke an original
PowerShell bootstrap, not Prism's as-yet-unresolved INST_JAVA. It detects installed
64-bit Java 21 from the selected Java, JAVA_HOME, PATH, common JDK locations and
Prism's standard managed-runtime directories. It does not install Java or bundle
personal paths. If no supported Java exists, install Java 21 and retry.
Prism still chooses/checks the game runtime normally. No accounts/global settings
are read or changed. Keep both hooks enabled.

Before companion compatibility/pack preview, the bootstrap uses the same fixed
GitHub stable/testing channel and envelope/descriptor pins to acquire the matching
companion AND source. Verified pairs are stored in immutable generations; one
atomic marker activates the pair. Previous files and identities are retained.
No in-place replacement of the running bootstrap/companion, receipt modification,
policy bypass, automatic game restart, world migration or install consent bypass.
The pre-launch guard uses the selected pair OFFLINE without another tool check.

Launch-time checking respects the companion checkbox. If disabled, the bootstrap
does not check/download a newer companion. If an old companion cannot understand
a newly enabled update policy, enable checking and restart the launch.
Discovery unavailable keeps the verified current entry; the normal companion
still decides whether complete-install offline Play is permitted. Bad downloaded
hashes/unsupported bootstrap protocol stop activation. Unknown/tampered local
pairs refuse. A failed/interrupted generation is retained for manual inspection,
not silently trusted or deleted. Bootstrap serializes its own launches, not other
game/service writers. Ordinary stopped-process and backup requirements remain.
Recovery, with game/companion/bootstrap all stopped: preserve the entry directory
and its active marker, then copy a verified previous bootstrap-history/*.mca record
over bootstrap-active.mca. The bundled base record can also be restored this way.
Both files of the selected generation must still match their recorded hashes.
This only selects a previous entry; it does not roll back a pack installation or
clear any failed/pending pack-update state. Never restore an unverified pair.

Existing v1.1/v1.2 imports do NOT gain these hooks automatically. For this fresh
setup correction, import the new ZIP as a separate instance and preserve the old
one. The earlier v1.2 Entry-Refresh.zip is the historical two-file maintenance
route, NOT migration to this bootstrap. Server admin entry remains manual; this
does not add automatic server bootstrap/Java installation.

The bootstrap protocol itself is intentionally small and fixed at version 1.
Future incompatible bootstrap protocols may still require an explicit migration;
ordinary compatible companion/policy changes no longer need two-file patching.
PowerShell must be permitted by local policy; -ExecutionPolicy Bypass applies
only to this hook process, never machine/user policy changes. No admin required.

Validation: matching-source rebuild, exact role/policy preservation, Java discovery
and bootstrap generation/pin/refusal/offline/locking fixtures. These are not actual
Prism import, game startup or singleplayer acceptance. Owner fresh runtime retry
remains required. Dedicated new-runtime and actual full-pack update are unverified.
See the retained 1.2 notes for tuning changes and scoped licensing limitations;
Sensor Lamp's separate review is unchanged. Official dependencies remain unchanged
download references, not rehosted JARs/artwork.
