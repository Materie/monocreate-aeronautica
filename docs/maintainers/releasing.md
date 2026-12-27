# Changelog and publication workflow

Original Materie/AI-assisted guidance, 2026; scoped MIT.
This workflow is not permission to publish.

## During development

- Add completed player-visible changes to [CHANGELOG.md](../../CHANGELOG.md)
  under **Unreleased**, using Added/Changed/Fixed/Removed where useful.
- Read the working tree and preserve others' entries. Do not invent unfinished fixes.
- Keep notes factual and concise; include required actions and compatibility limits.
  Keep implementation/test details in maintained technical docs, not player notes.
- Keep [RELEASE-NOTES.md](../../RELEASE-NOTES.md) on the current published version
  until assembling the next one. Earlier versions remain in tags and releases.

## Before publication

1. Review the combined batch and choose its version/date. Move completed entries
   into a versioned section, leaving a new Unreleased section.
2. Derive concise release notes from that section and use the same version-specific
   content for the hosted release description. Identify material factual corrections;
   never silently change validation/compatibility claims.
3. Set the reviewed release identity in `release/release.json`, then follow the
   [complete build workflow](../../release/BUILD.md), not a historical assembler.
4. Run [routine checks](../../release/CHECKS.md), independent source/package
   verification and required qualification. Inspect the actual output membership,
   checksums, scoped source/runtime pairs and notices.
5. Select [manual acceptance](../../release/ACCEPTANCE.md) for the behavior changed,
   and record results honestly. Do not require exhaustive historical-route,
   unchanged gameplay or repeated block-persistence trials for every release.
   Existing explicit deferrals cover the cleanup and upcoming updater release
   only within their recorded scope; revisit them if relevant behavior changes.
   No deferral permits weakening automated assertions or operating live worlds.
6. Obtain explicit approval for the exact contents and destination before release
   commits/tags, pushes or uploads. A build, source commit or prior release approval
   does not authorize publication, replacing old releases or moving testing/stable.

Keep stable and testing independent. Preserve supported older entry routes until
separately reviewed retirement; latest-player adoption is not proof nobody uses them.
