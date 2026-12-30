param(
    [Parameter(Mandatory=$true)][ValidateSet('Create','Migrate','Setup')][string]$Mode,
    [switch]$Demo
)
$ErrorActionPreference = 'Stop'
try {
    $isql = $env:FB_ISQL
    if (!$isql) { $isql = 'C:\Firebird\Firebird_5_0\isql.exe' }
    $db = $env:FB_DSN
    if (!$db) { $db = 'localhost:C:/db/workshop.fdb' }
    if ($db -match '[\x00-\x1f]') { throw 'Invalid FB_DSN.' }
    if (!$env:ISC_USER -or !$env:ISC_PASSWORD) { throw 'Set ISC_USER and ISC_PASSWORD before running this script.' }
    if ($Mode -ne 'Migrate') {
        $escaped = $db.Replace("'", "''")
        "CREATE DATABASE '$escaped' PAGE_SIZE 8192 DEFAULT CHARACTER SET WIN1251;" |
            & $isql -b -q -ch UTF8 -s 3
        if ($LASTEXITCODE -ne 0) { throw 'Database creation failed; no migrations were run.' }
    }
    if ($Mode -ne 'Create') {
        $files = 'V1__tables.sql', 'V2a__generator.sql', 'V2__procedures.sql', 'V2a__generator.sql', 'V3__grants.sql'
        if ($Demo) { $files += 'V4__seed.sql' }
        foreach ($file in $files) {
            Write-Host "Applying $file"
            & $isql -b -q -ch UTF8 -i (Join-Path $PSScriptRoot "..\migration\$file") $db
            if ($LASTEXITCODE -ne 0) { throw "Migration failed: $file" }
        }
    }
    exit 0
} catch {
    [Console]::Error.WriteLine($_.Exception.Message)
    exit 1
}
