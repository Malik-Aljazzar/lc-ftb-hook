# Bereitet den Agent-Client clients/<Env>-<Number>-agent vor (wird von start-client.ps1 -Agent aufgerufen).
# Eigener Ordner, damit Agent-Testlaeufe nie Optionen, Mods oder Welten der normalen Clients anfassen.
# - mods/: die Jars des normalen Clients clients/<Env>-<Number>/mods, OHNE Shader (Iris/Oculus) und
#   EMF/ETF; Backends, Xaero und die Zeta Dev Bridge legt Gradle danach dazu.
# - options.txt: kleines Fenster, keine Resource Packs, kein Pausieren bei Fokusverlust, stumm, niedrige Sichtweite.
param(
    [Parameter(Mandatory = $true)][string]$Environment,
    [Parameter(Mandatory = $true)][int]$Number,
    [int]$Width = 1280,
    [int]$Height = 720,
    # journeymap: Xaero-Jars des normalen Clients nicht uebernehmen (Gradle legt JourneyMap dazu).
    [ValidateSet("xaero", "journeymap", "both")][string]$MapMod = "xaero"
)
$ErrorActionPreference = "Stop"

$root = Split-Path $PSScriptRoot -Parent
$sourceDir = Join-Path $root "clients/$Environment-$Number"
$agentDir = Join-Path $root "clients/$Environment-$Number-agent"
$agentMods = Join-Path $agentDir "mods"

# Shader, Texturen-/Modell-Mods: im Agent-Client nie (Performance, deterministische Screenshots).
$excluded = @("iris-*", "oculus-*", "entity_model_features-*", "entity_texture_features-*")
if ($MapMod -eq "journeymap") {
    $excluded += @("xaeros-*", "ftb-chunks-x-xaeros-compat-*", "ftbxaerocompat-*")
}

New-Item -ItemType Directory -Force -Path $agentMods | Out-Null
Get-ChildItem $agentMods -Filter *.jar -File | Remove-Item -Force
$sourceMods = Join-Path $sourceDir "mods"
if (Test-Path $sourceMods) {
    $copied = 0
    foreach ($jar in Get-ChildItem $sourceMods -Filter *.jar -File) {
        $skip = $false
        foreach ($pattern in $excluded) {
            if ($jar.Name -like $pattern) { $skip = $true; break }
        }
        if (-not $skip) {
            Copy-Item $jar.FullName -Destination $agentMods
            $copied++
        }
    }
    Write-Host "Agent-Client: $copied Mods aus $sourceMods (ohne $($excluded -join ', '))" -ForegroundColor Cyan
} else {
    Write-Host "Agent-Client: $sourceMods fehlt - nur die Mods, die Gradle dazulegt" -ForegroundColor Yellow
}

# Shaderpacks/Resourcepacks nie uebernehmen; auch ein alter Stand im Agent-Ordner wird entfernt.
foreach ($dir in @("shaderpacks", "resourcepacks")) {
    $path = Join-Path $agentDir $dir
    if (Test-Path $path) { Remove-Item -Recurse -Force $path }
}
$serversDat = Join-Path $agentDir "servers.dat"
if (Test-Path $serversDat) { Remove-Item -Force $serversDat }

$overrides = [ordered]@{
    "fullscreen"               = "false"
    "overrideWidth"            = "$Width"
    "overrideHeight"           = "$Height"
    "pauseOnLostFocus"         = "false"
    "guiScale"                 = "2"
    "renderDistance"           = "6"
    "simulationDistance"       = "5"
    "maxFps"                   = "30"
    "enableVsync"              = "false"
    "graphicsMode"             = "0"
    "renderClouds"             = "`"false`""
    "particles"                = "2"
    "entityShadows"            = "false"
    "resourcePacks"            = "[]"
    "incompatibleResourcePacks" = "[]"
    "soundCategory_master"     = "0.0"
    "narrator"                 = "0"
    "tutorialStep"             = "none"
    "onboardAccessibility"     = "false"
    "skipMultiplayerWarning"   = "true"
    "joinedFirstServer"        = "true"
}
$optionsPath = Join-Path $agentDir "options.txt"
$lines = if (Test-Path $optionsPath) { @(Get-Content $optionsPath) } else { @("version:3955") }
# A real list: with "$x = foreach" + "$x +=" a single line would stay a string and the
# overrides would be glued onto it - Minecraft then drops the whole file and uses defaults.
$updated = [System.Collections.Generic.List[string]]::new()
$seen = @{}
foreach ($line in $lines) {
    $key = ($line -split ":", 2)[0]
    if ($overrides.Contains($key)) {
        $seen[$key] = $true
        $updated.Add("${key}:$($overrides[$key])")
    } else {
        $updated.Add($line)
    }
}
foreach ($entry in $overrides.GetEnumerator()) {
    if (-not $seen.ContainsKey($entry.Key)) { $updated.Add("$($entry.Key):$($entry.Value)") }
}
$tempPath = "$optionsPath.tmp"
[System.IO.File]::WriteAllLines($tempPath, $updated.ToArray(), [System.Text.UTF8Encoding]::new($false))
Move-Item -Path $tempPath -Destination $optionsPath -Force
Write-Host "Agent-Client: $agentDir (${Width}x${Height}, keine Shader/Resource Packs, kein EMF/ETF)" -ForegroundColor Cyan
