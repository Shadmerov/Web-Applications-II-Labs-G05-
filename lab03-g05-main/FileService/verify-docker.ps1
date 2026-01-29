# PowerShell script to verify Docker Compose setup
# This script checks if Docker is running and starts the services

Write-Host "Checking Docker status..." -ForegroundColor Cyan

# Check if Docker is running
try {
    $dockerInfo = docker info 2>&1
    if ($LASTEXITCODE -ne 0) {
        Write-Host "ERROR: Docker Desktop is not running!" -ForegroundColor Red
        Write-Host "Please start Docker Desktop and try again." -ForegroundColor Yellow
        exit 1
    }
    Write-Host "Docker is running" -ForegroundColor Green
} catch {
    Write-Host "ERROR: Docker is not installed or not accessible!" -ForegroundColor Red
    exit 1
}

$rootPath = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
$composeFile = Join-Path $rootPath "docker-compose.yaml"

Write-Host "`nStarting Docker Compose services..." -ForegroundColor Cyan
docker compose -f $composeFile up -d

if ($LASTEXITCODE -eq 0) {
    Write-Host "`nWaiting for services to be ready..." -ForegroundColor Cyan
    Start-Sleep -Seconds 5
    
    Write-Host "`nChecking service health..." -ForegroundColor Cyan
    
    # Check PostgreSQL
    Write-Host "Checking PostgreSQL..." -ForegroundColor Yellow
    $pgStatus = docker ps --filter "name=lab03-postgres" --format "{{.Status}}"
    if ($pgStatus) {
        Write-Host "  PostgreSQL: $pgStatus" -ForegroundColor Green
    } else {
        Write-Host "  PostgreSQL: Not running" -ForegroundColor Red
    }
    
    # Check MinIO
    Write-Host "Checking MinIO..." -ForegroundColor Yellow
    $minioStatus = docker ps --filter "name=lab02-minio" --format "{{.Status}}"
    if ($minioStatus) {
        Write-Host "  MinIO: $minioStatus" -ForegroundColor Green
    } else {
        Write-Host "  MinIO: Not running" -ForegroundColor Red
    }
    
    Write-Host "`nService URLs:" -ForegroundColor Cyan
    Write-Host "  PostgreSQL: localhost:5432" -ForegroundColor White
    Write-Host "  MinIO API: http://localhost:9000" -ForegroundColor White
    Write-Host "  MinIO Console: http://localhost:9001" -ForegroundColor White
    Write-Host "  MinIO Credentials: minioadmin / minioadmin" -ForegroundColor White
    
    Write-Host "`nTo stop services, run: docker compose -f $composeFile down" -ForegroundColor Yellow
} else {
    Write-Host "Failed to start Docker Compose services!" -ForegroundColor Red
    exit 1
}

