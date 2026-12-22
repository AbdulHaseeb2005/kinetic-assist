# Kinetic Assist - CRUD verification for vehicles, services, users and provider services.
param([string]$BaseUrl = "http://localhost:8080")
$ErrorActionPreference = "Stop"
$projectRoot = Split-Path -Parent $PSScriptRoot
$envFile = Join-Path $projectRoot "backend\.env"
Get-Content $envFile | ForEach-Object {
    $line = $_.Trim()
    if ($line -and -not $line.StartsWith("#") -and $line.Contains("=")) {
        $n, $v = $line.Split("=", 2)
        [Environment]::SetEnvironmentVariable($n.Trim(), $v.Trim(), "Process")
    }
}
$demo = $env:DEMO_PASSWORD
function Login($path, $email) {
    $r = Invoke-RestMethod -Method Post -Uri "$BaseUrl/api$path" -ContentType "application/json" `
        -Body (@{ email = $email; password = $demo } | ConvertTo-Json)
    return $r.token
}
$passed = 0
function Check($condition, $message) {
    if (-not $condition) { throw "FAILED: $message" }
    $script:passed++
    Write-Host "  PASS: $message" -ForegroundColor Green
}

Write-Host "`nVehicle CRUD" -ForegroundColor Cyan
$customerToken = Login "/auth/login" "haseeb@example.com"
$ch = @{ Authorization = "Bearer $customerToken" }
$vehicle = Invoke-RestMethod -Method Post -Uri "$BaseUrl/api/customer/vehicles" -Headers $ch `
    -ContentType "application/json" `
    -Body (@{ make = "Test"; model = "CRUD"; year = 2020; plateNumber = "TST-9999"; color = "Blue"; isDefault = $false } | ConvertTo-Json)
Check ($vehicle.plateNumber -eq "TST-9999") "vehicle created"
$updated = Invoke-RestMethod -Method Put -Uri "$BaseUrl/api/customer/vehicles/$($vehicle.id)" -Headers $ch `
    -ContentType "application/json" `
    -Body (@{ make = "Test"; model = "CRUD"; year = 2021; plateNumber = "TST-9999"; color = "Red"; isDefault = $null } | ConvertTo-Json)
Check ($updated.color -eq "Red" -and $updated.year -eq 2021) "vehicle updated"
Invoke-RestMethod -Method Delete -Uri "$BaseUrl/api/customer/vehicles/$($vehicle.id)" -Headers $ch | Out-Null
$after = @(Invoke-RestMethod -Method Get -Uri "$BaseUrl/api/customer/vehicles" -Headers $ch | Where-Object { $_.id -eq $vehicle.id })
Check ($after.Count -eq 0) "vehicle deleted"

Write-Host "`nService CRUD" -ForegroundColor Cyan
$adminToken = Login "/auth/admin/login" "admin.dispatch@roadside-assist.pk"
$ah = @{ Authorization = "Bearer $adminToken" }
$runName = "CRUD Test Service " + (Get-Date -Format "HHmmss")
$service = Invoke-RestMethod -Method Post -Uri "$BaseUrl/api/admin/services" -Headers $ah -ContentType "application/json" `
    -Body (@{ name = $runName; description = "temporary"; basePrice = 999; etaMinutes = 20; iconKey = "test"; active = $true } | ConvertTo-Json)
Check ($service.name -eq $runName) "service created"
$serviceUpdated = Invoke-RestMethod -Method Put -Uri "$BaseUrl/api/admin/services/$($service.id)" -Headers $ah -ContentType "application/json" `
    -Body (@{ name = $runName; description = "updated"; basePrice = 888; etaMinutes = 25; iconKey = "test"; active = $true } | ConvertTo-Json)
Check ($serviceUpdated.basePrice -eq 888) "service updated"
Invoke-RestMethod -Method Delete -Uri "$BaseUrl/api/admin/services/$($service.id)" -Headers $ah | Out-Null
$serviceAfter = (Invoke-RestMethod -Method Get -Uri "$BaseUrl/api/admin/services" -Headers $ah | Where-Object { $_.id -eq $service.id })
Check ($null -ne $serviceAfter) "deactivated service still exists"
Check ($serviceAfter.active -eq $false) "service deactivated (history preserved)"

Write-Host "`nUser status" -ForegroundColor Cyan
$customers = Invoke-RestMethod -Method Get -Uri "$BaseUrl/api/admin/users?role=CUSTOMER" -Headers $ah
$ayesha = $customers | Where-Object { $_.email -eq "ayesha@example.com" }
$suspended = Invoke-RestMethod -Method Put -Uri "$BaseUrl/api/admin/users/$($ayesha.id)/status" -Headers $ah -ContentType "application/json" -Body (@{ active = $false } | ConvertTo-Json)
$reactivated = Invoke-RestMethod -Method Put -Uri "$BaseUrl/api/admin/users/$($ayesha.id)/status" -Headers $ah -ContentType "application/json" -Body (@{ active = $true } | ConvertTo-Json)
Check (-not $suspended.active -and $reactivated.active) "user suspend and reactivate"

Write-Host "`nProvider service toggle" -ForegroundColor Cyan
$providerToken = Login "/auth/provider/login" "ali.raza@provider.quickassist.pk"
$ph = @{ Authorization = "Bearer $providerToken" }
$services = Invoke-RestMethod -Method Get -Uri "$BaseUrl/api/provider/services" -Headers $ph
$fuel = $services | Where-Object { $_.name -like "Emergency Fuel*" }
$off = Invoke-RestMethod -Method Put -Uri "$BaseUrl/api/provider/services/$($fuel.categoryId)" -Headers $ph -ContentType "application/json" -Body (@{ active = $false; customPrice = $null } | ConvertTo-Json)
$on = Invoke-RestMethod -Method Put -Uri "$BaseUrl/api/provider/services/$($fuel.categoryId)" -Headers $ph -ContentType "application/json" -Body (@{ active = $true; customPrice = $null } | ConvertTo-Json)
Check (-not $off.active -and $on.active) "provider service toggle off/on"

Write-Host "`nAll CRUD checks passed: $passed assertions." -ForegroundColor Green
