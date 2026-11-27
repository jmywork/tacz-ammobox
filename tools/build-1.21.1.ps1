# Builds the 1.21.1 NeoForge jar with plain javac, without Gradle.
#
# NeoGradle/ModDevGradle cannot be used here: maven.neoforged.net is unreachable from this
# machine, so the NeoForge artifacts are taken from the local game installation instead
# (libraries\net\neoforged\... plus the instance mods folder for mod APIs).
#
# The classpath order matters: the patched 1.21.1 client jar must come first, otherwise the
# leftover 1.20.1 jars in libraries/ would shadow the Minecraft classes.

param(
    [string]$Instance = 'D:\MC\mod工程测试',
    [string]$Version  = '1.21.1-NeoForge_21.1.233',
    [string]$JavaHome = 'D:\WorksTable\.tools\jdk-21.0.13.1+2',
    [string]$OutJar   = ''
)

$ErrorActionPreference = 'Stop'
$root    = Split-Path -Parent (Split-Path -Parent $MyInvocation.MyCommand.Path)
$src     = Join-Path $root 'src\main\java'
$res     = Join-Path $root 'src\main\resources'
$build   = Join-Path $root 'build'
$classes = Join-Path $build 'classes'
$libsDir = Join-Path $Instance 'libraries'
$modsDir = Join-Path $Instance ('versions\' + $Version + '\mods')

if (-not $OutJar) { $OutJar = Join-Path $build 'libs\taczammobox-1.21.1-dev.jar' }

# --- classpath -------------------------------------------------------------
$jars = New-Object System.Collections.Generic.List[string]
$neo = Join-Path $libsDir 'net\neoforged\neoforge\21.1.233'
foreach ($f in 'neoforge-21.1.233-client.jar', 'neoforge-21.1.233-universal.jar') {
    $p = Join-Path $neo $f
    if (-not (Test-Path $p)) { throw "missing $p" }
    $jars.Add($p)
}
Get-ChildItem $libsDir -Recurse -Filter '*.jar' -ErrorAction SilentlyContinue |
    Where-Object {
        $_.FullName -notmatch '1\.20\.1' -and
        $_.FullName -notmatch 'net\\minecraftforge\\forge' -and
        $_.FullName -notmatch 'net\\neoforged\\forge'
    } |
    ForEach-Object { if (-not $jars.Contains($_.FullName)) { $jars.Add($_.FullName) } }
Get-ChildItem $modsDir -Filter '*.jar' -ErrorAction SilentlyContinue |
    ForEach-Object { if (-not $jars.Contains($_.FullName)) { $jars.Add($_.FullName) } }
$classpath = ($jars -join ';')

# --- compile ---------------------------------------------------------------
if (Test-Path $classes) { Remove-Item $classes -Recurse -Force }
New-Item -ItemType Directory -Force -Path $classes | Out-Null

$sources = @(Get-ChildItem $src -Recurse -Filter '*.java' -ErrorAction SilentlyContinue)
if ($sources.Count -eq 0) { throw "no sources under $src" }

$argFile = Join-Path $build 'javac-args.txt'
$lines = @('-d', '"{0}"' -f $classes, '-cp', '"{0}"' -f $classpath,
           '-encoding', 'UTF-8', '--release', '21', '-proc:none', '-nowarn')
foreach ($s in $sources) { $lines += '"' + $s.FullName + '"' }
Set-Content -Path $argFile -Value $lines -Encoding UTF8

& (Join-Path $JavaHome 'bin\javac.exe') "@$argFile"
if ($LASTEXITCODE -ne 0) { throw "javac failed with $LASTEXITCODE" }

# --- resources -------------------------------------------------------------
if (Test-Path $res) { Copy-Item (Join-Path $res '*') $classes -Recurse -Force }

# --- jar -------------------------------------------------------------------
New-Item -ItemType Directory -Force -Path (Split-Path $OutJar) | Out-Null
$jarExe = Join-Path $JavaHome 'bin\jar.exe'
Push-Location $classes
try {
    if (Test-Path $OutJar) { Remove-Item $OutJar -Force }
    $manifest = Join-Path $root 'src\main\resources\META-INF\MANIFEST.MF'
    if (Test-Path $manifest) {
        & $jarExe --create --file $OutJar --manifest $manifest .
    } else {
        & $jarExe --create --file $OutJar .
    }
    if ($LASTEXITCODE -ne 0) { throw "jar failed with $LASTEXITCODE" }
} finally {
    Pop-Location
}

Write-Host ("built {0} ({1:N0} bytes) from {2} sources, {3} classpath jars" -f `
    $OutJar, (Get-Item $OutJar).Length, $sources.Count, $jars.Count)
