#!/usr/bin/env pwsh
$ErrorActionPreference = 'Stop'

# P0-T16 dev seed runner. Gated to dev profile; idempotent.
if ($env:KC_SEED_PROFILE -ne 'dev') {
  Write-Error 'Refusing to run: set $env:KC_SEED_PROFILE=''dev'' for local/dev only.'
  exit 2
}

$root = Resolve-Path (Join-Path $PSScriptRoot '../../..')
$composeFile = if ($env:COMPOSE_FILE) { $env:COMPOSE_FILE } else { Join-Path $root 'deploy/compose/docker-compose.dev.yml' }
$envFile = if ($env:ENV_FILE) { $env:ENV_FILE } else { Join-Path $root 'deploy/compose/.env' }
$seedSql = if ($env:SEED_SQL) { $env:SEED_SQL } else { Join-Path $root 'scripts/seed/dev/seed-dev.sql' }

if (-not (Test-Path $envFile)) { Write-Error "Missing $envFile. Copy deploy/compose/.env.example to deploy/compose/.env first."; exit 2 }
if (-not (Test-Path $seedSql)) { Write-Error "Missing seed file: $seedSql"; exit 2 }

# Load POSTGRES_USER from .env for the psql invocation (no secrets printed).
Get-Content $envFile | ForEach-Object {
  if ($_ -match '^\s*POSTGRES_USER\s*=\s*(.+?)\s*$') { $env:POSTGRES_USER = $Matches[1] }
}
if (-not $env:POSTGRES_USER) { Write-Error 'POSTGRES_USER missing from .env'; exit 2 }

Write-Host 'Applying dev seed (idempotent) to khmercraft...'
Get-Content -Raw $seedSql | docker compose -f $composeFile exec -T postgres sh -c 'psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d khmercraft'
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
Write-Host 'Dev seed applied.'
