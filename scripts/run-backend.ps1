# Loads backend/.env and starts Spring Boot with the cached Maven 3.10.1.
param(
    [switch]$SkipTests
)

$ErrorActionPreference = "Stop"
$projectRoot = Split-Path -Parent $PSScriptRoot
$backend = Join-Path $projectRoot "backend"
$envFile = Join-Path $backend ".env"

if (-not (Test-Path $envFile)) {
    Write-Error "backend/.env not found. Copy backend/.env.example to backend/.env and fill DB_PASSWORD, JWT_SECRET and DEMO_PASSWORD."
}

Get-Content $envFile | ForEach-Object {
    $line = $_.Trim()
    if ($line -and -not $line.StartsWith("#") -and $line.Contains("=")) {
        $name, $value = $line.Split("=", 2)
        [Environment]::SetEnvironmentVariable($name.Trim(), $value.Trim(), "Process")
    }
}

$mvn = Get-ChildItem "$env:USERPROFILE\.m2\wrapper\dists" -Recurse -Filter "mvn.cmd" -ErrorAction SilentlyContinue |
    Select-Object -First 1 -ExpandProperty FullName
if (-not $mvn) {
    $mvn = "mvn"
}

Write-Host "Using Maven: $mvn"
Push-Location $backend
try {
    & $mvn spring-boot:run
} finally {
    Pop-Location
}
