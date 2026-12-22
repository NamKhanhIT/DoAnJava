<#
.SYNOPSIS
    Cài đặt và kiểm tra CSDL PostgreSQL cục bộ cho thành viên nhóm bằng 1 lệnh.

.DESCRIPTION
    Cần cài PostgreSQL 16 trở lên trước (https://www.postgresql.org/download/windows/).
    Script thực hiện 5 bước:
      1. Kiểm tra JDK (>= 21) và Maven.
      2. Tạo/cập nhật tệp db.local.properties (không commit Git) từ db.local.example.properties.
      3. Kiểm tra kết nối TCP tới PostgreSQL (mặc định localhost:5432).
      4. Tạo CSDL quanlycongvu nếu chưa có và chạy docs\database\database.sql (7 bảng).
      5. Chạy kiểm tra kết nối JDBC thật qua vn.ubnd.doan.dal.DBContext -> "Ket noi thanh cong".

.EXAMPLE
    .\scripts\Setup-MemberDb.ps1
    Script hỏi mật khẩu của tài khoản postgres (đặt lúc cài PostgreSQL) nếu chưa có trong db.local.properties.
.EXAMPLE
    .\scripts\Setup-MemberDb.ps1 -Port 5433
#>
[CmdletBinding()]
param(
    [string]$Server,
    [string]$Port,
    [string]$Database,
    [string]$User,
    [string]$Password,
    [string]$PsqlPath,
    [switch]$ResetConfig,
    [switch]$SkipSchema,
    [switch]$SkipBuild
)

$ErrorActionPreference = 'Stop'
$projectDir = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '..')).ProviderPath
$exampleConfig = Join-Path $projectDir 'db.local.example.properties'
$localConfig = Join-Path $projectDir 'db.local.properties'
$sqlScript = Join-Path $projectDir 'docs\database\database.sql'
$jdbcVersion = '42.7.15'

function Write-Step([string]$index, [string]$message) {
    Write-Host ""
    Write-Host "[$index] $message" -ForegroundColor Cyan
}

function Resolve-JavaHome {
    $candidates = @(
        [Environment]::GetEnvironmentVariable('UBND_JAVA_HOME'),
        [Environment]::GetEnvironmentVariable('UBND_JAVA_HOME', 'User'),
        (Join-Path $projectDir '.tools\jdk-25.0.5.1+2'),
        [Environment]::GetEnvironmentVariable('JAVA_HOME')
    )
    foreach ($dir in $candidates) {
        if ($dir -and (Test-Path -LiteralPath (Join-Path $dir 'bin\java.exe') -PathType Leaf)) {
            return (Resolve-Path -LiteralPath $dir).ProviderPath
        }
    }
    $cmd = Get-Command java -ErrorAction SilentlyContinue
    if ($cmd) {
        return (Split-Path -Parent (Split-Path -Parent $cmd.Source))
    }
    throw 'Không tìm thấy JDK (>= 21). Cài JDK 21/25 hoặc đặt biến UBND_JAVA_HOME.'
}

function Resolve-MavenCommand {
    $portable = Join-Path $projectDir '.tools\apache-maven-3.10.2\bin\mvn.cmd'
    if (Test-Path -LiteralPath $portable -PathType Leaf) { return $portable }
    $wrapper = Join-Path $projectDir 'mvnw.cmd'
    if (Test-Path -LiteralPath $wrapper -PathType Leaf) { return $wrapper }
    $cmd = Get-Command mvn -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }
    throw 'Không tìm thấy Maven (mvn.cmd / mvnw.cmd).'
}

