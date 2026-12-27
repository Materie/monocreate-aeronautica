# Architecture and behavior guarantees

Original Materie/AI-assisted documentation, 2026; scoped MIT.

## Source and delivery

Packwiz role definitions under `pack/client-integrated/` and
`pack/dedicated-server/` are authoritative. Membership is explicit, not inferred
from a dependency's `side`. Root `MODLIST.md` is generated from these definitions;
it describes the checkout, not necessarily the latest release. Historical pack
version labels are independent of the enclosing release identity.

The complete builder freezes identified source, then assembles offline from that
snapshot and fourteen pinned shipped inputs. Official payloads remain exact
provider references; ZIP assembly is not a complete download/install test.
Full source and scoped corresponding source have different boundaries.

The updater uses shared exact-byte target/role/policy/tool resolution and bounded
platform adapters. Canonical formats and state contracts stay with the source:
[target schema](https://github.com/Materie/monocreate-aeronautica/blob/main/updater/TARGET-SCHEMA.md),
[settings policy](https://github.com/Materie/monocreate-aeronautica/blob/main/updater/CONFIG-POLICY.md),
[installation state](https://github.com/Materie/monocreate-aeronautica/blob/main/updater/INSTALL-STATE.md),
[tool handoff](https://github.com/Materie/monocreate-aeronautica/blob/main/updater/TOOL-MAINTENANCE.md)
and [server backup](https://github.com/Materie/monocreate-aeronautica/blob/main/updater/SERVER-BACKUP.md).
These documents are included in matching updater source, not replaced by this overview.

## Ownership and migration

- Preserve personal Java/memory/JVM choices, shader/resource-pack selection,
  unrelated options, solo seed and operator settings. Fresh Prism defaults use
  Java 21, ZGC, 8192 MiB maximum/1024 MiB minimum heap; BetterF3 is seeded only
  when absent, and glow/shader defaults are fresh-only.
- Required CEI/metrics values and effective dedicated-world rules are enforced
  through the selected settings policy; seeding and enforcement are not equivalent.
  VeinMiner enchantment gates and unrelated settings are preserved.
- Only `kubejs/client_scripts/monocreate_jei_cleanup.js` (client) and
  `kubejs/server_scripts/monocreate_coconut_milk.js` (both roles) are managed
  KubeJS paths. Personal scripts remain unowned; edited/occupied managed paths refuse.
- Completed clients may move/rename/copy as a whole with writers stopped.
  Pending recovery, plans and handoffs remain location-bound; restore the original
  location before recovering an interrupted update. No server-relocation promise.
- The published v1.2.7 envelope admits `empty`, `same-target`, the v1.1 internal
  `test-2026.12.06-rc3` identity, and v1.2 through v1.2.6 with exact old descriptor
  pins. `release/inputs/compatibility.json` records those pins. New identities also
  admit exact published v1.2.7. Declarations are not proof of actual world migration.
- Bootstrap refresh requires checking enabled and acquires matching runtime/source.
  Pack updates still require explicit consent. Ordinary offline Play requires a
  completed, verified installation. The unreleased **Launch anyway** option allows
  client payload edits/removals after a separate warning for that launch only;
  it does not grant update admission or bypass pending/recovery/launcher checks.
  Stable/testing use separate fixed channels.
- Historical v1.1 two-file maintenance is not bootstrap migration. There is no
  general in-place bootstrap migration script; preserve the old instance and use
  separate fresh onboarding where needed.
- Server updates are manual, stopped-writer operations gated by coherent backup.
  No EULA acceptance, automatic restart, automatic rollback or world migration.

## Content and limits

Streams Reflowing 2.17.5 was published in v1.2.2, not a private staged proposal.
No automatic reflow/carving commands run and existing terrain is not regenerated.
Initial world loading can pause at 0% and new generation can take longer.
Full-pack Create/Sable/C2ME compatibility remains unverified.
Upstream nice.john's project is
[Streams Reflowing](https://modrinth.com/mod/streams-reflowing),
project `oLS8HdJ1`, version `9Phpmmh2`; it is All Rights Reserved with stated
modpack-inclusion permission, not covered by local MIT. Only URL/hash references ship.

Zombie Awareness and the custom meteorite helper were removed in v1.2; ordinary
AE2 meteorites apply to new terrain only. CTOV/Villages integration is unchanged;
bounded village protection is not universal frontier/unloaded protection.
CoroUtil remains required by What Are They Up To. See the factual
[changelog](../../CHANGELOG.md) for tuning/dependency history and
[pack fixes](../players/pack-fixes.md) for JEI/coconut behavior.

Synthetic/loopback and packaging checks do not certify gameplay, rendering,
multiplayer, continuing worlds, real OS crashes, coherent live-world backup/restore,
Sensor Lamp compatibility or universal updater reliability. Full official-payload
preview and manual acceptance remain explicitly unperformed unless separately
recorded. Testing scope follows the changed behavior, not a mandatory replay of
all unchanged Minecraft/mod features. Maintainers record the selected scope in
`release/ACCEPTANCE.md` in the repository; that maintainer checklist is not shipped
in player bundles.
Portable automated checks are local-only by owner choice; no hosted CI is shipped.
No documentation authorizes a live operation.
