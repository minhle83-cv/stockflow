
param([switch]$Build)

$ErrorActionPreference = 'Stop'
$project = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
if ($project -ne 'D:\Java Folder\stockflow-final' -or (git -C $project branch --show-current) -ne 'feature/final') {
    throw 'Start StockFlow only from the Final project on feature/final.'
}
$listener = netstat -ano -p tcp | Select-String '^[ \t]*TCP\s+\S+:8081\s+\S+\s+LISTENING\s+\d+'
if ($listener) { throw 'Port 8081 is already in use. Check localhost:8081 before starting a second process.' }

. (Join-Path $PSScriptRoot 'LocalDatabase.ps1')
$dbPassword = Get-StockFlowDatabasePassword
$keyDir = Join-Path $env:LOCALAPPDATA 'StockFlowFinal'
$keyFile = Join-Path $keyDir 'demo-jwt-secret.dpapi'
if (-not (Test-Path -LiteralPath $keyFile)) {
    New-Item -ItemType Directory -Path $keyDir -Force | Out-Null
    $bytes = New-Object byte[] 48
    $rng = [Security.Cryptography.RandomNumberGenerator]::Create()
    try { $rng.GetBytes($bytes) } finally { $rng.Dispose() }
    ConvertTo-SecureString ([Convert]::ToBase64String($bytes)) -AsPlainText -Force |
        ConvertFrom-SecureString | Set-Content -LiteralPath $keyFile -Encoding ascii
}
$previousSecret = $env:JWT_SECRET
$previousDbPassword = $env:DB_PASSWORD
try {
    $secureKey = (Get-Content -Raw -LiteralPath $keyFile).Trim() | ConvertTo-SecureString
    $env:JWT_SECRET = [Net.NetworkCredential]::new('', $secureKey).Password
    $env:DB_PASSWORD = $dbPassword
    Push-Location -LiteralPath $project
    try {
        if ($Build) {
            & .\mvnw.cmd -B verify
            if ($LASTEXITCODE) { throw 'Maven verification failed.' }
        }
        $jar = Join-Path $project 'target\stockflow-0.0.1-SNAPSHOT.jar'
        if (-not (Test-Path -LiteralPath $jar)) { throw 'Build the Final JAR first by running Start-Final.ps1 -Build.' }
        & java -jar $jar '--server.port=8081' '--spring.datasource.url=jdbc:mysql://127.0.0.1:3306/stockflow_final_demo_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true' '--spring.jpa.hibernate.ddl-auto=validate' '--spring.sql.init.mode=never' '--app.seed-roles=false'
        if ($LASTEXITCODE) { throw "StockFlow exited with code $LASTEXITCODE." }
    } finally { Pop-Location }
} finally {
    $env:JWT_SECRET = $previousSecret
    $env:DB_PASSWORD = $previousDbPassword
}
