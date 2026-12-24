
$ErrorActionPreference = 'Stop'
$password = Read-Host 'Enter your local MySQL password for StockFlow Final' -AsSecureString
if ($password.Length -eq 0) { throw 'A local MySQL password is required.' }
$directory = Join-Path $env:LOCALAPPDATA 'StockFlowFinal'
New-Item -ItemType Directory -Path $directory -Force | Out-Null
$password | ConvertFrom-SecureString |
    Set-Content -LiteralPath (Join-Path $directory 'db-password.dpapi') -Encoding ascii
Write-Output 'Saved the MySQL credential for this Windows user via DPAPI.'
