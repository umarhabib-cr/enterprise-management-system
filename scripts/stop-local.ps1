$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root
if (-not (Get-Command docker -ErrorAction SilentlyContinue)) { throw "Docker CLI not found." }
docker compose down
if ($LASTEXITCODE -ne 0) { throw "Docker Compose could not stop the local stack." }
Write-Host "Local containers stopped. The PostgreSQL volume and data were preserved."
