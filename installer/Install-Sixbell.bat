@echo off
set "SELF=%~f0"
powershell -NoProfile -ExecutionPolicy Bypass -Command "$s = Get-Content -Raw -LiteralPath $env:SELF; iex $s.Substring($s.LastIndexOf('#' + 'PS#'))"
if not defined SIXBELL_NOPAUSE pause
exit /b
#PS#
$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
try {
    [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
    $mc = Join-Path $env:APPDATA '.minecraft'
    if (-not (Test-Path $mc)) { throw 'Minecraft was not found. Open the Minecraft Launcher once, close it, then run this again.' }
    if (Get-Process MinecraftLauncher -ErrorAction SilentlyContinue) { throw 'Close the Minecraft Launcher first, then run this again.' }

    $id = 'fabric-loader-0.18.4-1.21.11'
    $game = Join-Path $mc 'sixbell'
    $mods = Join-Path $game 'mods'
    $ver = Join-Path $mc "versions\$id"
    New-Item -ItemType Directory -Force $mods, $ver | Out-Null

    Write-Host 'Installing Fabric...'
    Invoke-WebRequest -UseBasicParsing 'https://meta.fabricmc.net/v2/versions/loader/1.21.11/0.18.4/profile/json' -OutFile "$ver\$id.json"
    Write-Host 'Downloading Fabric API...'
    Invoke-WebRequest -UseBasicParsing 'https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/0.141.0%2B1.21.11/fabric-api-0.141.0%2B1.21.11.jar' -OutFile "$mods\fabric-api.jar"
    Write-Host 'Downloading Sixbell Studios...'
    Invoke-WebRequest -UseBasicParsing 'https://raw.githubusercontent.com/bob2623232323232/sixbell-mod/installer/download/sixbell-studios.jar' -OutFile "$mods\sixbell-studios.jar"

    # Add a "Sixbell Studios" entry to the launcher, with its own game folder.
    $added = $false
    foreach ($name in 'launcher_profiles.json', 'launcher_profiles_microsoft_store.json') {
        $file = Join-Path $mc $name
        if (-not (Test-Path $file)) { continue }
        Copy-Item $file "$file.before-sixbell" -Force
        $json = [IO.File]::ReadAllText($file) | ConvertFrom-Json
        if (-not $json.profiles) { $json | Add-Member -Force profiles ([pscustomobject]@{}) }
        $now = (Get-Date).ToUniversalTime().ToString('yyyy-MM-ddTHH:mm:ss.fffZ')
        $entry = [pscustomobject]@{ name = 'Sixbell Studios'; type = 'custom'; lastVersionId = $id; gameDir = $game; created = $now; lastUsed = $now }
        $json.profiles | Add-Member -Force 'sixbell-studios' $entry
        [IO.File]::WriteAllText($file, ($json | ConvertTo-Json -Depth 32))
        $added = $true
    }

    Write-Host ''
    Write-Host 'Done!' -ForegroundColor Green
    if ($added) { Write-Host 'Open the Minecraft Launcher, pick "Sixbell Studios" next to Play, and press Play.' }
    else { Write-Host "In the launcher, make a new installation with version $id and game folder $game" }
} catch {
    Write-Host ''
    Write-Host "It did not work: $($_.Exception.Message)" -ForegroundColor Red
    exit 1
}
