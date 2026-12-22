# Pushes the backend source to a Hugging Face Docker Space.
# Usage:
#   .\scripts\push-hf-space.ps1 -Space <owner>/<space-name>
# Requires a Hugging Face write token (prompted if HF_TOKEN is not set).
param(
    [Parameter(Mandatory = $true)]
    [string]$Space
)

$ErrorActionPreference = "Stop"
$repoRoot = Split-Path -Parent $PSScriptRoot
$backend = Join-Path $repoRoot "backend"
$spaceReadme = Join-Path $repoRoot "deploy\huggingface\README.md"

if (-not $env:HF_TOKEN) {
    $secure = Read-Host "Paste your Hugging Face write token (input hidden)" -AsSecureString
    $bstr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
    try {
        $env:HF_TOKEN = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($bstr)
    } finally {
        [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr)
    }
}
if (-not $env:HF_TOKEN) {
    throw "A Hugging Face write token is required."
}

$owner = ($Space -split "/")[0]
$remote = "https://huggingface.co/spaces/$Space"
$authRemote = "https://${owner}:$($env:HF_TOKEN)@huggingface.co/spaces/$Space"
$work = Join-Path $env:TEMP ("hf-space-" + [guid]::NewGuid().ToString("N"))
New-Item -ItemType Directory -Path $work | Out-Null

Push-Location $work
try {
    git init -q
    git remote add origin $authRemote

    $heads = git ls-remote --heads origin main 2>$null
    if ($LASTEXITCODE -eq 0 -and $heads) {
        git fetch -q origin main
        git checkout -q -B main origin/main
    } else {
        git checkout -q -b main
    }

    Copy-Item (Join-Path $backend "Dockerfile") . -Force
    Copy-Item (Join-Path $backend "pom.xml") . -Force
    Copy-Item (Join-Path $backend ".dockerignore") . -Force
    Copy-Item (Join-Path $backend "src") . -Recurse -Force
    Copy-Item $spaceReadme (Join-Path $work "README.md") -Force

    git add -A
    git -c user.name="Kinetic Assist" -c user.email="deploy@kinetic-assist.local" commit -q -m "Deploy Kinetic Assist backend"
    git push -q -u origin main

    Write-Host "Pushed backend to $remote"
    Write-Host ("Space URL: https://huggingface.co/spaces/" + $Space)
    Write-Host ("Likely app URL: https://" + ($Space.ToLower() -replace '/', '-') + ".hf.space")
}
finally {
    Pop-Location
    Remove-Item -Recurse -Force $work -ErrorAction SilentlyContinue
}
