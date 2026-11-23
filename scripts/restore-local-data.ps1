$ErrorActionPreference = 'Stop'
param(
    [Parameter(Mandatory=$true)][string]$BackupZip,
    [string]$DataDirectory = (Join-Path $HOME '.electrical-ai')
)

$lock = Join-Path $DataDirectory 'electrical-ai.lock.db'
if (Test-Path $lock) { throw 'Application appears to be running. Stop it before restore.' }
if (-not (Test-Path $BackupZip)) { throw "Backup file not found: $BackupZip" }
$temp = Join-Path ([IO.Path]::GetTempPath()) ('electrical-ai-restore-' + [guid]::NewGuid())
New-Item -ItemType Directory -Path $temp -Force | Out-Null
try {
    Expand-Archive -LiteralPath $BackupZip -DestinationPath $temp -Force
    $manifestPath = Join-Path $temp 'manifest.json'
    $databasePath = Join-Path $temp 'electrical-ai.mv.db'
    if (-not (Test-Path $manifestPath) -or -not (Test-Path $databasePath)) { throw 'Invalid backup: manifest or database missing.' }
    $manifest = Get-Content -LiteralPath $manifestPath -Raw -Encoding UTF8 | ConvertFrom-Json
    $actual = (Get-FileHash -LiteralPath $databasePath -Algorithm SHA256).Hash.ToLowerInvariant()
    if ($actual -ne [string]$manifest.sha256) { throw 'Backup checksum mismatch. Restore aborted.' }
    New-Item -ItemType Directory -Path $DataDirectory -Force | Out-Null
    $target = Join-Path $DataDirectory 'electrical-ai.mv.db'
    if (Test-Path $target) { Copy-Item -LiteralPath $target -Destination ($target + '.before-restore-' + (Get-Date -Format 'yyyyMMdd-HHmmss')) -Force }
    Copy-Item -LiteralPath $databasePath -Destination $target -Force
    Write-Host "Restore completed: $target" -ForegroundColor Green
    Write-Host "SHA-256: $actual"
} finally {
    Remove-Item -LiteralPath $temp -Recurse -Force -ErrorAction SilentlyContinue
}