function Read-Properties([string]$path) {
    $map = @{}
    foreach ($line in [IO.File]::ReadAllLines($path, [Text.Encoding]::UTF8)) {
        $trimmed = $line.Trim()
        if (-not $trimmed -or $trimmed.StartsWith('#') -or $trimmed.StartsWith('!')) { continue }
        $sep = $trimmed.IndexOf('=')
        if ($sep -lt 1) { continue }
        $key = $trimmed.Substring(0, $sep).Trim()
        $val = $trimmed.Substring($sep + 1).Trim()
        $map[$key] = $val.Replace('\\', '\')
    }
    return $map
}

function Set-PropertyValue([string]$path, [string]$key, [string]$value) {
    # Tệp .properties của Java coi '\' là ký tự thoát.
    $value = $value.Replace('\', '\\')
    $lines = New-Object System.Collections.Generic.List[string]
    $updated = $false
    foreach ($line in [IO.File]::ReadAllLines($path, [Text.Encoding]::UTF8)) {
        if ($line -match "^\s*$([regex]::Escape($key))\s*=") {
            $lines.Add("$key=$value")
            $updated = $true
        } else {
            $lines.Add($line)
        }
    }
    if (-not $updated) { $lines.Add("$key=$value") }
    $utf8NoBom = New-Object System.Text.UTF8Encoding($false)
    [IO.File]::WriteAllLines($path, $lines, $utf8NoBom)
}

function Test-TcpPort([string]$hostName, [int]$portNumber, [int]$timeoutMs = 2500) {
    $client = New-Object System.Net.Sockets.TcpClient
    try {
        $async = $client.BeginConnect($hostName, $portNumber, $null, $null)
        if (-not $async.AsyncWaitHandle.WaitOne($timeoutMs, $false)) { return $false }
        $client.EndConnect($async)
        return $true
    } catch {
        return $false
    } finally {
        $client.Close()
    }
}

function Resolve-Psql {
    if ($PsqlPath) {
        if (Test-Path -LiteralPath $PsqlPath -PathType Leaf) { return $PsqlPath }
        throw "Không tìm thấy $PsqlPath."
    }
    $cmd = Get-Command psql -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }
    $installed = Get-ChildItem -Path (Join-Path $env:ProgramFiles 'PostgreSQL\*\bin\psql.exe') -ErrorAction SilentlyContinue |
        Sort-Object { [int]($_.Directory.Parent.Name -replace '\D.*$', '') } -Descending | Select-Object -First 1
    if ($installed) { return $installed.FullName }
    throw 'Không tìm thấy psql.exe. Cài PostgreSQL, hoặc truyền -PsqlPath <đường dẫn tới psql.exe>.'
}

Write-Host "============================================================" -ForegroundColor DarkCyan
Write-Host "  CAI DAT & KIEM TRA POSTGRESQL CUC BO - DU AN DOAN" -ForegroundColor White
Write-Host "============================================================" -ForegroundColor DarkCyan

# [1/5] Kiểm tra JDK & Maven
Write-Step '1/5' 'Kiểm tra JDK và Maven...'
$javaHome = Resolve-JavaHome
$javaExe = Join-Path $javaHome 'bin\java.exe'
$env:JAVA_HOME = $javaHome
$versionLines = @(& $javaExe --version)
if ($LASTEXITCODE -ne 0) { throw 'Không đọc được phiên bản JDK.' }
Write-Host "  JDK   : $javaHome ($([string]($versionLines | Select-Object -First 1)))"
$mavenCmd = Resolve-MavenCommand
Write-Host "  Maven : $mavenCmd"

# [2/5] Tạo/cập nhật db.local.properties
Write-Step '2/5' 'Kiểm tra cấu hình db.local.properties...'
if (-not (Test-Path -LiteralPath $exampleConfig -PathType Leaf)) { throw "Thiếu tệp mẫu $exampleConfig." }
$hasConfig = Test-Path -LiteralPath $localConfig -PathType Leaf
if ($hasConfig) {
    $old = Read-Properties $localConfig
    if ($old.ContainsKey('db.auth') -or $old.ContainsKey('db.instance')) {
        $backup = "$localConfig.sqlserver.bak"
        Move-Item -LiteralPath $localConfig -Destination $backup -Force
        Write-Host "  Tệp cũ dành cho SQL Server đã đổi tên thành $backup" -ForegroundColor Yellow
        $hasConfig = $false
    }
}
if ($ResetConfig -or -not $hasConfig) {
    Copy-Item -LiteralPath $exampleConfig -Destination $localConfig -Force
    Write-Host "  Đã tạo $localConfig từ db.local.example.properties" -ForegroundColor Green
} else {
    Write-Host "  Đang dùng tệp sẵn có: $localConfig"
}

if ($PSBoundParameters.ContainsKey('Server')) { Set-PropertyValue $localConfig 'db.server' $Server }
if ($PSBoundParameters.ContainsKey('Port')) { Set-PropertyValue $localConfig 'db.port' $Port }
if ($PSBoundParameters.ContainsKey('Database')) { Set-PropertyValue $localConfig 'db.database' $Database }
if ($PSBoundParameters.ContainsKey('User')) { Set-PropertyValue $localConfig 'db.user' $User }

$cfg = Read-Properties $localConfig
$dbServer = if ($cfg['db.server']) { $cfg['db.server'] } else { 'localhost' }
$dbPort = if ($cfg['db.port']) { $cfg['db.port'] } else { '5432' }
$dbName = if ($cfg['db.database']) { $cfg['db.database'] } else { 'quanlycongvu' }
$dbUser = if ($cfg['db.user']) { $cfg['db.user'] } else { 'postgres' }
if ($dbPort -notmatch '^\d+$') { throw "Cổng không hợp lệ: $dbPort" }
if ($dbName -cnotmatch '^[a-z_][a-z0-9_]*$') { throw "Tên CSDL chỉ dùng chữ thường, số và dấu gạch dưới: $dbName" }

$dbPass = if ($PSBoundParameters.ContainsKey('Password')) { $Password } else { $cfg['db.password'] }
if (-not $dbPass) {
    $secure = Read-Host "  Mật khẩu PostgreSQL của tài khoản $dbUser" -AsSecureString
    $dbPass = (New-Object System.Net.NetworkCredential('', $secure)).Password
}
Write-Host "  Server: $dbServer | Port: $dbPort | DB: $dbName | User: $dbUser"

# [3/5] Kiểm tra cổng TCP PostgreSQL
Write-Step '3/5' 'Kiểm tra kết nối TCP tới PostgreSQL...'
if (-not (Test-TcpPort -hostName $dbServer -portNumber ([int]$dbPort))) {
    Write-Host "  [LOI] Không kết nối được tới ${dbServer}:${dbPort}." -ForegroundColor Red
    Write-Host "  Hướng dẫn khắc phục nhanh:" -ForegroundColor Yellow
    Write-Host "    1. Mở services.msc, tìm dịch vụ postgresql-x64-<phiên bản> và chọn Start."
    Write-Host "    2. Nếu lúc cài đã chọn cổng khác 5432, chạy lại với -Port <cổng>."
    exit 1
}
Write-Host "  TCP ${dbServer}:${dbPort} đang mở." -ForegroundColor Green

# [4/5] Tạo CSDL và 7 bảng
Write-Step '4/5' "Tạo CSDL $dbName và các bảng (docs\database\database.sql)..."
if ($SkipSchema) {
    Write-Host '  Đã bỏ qua theo cờ -SkipSchema.'
} else {
    if (-not (Test-Path -LiteralPath $sqlScript -PathType Leaf)) { throw "Không tìm thấy tệp SQL: $sqlScript" }
    $psql = Resolve-Psql
    # Truyền mật khẩu qua biến môi trường để không lộ trên dòng lệnh; trả lại giá trị cũ khi xong.
    $previous = @{}
    $temporary = @{ PGPASSWORD = $dbPass; PGCLIENTENCODING = 'UTF8'; PGOPTIONS = '-c client_min_messages=warning' }
    foreach ($name in $temporary.Keys) {
        $previous[$name] = [Environment]::GetEnvironmentVariable($name)
        [Environment]::SetEnvironmentVariable($name, $temporary[$name])
    }
    try {
        $connect = @('-X', '-w', '-q', '-v', 'ON_ERROR_STOP=1', '-h', $dbServer, '-p', $dbPort, '-U', $dbUser)
        $exists = & $psql @connect -d postgres -Atc "SELECT 1 FROM pg_database WHERE datname = '$dbName'"
        if ($LASTEXITCODE -ne 0) { throw "Không đăng nhập được PostgreSQL. Kiểm tra lại tài khoản $dbUser và mật khẩu." }
        if ($exists -ne '1') {
            & $psql @connect -d postgres -c "CREATE DATABASE $dbName ENCODING 'UTF8' TEMPLATE template0"
            if ($LASTEXITCODE -ne 0) { throw "Không tạo được CSDL $dbName." }
            Write-Host "  Đã tạo CSDL $dbName." -ForegroundColor Green
        }
        & $psql @connect -d $dbName -f $sqlScript
        if ($LASTEXITCODE -ne 0) { throw 'Chạy docs\database\database.sql thất bại. Xem thông báo lỗi phía trên.' }
    } finally {
        foreach ($name in $previous.Keys) { [Environment]::SetEnvironmentVariable($name, $previous[$name]) }
    }
    Write-Host "  Đã sẵn sàng CSDL $dbName (7 bảng)." -ForegroundColor Green
}
# Chỉ ghi mật khẩu vào tệp sau khi đã đăng nhập được.
Set-PropertyValue $localConfig 'db.password' $dbPass

# [5/5] Kiểm tra kết nối JDBC qua DBContext.main
Write-Step '5/5' 'Kiểm tra kết nối Java JDBC qua DBContext.main...'
$classesDir = Join-Path $projectDir 'target\classes'
$dbContextClass = Join-Path $classesDir 'vn\ubnd\doan\dal\DBContext.class'
$localRepo = Join-Path $projectDir '.tools\maven-repository'

if (-not $SkipBuild -or -not (Test-Path -LiteralPath $dbContextClass -PathType Leaf)) {
    Push-Location -LiteralPath $projectDir
    try {
        $mvnArgs = @('-B', '-ntp', '-q', 'compile')
        if (Test-Path -LiteralPath $localRepo -PathType Container) {
            $env:MAVEN_USER_HOME = Join-Path $projectDir '.tools\maven-home'
            $mvnArgs = @('-B', '-ntp', '-q', "-Dmaven.repo.local=$localRepo", 'compile')
        }
        & $mavenCmd @mvnArgs
        if ($LASTEXITCODE -ne 0) { throw 'Biên dịch Maven thất bại.' }
    } finally {
        Pop-Location
    }
}

$jdbcJar = @(
    (Join-Path $localRepo "org\postgresql\postgresql\$jdbcVersion\postgresql-$jdbcVersion.jar"),
    (Join-Path $env:USERPROFILE ".m2\repository\org\postgresql\postgresql\$jdbcVersion\postgresql-$jdbcVersion.jar")
) | Where-Object { Test-Path -LiteralPath $_ -PathType Leaf } | Select-Object -First 1
if (-not $jdbcJar) { throw "Không tìm thấy postgresql-$jdbcVersion.jar trong kho Maven." }

& $javaExe "-Dubnd.db.config=$localConfig" -cp "$classesDir;$jdbcJar" vn.ubnd.doan.dal.DBContext
if ($LASTEXITCODE -ne 0) { throw 'Kiểm tra kết nối JDBC (DBContext.main) thất bại. Xem thông báo lỗi phía trên.' }

Write-Host ""
Write-Host "============================================================" -ForegroundColor Green
Write-Host "  [DAT] CSDL PostgreSQL cục bộ đã kết nối thành công!" -ForegroundColor Green
Write-Host "============================================================" -ForegroundColor Green
Write-Host "Bước tiếp theo:"
Write-Host "  1. Chạy ứng dụng nối PostgreSQL:"
Write-Host "       .\scripts\Start-Doan.ps1 -Postgres" -ForegroundColor Cyan
Write-Host "  2. Mở trình duyệt: http://127.0.0.1:8081"
