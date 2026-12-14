# Dev-Server einer Umgebung starten, z. B.: .\scripts\start-server.ps1 -Env opac-lc
# -World <name>: eigene Welt im Serverordner (Agent-Testlaeufe: -World agent-world), Standard "world".
# -Fresh: diese Welt vorher loeschen (Claims, Teams, LC-Konten, Upkeep - alles weg). Nur fuer
#         Agent-Welten; fuer "world" (manueller Teststand) und bei laufendem Server verweigert.
param(
    [Parameter(Mandatory = $true)][Alias("Env")][ValidateSet("ftb-lc", "opac-num", "ftb-num", "opac-lc")][string]$Environment,
    [ValidatePattern('^[A-Za-z0-9_-]+$')][string]$World = "world",
    [switch]$Fresh
)
$ErrorActionPreference = "Stop"
. (Join-Path $PSScriptRoot "dev-envs.ps1")
$root = Split-Path $PSScriptRoot -Parent
Set-Location $root
$cfg = $DevEnvs[$Environment]

if ($Fresh) {
    if ($World -ieq "world") {
        Write-Host "-Fresh loescht nie die Welt 'world' (manueller Teststand) - nur Agent-Welten wie -World agent-world." -ForegroundColor Red
        exit 1
    }
    if (Get-NetTCPConnection -State Listen -LocalPort $cfg.Port -ErrorAction SilentlyContinue) {
        Write-Host "Auf Port $($cfg.Port) laeuft schon ein Server - erst stoppen (RCON stop), dann -Fresh." -ForegroundColor Red
        exit 1
    }
    $worldDir = Join-Path $root "$($cfg.ServerDir)/$World"
    if (Test-Path $worldDir) {
        Remove-Item -Recurse -Force $worldDir
        Write-Host "Welt $worldDir geloescht (-Fresh)." -ForegroundColor Yellow
    }
}

Use-Jdk21
& (Join-Path $PSScriptRoot "Apply-DevServerConfig.ps1") -RunDir (Join-Path $root $cfg.ServerDir) -OpsFile $cfg.OpsFile -PropertiesTemplate $cfg.Properties -LevelName $World
Write-Host ""
Write-Host "Starte Dev-Server $Environment ($($cfg.Name)) - Welt $World, Port $($cfg.Port), RCON $($cfg.Rcon)" -ForegroundColor Green
Write-Host "Stoppen: python3 scripts/dev/rcon.py --port $($cfg.Rcon) stop" -ForegroundColor DarkGray
Write-Host "Hinweis: Gradle bleibt bei ~88% EXECUTING solange der Server laeuft - das ist normal." -ForegroundColor DarkGray
try {
    & .\gradlew.bat $cfg.ServerTask
} finally {
    # Eine Agent-Welt soll nicht haengen bleiben, falls der Server spaeter direkt aus der IDE startet.
    if ($World -ne "world") {
        $propsPath = Join-Path $root "$($cfg.ServerDir)/server.properties"
        $restored = (Get-Content $propsPath) -replace '^level-name=.*$', 'level-name=world'
        [System.IO.File]::WriteAllLines($propsPath, [string[]]$restored, [System.Text.UTF8Encoding]::new($false))
    }
}
