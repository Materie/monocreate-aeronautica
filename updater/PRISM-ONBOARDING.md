# Prism onboarding and transport

Original Materie/AI-assisted work, 2026-12-05; MIT within this updater.
No copied Prism implementation, metadata, artwork or account/global settings.
This document describes implementation, not hosted or game acceptance.

## Current and retained entries

Complete releases use the corrected original entry bootstrap described in
BOOTSTRAP.md, Java 21 and NeoForge 21.1.266. It discovers Java before invoking the
companion and preserves existing instance choices. The older generator's direct
Java hooks described below remain a retained compatibility path, not the normal
fresh-setup workflow. New complete setup bundles come from the full repository's
`release/assemble.py`.

### Retained direct-hook contract

`PrismOnboarding` is the executable manifest main. `pre-load` opens the companion;
`pre-launch` is a quiet, offline read-only shared-state/platform guard.
`maintenance-child <request>` uses the same trusted backend and preparation.
Other arguments retain the old explicit PracticalUpdate CLI, not a new launch path.
All companion modes require Prism's INST_DIR/INST_JAVA and a supported Prism ancestor.
Both exact instance-local commands and the measured Windows executable are checked.
No executable path, source endpoint, adapter or class is selected by a target/request.

The generated ConfigVersion=1.3 INI quotes both commands. They use the selected
`$INST_JAVA` and `$INST_DIR/.minecraft/.mca/entry/companion.jar` with quoted paths.
The package pins Minecraft 1.21.1 / NeoForge 21.1.265 and disables automatic MC
changes. It embeds no Java path, memory/JVM choices or global settings.
An already-suitable Java 21 selection is a prerequisite: Pre-Load runs before
Prism's later Java validation/download logic. Select it through normal instance
settings if the inherited runtime is unsuitable. Neither hook may be disabled
to bypass a refusal. The supported `.minecraft` layout is explicit; ambiguous
or moved installs refuse rather than silently adopting someone else's files.

Successful UI continuation is re-observed before returning zero. Closing/failure
returns nonzero; no second Prism invocation/relaunch. The post-metadata hook
requires an accepted Prism receipt and verifies the installed platform after
Prism's in-memory metadata writes. A missing/changed hook refuses before mutation.

Unreleased: explicit **Launch anyway** warning consent can cross these two hooks
using `.mca/companion/local-launch.mca`. It binds the observed local files/receipt/
root and the Prism process ID/start time, expires within 15 minutes, is cleared at
every new Pre-Load and consumed at Pre-Launch. Both gates recheck eligibility and
platform. It is not a persistent bypass or completion/update receipt. Modified
payloads remain unverified; no marker or installed payload is repaired or adopted.

Preparation determines empty/complete state and the exact declared predecessor,
stages verified target-local graph/tool/policy/source/notice bytes, builds the
bounded platform plan, then composes PackwizAdapter with the shared policy/state
backend. Stock packwiz alone installs payloads; no parallel payload copier.
The versioned child re-prepares the same plan and verifies its acceptance binding.
The entire child/installer tree has the existing bounded maintenance timeout.
Ordinary Play/disabled checking performs no transport, policy or tool acquisition.

## Fixed transport contract

Fixed repository: `https://github.com/Materie/monocreate-aeronautica`.
Endpoint configuration does not itself authorize publication or prove availability.
The stable discovery asset is `releases/latest/download/channel.mca`:

```
MCA-CHANNEL-1
pack=monocreate-aeronautica
channel=stable
release=<exact-lowercase-tag>
envelope-sha256=<64-lowercase-hex>
```

The exact tag has one `release-files.zip` release asset containing envelope.mca,
target.mca and the target-declared release-local files at their relative paths.
This avoids inventing nested GitHub release-asset URLs. The channel's HTTPS
repository origin is the trust anchor, not a cryptographic author signature.
The core pins envelope, descriptor and EACH asset; the ZIP container itself is
not an accepted-target identity. No rediscovery occurs during accepted handoff.
Never replace bytes for an existing release identity/tag.

