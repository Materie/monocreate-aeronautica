# 1.3.0 — Gameplay and quality of life

## Added

- **Linear Bearing** and **Linear Bearings Fix** add new Create components.
- **ClientSort** provides inventory sorting and bulk transfers.
- Lowered repair costs and added nugget repairs where applicable.
- **AE2 Utility** improves JEI interactions with AE2.
- **Red & White Hat** can be crafted from leather and worn in the cosmetic
  head slot to block heatstroke without replacing your helmet.

## Fixed

- Fill missing **Seamless Ores** crushing and smelting recipes while preserving
  existing processing routes.

## Changed

- Supported tool repairs and item renaming have **no net XP cost**: one level
  is required, then refunded after pickup.
- Reduce mechanical cobblestone-generator output to **0.03 blocks per second
  per RPM**, also affecting stone, basalt, limestone and scoria.
- Update **Distant Horizons** from 3.4.0 to **3.5.0** on client and server.

## Updating

**Update both client and server, then fully restart.** Server administrators
should use the matching new Server-Setup tools and make the normal coherent
stopped-server backup before updating. Personal scripts and unrelated settings
remain preserved; occupied or edited managed scripts require review.

See [pack fixes](docs/players/pack-fixes.md) for repair costs, processing details
and the [known server-join issue and restart workaround](docs/players/pack-fixes.md#joining-a-server).
