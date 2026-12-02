# Respaldo semanal de la base de Postres Mor (PostgreSQL en Railway u otra).
#
# Uso:
#   1. Define la URL pública de Postgres (una sola vez en tu PC), por ejemplo:
#        [Environment]::SetEnvironmentVariable('POSTRES_MOR_DATABASE_URL',
#          'postgresql://usuario:clave@host:puerto/railway', 'User')
#      O pásala al ejecutar:
#        $env:POSTRES_MOR_DATABASE_URL = 'postgresql://...'
#        .\scripts\respaldo.ps1
#   2. (Opcional) Define POSTRES_MOR_RESPALDOS a la carpeta destino
#      (OneDrive/Drive). Por defecto: Documents\PostresMor-respaldos
#   3. Programa este script en el Programador de tareas de Windows (semanal).
#
# Requiere pg_dump en el PATH (PostgreSQL client tools).

$ErrorActionPreference = 'Stop'

$url = $env:POSTRES_MOR_DATABASE_URL
if (-not $url) {
    Write-Error "Falta POSTRES_MOR_DATABASE_URL. Ejemplo: postgresql://user:pass@host:5432/railway"
}

$destino = $env:POSTRES_MOR_RESPALDOS
if (-not $destino) {
    $destino = Join-Path $env:USERPROFILE 'Documents\PostresMor-respaldos'
}
New-Item -ItemType Directory -Force -Path $destino | Out-Null

$pgDump = Get-Command pg_dump -ErrorAction SilentlyContinue
if (-not $pgDump) {
    Write-Error "No se encontró pg_dump en el PATH. Instala las herramientas cliente de PostgreSQL."
}

$fecha = Get-Date -Format 'yyyy-MM-dd'
$archivo = Join-Path $destino "respaldo_$fecha.sql"

Write-Host "Creando respaldo en $archivo ..."
& pg_dump --no-owner --no-acl --format=plain --file=$archivo $url
if ($LASTEXITCODE -ne 0) {
    Write-Error "pg_dump falló con código $LASTEXITCODE"
}

# Conservar solo los últimos 8 respaldos
Get-ChildItem -Path $destino -Filter 'respaldo_*.sql' |
    Sort-Object LastWriteTime -Descending |
    Select-Object -Skip 8 |
    Remove-Item -Force

Write-Host "Listo: $archivo ($([math]::Round((Get-Item $archivo).Length / 1KB, 1)) KB)"
Write-Host "Para probar restauración local: docker compose up -d db && psql `$env:DB_URL -f `"$archivo`""
