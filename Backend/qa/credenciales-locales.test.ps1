$ErrorActionPreference = 'Stop'
$global:DellaVitaMockCalls = @()
$global:DellaVitaMockFailure = $false
function docker {
    $global:DellaVitaMockCalls += ($args -join ' ')
    if ($global:DellaVitaMockFailure) { $global:LASTEXITCODE = 1 } else { $global:LASTEXITCODE = 0 }
}
$backend = Split-Path $PSScriptRoot -Parent
& (Join-Path $backend 'iniciar-postgres.ps1')
& (Join-Path $backend 'verificar-db.ps1')
$trace = $global:DellaVitaMockCalls -join "`n"
if ($trace -match 'ALTER\s+USER|PASSWORD=123') { throw 'No se permite cambiar contrasenas automaticamente.' }
if ($trace -notmatch 'POSTGRES_PASSWORD' -or $trace -notmatch 'POSTGRES_USER' -or $trace -notmatch 'POSTGRES_DB') { throw 'No se utilizan las credenciales configuradas.' }
$global:DellaVitaMockFailure = $true
$failed = $false
try { & (Join-Path $backend 'iniciar-postgres.ps1') } catch { $failed = $true }
if (!$failed) { throw 'La inicializacion debe fallar cuando Docker falla.' }
Write-Output 'QA_LOCAL_CREDENTIALS PASS'
$global:LASTEXITCODE = 0
