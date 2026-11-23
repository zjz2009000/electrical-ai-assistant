$ErrorActionPreference = 'Stop'

Write-Host '=== java on PATH ==='

$javaCommand = Get-Command java -ErrorAction Stop
Write-Host "java.exe: $($javaCommand.Source)"

$previousErrorActionPreference = $ErrorActionPreference

try {
    $ErrorActionPreference = 'Continue'
    $javaVersionOutput = & java -version 2>&1 |
        ForEach-Object { $_.ToString() }
} finally {
    $ErrorActionPreference = $previousErrorActionPreference
}

$javaVersionOutput | ForEach-Object {
    Write-Host $_
}

Write-Host "`n=== Maven runtime ==="

$mavenVersionOutput = & mvn -version 2>&1 |
    ForEach-Object { $_.ToString() }

if ($LASTEXITCODE -ne 0) {
    throw "mvn -version failed with exit code $LASTEXITCODE."
}

$mavenVersionOutput | ForEach-Object {
    Write-Host $_
}

$javaVersionLine = $mavenVersionOutput |
    Where-Object { $_ -match '^Java version:' } |
    Select-Object -First 1

if (-not $javaVersionLine) {
    throw 'Unable to determine the Java version used by Maven.'
}

$match = [regex]::Match(
    $javaVersionLine,
    '^Java version:\s+(?<major>\d+)(?:\.\d+)*'
)

if (-not $match.Success) {
    throw "Unable to parse Maven Java version: $javaVersionLine"
}

$majorVersion = [int]$match.Groups['major'].Value

if ($majorVersion -lt 21) {
    throw "Maven must run on Java 21 or newer. Actual: $javaVersionLine"
}

Write-Host "`n[OK] Maven is using Java $majorVersion." -ForegroundColor Green

if ($javaVersionOutput -match 'version "1\.8') {
    Write-Warning 'java.exe on PATH is Java 8. Use Maven or a Java 21 executable to run this project.'
}
