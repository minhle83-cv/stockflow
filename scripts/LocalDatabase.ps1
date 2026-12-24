
function Get-StockFlowDatabasePassword {
    $provided = $env:DB_PASSWORD
    if ($provided) { return $provided }
    $credentialFile = Join-Path $env:LOCALAPPDATA 'StockFlowFinal\db-password.dpapi'
    if (-not (Test-Path -LiteralPath $credentialFile)) {
        throw 'Set DB_PASSWORD in this session or run scripts/Set-LocalDatabase.ps1 first.'
    }
    $securePassword = (Get-Content -Raw -LiteralPath $credentialFile).Trim() | ConvertTo-SecureString
    return [Net.NetworkCredential]::new('', $securePassword).Password
}
