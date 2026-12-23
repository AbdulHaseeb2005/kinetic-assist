param(
    [switch]$Release
)

$ErrorActionPreference = "Stop"
$projectRoot = Split-Path -Parent $PSScriptRoot
$android = Join-Path $projectRoot "android-app"

if (-not $env:JAVA_HOME) {
    $env:JAVA_HOME = "D:\Android Studio\jbr"
}

Push-Location $android
try {
    if ($Release) {
        & .\gradlew.bat assembleRelease
        $apk = Join-Path $android "app\build\outputs\apk\release\app-release-unsigned.apk"
    } else {
        & .\gradlew.bat assembleDebug
        $apk = Join-Path $android "app\build\outputs\apk\debug\app-debug.apk"
    }
    if ($LASTEXITCODE -ne 0) {
        throw "Gradle build failed with exit code $LASTEXITCODE"
    }
    Write-Host ""
    Write-Host "BUILD OK"
    Write-Host "APK: $apk"
    if (Test-Path $apk) {
        Write-Host "Size: $([math]::Round((Get-Item $apk).Length / 1MB, 2)) MB"
    }
} finally {
    Pop-Location
}
