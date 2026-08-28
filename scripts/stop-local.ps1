$ErrorActionPreference = 'Stop'
$repoRoot = Split-Path -Parent $PSScriptRoot
$localDir = Join-Path $repoRoot '.local'
foreach ($name in @('backend','runner','console')) {
    $pidFile = Join-Path $localDir "$name.pid"
    if (Test-Path $pidFile) {
        $processId = Get-Content $pidFile | Select-Object -First 1
        Stop-Process -Id ([int]$processId) -Force -ErrorAction SilentlyContinue
        Remove-Item -LiteralPath $pidFile -Force -ErrorAction SilentlyContinue
    }
}
docker compose -f (Join-Path $repoRoot 'docker-compose.yml') down
Write-Output 'Local services stopped.'
