param(
    [string]$DataDirectory = "$HOME\.electrical-ai",
    [string]$BackupDirectory = "$HOME\.electrical-ai\backups"
)

$ErrorActionPreference = 'Stop'

$source = Join-Path $DataDirectory 'electrical-ai.mv.db'
$lock = Join-Path $DataDirectory 'electrical-ai.lock.db'

if (-not (Test-Path -LiteralPath $source)) {
    throw "Database file not found: $source"
}
if (Test-Path -LiteralPath $lock) {
    throw 'Application appears to be running. Stop it before backup.'
}

New-Item -ItemType Directory -Path $BackupDirectory -Force | Out-Null
$timestamp = Get-Date -Format 'yyyyMMdd-HHmmss'
$folder = Join-Path $BackupDirectory "electrical-ai-$timestamp"
$zip = $folder + '.zip'
New-Item -ItemType Directory -Path $folder -Force | Out-Null

try {
    $destination = Join-Path $folder 'electrical-ai.mv.db'
    Copy-Item -LiteralPath $source -Destination $destination -Force

    $hash = (Get-FileHash -LiteralPath $destination -Algorithm SHA256).Hash.ToLowerInvariant()
    $file = Get-Item -LiteralPath $destination
    $manifest = [ordered]@{
        appVersion = '0.6.0'
        createdAt = (Get-Date).ToString('o')
        sourceFile = $source
        databaseFile = $file.Name
        sha256 = $hash
        sizeBytes = $file.Length
    }

    $manifestJson = $manifest | ConvertTo-Json
    [System.IO.File]::WriteAllText(
        (Join-Path $folder 'manifest.json'),
        $manifestJson + [Environment]::NewLine,
        [System.Text.UTF8Encoding]::new($false)
    )

    Compress-Archive -Path (Join-Path $folder '*') -DestinationPath $zip -Force
} finally {
    Remove-Item -LiteralPath $folder -Recurse -Force -ErrorAction SilentlyContinue
}

Write-Host "Backup created: $zip" -ForegroundColor Green
Write-Host "SHA-256: $hash"
