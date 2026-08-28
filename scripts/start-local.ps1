$ErrorActionPreference = 'Stop'
$repoRoot = Split-Path -Parent $PSScriptRoot
$localDir = Join-Path $repoRoot '.local'
New-Item -ItemType Directory -Force -Path $localDir | Out-Null

docker compose -f (Join-Path $repoRoot 'docker-compose.yml') up -d redis

$backend = Start-Process -FilePath 'mvn' -ArgumentList '-pl','backend','spring-boot:run' -WorkingDirectory $repoRoot -PassThru -WindowStyle Hidden
$runner = Start-Process -FilePath 'mvn' -ArgumentList '-pl','runner','spring-boot:run' -WorkingDirectory $repoRoot -PassThru -WindowStyle Hidden
$console = Start-Process -FilePath 'npm' -ArgumentList 'run','dev' -WorkingDirectory (Join-Path $repoRoot 'console') -PassThru -WindowStyle Hidden

$backend.Id | Set-Content (Join-Path $localDir 'backend.pid')
$runner.Id | Set-Content (Join-Path $localDir 'runner.pid')
$console.Id | Set-Content (Join-Path $localDir 'console.pid')
Write-Output 'Local services started.'
