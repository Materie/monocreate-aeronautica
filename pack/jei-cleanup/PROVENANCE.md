# Provenance and license scopes

Locally authored by Materie with AI assistance, 2026-12-07. The runtime script
template, packwiz metadata generation, explicit identifier/fingerprint selection,
builder and synthetic tests are original MIT work. The generated runtime JS
includes its MIT copyright/permission notice. No upstream implementation, recipe
JSON, NBT, artwork or dependency JAR is copied into this source tree.

## Recipe selection

The initial static comparison used the selected v1.2.2 archives and Minecraft
1.21.1 resource inventory. It compared literal ingredient predicates/counts,
complete result data, NeoForge conditions and remaining serializer fields;
standard shaped mirroring/default result counts were normalized. Machine timing/
probabilities remained part of equality. IDs sharing resource priority and
special serializers were excluded rather than treated as fixed-output duplicates.

Published v1.2.3 preserves those gameplay payloads. The baseline ZIP's exact
identity and commit are pinned in `dependencies.json`. `hide-pairs.tsv` records
the explicit category, hide ID, retained ID and SHA-256 of both original recipe
resources. These are identifiers and measurements, not grants to redistribute
the referenced upstream resources. Do not replace this selection with a wildcard.
No private planning documents, local source paths or raw extracted originals
are needed to build the script.

## Dependencies

Each `dependencies.json` entry records exact project/version IDs, original
filename, official URL, SHA-512, measured SHA-256, declared license and public
source repository. Both Modrinth version responses and actual JAR metadata were
inspected; downloaded files matched the official SHA-512. These are unchanged
official-download modpack references, not rehosted or locally relicensed binaries.

- **KubeJS**: LGPL-3.0-only; <https://github.com/KubeJS-Mods/KubeJS>.
- **Rhino**: MPL-2.0; <https://github.com/KubeJS-Mods/Rhino>. Its Mozilla/other
  upstream scopes remain upstream; the local MIT license does not replace them.
- **Better Advanced Tooltips**: MIT;
  <https://github.com/latvian-dev/better-advanced-tooltips>.

No dependency source is adapted. If a future distribution bundles or modifies
binaries instead of referencing official downloads, separately review applicable
notices and corresponding-source/build obligations for those exact materials.
The builder inherits existing component runtime files in private staging only;
their matching source/notice sets remain in the pinned release archive and must
be retained in any actual distribution.

## Interfaces

KubeJS 1.21 `RecipeViewerEvents.removeRecipes` and `removeFromCategory` are
interface references, not copied implementation. The inspected integration uses
JEI's `IRecipeManager.hideRecipes`. Minecraft recipe-manager/Optional/recipe type
identifiers are used for safe runtime checks. Inspected versions: KubeJS
2101.7.2-build.381, Rhino 2101.2.7-build.85, JEI 19.70.0.469, Minecraft 1.21.1
and NeoForge 21.1.266.

The 1.2.5 client-script correction (2026-12-08) is original local logic prompted by a
live KubeJS error: the RecipeType interface wrapper did not expose Java's
`Object.equals`. Comparing string identifiers avoids that unavailable method.
The selected Rhino engine reproduces this with an interface-valued return type;
the earlier enum-only fixture incorrectly exposed Object methods. Node fixtures
also cover string-valued and object-valued types.
No user world, raw runtime capture or private client log is included in source.

The updater ownership extension is separately original MIT work under
`updater/LICENSE` and `updater/PROVENANCE.json`. Existing scoped licenses/notices
for inherited pack components are unchanged. Nothing here authorizes publication.
