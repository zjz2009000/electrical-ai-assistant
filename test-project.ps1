$baseUrl = "http://localhost:8090"

Write-Host "1. Checking service health..."
$health = Invoke-RestMethod -Uri "$baseUrl/actuator/health"
$health | ConvertTo-Json

Write-Host "2. Generating electrical design..."
$response = Invoke-RestMethod `
  -Method Post `
  -Uri "$baseUrl/api/v1/drawings/design" `
  -ContentType "application/json; charset=utf-8" `
  -InFile ".\examples\design-request.json"

$response |
  ConvertTo-Json -Depth 20 |
  Set-Content ".\design-response.json" -Encoding UTF8

$response.spec |
  ConvertTo-Json -Depth 20 |
  Set-Content ".\spec.json" -Encoding UTF8

Write-Host "3. Generating SVG preview..."
Invoke-WebRequest `
  -Method Post `
  -Uri "$baseUrl/api/v1/drawings/preview.svg" `
  -ContentType "application/json; charset=utf-8" `
  -InFile ".\spec.json" `
  -OutFile ".\preview.svg"

Write-Host "4. Exporting DXF..."
Invoke-WebRequest `
  -Method Post `
  -Uri "$baseUrl/api/v1/drawings/export.dxf" `
  -ContentType "application/json; charset=utf-8" `
  -InFile ".\spec.json" `
  -OutFile ".\drawing.dxf"

Write-Host "Done."
Write-Host "SVG: $((Resolve-Path '.\preview.svg').Path)"
Write-Host "DXF: $((Resolve-Path '.\drawing.dxf').Path)"

Start-Process ".\preview.svg"