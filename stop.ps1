$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot

docker compose down
if ($LASTEXITCODE -ne 0) {
    Write-Host "Error al parar el docker" -ForegroundColor Red
    exit 1
}
Write-Host "Parado" -ForegroundColor Green
exit 0