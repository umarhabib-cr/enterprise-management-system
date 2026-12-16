$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

if (-not (Get-Command docker -ErrorAction SilentlyContinue)) {
    throw "Docker CLI not found. Install Docker Desktop, start it, then reopen PowerShell."
}
try { docker info *> $null } catch { throw "Docker daemon is not running. Start Docker Desktop and retry." }
if ($LASTEXITCODE -ne 0) { throw "Docker daemon is not running. Start Docker Desktop and retry." }

function New-Secret([int]$Bytes = 48) {
    $buffer = New-Object byte[] $Bytes
    $rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    try { $rng.GetBytes($buffer) } finally { $rng.Dispose() }
    [Convert]::ToBase64String($buffer)
}

if (-not (Test-Path ".env")) {
    $dbPassword = [Convert]::ToBase64String([System.Text.Encoding]::UTF8.GetBytes((New-Secret 32)))
    $jwtSecret = New-Secret 48
    @(
        "POSTGRES_DB=enterprise_management"
        "POSTGRES_USER=enterprise"
        "POSTGRES_PASSWORD=$dbPassword"
        "DB_URL=jdbc:postgresql://localhost:5432/enterprise_management"
        "DB_USERNAME=enterprise"
        "DB_PASSWORD=$dbPassword"
        "JWT_SECRET=$jwtSecret"
        "JWT_EXPIRATION_MS=3600000"
        "SERVER_PORT=8080"
    ) | Set-Content -Path ".env" -Encoding ascii
    Write-Host "Created .env with randomly generated local credentials."
}

docker compose config --quiet
if ($LASTEXITCODE -ne 0) { throw "Docker Compose configuration is invalid." }
docker compose up -d --build
if ($LASTEXITCODE -ne 0) { throw "Docker Compose failed to start." }

Write-Host "Waiting for the application health endpoint..."
$healthy = $false
for ($i = 0; $i -lt 60; $i++) {
    try {
        $response = Invoke-RestMethod -Uri "http://localhost:8080/actuator/health" -TimeoutSec 3
        if ($response.status -eq "UP") { $healthy = $true; break }
    } catch { Start-Sleep -Seconds 3 }
}
if (-not $healthy) {
    Write-Warning "Containers started, but the health endpoint did not become ready. Inspect: docker compose logs api db"
    exit 1
}
Write-Host "Application is healthy: http://localhost:8080/"
Write-Host "Swagger UI: http://localhost:8080/swagger-ui.html"
Write-Host "To stop without deleting database data: docker compose down"
