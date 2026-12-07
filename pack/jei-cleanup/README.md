# KubeJS JEI cleanup

Original Materie/AI-assisted implementation, 2026-12-07; MIT for these original
scripts, comparison identifiers, builder, tests and documentation. See `LICENSE`
and [dependency provenance](PROVENANCE.md); upstream dependencies retain their
own licenses.

## Behavior

The generated **client** script requests category-specific hiding for 1,044
reviewed recipe IDs:

- 1,039 Create: Food shaped recipes, retaining their shapeless counterparts.
- Two other redundant crafting entries: bound cardboard and mirrored diagonal girder.
- Three identical crushing entries: asurine, veridium and deepslate tin ore.

It never removes a server recipe, hides an item/category, or suppresses distinct
deploying/mixing/cooking routes. Ten shaped kelp rolls, three utility recipes and
two condition-different corn-dough recipes remain outside this selection.
The TSV contains explicit hide/keep IDs plus audit resource fingerprints, **not**
copies of upstream recipes.

The runtime checks both IDs in the current client recipe manager. Absent
candidates are harmless. Missing counterparts or changed recipe types are
logged and left visible. Disabled foods reduce the actual visible count.
Recipe types are compared by their string identifiers: interface-backed wrappers
can lack Java's `Object.equals` method even though the underlying object has it.
This comparison also supports string-valued bridges.
These checks cannot prove that another integration has not already hidden the
retained entry; staged in-game recipe/use searches remain an acceptance check.

The script runs on KubeJS's `RecipeViewerEvents.removeRecipes` client event;
`removeFromCategory` routes to JEI's supported display-hiding API. No server or
startup script is supplied by the JEI cleanup. The combined pending batch also
includes the separate [server recipe correction](../recipe-fixes/PROVENANCE.md).
Function-scoped loop variables avoid the selected
Rhino engine's block-const iteration reuse; test the actual engine, not just Node.

## Selected dependencies

`dependencies.json` pins official, unchanged Modrinth download references for:

| Dependency | Version | Scope |
| --- | --- | --- |
| KubeJS | 2101.7.2-build.381 | Both roles; also runs the coconut recipe fix |
| Rhino | 2101.2.7-build.85 | Both roles; KubeJS dependency |
| Better Advanced Tooltips | 2101.1.0-build.5 | Client; declared required by KubeJS's Modrinth version |

Better Advanced Tooltips adds advanced item-tooltip support; it is not another
recipe-hiding mechanism. The selected NeoForge 21.1.266 / JEI 19.70.0.469 satisfy
the inspected dependency ranges. KubeJS's selected network registration is optional,
but the coconut recipe fix requires KubeJS/Rhino and its server script on both roles.
Full-pack client/server join acceptance is still separate from that inspection.

## Reproduce a stage

Requires Python 3.11+. Obtain the unchanged `release-files.zip` from the official
[v1.2.3 release](https://github.com/Materie/monocreate-aeronautica/releases/tag/v1.2.3);
the builder checks its pinned SHA-256 before doing anything.

```powershell
python -B pack/jei-cleanup/build.py --base-archive "<v1.2.3 release-files.zip>" --output "<NEW external staging directory>"
```

No downloads or installation are performed by this builder. It creates the two
packwiz role graphs in a new external directory and `STAGE.json` records the exact
delta. The client graph adds three official-reference `.pw.toml` files, the generated
`kubejs/client_scripts/monocreate_jei_cleanup.js`, the exact coconut server script,
and updated pack/index/payload manifests. The dedicated graph adds only KubeJS,
Rhino, the coconut server script and updated pack/index/payload manifests.
Better Advanced Tooltips and the viewer script remain client-only.

The existing source export does not track entire dependency graphs, so this
explicit baseline overlay is the source of these changes; do not manually edit
old instance folders or private staging trees. A later base/mod update must
reconcile the audit and lock rather than silently reusing these fingerprints.

The resulting directory is **not a release candidate**: it deliberately omits
old target/envelope/channel documents to avoid pairing changed graphs with stale
pins. Matching component sources/notices remain in the pinned base archive and
must accompany any eventual assembled distribution. Future release assembly must
produce a coherent target/envelope, pin the rebuilt updater, preserve the existing
relocation/bootstrap fix, and pass its ordinary preview/export checks.

## Updater support

The original updater extension admits exactly the generated script destination
as a client payload, plus the exact coconut server script as a both-role payload.
Standard stock-packwiz ownership, backup, collision refusal,
verification and recovery apply. No other `kubejs/` path becomes managed.
User files are preserved; an edited managed script refuses update instead of
being overwritten. No changes to live instances or published v1.2.3 are needed
to build/test this source.

## Validation

```powershell
python -B -m unittest discover -s pack/jei-cleanup/tests -v
node pack/jei-cleanup/tests/viewer.cjs "<stage>/client-integrated/kubejs/client_scripts/monocreate_jei_cleanup.js" pack/jei-cleanup/hide-pairs.tsv
python -B updater/build.py --jdk "<Java 21 JDK>" --output "<NEW external updater build>"
```

Additional Java fixtures under `tests/`:

- `ManagedScriptTest.java`: compile/run against rebuilt updater classes; pass a
  new external test-directory path. Tests exact-path bounds and safe refusal.
- `RhinoViewerTest.java`: compile/run against the pinned unchanged Rhino JAR plus
  its standard FastUtil/Gson runtime libraries. Pass generated JS and source TSV.
  Exercises all 1,044 rules, interface-backed recipe types without exposed
  `Object.equals`, real Java Optional/record wrapping and the
  Context-first/array call shape used by KubeJS. It is not a Minecraft launch.
- `PackwizScriptTest.java`: compile/run against rebuilt updater classes. Pass
  staged client graph, reviewed bootstrap/installer tools directory, and a new
  external test directory. Runs **stock packwiz** on a five-payload client slice;
  pass the dedicated graph and fourth argument `server` for its three-payload
  slice. Checks installation and coconut-script update,
  preimage backups, edited-script refusal and personal-file preservation.
  Keep the tools' notices/source set; never run this against a live game folder.

The Java tests are synthetic/scoped acceptance, not proof of visible in-game
JEI behavior. Still check a full staged client: no KubeJS errors, retained recipes
visible in recipe/use searches, duplicates absent, distinct automation routes
visible, and behavior after reload/reconnect/JEI rebuild. Do not open a live
world merely to complete this check.

No release version bump, commit, remote push, publication, active-world edit or
live installation is performed by this source.
