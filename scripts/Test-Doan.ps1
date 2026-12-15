# Chạy test bằng JDK và Maven trong .tools, giống Start-Doan.ps1. Ví dụ: scripts\Test-Doan.ps1 -Test NavTest
param([string]$Test = '')
$ErrorActionPreference = 'Stop'
$projectDir = Split-Path -Parent $PSScriptRoot
$env:JAVA_HOME = Join-Path $projectDir '.tools\jdk-25.0.5.1+2'
$env:MAVEN_USER_HOME = Join-Path $projectDir '.tools\maven-home'
$portableMaven = Join-Path $projectDir '.tools\apache-maven-3.10.2\bin\mvn.cmd'
$wrapperMaven = Join-Path $projectDir 'mvnw.cmd'
$mavenCmd = Get-Command mvn -ErrorAction SilentlyContinue
$maven = if (Test-Path -LiteralPath $portableMaven -PathType Leaf) {
    $portableMaven
} elseif (Test-Path -LiteralPath $wrapperMaven -PathType Leaf) {
    $wrapperMaven
} elseif ($mavenCmd) {
    $mavenCmd.Source
} else {
    throw 'Không tìm thấy Maven (.tools\apache-maven-3.10.2, mvnw.cmd hoặc mvn trên PATH).'
}
$args = @('-B', '-ntp', '-q', "-Dmaven.repo.local=$(Join-Path $projectDir '.tools\maven-repository')", '-f', (Join-Path $projectDir 'pom.xml'))
if ($Test) { $args += "-Dtest=$Test"; $args += '-Dsurefire.failIfNoSpecifiedTests=false' }
& $maven @args test
exit $LASTEXITCODE
