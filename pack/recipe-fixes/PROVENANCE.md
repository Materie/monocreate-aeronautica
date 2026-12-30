# Coconut-milk recipe correction

Original Materie/AI-assisted compatibility script and synthetic tests, 2026-12-07;
MIT, under [the pack customization license](../jei-cleanup/LICENSE). No upstream
implementation, extracted recipe resource or dependency binary is bundled here.

The script was independently authored using KubeJS's `ServerEvents.recipes`,
exact-ID removal and custom-recipe interfaces. Registry IDs, input quantities
and fluid yield are compatibility identifiers/measurements, not copied artwork
or an adapted upstream implementation.

Inspected dependency: Crabber's Delight **1.21.1-1.3.1**, official Modrinth
version `j5Nzh8kh`, JAR SHA-1 `28a459c17e69ce83e7b1f9dd3e22ee4ca62d1248`.
Source: <https://github.com/AlabasterLeking/Crabbers-Delight/tree/NeoForge-1.21.1>.
Upstream declares MIT; its rights/notices remain separate. The selected Create
version is **6.0.10**; KubeJS/Rhino pins and official-download provenance remain
in `../jei-cleanup/dependencies.json` and `../jei-cleanup/PROVENANCE.md`.

The observed recipe `crabbersdelight:integration/create/compacting/coconut_milk`
consumes two Crabber's Delight coconuts and specifies 500 mB of the nonexistent
`hearthandharvest:coconut_milk`. Crabber's Delight unconditionally registers its
own `crabbersdelight:coconut_milk` fluid. The correction preserves the original
recipe ID, two-item input, 500 mB yield and unheated compacting process. No
Hearth & Harvest dependency, new fluid, Nature's Spirit conversion, bottle-recipe
change, shell byproduct, or world-generation change is introduced.

## Build and validation

The normal `release/pack_source.py` generator, and the historical
`../jei-cleanup/build.py` overlay, put
this exact file at `kubejs/server_scripts/monocreate_coconut_milk.js` in **both**
role graphs. KubeJS and Rhino are now both-role dependencies; Better Advanced
Tooltips and the JEI display script remain client-only.

Run `node pack/recipe-fixes/tests/recipe.cjs` from the repository root. The same
fixture can run with the pinned Rhino engine via `RhinoRecipeTest.java`. These
are synthetic event tests, not full Minecraft recipe-deserialization or gameplay
acceptance. Verify pressing two coconuts yields 500 mB in the eventual owner
runtime test. The updater must be rebuilt and pinned during release assembly;
only the exact managed script paths listed in the updater's `INSTALL-STATE.md`
are admitted, not personal scripts.

The source overlay is not an assembled release. No live installation/world
access, remote push, version selection or publication is performed here.

## Seamless Ores processing compatibility

`monocreate_seamless_ores.js`, `tests/seamless-fixture.js`, `tests/seamless.cjs`
and `tests/RhinoSeamlessTest.java` are original Materie/AI-assisted compatibility
logic/tests, 2026-12-27, MIT under the same pack customization license.

Inspected unchanged official dependencies: Seamless Ores **5.1.0** (Modrinth
`oWpIIBJu`, version `oF8jXewA`), Create **6.0.10** (`LNytGWDc`, `UjX6dr61`),
and KubeJS **2101.7.2-build.381** (`umyGl7zF`, `GDXCpKlp`); exact download hashes
are in the role graphs. Seamless Ores declares PolyForm-Shield-1.0.0; its rights
remain separate. No dependency code, extracted recipe resources, artwork or
binaries are included in this implementation.

The script queries `SeamlessOresContent.variants()` and each variant's `source()`
using the pinned public API. This excludes retired placeholders and absent
integrations, and preserves host/source distinctions such as tuff/deepslate and
nether gold. It snapshots the effective recipe event, retaining existing routes
(including tag-based cooking and milling), and duplicates only unambiguous
single item/tag source recipes into missing exact-variant inputs. All other
recipe fields, including baseline stone byproducts, remain unchanged. It does
not process the host stone itself or change loot/worldgen. Missing required
vanilla/zinc baselines, invalid active items, ambiguous baselines or occupied
compatibility IDs fail validation before additions are applied.

Run `node pack/recipe-fixes/tests/seamless.cjs`. `RhinoSeamlessTest.java` runs the
same fixture in the pinned Rhino engine with Java collection, record and Gson
bridges. Both are contract tests, not a full Minecraft/KubeJS runtime acceptance
claim. The generated installed path is
`kubejs/server_scripts/monocreate_seamless_ores.js` in both roles from 1.3.0.
`release/gameplay_scripts.py` binds the reviewed bytes; indexes, payload
manifests and scoped source exports include this script and its tests.
