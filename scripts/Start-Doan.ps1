[CmdletBinding()]
param(
    [ValidateRange(1024,65535)][int]$Port = 8081,
    [ValidateRange(1024,65535)][int]$DebugPort = 8000,
    [switch]$DebugServer,
    [switch]$NoBuild,
    [switch]$SqlServer,
    [string]$DataDirectory
)

$ErrorActionPreference = 'Stop'
$projectDir = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '..')).ProviderPath

function Resolve-DoanTool([string]$variable, [string]$portable, [string]$marker) {
    $candidates = @(
        [Environment]::GetEnvironmentVariable($variable),
        [Environment]::GetEnvironmentVariable($variable, 'User'),
        (Join-Path $projectDir ".tools\$portable"),
        (Join-Path 'C:\' $portable)
    )
    foreach ($homeDir in $candidates) {
        if ($homeDir -and (Test-Path -LiteralPath (Join-Path $homeDir $marker) -PathType Leaf)) {
            return (Resolve-Path -LiteralPath $homeDir).ProviderPath
        }
    }
    throw "Không tìm thấy $marker. Kiểm tra biến $variable theo README."
}

$env:JAVA_HOME = Resolve-DoanTool 'UBND_JAVA_HOME' 'jdk-25.0.5.1+2' 'bin\javac.exe'
$env:JRE_HOME = $env:JAVA_HOME
$env:CATALINA_HOME = Resolve-DoanTool 'UBND_TOMCAT_HOME' 'apache-tomcat-11.0.29' 'bin\catalina.bat'
$java = Join-Path $env:JAVA_HOME 'bin\java.exe'
$release = & $java --version | Out-String
if ($LASTEXITCODE -ne 0) { throw 'Không đọc được phiên bản JDK.' }
$javaVersion = [regex]::Match($release, '(?m)^(?:openjdk|java) (\d+(?:\.\d+){1,3})(?:[ +]|$)').Groups[1].Value
$javaBuild = [regex]::Match($release, '(?im)\(build [0-9.]+\+(\d+)').Groups[1].Value
if (!$javaVersion) { throw 'Không xác định được phiên bản JDK.' }
$minimum = switch (([version]$javaVersion).Major) {
    25 { [version]'25.0.5.1' }
    21 { [version]'21.0.13.1' }
    default { throw 'Dùng một bản JDK 25 LTS hoặc JDK 21 LTS đã vá theo README.' }
}
if (([version]$javaVersion) -lt $minimum -or (([version]$javaVersion) -eq $minimum -and [int]$javaBuild -lt 2)) {
    throw 'JDK được chọn ra trước bản vá Java4Shell. Xem README để cập nhật.'
}

$env:CATALINA_BASE = Join-Path $projectDir ".runtime\tomcat-$Port"
$env:UBND_DEMO_PROFILE = 'local'
if (!$DataDirectory) { $DataDirectory = Join-Path $projectDir 'data' }
$env:UBND_DATA_DIR = [IO.Path]::GetFullPath($DataDirectory)

$localDbConfig = Join-Path $projectDir 'db.local.properties'
if (Test-Path -LiteralPath $localDbConfig -PathType Leaf) {
    $env:UBND_DB_CONFIG = $localDbConfig
}
if ($SqlServer) {
    $env:UBND_STORAGE = 'sqlserver'
}

# Tự gắn đường dẫn DLL Windows Authentication cho Tomcat khi dùng SQL Server
$dllDirs = New-Object System.Collections.Generic.List[string]
foreach ($dir in @(
    $projectDir,
    (Join-Path $env:CATALINA_HOME 'bin'),
    (Join-Path $projectDir '.tools\maven-repository\com\microsoft\sqlserver\mssql-jdbc_auth\13.6.2.x64')
)) {
    if ($dir -and (Test-Path -LiteralPath $dir -PathType Container)) {
        $dllDirs.Add($dir)
    }
}
if ($dllDirs.Count -gt 0) {
    $joinedDllDirs = ($dllDirs | Select-Object -Unique) -join ';'
    $libPathOption = if ($joinedDllDirs -match '\s') { "`"-Djava.library.path=$joinedDllDirs`"" } else { "-Djava.library.path=$joinedDllDirs" }
    if ($env:CATALINA_OPTS -notmatch 'java\.library\.path') {
        $env:CATALINA_OPTS = if ($env:CATALINA_OPTS) { "$env:CATALINA_OPTS $libPathOption" } else { $libPathOption }
    }
}

$startedPorts = @(Get-NetTCPConnection -State Listen -LocalPort $Port -ErrorAction SilentlyContinue)
if ($startedPorts.Count -gt 0) { throw "Cổng $Port đang được sử dụng. Dùng -Port khác hoặc dừng phiên hiện tại." }
if ($DebugServer -and (Get-NetTCPConnection -State Listen -LocalPort $DebugPort -ErrorAction SilentlyContinue)) {
    throw "Cổng debug $DebugPort đang được sử dụng."
}

Push-Location -LiteralPath $projectDir
try {
    if (!$NoBuild) {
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
        $repository = Join-Path $projectDir '.tools\maven-repository'
        $env:MAVEN_USER_HOME = Join-Path $projectDir '.tools\maven-home'
        & $maven -B -ntp "-Dmaven.repo.local=$repository" verify
        if ($LASTEXITCODE -ne 0) { throw 'Build WAR thất bại.' }
    }
    $war = Join-Path $projectDir 'target\doan.war'
    if (!(Test-Path -LiteralPath $war -PathType Leaf)) { throw 'Chưa có target\doan.war.' }
    foreach ($folder in @('conf','temp','logs','webapps','work')) {
        New-Item -ItemType Directory -Path (Join-Path $env:CATALINA_BASE $folder) -Force | Out-Null
    }
    $configs = Join-Path $env:CATALINA_BASE 'conf'
    foreach ($file in Get-ChildItem -LiteralPath (Join-Path $env:CATALINA_HOME 'conf') -File) {
        Copy-Item -LiteralPath $file.FullName -Destination (Join-Path $configs $file.Name) -Force
    }
    $serverPath = Join-Path $configs 'server.xml'
    [xml]$server = Get-Content -LiteralPath $serverPath -Raw
    $server.Server.SetAttribute('port', '-1')
    $server.Server.Service.Connector.SetAttribute('port', [string]$Port)
    $server.Server.Service.Connector.SetAttribute('address', '127.0.0.1')
    $server.Server.Service.Connector.SetAttribute('maxPostSize', '6291456')
    $server.Server.Service.Engine.Host.SetAttribute('autoDeploy', 'false')
    $server.Server.Service.Engine.Host.SetAttribute('unpackWARs', 'false')
    $server.Save($serverPath)
    Copy-Item -LiteralPath $war -Destination (Join-Path $env:CATALINA_BASE 'webapps\ROOT.war') -Force

    $storageLabel = if ($env:UBND_STORAGE -match '^(sqlserver|mssql)$' -or $env:UBND_DB_URL) { 'SQL Server' } else { 'JsonFileStore (cục bộ)' }
    Write-Host "Doan đang khởi động tại http://127.0.0.1:$Port [Lưu trữ: $storageLabel]"
    $catalina = Join-Path $env:CATALINA_HOME 'bin\catalina.bat'
    if ($DebugServer) {
        $env:JPDA_ADDRESS = "127.0.0.1:$DebugPort"
        $env:JPDA_TRANSPORT = 'dt_socket'
        & $catalina jpda run
    } else {
        & $catalina run
    }
    if ($LASTEXITCODE -and $LASTEXITCODE -ne 130) { throw "Tomcat thoát với mã $LASTEXITCODE." }
} finally {
    Pop-Location
}
