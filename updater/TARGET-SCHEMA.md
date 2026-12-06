# Exact target schema 1

Original Materie work with AI assistance, 2026-12-05. MIT, scoped to this original
documentation/code; no upstream content or dependency rights conveyed.

`ReleaseTarget` is the shared Java 21 library for later client/server adapters.
It does not install, execute tools, resolve URLs or decide whether Play is safe.
The existing `PracticalUpdate` CLI is not yet connected to it.

## Encoding

All documents: printable ASCII plus LF only; final LF required; first line is the
magic below; remaining lines are `key=value`, without empty lines, comments, escapes,
duplicate/unknown fields or surrounding value whitespace. Order is unrestricted;
identity is SHA-256 of the **original bytes**, not normalized fields.
Maximum document 262144 bytes, line 4096 characters, assets 4096, dependency depth 64.
Identifiers are lowercase ASCII `[a-z0-9][a-z0-9._-]{0,95}`. Digests are 64
lowercase hexadecimal characters. Lists are comma-separated unique identifiers,
or `-` for empty. Positive numeric schema/protocol/Java versions have at most six
digits. Tool/platform versions are exact identifiers, not semver ranges.

### `MCA-ENVELOPE-1`

Required fields:

| Fields | Meaning |
| --- | --- |
| `pack`, `release`, `display` | Fixed pack `monocreate-aeronautica`, immutable release ID, human-readable ASCII label |
| `descriptor`, `descriptor-sha256` | Fixed `target.mca` and original-byte digest |
| `descriptor-schema`, `policy-schema` | Separate compatibility axes, currently `1` |
| `stable-min`, `java-min` | Numeric minimum protocol/JVM; readable even when inner schema unsupported |
| `updater` | Exact target-pinned custom tool build, never a latest-tool pointer |
| `updater-protocol` | Supported numeric updater handoff/completion protocol, currently `1` |
| `bootstrap`, `installer`, `pack-format` | Exact supported version/format identifiers |
| `operations` | Common required operations; unknown selected requirement refuses |
| `operations.client-integrated`, `operations.dedicated-server` | Optional paired fields: additional requirements for each role; both required if either appears. `-` means none |
| `starts` | Declared `empty`, `same-target` or exact predecessor release IDs |
| `start.<release>` | Required descriptor digest for every declared predecessor other than the two special starts; extra declarations refuse |
| `guide` | Only `bundled`, resolving locally to `.mca/MAINTENANCE.txt`; no offer-selected URL/command |

Compatibility is checked before descriptor fetch. Capability sets are immutable,
locally compiled/tested support declarations, **not values learned from an offer**.
Role-scoped pre-publication clarification (2026-12-06; original local MIT work):
effective requirements are the union of common operations and the selected role's
list. Both role lists are syntax-validated; unknown fields/roles, duplicates within
a list and incomplete pairs refuse. Compatibility, backend admission, consent
preview, handoff and installed receipts use this same effective set. An unknown
operation on the selected role still refuses before descriptor fetch; no role
claims to have executed the other platform adapter. The legacy no-role
compatibility API conservatively requires the union of BOTH roles. Old readers
reject the new fields rather than silently omit required platform work. Existing
envelopes without the pair retain their all-common meaning; schema 1 is unpublished.
Custom updater build identity is independent of supported updater protocol: a future
target-pinned build may use the same supported protocol without replacing stable
entry. New protocols refuse; arbitrary latest tools are never substituted.
Unsupported tool axes name supported/required versions; stable/Java name installed/
required. An unknown outer magic gets framing refusal and the bundled guide.
No parser can promise useful extraction from arbitrary future framing.

### `MCA-TARGET-1`

Required fields: `pack`, `release`, `minecraft`, `neoforge`, `java-min`,
`client-integrated`, `dedicated-server`, `policy`, `updater`, `bootstrap`,
`installer`, `loader`, `sources`, `notices`.

Pack/release/Java must agree with envelope. Role fields reference pack-root asset
IDs. Single policy/tool/loader fields reference corresponding shared asset IDs.
`sources`/`notices` are nonempty asset-ID lists of corresponding shared kind.
`updater-<build>`, `bootstrap-<version>`, `installer-<version>` asset IDs must match
envelope requirements. Loader ID is `loader-neoforge-<neoforge>`.

Each `asset.<id>` has seven pipe-separated values:

```
relative-path|sha256|kind|role|byte-size|locator|dependency-ids
```

Kinds: `pack,index,metadata,payload,policy,updater,bootstrap,installer,loader,source,notice`.
Roles: `client-integrated,dedicated-server,shared`. Byte size is nonnegative decimal,
maximum ten digits. Locator is `release` for the fixed approved release namespace,
or an HTTPS official upstream reference. HTTPS syntax rejects credentials,
fragments, nondefault ports and dot-normalization changes; production adapters
must additionally enforce approved exact origins/routes/redirects. A URL's presence
is NOT authorization to fetch or mirror it. Default byte source refuses external
references; no network implementation is included here.

