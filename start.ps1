$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
$Url = "http://localhost:8000"

function Assert-DockerRunning {
    $ErrorActionPreference = 'Continue'
    docker info 2>$null | Out-Null
    if ($LASTEXITCODE -ne 0) {
        Write-Host "Docker no responde. Arranca Docker Desktop e inténtalo de nuevo." -ForegroundColor Red
        exit 1
    }
}

function Initialize-EnvFile {
    if (!(Test-Path .env)) {
        Copy-Item .env.example .env
        Write-Host "Creado .env con claves de ejemplo ('cambiame'). Vale para uso local; cámbialas si quieres" -ForegroundColor Yellow
    }
}

function Start-Stack {
    Write-Host "Arrancando los contenedores (la primera vez tarda varios minutos)..." -ForegroundColor Cyan
    docker compose up -d --build --wait
    if ($LASTEXITCODE -ne 0) {
        Write-Host "Docker compose ha fallado, mira el error de arriba" -ForegroundColor Red
        exit 1
    }
    Write-Host "Todo arrancado" -ForegroundColor Green
}

# nginx solo mira la dirección de cada servicio al arrancar: si se han recreado, hay que reiniciarlo
function Restart-Proxy {
    docker compose restart frontend
    if ($LASTEXITCODE -ne 0) {
        Write-Host "No se pudo reiniciar frontend, mira el error de arriba" -ForegroundColor Red
        exit 1
    }
}

function Wait-ForWeb {
    Write-Host "Esperando a que la web responda..." -ForegroundColor Cyan
    for ($i = 0; $i -lt 60; $i++) {
        $code = curl.exe -s -o NUL -w "%{http_code}" "$Url/api/session"
        if ($code -eq "401") {
            return
        }
        Start-Sleep -Seconds 1
    }
    Write-Host "La web no respondió en 60 s. Puede que aún esté arrancando." -ForegroundColor Yellow
}

function Open-Web {
    Start-Process $Url
}

Assert-DockerRunning
Initialize-EnvFile
Start-Stack
Restart-Proxy
Wait-ForWeb
Open-Web
Write-Host "Listo: $Url (para parar, ejecuta stop.cmd)" -ForegroundColor Green
exit 0