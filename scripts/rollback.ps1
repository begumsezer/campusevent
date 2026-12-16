param(
    [Parameter(Mandatory)][string]$BackendImage,
    [Parameter(Mandatory)][string]$FrontendImage,
    [string]$Project = 'campusevent',
    [string]$HealthUrl = 'http://127.0.0.1:8088/health'
)

$ErrorActionPreference = 'Stop'
$started = [DateTimeOffset]::UtcNow
$env:BACKEND_IMAGE = $BackendImage
$env:FRONTEND_IMAGE = $FrontendImage

docker compose -p $Project up -d --no-build --wait --wait-timeout 570
if ($LASTEXITCODE -ne 0) { throw 'Compose did not restore the requested images.' }

$health = Invoke-RestMethod $HealthUrl -TimeoutSec 10
$elapsed = ([DateTimeOffset]::UtcNow - $started).TotalSeconds
if ($health.status -ne 'UP' -or $elapsed -gt 600) {
    throw "Rollback health criterion failed after $elapsed seconds."
}

[pscustomobject]@{
    backend = $BackendImage
    frontend = $FrontendImage
    startedUtc = $started.ToString('o')
    health = $health.status
    elapsedSeconds = [math]::Round($elapsed, 2)
} | ConvertTo-Json
