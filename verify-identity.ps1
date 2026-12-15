# Run from PowerShell with Java 21, Maven and local PostgreSQL binaries.
param([string]$PgBin = 'C:\Program Files\PostgreSQL\18\bin')
$ErrorActionPreference = 'Stop'
$root = Join-Path ([IO.Path]::GetTempPath()) ("identity-it-" + [guid]::NewGuid().ToString('N'))
$data = Join-Path $root 'pgdata'
$pw = Join-Path $root 'password'
$oldPort = $env:IDENTITY_IT_PORT
$oldPassword = $env:IDENTITY_IT_PASSWORD
$oldPgPassword = $env:PGPASSWORD
$started = $false
Push-Location $PSScriptRoot
try {
    New-Item -ItemType Directory -Path $root | Out-Null
    $listener = [Net.Sockets.TcpListener]::new([Net.IPAddress]::Loopback, 0)
    $listener.Start()
    $env:IDENTITY_IT_PORT = $listener.LocalEndpoint.Port
    $listener.Stop()
    $env:IDENTITY_IT_PASSWORD = [guid]::NewGuid().ToString('N')
    Set-Content -LiteralPath $pw -Value $env:IDENTITY_IT_PASSWORD -Encoding ascii
    & "$PgBin\initdb.exe" -D $data -U identity_it -A scram-sha-256 "--pwfile=$pw" --encoding=UTF8 --locale=C --no-sync
    if ($LASTEXITCODE) { throw 'initdb failed' }
    Remove-Item -LiteralPath $pw
    $options = '-D "{0}" -l "{1}\postgres.log" -o "-h 127.0.0.1 -p {2}" -w start' -f $data, $root, $env:IDENTITY_IT_PORT
    $pg = Start-Process -FilePath "$PgBin\pg_ctl.exe" -ArgumentList $options -WindowStyle Hidden -PassThru
    $pg.WaitForExit()
    if ($pg.ExitCode) { throw 'PostgreSQL startup failed' }
    $started = $true
    $env:PGPASSWORD = $env:IDENTITY_IT_PASSWORD
    & "$PgBin\createdb.exe" -w -h 127.0.0.1 -p $env:IDENTITY_IT_PORT -U identity_it identity_it
    if ($LASTEXITCODE) { throw 'createdb failed' }
    $env:PGPASSWORD = $oldPgPassword
    & mvn.cmd -B -ntp clean verify
    if ($LASTEXITCODE) { throw 'Maven verification failed' }
    $report = 'webapi/target/surefire-reports/TEST-com.luketran.identity.webapi.IdentityIntegrationTest.xml'
    $suite = ([xml](Get-Content -Raw -LiteralPath $report)).testsuite
    if ([int]$suite.tests -lt 1 -or [int]$suite.skipped -gt 0) { throw 'Integration tests did not all run' }
} finally {
    Pop-Location
    $env:IDENTITY_IT_PORT = $oldPort
    $env:IDENTITY_IT_PASSWORD = $oldPassword
    $env:PGPASSWORD = $oldPgPassword
    if ($started) {
        & "$PgBin\pg_ctl.exe" -D $data -m fast -w stop
        if ($LASTEXITCODE) { throw "Check PostgreSQL shutdown in $root" }
    }
    if ((Resolve-Path -LiteralPath $root).Path -eq $root -and (Split-Path $root -Leaf) -match '^identity-it-[a-f0-9]{32}$') {
        Remove-Item -LiteralPath $root -Recurse -Force
    }
}