The setup generator's `--channel stable|testing` writes the bounded local record
`.minecraft/.mca/entry/channel.mca` (`MCA-ENTRY-CHANNEL-1`, `channel=stable` or
`testing`). No user/target-supplied URL is accepted. The testing preset reads only
this same repository's `releases/download/testing-channel/channel.mca`, whose
channel field must be `testing`, never the normal promoted latest. Existing hosted
state is not permission to change either pointer. Both feeds resolve into the SAME immutable target identity, which
does not include channel. Hosted candidate preparation must preserve that identity through promotion.
Testing-feed changes may offer a second immutable target for same-instance update acceptance without
changing normal latest. Promotion/setup-channel selection is separately reviewed.

ZIP member aliases/traversal/devices/directories, missing documents, oversized
bundles/members and excessive expansion are refused; extraction is not used.
Only declared verified bytes are staged. Maximum compressed bundle/individual
asset 512 MiB, expanded ZIP 2 GiB, 4098 members; metadata 256 KiB.
Production permits HTTPS only, four redirects, 30-second connection/read bounds,
a five-minute body deadline and byte limits. No cookies, credentials or auth
headers are added. Release redirects stay within this repository or GitHub's
release CDNs. Official locators use explicit Modrinth/NeoForge/GitHub/CurseForge
origins; cross-service redirects are refused except known service-to-CDN routes.
New hosts need a reviewed transport change, not an arbitrary target allowlist.

Exact `curseforge:project:file` payloads use CurseForge's website download route
`https://www.curseforge.com/api/v1/mods/<project>/files/<file>/download`, following
only its forgecdn redirects. Result bytes must match the descriptor's independent
SHA-256/size. This route and ALL real network/redirect availability remain hosted candidate
acceptance, not proven by offline fixtures. No API key/account access is used.
Stock packwiz retains its own official resolution/install behavior.

Read-only caches live in the same instance's `.mca-cache/`, OUTSIDE `.minecraft`,
in fresh per-process directories. They may contain private logs/download traces
and official dependencies: NEVER export them. Failed partials are not selected
as tools. No automatic cache cleanup, rollback or existing-world adoption.

## Packaging, source and recovery

The retained historical `prism_onboarding.py` runs from the inspected source export.
It is not the normal complete-release builder. It needs Python 3,
a local JDK 21, and the exact separately supplied unchanged tool/notice bundle:

```
python prism_onboarding.py --tool-bundle bundled-tools.zip --tools-sha256 <hash> --jdk <JDK> --output <NEW-stage> --channel stable
```

The supplied provenance/inspection manifest binds that bundle's hash. Bootstrap
0.0.3 and installer 0.5.14 have hardcoded measured hashes; scoped dependency
notices and matched readable MPL public-suffix source accompany them. They are
bundled for setup/maintenance; accepted target preparation still independently
verifies its own pinned tools, rather than trusting a bundled filename.
Source ZIP, generator, build instructions, scoped license and exact-member
inspection accompany staged output. No planning tree or existing instance is
copied. Source export/double build and onboarding double generation must match.
No packaging output is automatically published.

For failure: stop Minecraft/companions/updaters, retain pending/active markers,
logs and backups, and follow MAINTENANCE.txt / INSTALL-STATE.md /
TOOL-MAINTENANCE.md / PRISM-PLATFORM.md. Restore only exact named affected
preimages; external mmc-pack.json restoration also requires Prism closed.
Do not replace personal Java/memory/JVM configuration from a backup reference.
No automatic rollback or generic full-world restore is claimed.

Actual GUI import, every-launch behavior, online delivery and gameplay/solo
remain hosted/client acceptance; fixtures/archive inspection do not establish them.

Settings ownership: see TUNING.md and CONFIG-POLICY.md. Operator entry refresh:
[exact-pair procedure](https://github.com/Materie/monocreate-aeronautica/blob/main/docs/players/entry-refresh.md).

Corrected fresh entry: BOOTSTRAP.md supersedes the old explicit-Java/hook assumption. Legacy direct hooks remain supported.
