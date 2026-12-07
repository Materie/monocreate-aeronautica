# Changelog and release-notes workflow

Original Materie/AI-assisted guidance, 2026-12-07; scoped MIT.
This document is a workflow, not permission to publish.

## During development

- Add completed, player-visible changes to `CHANGELOG.md` under **Unreleased**.
  Use Added, Changed, Fixed and Removed headings when useful.
- Multiple sessions contribute to that same section. Read the current working
  tree first and preserve other sessions' entries; do not replace the whole section.
- Do not invent an entry for an unfinished or unspecified fix. The session
  completing it adds its entry.
- Keep notes concise. Put implementation details, test counts and private evidence
  elsewhere; mention required user actions and meaningful compatibility limits.
- Leave `RELEASE-NOTES.md` describing the current published version until the next
  release is assembled. Its historical versions remain available in Git tags and
  GitHub releases.

## When assembling a release

1. Finish the intended batch of changes and review the combined Unreleased section.
2. Choose the release version and date. Move those entries into a versioned
   changelog section, leaving a fresh Unreleased section above it.
3. Produce `RELEASE-NOTES.md` from that version's section, adding concise installation
   or compatibility guidance when needed. Do not publish unrelated older sections.
4. Use the same version-specific content for the GitHub release description.
   Keep the release version, artifact notes and changelog consistent.
5. Complete the normal build, checksum, source/notice and packaging checks.
   Obtain explicit approval for the actual destination and release contents
   before pushing release commits/tags or uploading assets. A local source commit
   does not itself authorize publication.

Do not modify a published release's notes to describe a later version. Corrections
to factual errors are appropriate; identify material corrections rather than
silently changing the stated validation or compatibility scope.

## Current pending batch and testing decision

The JEI cleanup is collected under Unreleased. The owner has another fix to finish
in this clone before the batch is ready. **Do not publish yet** or assign a new
release version merely because the cleanup is implemented.

For this pending batch, the owner chose to test the eventual published update in
their live installation. Continue applicable automated/staged checks before
publication, but do not claim in-game acceptance from them or require a separate
prepublication gameplay trial. Record live acceptance only after the owner's
report. This testing choice does not authorize an agent to edit/open live worlds,
install into a live instance, or publish without the separate final approval.
