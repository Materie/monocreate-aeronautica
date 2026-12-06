# Supported update routes

Original Materie/AI-assisted release guidance, 2026-12-06; MIT for this document.

The public **v1.1** delivery selects immutable target **test-2026.12.06-rc3**
and NeoForge 21.1.266. The updater's installed identity remains rc3, not 1.1.
Seven component metadata patches broaden exact-265 requirements to
[21.1.265,21.1.266] with unchanged parent gameplay classes/resources.
The updater/source/policy and official dependencies are unchanged from rc2.

| Starting state | Route / evidence boundary |
| --- | --- |
| Fresh | Declared; actual normal-Prism rc1 import/install and rc3 dedicated fresh setup passed. Stable-channel wrapper is packaging/loopback checked, not a new full-game import trial. |
| Exact rc1 | Direct rc1-to-rc3 declared/offline checked. Actual client/server trials used rc1-to-rc2-to-rc3; no pristine direct rc1-to-rc3 full-game claim. rc1 stable entry requires explicit reviewed companion/source refresh before 265-to-266. |
| Exact rc2 | Direct rc2-to-rc3 declared and actually exercised on client/server. No additional entry refresh needed. |
| Exact rc3 | Same-target supported; actual stopped dedicated same-target update/backup/restart and next-launch client recognition passed. |
| Other versions, reverse/downgrade or undeclared skips | Not supported by this release; refuse rather than edit receipts or invent predecessors. |

Both predecessor descriptors are hash-bound in the envelope, not accepted by name
alone. rc2 was a known-failing game candidate before its component declarations
were repaired; it is retained history, not a recommended playable release.

Use the CLIENT/SERVER section of MAINTENANCE.txt for incompatible entry maintenance.
Never disable dependency checks, edit installed JARs or rewrite installation receipts.
Review and consent to old-filename retirements and new managed files.
Testing entries retain their testing channel; promotion does not rewrite them.
Private-world retention/reset/transition requires a separate decision and maintenance
window, not this release or an automatic world copy.
