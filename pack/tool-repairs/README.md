# Tool repairs and refunded-XP renaming

Included in both role graphs from version 1.3.0.
Original Materie/AI-assisted work, 2026-12-27/28; MIT under
[the pack customization license](../jei-cleanup/LICENSE).

## Balance

| Tool | Durability per existing whole repair material | Matching nuggets for nominal full repair |
| --- | --- | --- |
| Pickaxe | 50% | 18 |
| Axe | 50% | 18 |
| Sword | 50% | 14 |
| Paxel | One third | 27 |
| Shovel | 100% | 5 |
| Hoe | 100% | 9 |

Nugget rates are 1/N of maximum durability per nugget, not universally one ninth
of the whole-material rate. Shovels and swords deliberately receive better
nugget efficiency. A shovel's nominal five-nugget bill saves 44.4% against one
ingot; a sword's fourteen saves 22.2% against two. Ironworks paxels cost four
materials to craft and nominally three to repair (25% saving).

Integer durability rounds **down once per operation**, losing less than one
point. This avoids a large per-nugget rounding discount on low-durability gold
tools. Only enough inputs to repair the current damage are consumed, limited
to the right-slot count; a stack of N materials always restores full durability.
Repeated one-at-a-time repairs can lose more fractional points than a single
batch. With externally reduced maximum durability, a stack restoring less than
one point is refused without consuming anything. No fractional state, persistent
marker, new item, conversion or crafting recipe is introduced.

Explicitly covered: vanilla wooden/stone/iron/golden/diamond/netherite tools;
Ironworks copper/brass/bronze/steel tools and its eight paxels; Deeper and Darker
resonarium/warden tools. The script does not classify by suffix, generic mining
tags or item abilities: Ironworks hammers and paxels overlap vanilla tool tags,
and hammers are not part of this change.

Nuggets accepted: vanilla iron/gold, Create copper/brass, Ironworks bronze/steel.
The matching ingot must exist and pass the tool's original repair predicate.
Wrong-metal nuggets are rejected. Diamond/netherite/wood/stone and the two
Deeper and Darker tiers receive only their existing whole-material repairs.
There are **no diamond fragments** or added nugget items.

Covered material repairs, rename-only operations on any item, name clearing and
repair-plus-rename require a **one-level deposit**, refunded immediately after
successful output pickup on the server. The **net XP cost is zero** regardless
of material count or existing prior-work penalty. Survival players must have
at least one level to take the output; the anvil still displays a one-level
cost. Previewing, canceling or closing a menu does not grant XP. Creative players
are not charged and receive no refund. Existing XP-bar progress is preserved.

The script preserves enchantments, existing prior-work data and other item
components; covered operations do not increase the prior-work penalty. It does
not reset that data to discount subsequent enchantment operations. Unchanged
names/undamaged tools do not create custom outputs. Item-to-item repairs,
enchanted-book application/merging, armor repairs and unlisted tools retain the
pack's existing behavior. Ordinary anvil breakage remains unchanged.

## Runtime integration

Canonical script: `monocreate_tool_repairs.js`. Generated installed path in
**both roles**: `kubejs/startup_scripts/monocreate_tool_repairs.js`.

Startup scope gives both physical sides the same anvil event logic without
depending on an integrated server's server-script lifecycle. It defers all
item/registry lookups until an event occurs. Changing it requires a full game
and server restart, not `/reload`. A server/datapack reload does not register
another listener.

Refund tracking requires a native `ServerPlayer` and an `AnvilMenu`. Do not
call `player.level()` here: pinned KubeJS maps `level` to an object property,
shadowing the vanilla method. Client previews still receive the same repair
results, but cannot create charge/refund tickets or grant XP.

Pinned KubeJS exposes `NativeEvents.onEvent(priority, eventClass, callback)` in
startup bindings. Its native listener skips canceled events. The script uses
LOWEST priority after Fixed Anvil Repair Cost 4.0's NORMAL event handler.
Inspection of the **pinned** 4.0 NeoForge artifact found no anvil mixin; newer
upstream branches differ. Thus no dependency/config changes or global disabling
of existing repair behavior are necessary.

NeoForge 21.1.266's `CommonHooks.onAnvilChange` accepts the custom output,
material consumption and cost and skips vanilla result calculation. Minecraft
1.21.1 `AnvilMenu.mayPickup` additionally requires a positive cost, even in
creative. The one-level deposit preserves this check rather than changing
output eligibility.

Pinned NeoForge's `AnvilRepairEvent` fires inside `AnvilMenu.onTake` **after**
the level deduction and **before** inputs/cost are cleared. A second LOWEST
listener refunds one level on the server only for a matching covered preview.
Weak menu-keyed tickets contain copies of the inputs/output; a new preview
invalidates the previous ticket. An additional LOWEST XP-level-change observer
records the expected one-level debit before it is applied, including canceled
events so cancellation clears any stale receipt. This uses the event bus directly
with `receiveCanceled=true`, unlike the native wrapper's false setting. Success
must observe the actual one-level decrease; canceled/modified deductions are
not refunded. A successful pickup consumes its ticket/receipt before validating
cost and stacks, preventing duplicate refunds. A nonempty transferred
output must match its expected item/components and not exceed its expected
count; shift-click may pass an already emptied output stack, so matching input
snapshots and menu cost identify that case. Other anvil operations are not
refunded. No item markers, persisted tickets, timers or global XP rules are used.
The refund itself also respects other mods' XP hooks; it does not force-write
player XP fields if another mod vetoes or changes the refund.

## Validation and delivery boundary

Run from the repository root:

```text
node pack/tool-repairs/tests/repair.cjs
```

`tests/RhinoRepairTest.java` runs the same fixture with pinned Rhino and Java
event/stack/component-shaped objects, including Java String `isBlank()`, native
Consumers, immutable Java List snapshots and WeakHashMap menu tracking.
These tests do not launch Minecraft or prove actual menu synchronization.
The Rhino fixture explicitly models KubeJS's mapped `level` property as well
as Java methods; both engines check wooden-hoe insertion, rename/repair and
server-only refunds with that mapping.
Actual client/server menu and XP synchronization are separate gameplay checks.
See the [acceptance record](../../release/ACCEPTANCE.md) for the performed scope
and unperformed cases, including dedicated refunds and transfer behavior.

`release/pack_source.py` generates both role copies; `release/gameplay_scripts.py`
binds the reviewed bytes and scoped source export. Both indexes and payload
manifests include the startup script. The matching rebuilt updater admits only
this exact startup path, preserving personal scripts and occupied-file refusal.
These packaging checks do not constitute gameplay acceptance or publication.
