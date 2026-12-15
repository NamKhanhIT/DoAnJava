# Chạy test bằng JDK và Maven trong .tools, giống Start-Doan.ps1. Ví dụ: scripts\Test-Doan.ps1 -Test NavTest
param([string]$Test = '')
$ErrorActionPreference = 'Stop'
$projectDir = Split-Path -Parent $PSScriptRoot
# JDK: biến UBND_JAVA_HOME (như README) nếu có, không thì bản trong .tools.
$javaHome = [Environment]::GetEnvironmentVariable('UBND_JAVA_HOME')
if (!$javaHome) { $javaHome = [Environment]::GetEnvironmentVariable('UBND_JAVA_HOME', 'User') }
if (!$javaHome) { $javaHome = Join-Path $projectDir '.tools\jdk-25.0.5.1+2' }
$env:JAVA_HOME = $javaHome
$env:MAVEN_USER_HOME = Join-Path $projectDir '.tools\maven-home'
# Maven: bản trong .tools, không thì Maven Wrapper đi kèm dự án (giống Start-Doan.ps1).
$maven = Join-Path $projectDir '.tools\apache-maven-3.10.2\bin\mvn.cmd'
if (!(Test-Path -LiteralPath $maven)) { $maven = Join-Path $projectDir 'mvnw.cmd' }
$args = @('-B', '-ntp', '-q', "-Dmaven.repo.local=$(Join-Path $projectDir '.tools\maven-repository')", '-f', (Join-Path $projectDir 'pom.xml'))
if ($Test) { $args += "-Dtest=$Test"; $args += '-Dsurefire.failIfNoSpecifiedTests=false' }
& $maven @args test
exit $LASTEXITCODE
