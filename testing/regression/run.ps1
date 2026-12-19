# Local RepairDesk regression. Never points at the live API or the live portal.
param(
    [switch]$SkipPhoneWalk,
    [switch]$SkipPortal,
    [switch]$SkipApiRelease,
    [switch]$UnitOnly
)

$ErrorActionPreference = 'Stop'
$Root = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
$OutDir = Join-Path $PSScriptRoot 'out'
$ResultFile = Join-Path $PSScriptRoot 'last-run.md'
New-Item -ItemType Directory -Force -Path $OutDir | Out-Null

function Test-Url([string]$Url) {
    try {
        $response = Invoke-WebRequest -Uri $Url -UseBasicParsing -TimeoutSec 3
        return $response.StatusCode -ge 200 -and $response.StatusCode -lt 500
    } catch {
        return $false
    }
}

function Wait-Url([string]$Url, [int]$Seconds) {
    $deadline = (Get-Date).AddSeconds($Seconds)
    while ((Get-Date) -lt $deadline) {
        if (Test-Url $Url) { return }
        Start-Sleep -Seconds 2
    }
    throw "Timed out waiting for $Url"
}

function Start-Background([string]$Command, [string]$Log) {
    Start-Process -FilePath 'powershell' -ArgumentList @('-NoProfile', '-Command', $Command) `
        -WindowStyle Hidden -RedirectStandardOutput $Log -RedirectStandardError ($Log + '.err')
}

function Start-LocalStack {
    docker compose -f (Join-Path $Root 'deploy\docker-compose.local.yml') up -d | Out-Host
    if (-not (Test-Url 'http://localhost:8080/api/v1/ping')) {
        $apiCmd = @"
`$env:SPRING_PROFILES_ACTIVE='local-test'
Set-Location '$Root\backend'
mvn -q spring-boot:run '-Dspring-boot.run.jvmArguments=-Duser.timezone=UTC'
"@
        Start-Background $apiCmd (Join-Path $OutDir 'api.log')
        Wait-Url 'http://localhost:8080/api/v1/ping' 240
    }
    if (-not $SkipPortal -and -not (Test-Url 'http://localhost:4200')) {
        $portalCmd = "Set-Location '$Root\admin-web'; npx ng serve --configuration=local --port 4200"
        Start-Background $portalCmd (Join-Path $OutDir 'portal.log')
        Wait-Url 'http://localhost:4200' 180
    }
}

function Grant-PhonePermissions([string]$Adb) {
    $package = 'com.acetelecom.repairdesk'
    $installed = & $Adb -s emulator-5554 shell pm path $package 2>$null
    if ($installed -notmatch 'package:') { return }
    foreach ($permission in @(
        'android.permission.POST_NOTIFICATIONS',
        'android.permission.ACCESS_FINE_LOCATION',
        'android.permission.ACCESS_COARSE_LOCATION'
    )) {
        & $Adb -s emulator-5554 shell pm grant $package $permission 2>$null
    }
}

function Set-BrowserForKarma {
    if ($env:CHROME_BIN -and (Test-Path $env:CHROME_BIN)) { return }
    $chrome = @(
        "$env:ProgramFiles\Google\Chrome\Application\chrome.exe",
        "${env:ProgramFiles(x86)}\Google\Chrome\Application\chrome.exe",
        "$env:LOCALAPPDATA\Google\Chrome\Application\chrome.exe"
    ) | Where-Object { Test-Path $_ } | Select-Object -First 1
    if ($chrome) { $env:CHROME_BIN = $chrome; return }
    $edge = @(
        "${env:ProgramFiles(x86)}\Microsoft\Edge\Application\msedge.exe",
        "$env:ProgramFiles\Microsoft\Edge\Application\msedge.exe"
    ) | Where-Object { Test-Path $_ } | Select-Object -First 1
    if ($edge) { $env:CHROME_BIN = $edge }
}

