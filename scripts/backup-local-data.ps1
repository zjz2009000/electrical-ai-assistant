$ErrorActionPreference = 'Stop'
param(
    [string]$DataDirectory = (Join-Path $HOME '.electrical-ai'),
    [string]$BackupDirectory = (Join-Path $HOME '.electrical-ai\backups')
)

$source = Join-Path $DataDirectory 'electrical-ai.mv.db'
$lock = Join-Path $DataDirectory 'electrical-ai.lock.db'
if (-not (Test-Path $source)) { throw "Database file not found: $source" }
if (Test-Path $lock) { throw 'Application appears to be running. Stop it before backup.' }
New-Item -ItemType Directory -Path $BackupDirectory -Force | Out-Null
$timestamp = Get-Date -Format 'yyyyMMdd-HHmmss'
$folder = Join-Path $BackupDirectory "electrical-ai-$timestamp"
New-Item -ItemType Directory -Path $folder -Force | Out-Null
$destination = Join-Path $folder 'electrical-ai.mv.db'
Copy-Item -LiteralPath $source -Destination $destination -Force
$hash = (Get-FileHash -LiteralPath $destination -Algorithm SHA256).Hash.ToLowerInvariant()
$file = Get-Item -LiteralPath $destination
$manifest = [ordered]@{ appVersion='0.6.0'; createdAt=(Get-Date).ToString('o'); sourceFile=$source; databaseFile=$file.Name; sha256=$hash; sizeBytes=$file.Length }
$manifest | ConvertTo-Json | Set-Content -LiteralPath (Join-Path $folder 'manifest.json') -Encoding UTF8
Compress-Archive -Path (Join-Path $folder '*') -DestinationPath ($folder + '.zip') -Force
Remove-Item -LiteralPath $folder -Recurse -Force
Write-Host "Backup created: $folder.zip" -ForegroundColor Green
Write-Host "SHA-256: $hash"
