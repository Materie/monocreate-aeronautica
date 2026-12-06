# Original Materie/AI-assisted work, 2026-12-06; MIT, see LICENSE.
# Detect installed Java only. No account/global-settings access or Java installation.
param([ValidateSet('pre-load','pre-launch')][string]$Phase = 'pre-load')
$ErrorActionPreference = 'Stop'

function Test-McaJava([string]$Candidate) {
    if (-not $Candidate -or -not (Test-Path -LiteralPath $Candidate -PathType Leaf)) { return $false }
    if ([IO.Path]::GetFileName($Candidate) -ine 'java.exe') { return $false }
    $p = New-Object Diagnostics.Process
    $p.StartInfo = New-Object Diagnostics.ProcessStartInfo
    $p.StartInfo.FileName = $Candidate
    $p.StartInfo.Arguments = '-XshowSettings:properties -version'
    $p.StartInfo.UseShellExecute = $false
    $p.StartInfo.CreateNoWindow = $true
    $p.StartInfo.RedirectStandardError = $true
    $p.StartInfo.RedirectStandardOutput = $true
    try {
        $null = $p.Start()
        $err = $p.StandardError.ReadToEndAsync()
        $out = $p.StandardOutput.ReadToEndAsync()
        if (-not $p.WaitForExit(10000)) { $p.Kill(); return $false }
        $text = $err.Result + $out.Result
        return ($p.ExitCode -eq 0 -and $text -match '(?m)^\s*java.specification.version\s*=\s*21\s*$' -and
            $text -match '(?m)^\s*os.arch\s*=\s*(amd64|x86_64)\s*$')
    } catch { return $false } finally { $p.Dispose() }
}

function Find-McaJava {
    $candidates = New-Object 'System.Collections.Generic.List[string]'
    if ($env:INST_JAVA) {
        $candidates.Add(($env:INST_JAVA -replace 'javaw\.exe$', 'java.exe'))
    }
    if ($env:JAVA_HOME) { $candidates.Add((Join-Path $env:JAVA_HOME 'bin\java.exe')) }
    $command = Get-Command java.exe -ErrorAction SilentlyContinue
    if ($command) { $candidates.Add($command.Source) }
    $roots = @()
    foreach ($base in @($env:ProgramFiles, ${env:ProgramW6432})) {
        if ($base) {
            foreach ($vendor in @('Eclipse Adoptium','Microsoft','Java','BellSoft','Amazon Corretto','Zulu')) {
                $roots += Join-Path $base $vendor
            }
        }
    }
    foreach ($base in @($env:APPDATA, $env:LOCALAPPDATA)) {
        if ($base) { $roots += Join-Path $base 'PrismLauncher\java' }
    }
    # Bounded traversal of runtime directories only; never launcher/account files.
    foreach ($root in ($roots | Select-Object -Unique)) {
        if (-not (Test-Path -LiteralPath $root -PathType Container)) { continue }
        $queue = New-Object 'System.Collections.Generic.Queue[object]'
        $queue.Enqueue(@($root, 0))
        $visited = 0
        while ($queue.Count -gt 0 -and $visited -lt 250) {
            $item = $queue.Dequeue()
            $visited++
            $candidate = Join-Path $item[0] 'bin\java.exe'
            if (Test-Path -LiteralPath $candidate -PathType Leaf) { $candidates.Add($candidate) }
            if ($item[1] -lt 5) {
                foreach ($dir in (Get-ChildItem -LiteralPath $item[0] -Directory -ErrorAction SilentlyContinue)) {
                    if (-not ($dir.Attributes -band [IO.FileAttributes]::ReparsePoint)) {
                        $queue.Enqueue(@($dir.FullName, ($item[1] + 1)))
                    }
                }
            }
        }
    }
    foreach ($candidate in ($candidates | Select-Object -Unique | Select-Object -First 64)) {
        if (Test-McaJava $candidate) { return [IO.Path]::GetFullPath($candidate) }
    }
    throw 'No installed 64-bit Java 21 found. Install Java 21 (for example Temurin), then launch again; no manual Prism Java selection is required.'
}

# Dot-source supports private function tests without starting a launch.
if ($MyInvocation.InvocationName -eq '.') { return }
try {
    if (-not $env:INST_DIR) { throw 'Run through the imported Prism instance hooks.' }
    $java = Find-McaJava
    $env:INST_JAVA = $java
    $jar = Join-Path $PSScriptRoot 'bootstrap.jar'
    Write-Output "MonoCreate bootstrap: using $java"
    & $java -cp $jar dev.materie.monocreate.setup.EntryBootstrap $Phase
    exit $LASTEXITCODE
} catch {
    Write-Error "MonoCreate launch stopped: $($_.Exception.Message)" -ErrorAction Continue
    exit 1
}
