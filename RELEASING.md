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

## Release 1.2.7 — patcher feedback

The owner approved publication to the existing stable repository of the three
completed patcher UI fixes: early discovered-release feedback, retaining the
accepted target during installation, and consistent short release IDs.
Use `release/patcher.py` and `release/verify_patcher.py` against pinned published
1.2.6 assets. Rebuild the matching updater/source pair and fresh setup bundles,
bind the 1.2.6 predecessor, and retain all gameplay graphs and settings byte-for-byte.
Do not overwrite historical releases or the testing channel. No live installation
or world operation is authorized or needed for this patcher-only release.

## Historical release 1.2.6 and testing decision

1.2.6 changes the existing client JEI script by appending the Copper Pot label
translation, its graph pins, pack source and release metadata/documentation.
Use `release/label.py` and `release/verify_hotfix.py --release v1.2.6` against
published 1.2.5. Server graphs, dependencies, updater/source, setup bundles and
admin tools remain byte-identical to 1.2.5; no server update is needed.

The owner authorized deployment of this client-only fix and chose to test live
after publication. Complete automated/staged checks but do not claim in-game
acceptance or operate a live installation/world on the owner's behalf.

## Historical release 1.2.5 and testing decision

1.2.5 changes only the client JEI script and its graph pins, matching pack source
and release metadata/documentation. Server graphs, updater/source, setup bundles,
dependencies and admin tools remain byte-identical to 1.2.4. Use
`release/hotfix.py` and `release/verify_hotfix.py` for this exact baseline update.
The existing 1.2.4 tools already support this managed script destination; no new
engine capability or manual tool replacement is required.

The owner chose post-publication live testing. Regression and packaging checks
do not establish actual in-game JEI acceptance. Publication still requires
separate explicit approval for the destination and contents.

## Historical 1.2.4 assembly

The JEI cleanup and coconut-milk recipe correction are collected in version 1.2.4.
The combined
`pack/jei-cleanup/build.py` now adds KubeJS/Rhino and the coconut server script on
both roles; the viewer script and Better Advanced Tooltips stay client-only.
The release must pin the rebuilt updater with both exact-script ownership extensions.
Old JEI-only stages are superseded, not release inputs. The reproducible assembler
and its exact publication allowlists are described in `release/README.md`.

For 1.2.4, the owner chose to test the published update in
their live installation. Continue applicable automated/staged checks before
publication, but do not claim in-game acceptance from them or require a separate
prepublication gameplay trial. Record live acceptance only after the owner's
report. This testing choice does not authorize an agent to edit/open live worlds,
install into a live instance, or publish without the separate final approval.
