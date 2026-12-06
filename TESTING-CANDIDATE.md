# Testing candidate — test-2026.12.06-rc1

Original Materie/AI-assisted release guidance, 2026-12-06; scoped MIT.
Publisher/support: Materie, contact@materie.dev. Branding approved by publisher.
This candidate is NOT promoted or gameplay-accepted. Hosting remains subject to
specific approval; URLs below are proposed main destinations, not availability claims.

## Discovery and identity

Main project: https://github.com/Materie/monocreate-aeronautica
Candidate tag: test-2026.12.06-rc1; publish only as prerelease, make_latest=false.
Testing discovery: https://github.com/Materie/monocreate-aeronautica/releases/download/testing-channel/channel.mca
The separate testing-channel prerelease contains ONLY the reviewed discovery record.
It pins the candidate tag and envelope SHA-256; subsequent reads stay at that tag.
Do not use moving branch files. Never replace candidate assets in place.
The packaged entry/channel.mca selects testing, NOT normal latest.

Future promotion must preserve this candidate tag, envelope/descriptor and payload
bytes, after acceptance and separate approval. Stable discovery may then be added
as channel.mca on the promoted candidate release (channel=stable, same identity).
Marking that release accepted/latest is separate approval, not part of testing.
The testing pointer may move only through a separately reviewed candidate approval;
already accepted operations retain their exact target. GitHub tags/assets are not
write-protected; stored hashes detect drift but are not a signing infrastructure.

## Clean-download acceptance (not execution permission)

19: use the exact Prism-Setup-Testing.zip; new named instance in EXISTING normal
Prism 12.0.0, existing accounts handled by Prism only, already suitable Java 21.
Use a fresh empty per-instance cache, no private cache map or copied installed mods.
Verify the downloaded files against SHA256SUMS before import. Confirm both hooks,
fresh Install/consent/completion, checking choices/offline Play and solo settings/
resources; then approved same-instance update/loader/failure tests. No existing
instance/world/global setting changes or account-file access.

20: use Server-Setup-Testing.zip outside a new empty approved server directory;
select --channel testing explicitly, external private workspace/backup destination
and explicit JVM arguments. --help is offline. EULA acceptance/start/join and actual
stopped-server backup/update/recovery require separate runtime approval.

Both roles must resolve test-2026.12.06-rc1 and the envelope/descriptor hashes in the
approval record. Download official dependencies only through declared routes.
Required denied/missing/restricted files block Install: preserve named error/logs,
do not rehost, bypass hashes, substitute versions or report partial completion.
Obtain an authorized route or rebuild/reinspect/reapprove a new candidate.
Verify all component source/notice URLs, redirects, bytes and tools after hosting.
No current network availability or final runtime acceptance is claimed.

Only empty and same-target starts are declared by this first candidate. Synthetic
historical jumps are not public supported predecessors. Future public update targets
must declare the exact accepted baseline and pass affected acceptance.
