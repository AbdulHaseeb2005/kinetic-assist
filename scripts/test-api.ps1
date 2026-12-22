# Kinetic Assist - end-to-end API smoke test.
# Requires the backend to be running and demo data seeded.
param(
    [string]$BaseUrl = "http://localhost:8080"
)

$ErrorActionPreference = "Stop"
$projectRoot = Split-Path -Parent $PSScriptRoot
$envFile = Join-Path $projectRoot "backend\.env"
if (-not (Test-Path $envFile)) {
    throw "backend/.env not found. Configure the database and demo password first."
}
Get-Content $envFile | ForEach-Object {
    $line = $_.Trim()
    if ($line -and -not $line.StartsWith("#") -and $line.Contains("=")) {
        $name, $value = $line.Split("=", 2)
        [Environment]::SetEnvironmentVariable($name.Trim(), $value.Trim(), "Process")
    }
}
$demoPassword = [Environment]::GetEnvironmentVariable("DEMO_PASSWORD", "Process")
if (-not $demoPassword) { throw "DEMO_PASSWORD is empty in backend/.env" }

$script:passed = 0

function Assert($condition, $message) {
    if (-not $condition) { throw "ASSERT FAILED: $message" }
    $script:passed++
    Write-Host "  PASS: $message" -ForegroundColor Green
}

function Api($method, $path, $body, $token) {
    $headers = @{}
    if ($token) { $headers["Authorization"] = "Bearer $token" }
    $params = @{
        Uri = "$BaseUrl/api$path"
        Method = $method
        Headers = $headers
        ContentType = "application/json"
    }
    if ($null -ne $body) { $params["Body"] = ($body | ConvertTo-Json -Depth 10) }
    Invoke-RestMethod @params
}

function ExpectStatus($method, $path, $body, $token, $expected) {
    try {
        Api $method $path $body $token | Out-Null
        if ($expected -ne 200) { throw "Expected HTTP $expected but request succeeded" }
    } catch {
        $status = $_.Exception.Response.StatusCode.value__
        if ($status -ne $expected) { throw "Expected HTTP $expected but got $status for $path" }
    }
    $script:passed++
}

Write-Host "`n1. Authentication" -ForegroundColor Cyan
$customerLogin = Api "POST" "/auth/login" @{ email = "haseeb@example.com"; password = $demoPassword } $null
$customerToken = $customerLogin.token
Assert ($customerLogin.role -eq "CUSTOMER") "customer login returns CUSTOMER"

$aliLogin = Api "POST" "/auth/provider/login" @{ email = "ali.raza@provider.quickassist.pk"; password = $demoPassword } $null
$aliToken = $aliLogin.token
Assert ($aliLogin.role -eq "PROVIDER") "provider login returns PROVIDER"

$usmanLogin = Api "POST" "/auth/provider/login" @{ email = "usman.malik@provider.quickassist.pk"; password = $demoPassword } $null
$usmanToken = $usmanLogin.token

$adminLogin = Api "POST" "/auth/admin/login" @{ email = "admin.dispatch@roadside-assist.pk"; password = $demoPassword } $null
$adminToken = $adminLogin.token
Assert ($adminLogin.role -eq "ADMIN") "admin login returns ADMIN"

ExpectStatus "GET" "/provider/dashboard" $null $customerToken 403
ExpectStatus "GET" "/admin/dashboard" $null $customerToken 403
ExpectStatus "GET" "/admin/dashboard" $null $aliToken 403
Assert ((Api "GET" "/auth/me" $null $customerToken).email -eq "haseeb@example.com") "GET /auth/me returns the current user"

Write-Host "`n2. Customer request" -ForegroundColor Cyan
$services = Api "GET" "/services" $null $customerToken
$mechanic = $services | Where-Object { $_.name -like "Mechanic*" } | Select-Object -First 1
$vehicles = Api "GET" "/customer/vehicles" $null $customerToken
$vehicle = $vehicles | Where-Object { $_.isDefault } | Select-Object -First 1
if (-not $vehicle) { $vehicle = $vehicles[0] }
Assert ($null -ne $mechanic -and $null -ne $vehicle) "demo services and vehicles are available"