function Invoke-Lane([string]$Name, [string]$WorkDir, [string]$Command) {
    $log = Join-Path $OutDir "$Name.log"
    Push-Location $WorkDir
    try {
        cmd /c "$Command > `"$log`" 2>&1"
        $code = $LASTEXITCODE
    } finally {
        Pop-Location
    }
    if ($null -eq $code) { $code = 1 }
    return $code
}

$rows = New-Object System.Collections.Generic.List[string]
$failed = $false

if (-not $UnitOnly) {
    Start-LocalStack
}

$apiUnit = Invoke-Lane 'api-unit' (Join-Path $Root 'backend') 'mvn -q test'
$rows.Add("| API unit tests | $(if ($apiUnit -eq 0) { 'Pass' } else { 'Fail' }) |")
if ($apiUnit -ne 0) { $failed = $true }

$phoneUnit = Invoke-Lane 'phone-unit' (Join-Path $Root 'frontend') 'flutter test'
$rows.Add("| Phone unit tests (A-01) | $(if ($phoneUnit -eq 0) { 'Pass' } else { 'Fail' }) |")
if ($phoneUnit -ne 0) { $failed = $true }

Set-BrowserForKarma
$portalUnit = Invoke-Lane 'portal-unit' (Join-Path $Root 'admin-web') 'npx ng test --watch=false --browsers=ChromeHeadless'
$rows.Add("| Portal unit specs | $(if ($portalUnit -eq 0) { 'Pass' } else { 'Fail' }) |")
if ($portalUnit -ne 0) { $failed = $true }

if (-not $UnitOnly -and -not $SkipApiRelease) {
    Wait-Url 'http://localhost:8080/api/v1/ping' 30
    $apiRelease = Invoke-Lane 'api-release' (Join-Path $Root 'backend') 'mvn -q -Prelease test'
    $rows.Add("| API release cases P-01 to P-23 | $(if ($apiRelease -eq 0) { 'Pass' } else { 'Fail' }) |")
    if ($apiRelease -ne 0) { $failed = $true }
}

if (-not $UnitOnly -and -not $SkipPortal) {
    Wait-Url 'http://localhost:4200' 30
    $portalRelease = Invoke-Lane 'portal-release' (Join-Path $Root 'admin-web') 'npx playwright test'
    $rows.Add("| Portal release cases W-01 to W-30 | $(if ($portalRelease -eq 0) { 'Pass' } else { 'Fail' }) |")
    if ($portalRelease -ne 0) { $failed = $true }
}

if (-not $UnitOnly -and -not $SkipPhoneWalk) {
    $adb = Join-Path $env:LOCALAPPDATA 'Android\Sdk\platform-tools\adb.exe'
    $devices = & $adb devices
    if ($devices -notmatch 'emulator-5554\s+device') {
        flutter emulators --launch RepairDesk | Out-Host
        $deadline = (Get-Date).AddSeconds(180)
        do {
            Start-Sleep -Seconds 3
            $devices = & $adb devices
        } while (($devices -notmatch 'emulator-5554\s+device') -and ((Get-Date) -lt $deadline))
    }
    if ($devices -notmatch 'emulator-5554\s+device') {
        $rows.Add('| Phone screen walk A-02 to A-22 | Fail | emulator-5554 is not running |')
        $failed = $true
    } else {
        Push-Location (Join-Path $Root 'frontend')
        try {
            flutter build apk --debug | Out-Host
            if ($LASTEXITCODE -ne 0) { throw 'Debug APK build failed' }
            & $adb -s emulator-5554 install -r 'build\app\outputs\flutter-apk\app-debug.apk' | Out-Host
        } finally {
            Pop-Location
        }
        Grant-PhonePermissions $adb
        $phoneWalk = Invoke-Lane 'phone-walk' (Join-Path $Root 'frontend') 'flutter test integration_test/release_walk_test.dart -d emulator-5554'
        $rows.Add("| Phone screen walk A-02 to A-22 | $(if ($phoneWalk -eq 0) { 'Pass' } else { 'Fail' }) |")
        if ($phoneWalk -ne 0) { $failed = $true }
    }
} elseif ($SkipPhoneWalk) {
    $rows.Add('| Phone screen walk A-02 to A-22 | Skipped | -SkipPhoneWalk |')
}

$stamp = Get-Date -Format 'yyyy-MM-dd HH:mm'
$lines = @(
    '# Local regression run',
    '',
    "Ran at $stamp against localhost only.",
    '',
    '| Lane | Result |',
    '| --- | --- |'
) + $rows + @(
    '',
    'Logs are in `testing/regression/out/`. This file is written by `run.ps1` and is not the master status table.'
)
$lines | Set-Content -Path $ResultFile -Encoding utf8

if ($failed) { exit 1 } else { exit 0 }
