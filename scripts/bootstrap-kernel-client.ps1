# Cree la ClientApplication YowPainter a partir des variables d'environnement.

$ErrorActionPreference = "Stop"
$backendRoot = Resolve-Path (Join-Path $PSScriptRoot "..")
. (Join-Path $PSScriptRoot "Import-EnvironmentFile.ps1")
Import-EnvironmentFile -Path (Join-Path $backendRoot ".env.local")

$requiredVariables = @(
    "KSM_KERNEL_BASE_URL",
    "KSM_KERNEL_TENANT_ID",
    "KSM_KERNEL_BOOTSTRAP_ADMIN_USERNAME",
    "KSM_KERNEL_BOOTSTRAP_ADMIN_PASSWORD",
    "KSM_KERNEL_BOOTSTRAP_CLIENT_ID",
    "KSM_KERNEL_BOOTSTRAP_API_KEY",
    "KSM_KERNEL_CLIENT_ID",
    "KSM_KERNEL_API_KEY"
)
foreach ($name in $requiredVariables) {
    if ([string]::IsNullOrWhiteSpace([System.Environment]::GetEnvironmentVariable($name, "Process"))) {
        throw "La variable d'environnement $name est requise."
    }
}

$kernelBaseUrl = $env:KSM_KERNEL_BASE_URL.TrimEnd("/")
$tenantId = $env:KSM_KERNEL_TENANT_ID
$bootstrapHeaders = @{
    "X-Client-Id" = $env:KSM_KERNEL_BOOTSTRAP_CLIENT_ID
    "X-Api-Key"   = $env:KSM_KERNEL_BOOTSTRAP_API_KEY
    "X-Tenant-Id" = $tenantId
}

function Invoke-KernelJson {
    param(
        [string]$Method,
        [string]$Uri,
        [hashtable]$Headers,
        [object]$Body = $null
    )
    $params = @{
        Method      = $Method
        Uri         = $Uri
        Headers     = $Headers
        ContentType = "application/json"
    }
    if ($null -ne $Body) {
        $params.Body = ($Body | ConvertTo-Json -Depth 10 -Compress)
    }
    return Invoke-RestMethod @params
}

Write-Host "Connexion platform-admin sur $kernelBaseUrl ..."
$login = Invoke-KernelJson -Method POST -Uri "$kernelBaseUrl/api/auth/login" -Headers $bootstrapHeaders -Body @{
    principal = $env:KSM_KERNEL_BOOTSTRAP_ADMIN_USERNAME
    password  = $env:KSM_KERNEL_BOOTSTRAP_ADMIN_PASSWORD
}

$accessToken = $login.data.accessToken
if (-not $accessToken -and $login.data.mfaToken) {
    Write-Host "MFA requis. Confirmation avec codePreview ..."
    $mfa = Invoke-KernelJson -Method POST -Uri "$kernelBaseUrl/api/auth/login/mfa/confirm" -Headers $bootstrapHeaders -Body @{
        mfaToken = $login.data.mfaToken
        code     = $login.data.codePreview
    }
    $accessToken = $mfa.data.accessToken
}

if (-not $accessToken) {
    throw "Impossible d'obtenir un accessToken platform-admin."
}

$adminHeaders = $bootstrapHeaders.Clone()
$adminHeaders["Authorization"] = "Bearer $accessToken"

Write-Host "Creation ClientApplication $env:KSM_KERNEL_CLIENT_ID ..."
try {
    Invoke-KernelJson -Method POST -Uri "$kernelBaseUrl/api/client-applications" -Headers $adminHeaders -Body @{
        clientId        = $env:KSM_KERNEL_CLIENT_ID
        name            = "YowPainter Backend"
        description     = "Backend marketplace YowPainter connecte au kernel"
        clientSecret    = $env:KSM_KERNEL_API_KEY
        allowedServices = @(
            "ORGANIZATION",
            "SETTINGS",
            "COMMERCIAL",
            "PRODUCT",
            "SALES",
            "NOTIFICATION",
            "ADMINISTRATION"
        )
    } | Out-Null
    Write-Host "ClientApplication creee. clientId=$env:KSM_KERNEL_CLIENT_ID"
}
catch {
    $responseBody = $_.ErrorDetails.Message
    if ($responseBody -match "MFA_REQUIRED_FOR_ADMIN") {
        Write-Host "Le compte platform-admin doit avoir le MFA active dans le kernel avant de creer une ClientApplication."
        throw "Activation MFA requise pour le compte platform-admin."
    }
    $status = $_.Exception.Response.StatusCode.value__
    if ($status -eq 409) {
        Write-Host "ClientApplication $env:KSM_KERNEL_CLIENT_ID existe deja. Verifiez KSM_KERNEL_API_KEY."
        exit 0
    }
    throw
}

Write-Host "Client cree. KSM_KERNEL_API_KEY est configure dans l'environnement et n'est pas affiche."
