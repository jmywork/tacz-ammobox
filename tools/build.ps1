# Offline javac build for the 1.21.1 NeoForge port.
# Gradle/NeoGradle is unusable here (maven.neoforged.net is blocked), so the jars come
# from the local game installation instead.

param(
    [string]$Instance = 'D:\MC\mod工程测试',
    [string]$Version  = '1.21.1-NeoForge_21.1.233',
    [string]$JavaHome = 'D:\WorksTable\.tools\jdk-21.0.13.1+2',
    [string]$OutJar   = ''
)

$ErrorActionPreference = 'Stop'
$bs   = [char]92
$fs   = [char]47
$root = Split-Path -Parent (Split-Path -Parent $MyInvocation.MyCommand.Path)
$src  = Join-Path $root 'src\main\java'
$res  = Join-Path $root 'src\main\resources'
$build = Join-Path $root 'build'
$classes = Join-Path $build 'classes'
$libsDir = Join-Path $Instance 'libraries'
$modsDir = Join-Path $Instance ('versions\' + $Version + '\mods')

if (-not $OutJar) { $OutJar = Join-Path $build 'libs\taczammobox-1.21.1-dev.jar' }

# classpath: patched 1.21.1 client first, then the remaining libraries, then mod APIs
$jars = New-Object System.Collections.Generic.List[string]
$neo = Join-Path $libsDir 'net\neoforged\neoforge\21.1.233'
foreach ($f in 'neoforge-21.1.233-client.jar', 'neoforge-21.1.233-universal.jar') {
    $p = Join-Path $neo $f
    if (-not (Test-Path $p)) { throw "missing $p" }
    $jars.Add($p) | Out-Null
}
Get-ChildItem $libsDir -Recurse -Filter '*.jar' -ErrorAction SilentlyContinue |
    Where-Object {
        $_.FullName -notmatch '1\.20\.1' -and
        $_.FullName -notmatch 'net\\minecraftforge\\forge' -and
        $_.FullName -notmatch 'net\\neoforged\\forge'
    } |
    ForEach-Object { if (-not $jars.Contains($_.FullName)) { $jars.Add($_.FullName) | Out-Null } }
Get-ChildItem $modsDir -Filter '*.jar' -ErrorAction SilentlyContinue |
    ForEach-Object { if (-not $jars.Contains($_.FullName)) { $jars.Add($_.FullName) | Out-Null } }
$classpath = ($jars -join ';')

if (Test-Path $classes) { Remove-Item $classes -Recurse -Force }
New-Item -ItemType Directory -Force -Path $classes | Out-Null

$sources = @(Get-ChildItem $src -Recurse -Filter '*.java' -ErrorAction SilentlyContinue)
if ($sources.Count -eq 0) { throw "no sources under $src" }

# javac reads @argfiles with escape processing, so every path is written with forward slashes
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

Write-Host ("built {0} ({1:N0} bytes) from {2} sources, {3} classpath jars" -f `
    $OutJar, (Get-Item $OutJar).Length, $sources.Count, $jars.Count)