Schema-1 clarification (before publication): a payload may instead use
`curseforge:<positive-project-id>:<positive-file-id>` when the envelope requires
`curseforge-metadata-v1`. This preserves stock packwiz `metadata:curseforge`
references without inventing CDN URLs or mirroring dependencies. Core checks exact
syntax/kind and the independently supported operation; the default source still
refuses it. An authorised acquisition adapter must resolve only those exact IDs,
validate the returned bytes against descriptor SHA-256/size and original packwiz
hash, and constrain official origins/redirects. No API key, network permission or
successful hosted route is implied. Actual route acceptance remains hosted/client/server acceptance.

Every role root must reach an index, metadata and required payload. All declared
dependencies must exist; no cycles, cross-role/shared-to-role edges, unreferenced
assets or destination aliases. The resolver verifies **both** declared role closures,
policy/tools/loader and source/notices, failing on missing official content.
This verifies declared closure, not TOML/packwiz's semantic references or license
adequacy. The graph producer must reconcile every pack/index/metadata/payload with
this inventory (role graph inventory); policy interpretation is configuration policy. Do not call a target
production-ready until those producer validations hold.

Paths are portable relative ASCII components with no drive, traversal, slash/backslash
aliases, trailing dot, Windows devices, case or file/directory collisions.
`envelope.mca`/`target.mca` are reserved. Maximum full path 240 characters, component
100. These are staged bundle paths, not permission to write them into an install.
Adapters still enforce canonical-root containment, symlink/reparse checks,
ownership, collisions and baseline revalidation under the installation-state backend's cooperative lock.

`CompleteTarget` retains defensive copies of exact envelope/descriptor bytes,
immutable platform/asset metadata and selected-role identity. Payloads are streamed
through declared byte size and SHA-256; adapters retain verified staged files and
reverify before use via `verifyAsset`. Resolution does not lock files against hostile
writers, nor authorize executing verified bytes.

## Discovery, initial trust and concrete hosting rule

1. Only a setup-bundled approved origin/repository/channel adapter, or an explicit
   owner-selected digest, may construct a trusted `Offer`. A UI URL or arbitrary
   parsed document cannot configure trust. Endpoints are unresolved until approved.
2. The adapter reads the moving discovery record **once** over authenticated HTTPS,
   obtaining fixed release ID and envelope SHA-256. It binds a fixed release
   namespace (no branch/latest lookups during subsequent reads). Both envelope and
   descriptor digests are part of accepted identity, as is role.
3. Hosting is **digest-anchored, replaceable storage**, not a claim that tags/assets
   are immutable. The publication allowlist/identity ledger must bind release ID,
   exact envelope/descriptor digests, complete dependency digests and fixed locators.
   Release IDs may never be reused for different bytes. Hosted candidate preparation must inspect and
   exercise this rule at the approved destination; no real URL is supplied here.
4. Approved channel is initial publisher trust, not cryptographic authorship or
   protection against a compromised publisher/account. No signatures, transparency
   service, release-history traversal or general anti-rollback requirement invented.
   Before first observation, an unknown release cannot be compared with an absent
   local historical pin. Publication's inspected identity ledger is the reference.
5. Persist observed/accepted identities through installation-state backend. Before accepting another
   offer for a known release, call `verifyContinuity` against the corresponding
   stored identity. Same release/new envelope digest refuses as replacement.
   Accepted envelope/descriptor/dependency digests detect replacement on every
   fetch/recheck. Deletion fails visibly; never fall back to different/latest bytes.
6. Freeze accepted bytes/digests for review/install/handoff/reporting. A new discovery
   result requires a new preview/acceptance, never a substitution into an attempt.

No online maintenance guide is trusted in schema 1. The bundled offline guide is
mandatory in later setup packaging; a future online guide requires a deliberate
schema/trust change, not a descriptor-provided arbitrary link.

## Accepted interchange

`binding` creates `MCA-BINDING-1` with `pack,release,envelope-sha256,
descriptor-sha256,role,root-base64,attempt,plan-sha256,baseline-sha256,action,
consent,completion-protocol`. Root is `toRealPath()` UTF-8 encoded as unpadded
URL-safe Base64; action is `install` or `update`, consent `accepted`, completion
protocol `1`. Attempt must be fresh in tool-maintenance backend's private attempt directory.
Plan/baseline digests refer to exact installation-state records, not invented state formats.
Child compares received original bytes with freshly reconstructed expected binding
after baseline/root/tool/target/consent checks. `verifyBinding` is exact-byte equality;
it is not a general untrusted binding parser or proof of user interaction.

`MCA-COMPLETION-1` contains only `binding-sha256,state-sha256,status`; status must
be `committed`. A mismatched/replayed binding cannot authorize continuation.
`verifyCompletion` returns the state digest only: the parent **must additionally**
verify the committed installed-state record, pending state and platform readiness.
Exit zero or this interchange alone does not prove installation or Play eligibility.

`supportsStart(label, observedDescriptorHash)` checks an exact pinned predecessor;
`empty` requires `-`, `same-target` requires this descriptor digest. Installation-state backend must
first establish actual observed empty/complete state, role/root and ownership.
Labels from UI/user input do not establish that state. Unknown starts refuse.
