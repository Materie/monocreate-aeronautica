# MonoCreate Aeronautica 1.2

Original Materie/AI-assisted release guidance, 2026-12-06; MIT for this document.
Publisher/support: Materie, contact@materie.dev.

CTOV and the Villages integration are unchanged. This release removes Zombie
Awareness and MonoCreate Meteorites. New terrain uses ordinary AE2 meteorite
placement: no protected centre or guaranteed introductory meteor. Existing
terrain/worlds are not regenerated; obsolete helper configuration is left alone.
CoroUtil remains required by What Are They Up To.

Adds Dio's Pressure Plates 1.0.1 and Dio's Lib 9.7.38 (compatible beta).
Updates VeinMiner and its enchantment addon to 2.14.1 and Distant Horizons to
3.4.0. VeinMiner metrics are disabled; unrelated settings and enchantment gates
are preserved.

Clients add Fusion 1.3.17 and Seamless Glowing Ores 9.1.0, glow-only, matching
retained Seamless Ores 5.1.0. Fresh clients enable the glow pack. Existing users
can enable it in Resource Packs; their selection is not reset. BetterF3's pack
layout is seeded only when its config is absent.

Fresh Prism imports use Java 21, ZGC and an 8192 MiB maximum / 1024 MiB minimum
heap. Select an installed Java 21 in Prism before first launch. Existing instance
Java arguments and memory choices are preserved, not automatically upgraded.

## Existing v1.1 installations

Refresh the launch/admin entry BEFORE updating; see ENTRY-REFRESH.md and the
Entry-Refresh.zip package. Old entries safely refuse the new tuning policy.
Do not disable checks, replace receipts, clear pending state, or extract a fresh
setup over an existing installation. The exact internal rc3 predecessor used by
v1.1 is supported; other older targets must first complete their supported route.
The normal updater retains its affected-file backups and stopped-server coherent
backup requirements. Entry refresh is a separate manual maintenance step.

## Validation boundary

Packaging, matching-source rebuild, role graphs, settings-policy preservation,
entry-refresh fixtures and updater discovery are checked offline. The earlier
v1.1 client/server acceptance remains evidence for unchanged behavior, not proof
of this release's new integrations. Owner local launch and singleplayer acceptance
is pending at preparation time. No new dedicated-server runtime trial, exhaustive
gameplay certification, actual full-world restore or live-world migration is claimed.
In particular DH/rendering, pressure plates, VeinMiner gameplay and new-terrain AE2
generation are not certified merely by a successful launch.

Dependencies use unchanged official downloads, not bundled dependency JARs or
textures. Existing scoped notices and matching component/tool sources remain.
Sensor Lamp's separate review is unchanged. MIT covers original pack work only.
