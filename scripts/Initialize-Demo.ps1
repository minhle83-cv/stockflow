$ErrorActionPreference = 'Stop'
$project = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
if ($project -ne 'D:\Java Folder\stockflow-final' -or (git -C $project branch --show-current) -ne 'feature/final') {
    throw 'Run this script from the StockFlow Final project on feature/final.'
}

$mysql = (Get-Command mysql.exe -ErrorAction SilentlyContinue).Source
if (-not $mysql) { $mysql = 'C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe' }
. (Join-Path $PSScriptRoot 'LocalDatabase.ps1')
$localPassword = Get-StockFlowDatabasePassword
$databaseUser = if ($env:DB_USERNAME) { $env:DB_USERNAME } else { 'root' }
$mysqlArgs = @('--no-defaults','-h','127.0.0.1','-P','3306','-u',$databaseUser,'--batch','--skip-column-names')
$previousMysqlPassword = $env:MYSQL_PWD
$env:MYSQL_PWD = $localPassword
$roles = @('ADMIN', 'WAREHOUSE', 'SALES')
try {
    $exists = & $mysql @mysqlArgs --execute="SELECT SCHEMA_NAME FROM information_schema.SCHEMATA WHERE SCHEMA_NAME='stockflow_final_demo_db';"
    if ($LASTEXITCODE) { throw 'MySQL preflight failed.' }
    if ($exists) { throw 'stockflow_final_demo_db already exists. Existing data was left untouched.' }

    $keyDir = Join-Path $env:LOCALAPPDATA 'StockFlowFinal'
    New-Item -ItemType Directory -Path $keyDir -Force | Out-Null
    $credentialFile = Join-Path $keyDir 'demo-logins.dpapi.json'
    if (Test-Path -LiteralPath $credentialFile) { throw 'A local demo credential file already exists. Review it before initializing.' }
    $mavenRepo = Join-Path $env:USERPROFILE '.m2\repository'
    $cryptoJar = Join-Path $mavenRepo 'org\springframework\security\spring-security-crypto\7.1.2\spring-security-crypto-7.1.2.jar'
    $loggingJar = Join-Path $mavenRepo 'commons-logging\commons-logging\1.3.6\commons-logging-1.3.6.jar'
    if (-not (Test-Path -LiteralPath $cryptoJar) -or -not (Test-Path -LiteralPath $loggingJar)) {
        throw 'Resolve the project dependencies with Maven before initializing the demo.'
    }

    $protected = [ordered]@{}
    $rng = [Security.Cryptography.RandomNumberGenerator]::Create()
    try {
        foreach ($role in $roles) {
            $bytes = New-Object byte[] 18
            $rng.GetBytes($bytes)
            $password = [Convert]::ToBase64String($bytes)
            [Environment]::SetEnvironmentVariable("STOCKFLOW_DEMO_$role", $password, 'Process')
            $protected[$role] = ConvertTo-SecureString $password -AsPlainText -Force | ConvertFrom-SecureString
        }
    } finally { $rng.Dispose() }
    $hashes = @(java -cp "$cryptoJar;$loggingJar" (Join-Path $PSScriptRoot 'DemoPasswords.java'))
    if ($LASTEXITCODE -or $hashes.Count -ne 3 -or @($hashes | Where-Object { $_ -cnotmatch '^\$2[aby]\$\d{2}\$[./a-zA-Z0-9]{53}$' }).Count) {
        throw 'BCrypt credential generation failed.'
    }

    $protected | ConvertTo-Json | Set-Content -LiteralPath $credentialFile -Encoding ascii
    $schema = Get-Content -Raw -LiteralPath (Join-Path $project 'database/01-schema.sql')
    $system = Get-Content -Raw -LiteralPath (Join-Path $project 'database/02-system.sql')
    $demo = Get-Content -Raw -LiteralPath (Join-Path $project 'database/03-demo.sql')
    $accounts = "SET @admin_hash='$($hashes[0])', @warehouse_hash='$($hashes[1])', @sales_hash='$($hashes[2])';"
    ($schema + "`n" + $accounts + "`n" + $system + "`n" + $demo) | & $mysql @mysqlArgs
    if ($LASTEXITCODE) { throw 'Demo initialization stopped. Review the existing schema before retrying.' }
    Write-Output 'Initialized stockflow_final_demo_db. Use scripts/Get-DemoLogins.ps1 in your own terminal.'
} finally {
    $env:MYSQL_PWD = $previousMysqlPassword
    foreach ($role in $roles) { [Environment]::SetEnvironmentVariable("STOCKFLOW_DEMO_$role", $null, 'Process') }
}
