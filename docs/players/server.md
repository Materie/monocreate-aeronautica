# Server setup and updates

Original Materie/AI-assisted guidance, 2026; scoped MIT.

Download `Server-Setup.zip` from the
[published release](https://github.com/Materie/monocreate-aeronautica/releases/latest).
Extract to a new admin-tool directory **outside the server folder**. Use the
matched updater/source pair and notices, not a lone JAR.

1. Install suitable Java 21 and run `update-server.cmd --help` in that directory.
2. For fresh setup, select an existing empty new server directory and explicitly
   choose JVM/memory settings. Existing worlds or unknown installations refuse;
   this is not an import/adoption procedure.
3. For a managed update, stop the server and **all writers**. Select the verified
   managed server and an external private workspace and backup destination.
4. Review the exact target, server/configured-world paths, additional external
   world/dimension roots, launch inputs, affected files and backup plan. Confirm
   `PATHS`, `STOPPED`, then `INSTALL` or `UPDATE` only if correct. Blank input cancels.
5. Keep the server stopped during installation. On success, verify identity,
   required settings, Java/memory choices and EULA, then start it manually.

Every managed update, even the same target, requires a verified coherent backup
of the server plus confirmed external roots before mutation. Identify mod-specific
external roots yourself. The configured world must use a supported relative path
inside the server root; unsupported external configured worlds refuse.
Capacity checks do not reserve space. The updater never accepts the EULA,
stops/starts/restarts the server, migrates worlds or automatically restores files.

For commands, exact selection, platform restrictions and recovery acknowledgements,
use the canonical [server entry contract](https://github.com/Materie/monocreate-aeronautica/blob/main/updater/SERVER-ENTRY.md)
(also `SERVER-ENTRY.md` in the setup bundle and matching updater source).
`--status "<server directory>"` is read-only/offline; `--recover` acknowledges
verified recovery with fresh consent and **does not restore files**.
On failure keep everything stopped and follow [recovery guidance](recovery.md).
Incomplete/failed copies are not restore-ready. Never replay a historical lease.

## Older installations

The v1.1 exact-pair [entry refresh](entry-refresh.md) remains supported at its
original v1.2 release location. Do not apply that hash-pinned script to newer tools.
The 1.2.4 managed-script transition requires refreshed external admin tools:
older tools may refuse the exact KubeJS paths. Use the matching new tool bundle;
do not bypass checks or delete receipts. Releases 1.2.5–1.2.7 do not require a
gameplay server upgrade; see the [changelog](../../CHANGELOG.md).

No automatic world regeneration is performed. New terrain uses ordinary AE2
meteorites, without the removed helper's protected centre/introductory meteor.
See [settings and content guarantees](../reference/guarantees.md).
Actual dedicated runtime, continuing-world migration and full restore acceptance
remain separate from automated packaging/synthetic checks.
