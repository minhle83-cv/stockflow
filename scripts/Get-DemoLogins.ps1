$ErrorActionPreference = 'Stop'
$file = Join-Path $env:LOCALAPPDATA 'StockFlowFinal\demo-logins.dpapi.json'
$secrets = Get-Content -Raw -LiteralPath $file | ConvertFrom-Json
foreach ($entry in @(
    @{Role='ADMIN'; Username='demo.admin'},
    @{Role='WAREHOUSE'; Username='demo.warehouse'},
    @{Role='SALES'; Username='demo.sales'}
)) {
    $protectedValue = $secrets.($entry.Role) | ConvertTo-SecureString
    [pscustomobject]@{
        Username = $entry.Username
        Password = [Net.NetworkCredential]::new('', $protectedValue).Password
    }
}
