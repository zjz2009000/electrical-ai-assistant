param(
    [Parameter(Mandatory = $true)][string]$BackupZip,
    [string]$DataDirectory = "$HOME\.electrical-ai"
)

$ErrorActionPreference = 'Stop'

$lock = Join-Path $DataDirectory 'electrical-ai.lock.db'
if (Test-Path -LiteralPath $lock) {
    throw 'Application appears to be running. Stop it before restore.'
}
if (-not (Test-Path -LiteralPath $BackupZip)) {
    throw "Backup file not found: $BackupZip"
}

$temp = Join-Path ([System.IO.Path]::GetTempPath()) ('electrical-ai-restore-' + [guid]::NewGuid().ToString())
New-Item -ItemType Directory -Path $temp -Force | Out-Null

try {
    Expand-Archive -LiteralPath $BackupZip -DestinationPath $temp -Force
    $manifestPath = Join-Path $temp 'manifest.json'
    $databasePath = Join-Path $temp 'electrical-ai.mv.db'

    if (-not (Test-Path -LiteralPath $manifestPath) -or -not (Test-Path -LiteralPath $databasePath)) {
        throw 'Invalid backup: manifest or database missing.'
    }

    $manifest = Get-Content -LiteralPath $manifestPath -Raw -Encoding UTF8 | ConvertFrom-Json
    $actual = (Get-FileHash -LiteralPath $databasePath -Algorithm SHA256).Hash.ToLowerInvariant()
    if ($actual -ne [string]$manifest.sha256) {
        throw 'Backup checksum mismatch. Restore aborted.'
    }

    New-Item -ItemType Directory -Path $DataDirectory -Force | Out-Null
    $target = Join-Path $DataDirectory 'electrical-ai.mv.db'
    if (Test-Path -LiteralPath $target) {
        $safetyCopy = $target + '.before-restore-' + (Get-Date -Format 'yyyyMMdd-HHmmss')
        Copy-Item -LiteralPath $target -Destination $safetyCopy -Force
        Write-Host "Existing database copied to: $safetyCopy"
    }

    Copy-Item -LiteralPath $databasePath -Destination $target -Force
    Write-Host "Restore completed: $target" -ForegroundColor Green
    Write-Host "SHA-256: $actual"
} finally {
    Remove-Item -LiteralPath $temp -Recurse -Force -ErrorAction SilentlyContinue
}
