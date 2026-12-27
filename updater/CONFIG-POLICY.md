# Configuration policy schema 1

Original Materie work with AI assistance, 2026-12-05. MIT only for this original
code/documentation. Interface identifiers/measurements are not upstream bodies.

`ConfigPolicy` has no file writes, transport, discovery, process or Play API.
Production entry: `preview(CompleteTarget, exactPolicyBytes, Context, Snapshot)`.
It verifies the target policy asset size/digest, role, and required operation
`config-policy-v1`, parses schema 1, then returns immutable structured deltas,
observed path/hash-or-absence, changed postimages (null = retirement), and a digest.
The digest binds exact policy and target descriptor, role/fresh/world context,
all read preimages including effective-world override absence, and all postimages.
The backend binds this digest into its larger accepted plan; this is NOT a new
InstalledState or handoff format. Policy identity is original bytes, not normalized.

## Profile and wire format

Uses `ReleaseTarget.parse` ASCII/LF framing and its bounds. Selected target:

```
MCA-POLICY-1
profile=selected-v1
```

`selected-v1` is a fixed, compiled expansion of the explicitly selected required
settings in the original local editors, plus corrected nested CEI, both-role FML,
solo seed, shader seed and notes handling below. Target pins the updater implementing
this expansion. Never silently change the meaning of this profile in a future
release: introduce a new profile/capability and test declared direct starts.
The target producer declares supported starts and exact predecessor descriptor
pins; published pack envelopes now include older starts as well as empty and
same-target. This library does not invent compatibility or certify world migration.
Synthetic predecessor fixtures are not actual historical installation evidence;
the installation-state backend must establish observed empty/complete state before `supportsStart`.

Optional cumulative rules have field names `file.<unique-id>` and seven pipe
separated fields:

```
role|mode|relative-path|format|desired-base64-or--|retired-keys-base64-or--|known-sha256-list-or--
```

- Role: `shared`, `client-integrated`, `dedicated-server`.
- Mode `mixed`: desired is a minimal TOML/properties document of required final
  keys/typed values; retired is an optional minimal document of explicit obsolete
  keys and their known old values. Keys cannot be both required and retired.
  Unknown retired values/types refuse. Missing old keys are already retired.
  A key rename is old-key retirement plus the new final key, not a script.
- Mode `owned`: replace whole bytes only for absence, exact final bytes, or one
  of the explicitly known preimage hashes. Unknown content refuses.
- Mode `retire`: desired must be `-`; remove only exact known owned hashes;
  absence is already complete. A file rename uses an owned final destination and
  a retired old destination. A newly occupied unknown destination refuses.
- Mode `seed`: create only if absent; existing bytes are never parsed/replaced,
  including empty, malformed or customized content.
- Format `toml`, `properties`, or opaque `bytes`; mixed cannot use opaque bytes.
  Whole owned/seed content is exact target bytes, not a serializer.
- Format `mezz-ini` is a narrowly scoped client-only boolean merge for the two
  MezzConfig GUI default/personal files. It only permits
  `integrations.enableNativeConfigDiscovery=false`, with no retirement. This
  extension is delivered with the exact pinned updater, not older runtimes.
- Base64 is canonical unpadded URL-safe base64. `-` means absence, not empty bytes;
  an empty pipe-delimited base64 field represents an empty file/document.
- Hashes are unique lowercase SHA-256, comma separated. Mixed/seed have no hashes.
  Additional rules stay under config/defaultconfigs, cannot overlap selected or
  protected files, duplicate/alias destinations or create file/directory aliases.
  Role rules are disjoint by destination even when roles differ.

Rules describe one final state and are independent; no intermediate releases,
download chain, arbitrary scripts, filesystem moves or generic migration.
Current selected policy has no invented old key/file retirements. Historical
legacy payload retirement/admission remains an exact-baseline server task.

## Selected paths and behaviour

Both roles: Artifacts 36 required keys, Moonlight required resource root (a
different existing root refuses rather than moving resources), AE2 prerequisite,
three helpers (radial controls enforced; valid other settings preserved), and
Sable `-scalablelux` list-member enforcement retaining other overrides.

CEI uses `kinetics.enchantments.*`. Correct nested keys are never treated as
historical. Conflicting obsolete root `enchantments.*` values refuse with named
key; matching obsolete values remain, with correct effective keys previewed.

