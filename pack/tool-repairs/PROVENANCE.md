# Tool-repair customization provenance

Original Materie/AI-assisted script, documentation and synthetic fixtures,
2026-12-27/28; MIT under [the pack customization license](../jei-cleanup/LICENSE).
No third-party implementation, binary, extracted recipe or texture is
included. Registry IDs, quantities and public method signatures are compatibility
facts; the event customization and test doubles are independently authored.

The pinned `EntityKJS.kjs$getLevel()` exposes a mapped `level` object that can
shadow vanilla `level()`. Refund-side identification uses the native
`ServerPlayer` class instead of invoking this mapped member. The Rhino fixture
models that property explicitly through its custom-member API; merely adding a
Java getter to a plain test double does not reproduce KubeJS's member mapping.

Inspected exact artifacts (official downloads, checked against role metafiles):

- KubeJS `2101.7.2-build.381`, Modrinth version `GDXCpKlp`.
- Fixed Anvil Repair Cost `1.21.1-4.0`, Modrinth version `YRMbjIxz`.
- Create `1.21.1-6.0.10`, Modrinth version `UjX6dr61`.
- Create: Ironworks `4.0.3`, from its indexed role definition.
- Deeper and Darker `1.21.1-1.4.1`, from its indexed role definition.
- Everlast Gear `1.0.2`, inspected for broken-tool compatibility only.

The exact filenames and download hashes remain in
`../client-integrated/mods/` and `../dedicated-server/mods/`; their licenses,
notices and corresponding-source obligations remain separate. No dependency
upgrade or replacement is part of this change.

Additional inspected public inputs, retained only in an external scratch cache:

- NeoForge `21.1.266` official Maven sources, SHA-512
  `7fe8612543ba35effef57ba4d589d47b3df56784f66870ba521463e8673440b08a2e56b0ac775d2967f68787927184c34139a559dbda717537425ede5a3f0c1c`,
  verified against the official Maven checksum.
- Minecraft `1.21.1` official client and client mappings, verified against the
  official version metadata. Used to inspect the positive-cost pickup check,
  vanilla naming, charging and consumption semantics, not copied into source.
- NeoForge `21.1.266` official Maven userdev patches, SHA-512
  `d664a7422ba1d28d72e05491b238cb73e09321add4a082caac501633d75f4ee28e3a01ddddb78f47c0046e3025581f9266cea60197181b90a3ffd367437058c8`,
  verified against the official Maven checksum. Used on 2026-12-28 to confirm
  the success event occurs after XP deduction and before input/cost clearing,
  and that XP deductions themselves can be canceled/modified by LevelChange.
- Existing pinned Rhino/fastutil/Gson fixture libraries in
  `../../release/check-inputs.json`; tests are synthetic, not an integration mod.

Important pinned-version distinction: Fixed Anvil Repair Cost 4.0 handles
NeoForge anvil changes at NORMAL event priority. A later moving 1.21.1 source
branch also contains a mixin and is not the oracle for this exact artifact.
The customization overrides covered results at LOWEST while preserving the
existing dependency and unrelated operations.

On 2026-12-28 the owner approved refunding the one-level deposit after successful
covered operations, accepting the one-level pickup requirement. This supersedes
the original nonrefundable minimum. A server-side AnvilRepairEvent listener
consumes a matching per-menu preview ticket and observed charge receipt and
refunds one level once; creative, client, untracked and mismatched operations do
not grant XP. An XP observer receiving canceled events clears stale receipts and
requires the actual one-level drop, preventing refunds of vetoed/modified
deductions. The common fixture
models the inspected deduction/success order, including emptied shift-click
outputs; this remains synthetic rather than Minecraft gameplay acceptance.
