$ErrorActionPreference = 'Stop'
Push-Location $PSScriptRoot
try {
    docker compose up -d --wait postgres
    if ($LASTEXITCODE -ne 0) { throw 'PostgreSQL no inicio correctamente.' }
    docker compose exec -T postgres sh -c 'PGPASSWORD="$POSTGRES_PASSWORD" psql -h 127.0.0.1 -U "$POSTGRES_USER" -d "$POSTGRES_DB" -v ON_ERROR_STOP=1 -c "SELECT 1;"'
    if ($LASTEXITCODE -ne 0) { throw 'Las credenciales configuradas no coinciden con la base existente. No se modificaron contrasenas.' }
    Write-Host 'PostgreSQL listo.' -ForegroundColor Green
} finally {
    Pop-Location
}
