# Distribution, source and license scopes

Original Materie/AI-assisted release guidance, 2026; MIT for original prose only.
**No blanket license applies to all repository or pack material.**
Publisher/support: contact@materie.dev.

## Original work

- Updater, companion, original Java/PowerShell entry bootstrap and bounded
  platform/backup logic: [updater/LICENSE](https://github.com/Materie/monocreate-aeronautica/blob/main/updater/LICENSE).
  These use JDK Swing/AWT, locally drawn vectors and logical/system fonts, with no
  bundled UI library/font/artwork. Matching `updater-source.zip` includes the
  individually allowlisted sources, build instructions and provenance.
- Original KubeJS customizations: scoped MIT license/provenance in
  `pack-customization-source.zip` and
  [pack/jei-cleanup/LICENSE](https://github.com/Materie/monocreate-aeronautica/blob/main/pack/jei-cleanup/LICENSE).
- Original release prose and its relocated canonical guides:
  [LICENSE-RELEASE-NOTES.txt](../../LICENSE-RELEASE-NOTES.txt).
  Historical authorship remains attributed to Materie with AI assistance.

The packwiz **tools** (bootstrap 0.0.3 and installer 0.5.14) are unchanged upstream
binaries, distinct from the original **entry** bootstrap. `bundled-tools.zip`
contains those tools and scoped notices/matching readable public-suffix source;
it is not a standalone pack installer. Preserve its entire reviewed notice/source
set. See [tool provenance](https://github.com/Materie/monocreate-aeronautica/blob/main/tool-notices/PROVENANCE.json).
MIT own-code grants do not replace Apache/BSD/MPL/other obligations.

## Dependencies and hosted components

Official game/NeoForge/mod/shader dependencies are declared URL/hash/provider
references, not an arbitrary rehosting license. Do not ship extracted libraries,
dependency trees, shader binaries/artwork or private worlds/captures.
Authors' shader credits remain intact. Sensor Lamp retains its separate unresolved
licensing review; an official-download reference is not blanket clearance.

KubeJS is LGPL-3.0-only, Rhino MPL-2.0, Better Advanced Tooltips MIT. These are
unchanged official downloads, not locally relicensed dependency bodies.
Their exact identifiers, source URLs and scopes are in customization
`jei-cleanup/dependencies.json` and provenance. Streams Reflowing is All Rights
Reserved with upstream modpack-inclusion permission; see [content notes](guarantees.md#content-and-limits).

Distribute individually reviewed component runtime/source pairs together.
Create Food's matching GPL source must accompany its runtime download, not merely
link upstream. Both Tide gates/notes require their shared matching MPL source,
FILE-LICENSES and NOTICE. Retain scoped Artifacts, Expanded Delight, Nature's Spirit
and other notices/provenance. Preserve the exact matching source archive without
arbitrary repacking; full repository source does not replace scoped corresponding
source. Pins are in [HOSTED-COMPONENTS.json](../../HOSTED-COMPONENTS.json).

The selected Villages 1.6.12 review covers its independent compatibility/policy
code, not historical/future forks or copied structures. Chef's Delight/historical
Dynamic Village lack exact-material evidence for copying/forking; those bodies
are not mirrored here. Do not extrapolate a selected review to other outputs.

## Exports and publication

Only explicit public-source/player/component selections ship. Never export an
instance, staging parent, private paths/maps/logs, accounts, credentials, worlds,
backups or private fixtures. Keep preferred source and required notices accessible
beside covered runtime downloads. Proposed repository names are not source offers.
Testing uploads and final promotion require separate approval for exact contents
and destination; no past approval is standing authority.
See [maintainer workflows](https://github.com/Materie/monocreate-aeronautica/blob/main/docs/maintainers/README.md).
