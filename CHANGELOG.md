# Changelog

User-facing changes are collected here. Unreleased changes are not part of a
published version. See [the release workflow](RELEASING.md) for preparing notes.

<!-- Original Materie/AI-assisted summaries, 2026-12-07; scoped MIT.
Historical summaries reference this repository's tagged release notes.
Upstream dependency licenses are unchanged. -->

## Unreleased

## [1.3.0] — 2026-12-30

### Added

- **Linear Bearing** and **Linear Bearings Fix** add new Create components.
- **ClientSort** provides inventory sorting and bulk transfers.
- Lowered repair costs and added nugget repairs where applicable.
- **AE2 Utility** improves JEI interactions with AE2.
- **Red & White Hat** can be crafted from leather and worn in the cosmetic
  head slot to block heatstroke without replacing your helmet.

### Fixed

- Fill missing **Seamless Ores** crushing and smelting recipes while preserving
  existing processing routes.

### Changed

- Supported tool repairs and item renaming have **no net XP cost**: one level
  is required, then refunded after pickup.
- Reduce mechanical cobblestone-generator output to **0.03 blocks per second
  per RPM**, also affecting stone, basalt, limestone and scoria.
- Update **Distant Horizons** from 3.4.0 to **3.5.0** on client and server.

Update both client and server together, then fully restart.
See the [known server-join issue and restart workaround](docs/players/pack-fixes.md#joining-a-server).

## [1.2.9] — 2026-12-27 — Client startup hotfix

### Fixed

- Disable MezzConfig GUI's native-config discovery to prevent a client startup
  crash. JEI's in-game configuration remains available.
- Apply the workaround to pack defaults and saved GUI preferences while
  preserving unrelated settings. No mod upgrades or server patch are required.

## [1.2.8] — 2026-12-27 — Client quality of life

### Added

- Client-only [Xaero's Minimap](https://modrinth.com/mod/xaeros-minimap)
  26.6.0 and [Xaero's World Map](https://modrinth.com/mod/xaeros-world-map)
  1.47.0 by xaero96, sourced from Modrinth.
- MezzConfig GUI 0.5.5 (beta), compatible with the existing MezzConfig 0.6.11,
  for in-game JEI configuration.

### Fixed

- Disable Distant Horizons' startup update checker and silent updates through
  client settings policy, preserving other DH settings. Mod versions remain
  managed by the pack. No dedicated-server patch is needed for these changes.

DH remains at 3.4.0 on both sides; defer the available 3.5.0 upgrade to a
coordinated server patch. AE2 Utility 1.8.1 requires both client and server and
is also deferred.

### Changed

- Clients with locally changed or removed pack files can explicitly choose
  **Launch anyway** after a warning. This does not repair files, accept an update,
  or bypass interrupted-update, recovery, launcher or receipt checks.

## [1.2.7] — 2026-12-08 — Clearer patcher feedback

### Fixed

- Show a discovered release immediately while compatibility and release-file
  verification continue, instead of showing only a generic update check.
- Keep the target version visible while installing an accepted update.
- Use matching short release IDs in the installed and available version cards.

Mods, recipes, settings and server payloads are unchanged from 1.2.6.

## [1.2.6] — 2026-12-08 — Copper Pot JEI label

### Fixed

- Label Miner's Delight's JEI cooking tab "Copper Pot Cooking" instead of
  displaying an untranslated key. Client-only; no server upgrade is needed.

## [1.2.5] — 2026-12-08 — JEI cleanup hotfix

### Fixed

- Fix JEI cleanup failing to hide duplicate crafting and crushing entries in
  1.2.4. This correction affects the client display script only; the coconut-milk
  recipe fix is unchanged.

## [1.2.4] — 2026-12-07 — Recipe fixes and cleaner JEI

### Added

- KubeJS support and its required dependencies on client and server for pack
  customization; JEI cleanup remains client-only.

### Changed

- Reduce duplicate JEI crafting and crushing entries, especially from Create: Food,
  while keeping the simpler crafting entries and distinct automation routes visible.
  Recipes themselves remain available and unchanged.

### Fixed

- Fix Create pressing two Crabber's Delight coconuts into 500 mB of coconut milk
  directly, without glass bottles or an additional food mod.

## [1.2.3] — Client installer rename fix

### Fixed

- Fix completed instances appearing uninstalled after their folder is renamed,
  moved or copied.
- Show a verification error instead of "Not installed" when installation state
  cannot be verified.

Mods, settings and server files are unchanged from 1.2.2; no server update is needed.

## [1.2.2] — Streams Reflowing

### Added

- Streams Reflowing 2.17.5 on client and server.

No automatic reflow commands or existing-world migration are performed.

## [1.2.1] — Fresh Prism setup correction

### Fixed

- Detect installed Java 21 before starting the client installer.
- Refresh the matching installer companion and source before checking pack-policy
  compatibility.

Gameplay content is unchanged from 1.2. Existing imports do not acquire the new
launch hooks automatically; see this version's release instructions.

## [1.2] — Pack tuning

### Added

- Dio's Pressure Plates and its required library.
- Client-side glow-only Seamless Glowing Ores support with Fusion.
- BetterF3 defaults for clients without an existing configuration.

### Changed

- Update VeinMiner and its enchantment addon to 2.14.1, and Distant Horizons to 3.4.0.
- Disable VeinMiner metrics.
- Use Java 21, ZGC and an 8 GiB maximum heap for fresh Prism imports, preserving
  existing users' Java and memory choices.

### Removed

- Zombie Awareness.
- The custom meteorite helper, restoring ordinary AE2 meteorite placement in new
  terrain without regenerating existing worlds.

Existing 1.1 installations require the entry-refresh procedure described in the
1.2 release instructions.

## [1.1] — Stable delivery

- Initial stable delivery with Prism client setup and consent-based updates.
- Manually initiated server setup and updates with backup and recovery safeguards.

The public 1.1 release selects the tested rc3 target, so its installer identity
continues to display rc3.

[1.2.5]: https://github.com/Materie/monocreate-aeronautica/releases/tag/v1.2.5
[1.2.6]: https://github.com/Materie/monocreate-aeronautica/releases/tag/v1.2.6
[1.2.7]: https://github.com/Materie/monocreate-aeronautica/releases/tag/v1.2.7
[1.2.4]: https://github.com/Materie/monocreate-aeronautica/releases/tag/v1.2.4
[1.2.3]: https://github.com/Materie/monocreate-aeronautica/releases/tag/v1.2.3
[1.2.2]: https://github.com/Materie/monocreate-aeronautica/releases/tag/v1.2.2
[1.2.1]: https://github.com/Materie/monocreate-aeronautica/releases/tag/v1.2.1
[1.2]: https://github.com/Materie/monocreate-aeronautica/releases/tag/v1.2
[1.1]: https://github.com/Materie/monocreate-aeronautica/releases/tag/v1.1
