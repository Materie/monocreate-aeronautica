# Original Materie/AI-assisted work, 2026-12-06; MIT. See LICENSE.
[CmdletBinding()]
param(
    [Parameter(Mandatory=$true)][ValidateSet('Client','Server')][string]$Role,
    [Parameter(Mandatory=$true)][string]$EntryDirectory,
    [switch]$Stopped
)
$ErrorActionPreference = 'Stop'
if (-not $Stopped) { throw 'Stop the game/server, companion and maintenance tools, then confirm with -Stopped.' }
$entry = Get-Item -LiteralPath $EntryDirectory
if (-not $entry.PSIsContainer) { throw 'EntryDirectory must be an existing directory.' }
for ($p = $entry; $null -ne $p; $p = $p.Parent) {
    if ($p.Attributes -band [IO.FileAttributes]::ReparsePoint) { throw 'Linked entry paths are not supported.' }
}
$manifest = Get-Content -LiteralPath (Join-Path $PSScriptRoot 'REFRESH-HASHES.json') -Raw | ConvertFrom-Json
$jarName = if ($Role -eq 'Client') { 'companion.jar' } else { 'updater.jar' }
if ($Role -eq 'Server' -and -not (Test-Path -LiteralPath (Join-Path $entry.FullName 'update-server.cmd') -PathType Leaf)) {
    throw 'Choose the separate server admin entry containing update-server.cmd.'
}
$names = @($jarName, 'updater-source.zip')
$inputs = @('updater.jar', 'updater-source.zip')
$old = @()
$new = @()
for ($i = 0; $i -lt 2; $i++) {
    $source = Get-Item -LiteralPath (Join-Path $PSScriptRoot $inputs[$i])
    $dest = Get-Item -LiteralPath (Join-Path $entry.FullName $names[$i])
    if ($source.PSIsContainer -or $dest.PSIsContainer -or
        ($source.Attributes -band [IO.FileAttributes]::ReparsePoint) -or
        ($dest.Attributes -band [IO.FileAttributes]::ReparsePoint)) { throw 'Linked/non-file input refused.' }
    $expected = $manifest.replacement.($inputs[$i])
    if ((Get-FileHash -LiteralPath $source.FullName -Algorithm SHA256).Hash.ToLowerInvariant() -ne $expected) {
        throw 'Replacement hash mismatch. Re-download and verify the exact release package.'
    }
    $actual = (Get-FileHash -LiteralPath $dest.FullName -Algorithm SHA256).Hash.ToLowerInvariant()
    $old += ($actual -eq $manifest.previous.($inputs[$i]))
    $new += ($actual -eq $expected)
}
if ($new[0] -and $new[1]) { Write-Output 'Entry already refreshed; no changes.'; return }
if (-not ($old[0] -and $old[1])) { throw 'Unknown, modified or mixed entry pair; no files changed.' }
$backup = Join-Path $entry.FullName ('entry-refresh-backup-' + [Guid]::NewGuid().ToString('N'))
[IO.Directory]::CreateDirectory($backup) | Out-Null
Write-Output "Keep this original-entry backup: $backup"
for ($i = 0; $i -lt 2; $i++) {
    [IO.File]::Copy((Join-Path $entry.FullName $names[$i]), (Join-Path $backup $names[$i]), $false)
    if ((Get-FileHash -LiteralPath (Join-Path $backup $names[$i]) -Algorithm SHA256).Hash.ToLowerInvariant() -ne $manifest.previous.($inputs[$i])) {
        throw 'Backup verification failed; no replacement attempted.'
    }
}
try {
    for ($i = 0; $i -lt 2; $i++) {
        # Recheck immediately before each write; owner must keep all writers stopped.
        $dest = Join-Path $entry.FullName $names[$i]
        if ((Get-FileHash -LiteralPath $dest -Algorithm SHA256).Hash.ToLowerInvariant() -ne $manifest.previous.($inputs[$i])) {
            throw 'Entry changed during refresh.'
        }
        [IO.File]::Copy((Join-Path $PSScriptRoot $inputs[$i]), $dest, $true)
        if ((Get-FileHash -LiteralPath $dest -Algorithm SHA256).Hash.ToLowerInvariant() -ne $manifest.replacement.($inputs[$i])) {
            throw 'Installed replacement hash mismatch.'
        }
    }
} catch {
    throw "Refresh incomplete. Keep processes stopped; restore BOTH original files from $backup before retrying. $($_.Exception.Message)"
}
Write-Output 'Entry refreshed. Hooks/settings/receipts/worlds unchanged. Now use the normal updater.'