Client: enforce global CEI for independent solo use; seed missing
`defaultconfigs/create_enchantment_industry-server.toml` with nested required
keys only. Existing seed bytes and ALL existing solo-world overrides are protected.
The library never enumerates/reads `saves`. Global changes do not prove a protected
existing solo override matches; actual continued solo acceptance remains required.
On fresh client install only, seed absent `config/iris.properties` with
`enableShaders=false`; preserve every existing shader choice/file and do not
reseed an absent preference during continued updates. `options.txt` narrowly selects
`file/monocreate-aeronautica-tide-notes.zip`, deselects only the exact obsolete
`file/monocreate_tide_notes` and removes only its incompatible acknowledgment.
Other pack IDs/order, incompatible acknowledgments, locale/keybinds/preferences
remain. This is selection, NOT name-only ownership/deletion of old resource bytes.
Backend must verify the target resource is installed and any retired payload has
an admitted ownership baseline before commit; no unrelated old-world adoption.

Dedicated: existing context requires explicit relative world root. Observe
`<world>/serverconfig/create_enchantment_industry-server.toml`; edit it when
present, otherwise global CEI. Never manufacture a world override or use templates
as proof of existing-world settings. An absent override is a bound observation.
Fresh dedicated absent server.properties seeds generate-structures=true and
function-permission-level=2. A supplied fresh-creation document explicitly disabling
structures refuses with operator disposition rather than seeding over it.
Existing properties remain byte-identical if permission
is a valid integer >=2; otherwise operator disposition is required. Never change
WorldOptions, EULA, JVM/memory/launch settings, gamerules or world resources.

## Supported text bounds

- TOML: original UTF-8 scalar/string/single-line string-list source-span editor.
  Unquoted simple table/key names only, no dotted assignments, quoted keys,
  multiline strings/lists, inline/array tables, dates, nonfinite numbers or BOM.
  Required types must match exactly (integer is not floating point). Root-key
  insertion is explicitly handled before tables. Retirement removes only parsed
  statements, retaining separate and inline comments and unrelated raw bytes.
- MezzConfig INI: reuses the section/key source-span mapping, keeping unrelated
  single-line enums, ranges and lists as opaque tokens rather than parsing them
  as TOML. Changes only the named boolean in pack defaults and saved preferences;
  creates minimal missing documents/tables. Duplicate sections/keys, invalid
  UTF-8, controls, ambiguous syntax and a non-boolean target value refuse.
  Other text bytes, comments and line endings are preserved.
- Properties: original bounded Reader-properties mapper, standard-library Reader
  oracle, decoded-key duplicate detection, single natural line only. UTF-8 helper
  files; server UTF-8 with explicit Latin-1 fallback. No continuations/BOM. Existing
  helper schemas/ranges/geometry validated before and after required-key changes.
- Options: strict UTF-8 bounded natural-line simple-key:opaque-value mapping
  (including slash-containing mod keybind identifiers),
  unique keys; only resourcePacks/incompatibleResourcePacks parsed as JSON string
  arrays. Escapes supported; escaped UTF-16 surrogates and duplicate pack IDs
  refuse. Unrelated option values remain opaque exact bytes, not general JSON.
  This is the actual consumer's line-map format, not a whole-options schema check.
- Maximum supplied file 1 MiB; strict UTF-8 decoding where applicable; unsupported
  syntax/control characters refuse with named file, key where known and correction
  advice. No promise to migrate arbitrary configurations or validate all upstream
  unrelated setting constraints.

## Consumers: required backend/UI integration

`Snapshot.read` is supplied local bytes or observed absence, never a swallowed read
error. Caller must validate canonical root, safe effective world root and actual
world directory, reject symlink/reparse/special paths, and keep editable configs
out of packwiz payload ownership. A role/fresh label alone is not evidence.
No filesystem writes occur during preview or `Plan.revalidate`.

08 displays `Plan.deltas` as required-key/file changes in the ordinary accepted
Install/Update journey, not developer repair flags. No policy path on Play.
06 revalidates every observation under its cooperative lock, binds the same
target/context/preview, obtains renewed acceptance if anything changed, backs up
affected preimages/absence, records pending, then applies/verifies exact postimages.
No setter or `apply` method bypasses this boundary. Same-target accepted policy is
idempotent. A partial fixture can be re-planned from known pre/post states, but a
mixed installation is NOT thereby safe to retry or play: the installation-state backend must first admit
a specifically supported pending recovery state, otherwise require manual restore.
Multi-file writes are not atomic; this library supplies neither journal nor rollback.
Runtime resource activation/priority, synced settings, WorldOptions, function
permission and effective joined/gameplay values need later actual acceptance.

Post-release tuning and entry refresh: see TUNING.md and release ENTRY-REFRESH.md.
