$ErrorActionPreference = "Stop"

$projectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
$javaHome = Join-Path $projectRoot ".tools\jdk-17.0.18+8"
$mavenCmd = Join-Path $projectRoot ".tools\apache-maven-3.9.9\bin\mvn.cmd"
$repoLocal = Join-Path $projectRoot ".m2\repository"

if (!(Test-Path $javaHome)) {
    throw "未找到 JDK：$javaHome"
}
if (!(Test-Path $mavenCmd)) {
    throw "未找到 Maven：$mavenCmd"
}

New-Item -ItemType Directory -Force -Path $repoLocal | Out-Null

$env:JAVA_HOME = $javaHome
$env:Path = "$javaHome\bin;$env:Path"

Set-Location $projectRoot
& $mavenCmd "-Dmaven.repo.local=$repoLocal" "spring-boot:run"
