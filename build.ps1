# Jade Liquid build script (JDK 21 + current Minecraft instance libraries + Jade, no Gradle)
# Usage:
#   powershell -NoProfile -ExecutionPolicy Bypass -File jade-liquid\build.ps1
#   powershell -NoProfile -ExecutionPolicy Bypass -File jade-liquid\build.ps1 -Deploy
param([switch]$Deploy)
$ErrorActionPreference = 'Stop'

$projName = 'jade-liquid'
$workspace = Split-Path -Parent (Split-Path -Parent $MyInvocation.MyCommand.Path)
$mcRootRel = '11\.minecraft'
$mcRoot = Join-Path $workspace $mcRootRel
$buildDir = Join-Path $workspace "$projName\build"
$classesDir = Join-Path $buildDir 'classes'
$distDir = Join-Path $workspace "$projName\dist"
$version = '0.1.0'
$jarName = "jadeliquid-$version.jar"

if (-not (Test-Path -LiteralPath (Join-Path $mcRoot 'libraries'))) {
    throw "Minecraft libraries not found: $mcRoot\libraries. Update mcRootRel in build.ps1."
}

New-Item -ItemType Directory -Force -Path $classesDir, $distDir | Out-Null
Get-ChildItem -LiteralPath $classesDir -Recurse -File -ErrorAction SilentlyContinue | Remove-Item -Force
# 旧版本留下的空目录（例如已删除的包）也要清掉，否则会被打进 jar
Get-ChildItem -LiteralPath $classesDir -Recurse -Directory -ErrorAction SilentlyContinue |
    Sort-Object { $_.FullName.Length } -Descending |
    Where-Object { (Get-ChildItem -LiteralPath $_.FullName -Force | Measure-Object).Count -eq 0 } |
    ForEach-Object { Remove-Item -LiteralPath $_.FullName -Force }

# 1. Compile classpath: current instance's NeoForge universal + Minecraft client + all library jars + Jade.
$neoDir = Get-ChildItem -LiteralPath (Join-Path $mcRoot 'libraries\net\neoforged\neoforge') -Directory | Sort-Object Name -Descending | Select-Object -First 1
$neoJar = Get-ChildItem -LiteralPath $neoDir.FullName -Filter 'neoforge-*-universal.jar' | Select-Object -First 1
$neoClientJar = Get-ChildItem -LiteralPath $neoDir.FullName -Filter 'neoforge-*-client.jar' | Select-Object -First 1
$mcDir = Get-ChildItem -LiteralPath (Join-Path $mcRoot 'libraries\net\minecraft\client') -Directory | Sort-Object Name -Descending | Select-Object -First 1
$mcJar = Get-ChildItem -LiteralPath $mcDir.FullName -Filter 'client-*-srg.jar' | Select-Object -First 1
$jadeJar = Get-ChildItem -LiteralPath (Join-Path $mcRoot 'versions\Motiquies\mods') -Filter 'Jade-*.jar' | Select-Object -First 1
if ($null -eq $neoJar -or $null -eq $mcJar) {
    throw 'Could not locate NeoForge universal jar or Minecraft client srg jar in 11\.minecraft\libraries.'
}
if ($null -eq $jadeJar) {
    throw 'Could not locate Jade jar in the instance mods directory.'
}
$libRoot = Join-Path $mcRoot 'libraries'
$cpEntries = New-Object System.Collections.Generic.List[string]
foreach ($required in @($neoJar, $neoClientJar, $mcJar, $jadeJar) | Where-Object { $null -ne $_ }) {
    $rel = $required.FullName.Substring($workspace.Length + 1)
    if (-not $cpEntries.Contains($rel)) { $cpEntries.Add($rel) }
}
Get-ChildItem -LiteralPath $libRoot -Recurse -Filter '*.jar' | ForEach-Object {
    $rel = $_.FullName.Substring($workspace.Length + 1)
    if (-not $cpEntries.Contains($rel)) { $cpEntries.Add($rel) }
}
$cp = ($cpEntries -join ';').Replace('\', '/')

# 2. Source list (relative ASCII paths only; avoids Windows command-line length and codepage issues).
$srcRoot = Join-Path $workspace "$projName\src\main\java"
$sources = @(Get-ChildItem -LiteralPath $srcRoot -Recurse -Filter '*.java' | Sort-Object FullName | ForEach-Object {
    '"' + $_.FullName.Substring($workspace.Length + 1).Replace('\', '/') + '"'
})
if ($sources.Count -eq 0) { throw "No Java sources under $srcRoot" }

$argLines = New-Object System.Collections.Generic.List[string]
$argLines.Add('-encoding')
$argLines.Add('UTF-8')
$argLines.Add('-proc:none')
$argLines.Add('-nowarn')
$argLines.Add('-d')
$argLines.Add('"' + "$projName/build/classes" + '"')
$argLines.Add('-cp')
$argLines.Add('"' + $cp + '"')
foreach ($s in $sources) { $argLines.Add($s) }
$argFile = Join-Path $buildDir 'javac.args'
[System.IO.File]::WriteAllLines($argFile, [string[]]$argLines, (New-Object System.Text.UTF8Encoding($false)))

Write-Host "[1/3] Compiling $($sources.Count) Java source files ..."
$errFile = Join-Path $buildDir 'javac.err'
$outFile = Join-Path $buildDir 'javac.out'
$p = Start-Process -FilePath 'javac' -ArgumentList "@$projName\build\javac.args" -WorkingDirectory $workspace -NoNewWindow -Wait -PassThru -RedirectStandardError $errFile -RedirectStandardOutput $outFile
$stdout = Get-Content -LiteralPath $outFile -Raw -ErrorAction SilentlyContinue
$stderr = Get-Content -LiteralPath $errFile -Raw -Encoding UTF8 -ErrorAction SilentlyContinue
if ($stdout) { Write-Host $stdout }
if ($stderr) { Write-Host $stderr }
if ($p.ExitCode -ne 0) { throw "javac failed (exit $($p.ExitCode))" }

# 3. Copy resources and package.
Write-Host '[2/3] Copying resources ...'
Copy-Item -Path (Join-Path $workspace "$projName\src\main\resources\*") -Destination $classesDir -Recurse -Force

Write-Host '[3/3] Packaging jar ...'
$jarAbs = Join-Path $distDir $jarName
if (Test-Path -LiteralPath $jarAbs) { Remove-Item -LiteralPath $jarAbs -Force }
$p2 = Start-Process -FilePath 'jar' -ArgumentList @('--create', '--file', "$projName\dist\$jarName", '-C', "$projName\build\classes", '.') -WorkingDirectory $workspace -NoNewWindow -Wait -PassThru
if ($p2.ExitCode -ne 0) { throw "jar packaging failed (exit $($p2.ExitCode))" }
Write-Host "Build OK: $jarAbs ($([math]::Round((Get-Item -LiteralPath $jarAbs).Length / 1KB, 1)) KB)"

if ($Deploy) {
    $modsDir = Join-Path $mcRoot 'versions\Motiquies\mods'
    if (-not (Test-Path -LiteralPath $modsDir)) { throw "Instance mods directory not found: $modsDir" }
    $targetJar = Join-Path $modsDir $jarName
    Copy-Item -LiteralPath $jarAbs -Destination $targetJar -Force
    Write-Host "Deployed to current instance: $targetJar"
}
