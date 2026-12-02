$ErrorActionPreference = 'Stop'
Push-Location $PSScriptRoot
try {
    docker compose ps postgres
    if ($LASTEXITCODE -ne 0) { throw 'No fue posible consultar PostgreSQL.' }
    docker compose exec -T postgres sh -c 'PGPASSWORD="$POSTGRES_PASSWORD" psql -h 127.0.0.1 -U "$POSTGRES_USER" -d "$POSTGRES_DB" -v ON_ERROR_STOP=1 -c "SELECT current_user, current_database(), version();"'
    if ($LASTEXITCODE -ne 0) { throw 'La autenticacion TCP fallo.' }
    docker compose exec -T postgres sh -c 'PGPASSWORD="$POSTGRES_PASSWORD" psql -h 127.0.0.1 -U "$POSTGRES_USER" -d "$POSTGRES_DB" -v ON_ERROR_STOP=1 -c "\dt"'
    if ($LASTEXITCODE -ne 0) { throw 'No fue posible consultar las tablas.' }
} finally {
    Pop-Location
}
