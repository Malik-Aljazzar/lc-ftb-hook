# Dev-Client einer Umgebung starten, z. B.: .\scripts\start-client.ps1 -Env opac-lc -Number 1
# Game-Verzeichnis: clients/<Env>-<Number>
# -MapMod xaero|journeymap|both: Karten-Mod auf dem Client (Standard xaero).
# -Agent: Client fuer Agent-Testlaeufe (Zeta Dev Bridge / MCP) in clients/<Env>-<Number>-agent -
#         kleines Fenster, keine Shader/Resource Packs, kein EMF/ETF (siehe Prepare-AgentClient.ps1).
param(
    [Parameter(Mandatory = $true)][Alias("Env")][ValidateSet("ftb-lc", "opac-num", "ftb-num", "opac-lc")][string]$Environment,
    [int]$Number = 1,
    [switch]$Agent,
    [int]$Width = 1280,
    [int]$Height = 720,
    # Map mod on the dev client: xaero (default), journeymap or both.
    [ValidateSet("xaero", "journeymap", "both")][string]$MapMod = "xaero"
)
$ErrorActionPreference = "Stop"
. (Join-Path $PSScriptRoot "dev-envs.ps1")
$root = Split-Path $PSScriptRoot -Parent
Set-Location $root
$cfg = $DevEnvs[$Environment]
if ($Number -lt 1 -or $Number -gt $cfg.ClientTasks.Count) {
    Write-Host "Umgebung $Environment hat Clients 1..$($cfg.ClientTasks.Count)." -ForegroundColor Red
    exit 1
}

Use-Jdk21
if ($Agent) {
    & (Join-Path $PSScriptRoot "Prepare-AgentClient.ps1") -Environment $Environment -Number $Number -Width $Width -Height $Height -MapMod $MapMod
    Write-Host "Starte Agent-Client $Environment #$Number ($($cfg.Name)) - Verbinden per Bridge-Tool connect (localhost:$($cfg.Port))" -ForegroundColor Green
    & .\gradlew.bat $cfg.ClientTasks[$Number - 1] -PagentClients=true "-PdevClientWidth=$Width" "-PdevClientHeight=$Height" "-PdevMapMod=$MapMod"
    exit $LASTEXITCODE
}

$clientDir = Join-Path $root "clients/$Environment-$Number"
Write-Host "Starte Dev-Client $Environment #$Number ($($cfg.Name))" -ForegroundColor Green
Write-Host "Server zuerst starten (start-server.ps1 -Env $Environment), dann: Multiplayer -> Direct Connect -> localhost:$($cfg.Port)" -ForegroundColor Yellow

# Verhindert Auto-Reconnect zum letzten Server aus servers.dat.
$serversDat = Join-Path $clientDir "servers.dat"
if (Test-Path $serversDat) {
    Remove-Item $serversDat -Force
}
& (Join-Path $PSScriptRoot "Apply-DevClientConfig.ps1") -RunDirs @($clientDir)
& .\gradlew.bat $cfg.ClientTasks[$Number - 1] "-PdevMapMod=$MapMod"
