# Runs the Kinetic Assist Android app on a physical device over USB.
# Requires: backend already running on port 8080 (scripts\run-backend.ps1) and USB debugging enabled.
# Usage:
#   .\scripts\run-device-usb.ps1            # tunnel + install + launch
#   .\scripts\run-device-usb.ps1 -Build     # rebuild the APK first (needed after apiBaseUrl changes)
#   .\scripts\run-device-usb.ps1 -SkipInstall

param(
    [switch]$Build,
    [switch]$SkipInstall
)

$ErrorActionPreference = "Stop"

$projectRoot = Split-Path -Parent $PSScriptRoot
$androidApp = Join-Path $projectRoot "android-app"
$apk = Join-Path $androidApp "app\build\outputs\apk\debug\app-debug.apk"
$packageName = "com.kineticassist.app.debug"

$adb = Join-Path $env:LOCALAPPDATA "Android\Sdk\platform-tools\adb.exe"
if (-not (Test-Path $adb)) {
    Write-Error "adb not found at $adb. Install Android SDK platform-tools or set LOCALAPPDATA correctly."
}

function Get-Devices {
    & $adb devices | Select-Object -Skip 1 | Where-Object { $_ -match "\S" }
}

$devices = Get-Devices
if (-not $devices) {
    Write-Error "No device detected. Connect the phone by USB, enable Developer options -> USB debugging, and accept the RSA prompt."
}

$offline = $devices | Where-Object { $_ -match "\soffline$" }
if ($offline -and -not ($devices | Where-Object { $_ -match "\sdevice$" })) {
    Write-Host "Device is offline; reconnecting..."
    & $adb reconnect offline | Out-Null
    Start-Sleep -Seconds 3
    $devices = Get-Devices
    if (-not ($devices | Where-Object { $_ -match "\sdevice$" })) {
        Write-Error "Device still offline. Unplug, accept the USB debugging prompt, and retry."
    }
}

$serial = ($devices | Where-Object { $_ -match "\sdevice$" } | Select-Object -First 1) -split "\s+" | Select-Object -First 1
Write-Host "Device: $serial"

if ($Build) {
    $env:JAVA_HOME = "D:\Android Studio\jbr"
    Push-Location $androidApp
    try {
        & .\gradlew.bat assembleDebug --console=plain
        if ($LASTEXITCODE -ne 0) { Write-Error "Android build failed." }
    } finally {
        Pop-Location
    }
}

if (-not (Test-Path $apk)) {
    Write-Error "APK not found at $apk. Run with -Build."
}

# The API URL is compiled in; warn if it does not match the USB tunnel.
$properties = Get-Content (Join-Path $androidApp "gradle.properties")
$apiLine = $properties | Where-Object { $_ -match "^apiBaseUrl=" } | Select-Object -First 1
Write-Host "apiBaseUrl: $($apiLine -replace '^apiBaseUrl=', '')"
if ($apiLine -notmatch "127\.0\.0\.1|localhost") {
    Write-Host "WARNING: apiBaseUrl is not localhost, so the USB tunnel will not be used. Rebuild with -Build after setting apiBaseUrl=http://127.0.0.1:8080/."
}

# Reverse tunnels do not survive unplug, USB-debugging toggles, or adb server restarts.
& $adb -s $serial reverse --remove-all 2>$null | Out-Null
$result = & $adb -s $serial reverse tcp:8080 tcp:8080
if ($LASTEXITCODE -ne 0) { Write-Error "adb reverse failed: $result" }
Write-Host "Tunnel: $result -> device localhost:8080 forwards to this PC"

if (-not $SkipInstall) {
    & $adb -s $serial install -r $apk
    if ($LASTEXITCODE -ne 0) { Write-Error "APK install failed." }
}

& $adb -s $serial shell monkey -p $packageName -c android.intent.category.LAUNCHER 1 | Out-Null
Write-Host "Launched $packageName"
Write-Host "Backend check: http://127.0.0.1:8080 must be listening on this PC (scripts\run-backend.ps1)."
