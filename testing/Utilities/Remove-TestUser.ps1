# Remove a disposable RepairDesk user and the records tied to that account.
# The database password is read from REPAIRDESK_DB_PASSWORD and is never stored.
#
# Preview (nothing is saved):
#   $env:REPAIRDESK_DB_PASSWORD = '<password>'
#   .\Remove-TestUser.ps1 -Username demo.tech
#
# Delete on the local database:
#   .\Remove-TestUser.ps1 -Username demo.tech -Commit
#
# Delete on the dev database:
#   .\Remove-TestUser.ps1 -Username demo.tech -Commit -Ssl `
#       -Server psql-repairdesk-dev.postgres.database.azure.com `
#       -Port 5432 -Database repairdesk
#
# Leave jobs that belong to customers, and only unassign this technician:
#   .\Remove-TestUser.ps1 -Username demo.tech -KeepAssignedJobs -Commit
#
# Protected names and admin accounts are refused by remove-test-user.sql.

param(
    [Parameter(Mandatory = $true)]
    [string]$Username,

    [string]$CompanyCode = 'ace',

    [string]$Server = 'localhost',

    [int]$Port = 5433,

    [string]$Database = 'repairdesk_local',

    [string]$DbUser = 'repairdesk',

    [string]$UserId = '',

    [switch]$Ssl,

    [switch]$KeepAssignedJobs,

    [switch]$AllowMany,

    [switch]$Commit
)

$ErrorActionPreference = 'Stop'

if ($Username -notmatch '^[A-Za-z0-9._@+-]{1,50}$') {
    throw "Username '$Username' is not a usable login."
}
if ($CompanyCode -notmatch '^[A-Za-z0-9_-]{1,40}$') {
    throw "Company code '$CompanyCode' is not usable."
}
if ($UserId -ne '' -and $UserId -notmatch '^[0-9a-fA-F-]{36}$') {
    throw "UserId '$UserId' is not a UUID."
}
if (-not $env:REPAIRDESK_DB_PASSWORD) {
    throw 'Set REPAIRDESK_DB_PASSWORD in the environment. This script does not store the password.'
}

$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$sqlFile = Join-Path $scriptDir 'remove-test-user.sql'
if (-not (Test-Path -LiteralPath $sqlFile)) {
    throw "Missing $sqlFile"
}

$includeAssignedValue = 'yes'
if ($KeepAssignedJobs) { $includeAssignedValue = 'no' }
$confirmValue = 'no'
if ($Commit) { $confirmValue = 'yes' }
$allowManyValue = 'no'
if ($AllowMany) { $allowManyValue = 'yes' }

$env:PGPASSWORD = $env:REPAIRDESK_DB_PASSWORD
$env:PGCONNECT_TIMEOUT = '20'
if ($Ssl) {
    $env:PGSSLMODE = 'require'
} else {
    $env:PGSSLMODE = 'prefer'
}

Write-Host "Server: $Server`:$Port / $Database"
Write-Host "Company: $CompanyCode"
Write-Host "User: $Username"
if ($Commit) {
    Write-Host 'Mode: delete'
} else {
    Write-Host 'Mode: preview'
}
if ($KeepAssignedJobs) {
    Write-Host 'Assigned jobs: leave them, and clear the technician'
} else {
    Write-Host 'Assigned jobs: delete the job and its request'
}

function Find-Psql {
    $cmd = Get-Command psql -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }
    foreach ($ver in 18, 17, 16, 15, 14) {
        $candidate = "C:\Program Files\PostgreSQL\$ver\bin\psql.exe"
        if (Test-Path -LiteralPath $candidate) { return $candidate }
    }
    return $null
}

$psqlArgs = @(
    '-v', 'ON_ERROR_STOP=1',
    '-v', "username=$Username",
    '-v', "company_code=$CompanyCode",
    '-v', "include_assigned=$includeAssignedValue",
    '-v', "confirm=$confirmValue",
    '-v', "allow_many=$allowManyValue",
    '-v', "user_id=$UserId"
)

$psql = Find-Psql
if ($psql) {
    & $psql -h $Server -p $Port -U $DbUser -d $Database -f $sqlFile @psqlArgs
    exit $LASTEXITCODE
}

$docker = Get-Command docker -ErrorAction SilentlyContinue
if (-not $docker) {
    throw 'psql is not installed and Docker is not available. Install PostgreSQL client tools, or start Docker.'
}

$targetServer = $Server
if ($Server -eq 'localhost' -or $Server -eq '127.0.0.1') {
    $targetServer = 'host.docker.internal'
}

& docker run --rm --entrypoint psql `
    -e PGPASSWORD `
    -e PGSSLMODE `
    -e PGCONNECT_TIMEOUT `
    -v "${scriptDir}:/sql:ro" `
    postgres:16 `
    -h $targetServer -p "$Port" -U $DbUser -d $Database -f '/sql/remove-test-user.sql' `
    @psqlArgs
exit $LASTEXITCODE
