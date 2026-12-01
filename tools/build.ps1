# Offline javac build for the 1.21.1 NeoForge port.
# Gradle/NeoGradle is unusable here (maven.neoforged.net is blocked), so the jars come
# from the local game installation instead. The launcher keeps the NeoForge artifacts in
# <instance>/libraries/net/neoforged/neoforge/<version>/ and may use either a per-version
# mods folder or the shared <instance>/mods folder, so both are probed.

param(
    [string]$Instance = 'D:\MC\mod工程测试',
    [string]$Version  = '',
    [string]$JavaHome = 'D:\WorksTable\.tools\jdk-21.0.13.1+2',
    [string]$OutJar   = ''
)

$ErrorActionPreference = 'Stop'
$bs = [char]92
$fs = [char]47
$root = Split-Path -Parent (Split-Path -Parent $MyInvocation.MyCommand.Path)
$src = Join-Path $root 'src\main\java'
$res = Join-Path $root 'src\main\resources'
$build = Join-Path $root 'build'
$classes = Join-Path $build 'classes'
$libsDir = Join-Path $Instance 'libraries'

if (-not $OutJar) { $OutJar = Join-Path $build 'libs\taczammobox-1.21.1-dev.jar' }

# --- pick the newest NeoForge that actually has its jars cached ------------------
$neoRoot = Join-Path $libsDir 'net\neoforged\neoforge'
$neoDir = $null
$neoVersion = $null
foreach ($dir in (Get-ChildItem $neoRoot -Directory -ErrorAction SilentlyContinue |
        Sort-Object Name -Descending)) {
    $client = Join-Path $dir.FullName ('neoforge-' + $dir.Name + '-client.jar')
    $universal = Join-Path $dir.FullName ('neoforge-' + $dir.Name + '-universal.jar')
    if ((Test-Path $client) -and (Test-Path $universal)) {
        $neoDir = $dir.FullName
        $neoVersion = $dir.Name
        break
    }
}
if (-not $neoDir) { throw "no cached NeoForge under $neoRoot" }

# --- mods folder: per version first, then the shared one ------------------------
$modsDirs = New-Object System.Collections.Generic.List[string]
if ($Version) {
    $perVersion = Join-Path $Instance ('versions\' + $Version + '\mods')
    if (Test-Path $perVersion) { $modsDirs.Add($perVersion) | Out-Null }
}
# the launcher moves mods between a shared folder and per-version folders, so probe both
Get-ChildItem (Join-Path $Instance 'versions') -Directory -ErrorAction SilentlyContinue |
    Where-Object { $_.Name -match '1\.21' } |
    ForEach-Object {
        $p = Join-Path $_.FullName 'mods'
        if ((Test-Path $p) -and -not $modsDirs.Contains($p)) { $modsDirs.Add($p) | Out-Null }
    }
$shared = Join-Path $Instance 'mods'
if ((Test-Path $shared) -and -not $modsDirs.Contains($shared)) { $modsDirs.Add($shared) | Out-Null }
if ($modsDirs.Count -eq 0) { throw "no mods folder found under $Instance" }

# --- classpath ------------------------------------------------------------------
$jars = New-Object System.Collections.Generic.List[string]
$jars.Add((Join-Path $neoDir ('neoforge-' + $neoVersion + '-client.jar'))) | Out-Null
$jars.Add((Join-Path $neoDir ('neoforge-' + $neoVersion + '-universal.jar'))) | Out-Null
Get-ChildItem $libsDir -Recurse -Filter '*.jar' -ErrorAction SilentlyContinue |
    Where-Object {
        $_.FullName -notmatch '1\.20\.1' -and
        $_.FullName -notmatch 'net\\minecraftforge\\forge' -and
        $_.FullName -notmatch 'net\\neoforged\\forge' -and
        $_.FullName -notmatch 'neoforge\\21\.1\.233' -and
        $_.FullName -notmatch 'neoforge\\21\.1\.268'
    } |
    ForEach-Object { if (-not $jars.Contains($_.FullName)) { $jars.Add($_.FullName) | Out-Null } }
# compile-only libraries (jars nested inside other mods, e.g. Sable's companion)
$extraLibs = Join-Path $PSScriptRoot 'libs'
Get-ChildItem $extraLibs -Filter '*.jar' -ErrorAction SilentlyContinue |
    ForEach-Object { if (-not $jars.Contains($_.FullName)) { $jars.Add($_.FullName) | Out-Null } }

foreach ($dir in $modsDirs) {
    Get-ChildItem $dir -Filter '*.jar' -ErrorAction SilentlyContinue |
        ForEach-Object { if (-not $jars.Contains($_.FullName)) { $jars.Add($_.FullName) | Out-Null } }
}
$classpath = ($jars -join ';')

# --- compile --------------------------------------------------------------------
if (Test-Path $classes) { Remove-Item $classes -Recurse -Force }
New-Item -ItemType Directory -Force -Path $classes | Out-Null

$sources = @(Get-ChildItem $src -Recurse -Filter '*.java' -ErrorAction SilentlyContinue)
if ($sources.Count -eq 0) { throw "no sources under $src" }

function ToSlash([string]$p) { return $p.Replace($bs, $fs) }

$lines = New-Object System.Collections.Generic.List[string]
$lines.Add('-d') | Out-Null
$lines.Add('"' + (ToSlash $classes) + '"') | Out-Null
$lines.Add('-cp') | Out-Null
$lines.Add('"' + (ToSlash $classpath) + '"') | Out-Null
$lines.Add('-encoding') | Out-Null
$lines.Add('UTF-8') | Out-Null
$lines.Add('--release') | Out-Null
$lines.Add('21') | Out-Null
$lines.Add('-proc:none') | Out-Null
$lines.Add('-nowarn') | Out-Null
foreach ($s in $sources) { $lines.Add('"' + (ToSlash $s.FullName) + '"') | Out-Null }

$argFile = Join-Path $build 'javac-args.txt'
[IO.File]::WriteAllLines($argFile, $lines, (New-Object System.Text.UTF8Encoding($false)))

& (Join-Path $JavaHome 'bin\javac.exe') '-J-Duser.language=en' '-J-Duser.country=US' "@$argFile"
if ($LASTEXITCODE -ne 0) { throw "javac failed with $LASTEXITCODE" }

if (Test-Path $res) { Copy-Item (Join-Path $res '*') $classes -Recurse -Force }

# --- jar ------------------------------------------------------------------------
New-Item -ItemType Directory -Force -Path (Split-Path $OutJar) | Out-Null
$jarExe = Join-Path $JavaHome 'bin\jar.exe'
Push-Location $classes
try {
    if (Test-Path $OutJar) { Remove-Item $OutJar -Force }
    $manifest = Join-Path $res 'META-INF\MANIFEST.MF'
    if (Test-Path $manifest) {
        & $jarExe --create --file $OutJar --manifest $manifest .
    } else {
        & $jarExe --create --file $OutJar .
    }
    if ($LASTEXITCODE -ne 0) { throw "jar failed with $LASTEXITCODE" }
} finally {
    Pop-Location
}

Write-Host ("built {0} ({1:N0} bytes) from {2} sources, {3} classpath jars, neoforge {4}" -f `
        $OutJar, (Get-Item $OutJar).Length, $sources.Count, $jars.Count, $neoVersion)