$requestBody = @{
    vehicleId = $vehicle.id
    serviceCategoryId = $mechanic.id
    problemType = "ENGINE_PROBLEM"
    paymentMethod = "CASH"
    description = "Smoke-test: engine will not start."
    landmark = "Near F-10 Markaz"
    address = "F-10 Markaz, Islamabad"
    latitude = 33.6938
    longitude = 73.0651
}
$request = Api "POST" "/customer/requests" $requestBody $customerToken
Assert ($request.status -eq "PENDING") "request starts as PENDING"
Assert ($request.statusHistory.Count -ge 1) "status history records the submission"

Write-Host "`n3. Provider matching and race safety" -ForegroundColor Cyan
$available = Api "GET" "/provider/requests/available" $null $aliToken
Assert (@($available | Where-Object { $_.id -eq $request.id }).Count -eq 1) "matching provider sees the request"

$accepted = Api "POST" "/provider/requests/$($request.id)/accept" $null $aliToken
Assert ($accepted.status -eq "ACCEPTED") "provider accepts the request"
ExpectStatus "POST" "/provider/requests/$($request.id)/accept" $null $usmanToken 409
Assert ((Api "GET" "/provider/earnings" $null $aliToken).totalEarned -ge 0) "earnings endpoint is reachable"

Write-Host "`n4. Status sequence" -ForegroundColor Cyan
ExpectStatus "PUT" "/provider/requests/$($request.id)/status" @{ status = "ARRIVED" } $aliToken 409
Api "PUT" "/provider/requests/$($request.id)/status" @{ status = "ON_THE_WAY" } $aliToken | Out-Null
Api "PUT" "/provider/requests/$($request.id)/status" @{ status = "ARRIVED" } $aliToken | Out-Null
$completed = Api "PUT" "/provider/requests/$($request.id)/status" @{ status = "COMPLETED" } $aliToken
Assert ($completed.status -eq "COMPLETED") "valid status sequence completes the request"
Assert ($completed.payment.status -eq "PENDING") "completion creates a PENDING payment"

$earningsBefore = Api "GET" "/provider/earnings" $null $aliToken
$paid = Api "POST" "/provider/requests/$($request.id)/payment/confirm" $null $aliToken
Assert ($paid.status -eq "PAID") "provider confirms cash payment"
$earningsAfter = Api "GET" "/provider/earnings" $null $aliToken
Assert ($earningsAfter.totalEarned -gt $earningsBefore.totalEarned) "earnings increase only after PAID"

Write-Host "`n5. Review" -ForegroundColor Cyan
$review = Api "POST" "/customer/requests/$($request.id)/review" @{
    rating = 5; comment = "Smoke test review"; tags = "Quick Response,Professional Service"
} $customerToken
Assert ($review.rating -eq 5) "customer submits a review"
ExpectStatus "POST" "/customer/requests/$($request.id)/review" @{ rating = 4 } $customerToken 409

Write-Host "`n6. Admin" -ForegroundColor Cyan
$dashboard = Api "GET" "/admin/dashboard" $null $adminToken
Assert ($dashboard.totalRequests -ge 1) "admin dashboard returns statistics"
$adminRequests = Api "GET" "/admin/requests" $null $adminToken
Assert (@($adminRequests | Where-Object { $_.id -eq $request.id }).Count -eq 1) "admin sees all requests"
$payments = Api "GET" "/admin/payments" $null $adminToken
Assert (@($payments | Where-Object { $_.status -eq "PAID" }).Count -ge 1) "admin sees payment records"

$pendingRequest = Api "POST" "/customer/requests" $requestBody $customerToken
$profiles = Api "GET" "/admin/provider-profiles" $null $adminToken
$eligible = $profiles | Where-Object {
    @($_.services | Where-Object { $_.categoryId -eq $mechanic.id -and $_.active }).Count -gt 0
} | Select-Object -First 1
Assert ($null -ne $eligible) "an eligible provider exists for admin assignment"
$assigned = Api "POST" "/admin/requests/$($pendingRequest.id)/assign" @{ providerId = $eligible.userId } $adminToken
Assert ($assigned.status -eq "ACCEPTED" -and $assigned.provider.id -eq $eligible.userId) "admin assigns an eligible provider"
ExpectStatus "POST" "/admin/requests/$($pendingRequest.id)/assign" @{ providerId = $eligible.userId } $adminToken 409

Write-Host "`nAll checks passed: $script:passed assertions." -ForegroundColor Green
