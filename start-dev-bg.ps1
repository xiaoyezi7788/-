param(
    [ValidateSet("default", "mysql")]
    [string]$Profile = "default"
)

$ErrorActionPreference = "Stop"

$projectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
$javaHome = Join-Path $projectRoot ".tools\jdk-17.0.18+8"
$mavenCmd = Join-Path $projectRoot ".tools\apache-maven-3.9.9\bin\mvn.cmd"
$repoLocal = Join-Path $projectRoot ".m2\repository"
$outLog = Join-Path $projectRoot "spring-boot.out.log"
$errLog = Join-Path $projectRoot "spring-boot.err.log"
$springProfile = $Profile

if (!(Test-Path $javaHome)) {
    throw "JDK not found: $javaHome"
}
if (!(Test-Path $mavenCmd)) {
    throw "Maven not found: $mavenCmd"
}

New-Item -ItemType Directory -Force -Path $repoLocal | Out-Null

$existingPids = @()
try {
    $existingPids = Get-NetTCPConnection -LocalPort 8080 -State Listen -ErrorAction Stop |
        Select-Object -ExpandProperty OwningProcess -Unique
} catch {
    $existingPids = @()
}

if ($existingPids.Count -gt 0) {
    "Backend already appears to be running on port 8080."
    "Existing PID(s): $($existingPids -join ', ')"
    "Open: http://localhost:8080/"
    "Profile: $springProfile"
    "Logs: $outLog"
    exit 0
}

$runCommand = @"
Set-Location '$projectRoot'
`$env:JAVA_HOME = '$javaHome'
`$env:Path = '$javaHome\bin;' + `$env:Path
`$env:SPRING_PROFILES_ACTIVE = '$springProfile'
& '$mavenCmd' '-Dmaven.repo.local=$repoLocal' 'spring-boot:run'
"@

$proc = Start-Process -FilePath powershell.exe `
    -ArgumentList "-NoProfile", "-ExecutionPolicy", "Bypass", "-Command", $runCommand `
    -WindowStyle Hidden `
    -RedirectStandardOutput $outLog `
    -RedirectStandardError $errLog `
    -PassThru

"Started backend in background. PID=$($proc.Id)"
"Open: http://localhost:8080/"
"Profile: $springProfile"
"Logs: $outLog"
