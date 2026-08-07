<#
.SYNOPSIS
    One-command runner for the Sarura backend (all services via docker-compose).

.EXAMPLES
    ./run.ps1              # first run: bootstraps .env, then builds+starts everything
    ./run.ps1               # subsequent runs: just starts everything (no rebuild)
    ./run.ps1 -Build         # rebuild images (after pulling/changing code) and start
    ./run.ps1 -Logs          # tail logs for all services
    ./run.ps1 -Down          # stop everything (keeps data)
    ./run.ps1 -Clean         # stop everything AND wipe the postgres volume
    ./run.ps1 -Status        # show which containers are up
#>

param(
    [switch]$Build,
    [switch]$Down,
    [switch]$Clean,
    [switch]$Logs,
    [switch]$Status
)

$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot

function Test-DockerAvailable {
    if (-not (Get-Command docker -ErrorAction SilentlyContinue)) {
        Write-Host "Docker was not found on PATH." -ForegroundColor Red
        Write-Host "Install Docker Desktop, then open a NEW terminal and try again:"
        Write-Host "  https://www.docker.com/products/docker-desktop/"
        exit 1
    }
    docker info *>$null
    if ($LASTEXITCODE -ne 0) {
        Write-Host "Docker is installed but doesn't seem to be running." -ForegroundColor Red
        Write-Host "Start Docker Desktop and wait for the whale icon to say 'running', then try again."
        exit 1
    }
}

function New-RandomBase64Secret([int]$byteCount) {
    $bytes = [byte[]]::new($byteCount)
    [System.Security.Cryptography.RandomNumberGenerator]::Fill($bytes)
    return [Convert]::ToBase64String($bytes)
}

function Initialize-EnvFile {
    if (Test-Path ".env") {
        return
    }

    Write-Host "No .env found - creating one from .env.example..." -ForegroundColor Yellow
    Copy-Item ".env.example" ".env"

    # These two can be generated automatically - no external account needed.
    $jwtSecret = (New-RandomBase64Secret 48) -replace '\+', '-' -replace '/', '_' -replace '=', ''
    $djangoSecret = New-RandomBase64Secret 50

    (Get-Content ".env") |
        ForEach-Object {
            if ($_ -match '^JWT_SECRET_KEY=$') { "JWT_SECRET_KEY=$jwtSecret" }
            elseif ($_ -match '^DJANGO_SECRET_KEY=$') { "DJANGO_SECRET_KEY=$djangoSecret" }
            else { $_ }
        } | Set-Content ".env"

    Write-Host ""
    Write-Host "Generated JWT_SECRET_KEY and DJANGO_SECRET_KEY automatically." -ForegroundColor Green
    Write-Host "You still need to edit .env and fill in manually:" -ForegroundColor Yellow
    Write-Host "  - AWS_ACCESS_KEY_ID / AWS_SECRET_ACCESS_KEY   (camera-service S3 uploads)"
    Write-Host "  - PLANT_ID_API_KEY                             (get one at https://web.plant.id/)"
    Write-Host ""
    Write-Host "Edit sarura-backend\.env now, then re-run: .\run.ps1" -ForegroundColor Yellow
    exit 0
}

Test-DockerAvailable
Initialize-EnvFile

if ($Down) {
    docker compose down
    exit $LASTEXITCODE
}

if ($Clean) {
    Write-Host "This also deletes the postgres-data volume (all local DB data)." -ForegroundColor Yellow
    docker compose down -v
    exit $LASTEXITCODE
}

if ($Logs) {
    docker compose logs -f
    exit $LASTEXITCODE
}

if ($Status) {
    docker compose ps
    exit $LASTEXITCODE
}

Write-Host "Starting all Sarura backend services..." -ForegroundColor Cyan
if ($Build) {
    docker compose up -d --build
} else {
    docker compose up -d
}
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Host ""
Write-Host "Containers:" -ForegroundColor Cyan
docker compose ps

Write-Host ""
Write-Host "Services (allow a minute for everything to finish registering with Eureka):" -ForegroundColor Cyan
Write-Host "  api-gateway            http://localhost:8866"
Write-Host "  eureka dashboard       http://localhost:8761"
Write-Host "  user-management        http://localhost:8822/swagger-ui.html"
Write-Host "  camera-service         http://localhost:8877/swagger-ui.html"
Write-Host "  activities-service     http://localhost:8855/swagger-ui.html"
Write-Host "  market-service         http://localhost:8800/swagger-ui.html"
Write-Host "  notification-service   http://localhost:8833/swagger-ui.html"
Write-Host "  ai-detection (Django)  http://localhost:8000/swagger-ui/"
Write-Host ""
Write-Host "Logs:    .\run.ps1 -Logs"
Write-Host "Status:  .\run.ps1 -Status"
Write-Host "Stop:    .\run.ps1 -Down"
