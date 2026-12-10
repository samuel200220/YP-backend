# Charge .env.local et demarre le backend YowPainter.
$backendRoot = Resolve-Path (Join-Path $PSScriptRoot "..")
$envFile = Join-Path $backendRoot ".env.local"
if (-not (Test-Path $envFile)) {
    Write-Error "Fichier .env.local introuvable. Copiez .env.example vers .env.local"
    exit 1
}

. (Join-Path $PSScriptRoot "Import-EnvironmentFile.ps1")
Import-EnvironmentFile -Path $envFile

Set-Location $backendRoot

Write-Host "Kernel: $env:KSM_KERNEL_BASE_URL"
Write-Host "Backend PORT: $env:PORT"
mvn spring-boot:run
