[CmdletBinding()]
param(
    [string]$Maven = 'mvn.cmd',
    [string]$GatewayUrl = 'http://127.0.0.1:9080',
    [string]$Upstream = 'http://demo-app.apisix.svc.cluster.local:5678'
)
$ErrorActionPreference = 'Stop'
if (-not $env:APISIX_ADMIN_URL -or -not $env:APISIX_ADMIN_KEY) {
    throw 'Set APISIX_ADMIN_URL and APISIX_ADMIN_KEY for the local APISIX test cluster.'
}
$original = @($env:RAVEL_RUN_APISIX_SMOKE, $env:APISIX_GATEWAY_URL, $env:APISIX_SMOKE_UPSTREAM)
Push-Location (Join-Path $PSScriptRoot '../..')
try {
    $env:RAVEL_RUN_APISIX_SMOKE = 'true'
    $env:APISIX_GATEWAY_URL = $GatewayUrl.TrimEnd('/')
    $env:APISIX_SMOKE_UPSTREAM = $Upstream
    & $Maven -pl ravel-starters/ravel-apisix-starter '-Dtest=ApisixLiveSmokeTest' test
    if ($LASTEXITCODE -ne 0) { throw 'APISIX smoke test failed. Check the test report and temporary resources.' }
} finally {
    $env:RAVEL_RUN_APISIX_SMOKE, $env:APISIX_GATEWAY_URL, $env:APISIX_SMOKE_UPSTREAM = $original
    Pop-Location
}
