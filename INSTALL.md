# Client setup and updates

Original Materie/AI-assisted release guidance, 2026-12-06; MIT for this document.

1. Use Windows and the measured **Prism Launcher 12.0.0** executable. Import
   **Prism-Setup.zip** from the v1.1 release as a **new instance in your existing normal
   Prism installation**. Do not replace an old instance or import its world automatically.
2. Select an already-installed suitable **Java 21** for that instance. Pre-Load
   runs before Prism's later Java validation; automatic Java acquisition cannot
   bootstrap this entry. Select **8192 MiB maximum heap** with sufficient system
   memory; 4096 MiB exhausted memory in the solo trial. Personal JVM choices remain yours.
3. Launch normally with both Pre-Load and Pre-Launch hooks enabled. Fresh setup
   offers Install. Review the release, settings/files and platform changes; stop
   other writers and consent to the displayed operation. Successful completion
   continues through the post-metadata guard into the game.
4. The companion appears on every launch. Checking defaults on and is saved per
   instance. **Update now** requests review/consent; **Not now** postpones when
   the existing complete installation is playable. Complete suitable installations
   can **Play offline**. Closing cancels launch. Never disable hooks to bypass refusal.

Normal client setup needs no manual script or separate first-time installer JAR.
Fresh installation requires official downloads; offline Play is not offline setup.
Unavailable or restricted required downloads block completion.

Stable setup discovers the main repository's latest `channel.mca` on the v1.1
delivery release; it resolves the exact rc3 target from its retained testing tag.
The updater displays rc3 as its installed identity, not 1.1.
The initial Prism metadata remains the tested 265 entry;
the companion applies the target's 266 metadata before game continuation.
The stable wrapper changes discovery and guidance, not the tested executable/hooks.
See RELEASE-NOTES.md for the packaging-only validation boundary.

Required owned files/keys are managed; unknown edited managed inputs and unsupported
syntax can refuse. Preserve unrelated preferences, extras, saves and existing
supported resource choices. Fresh shaders default OFF.
Do not mix same-ID helper versions, delete state or reset whole config trees.

Only exact declared predecessor identities are supported, not arbitrary old packs.
Existing rc1 entries need the explicit reviewed companion/source maintenance
refresh before 265-to-266 updating; rc2 entries already have the required updater.
See UPDATE-SUCCESSOR.md and the bundled MAINTENANCE.txt. Testing entries stay on
testing unless separately maintained; importing a new stable instance is not migration.
On failure follow RECOVERY-SUPPORT.md, not a blind retry.
