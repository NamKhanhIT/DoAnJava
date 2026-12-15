<#
.SYNOPSIS
    Cài đặt và kiểm tra CSDL SQL Server cục bộ (Gate 0) cho thành viên nhóm bằng 1 lệnh.

.DESCRIPTION
    Thực hiện tự động 6 bước:
      1. Kiểm tra JDK (>= 21) và Maven.
      2. Tạo/cập nhật tệp db.local.properties (không commit Git) từ db.local.example.properties.
      3. Kiểm tra kết nối TCP tới SQL Server (mặc định localhost:1433).
      4. Tự tìm hoặc tải tệp mssql-jdbc_auth-13.6.2.x64.dll (nếu dùng Windows Authentication).
      5. Chạy docs\database\database.sql để tạo CSDL QuanLyCongVu và 7 bảng dữ liệu.
      6. Chạy kiểm tra kết nối JDBC thật qua vn.ubnd.doan.dal.DBContext -> "Ket noi thanh cong".

.EXAMPLE
    .\scripts\Setup-MemberDb.ps1
.EXAMPLE
    .\scripts\Setup-MemberDb.ps1 -Instance SQLEXPRESS -Port ""
.EXAMPLE
    .\scripts\Setup-MemberDb.ps1 -Auth sql -User sa -Password "MatKhauSqlCuaBan"
#>
[CmdletBinding()]
param(
    [string]$Server,
    [string]$Instance,
    [string]$Port,
    [string]$Database,
    [ValidateSet('', 'windows', 'sql')]
    [string]$Auth = '',
    [string]$User,
    [string]$Password,
    [string]$DllPath,
    [switch]$ResetConfig,
    [switch]$SkipSchema,
    [switch]$SkipBuild
)

$ErrorActionPreference = 'Stop'
$projectDir = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '..')).ProviderPath
$exampleConfig = Join-Path $projectDir 'db.local.example.properties'
$localConfig = Join-Path $projectDir 'db.local.properties'
$sqlScript = Join-Path $projectDir 'docs\database\database.sql'
$dllName = 'mssql-jdbc_auth-13.6.2.x64.dll'
$jdbcVersion = '13.6.2.jre11'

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
        $map[$key] = $val
    }
    return $map
}

function Set-PropertyValue([string]$path, [string]$key, [string]$value) {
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

Write-Host "============================================================" -ForegroundColor DarkCyan
Write-Host "  CAI DAT & KIEM TRA SQL SERVER CUC BO — DU AN DOAN (GATE 0)" -ForegroundColor White
Write-Host "============================================================" -ForegroundColor DarkCyan

# [1/6] Kiểm tra JDK & Maven
Write-Step '1/6' 'Kiểm tra JDK và Maven...'
$javaHome = Resolve-JavaHome
$javaExe = Join-Path $javaHome 'bin\java.exe'
$env:JAVA_HOME = $javaHome
$versionLines = @(& $javaExe --version)
if ($LASTEXITCODE -ne 0) { throw 'Không đọc được phiên bản JDK.' }
$versionText = [string]($versionLines | Select-Object -First 1)
Write-Host "  JDK   : $javaHome ($versionText)"
$mavenCmd = Resolve-MavenCommand
Write-Host "  Maven : $mavenCmd"

# [2/6] Tạo/cập nhật db.local.properties
Write-Step '2/6' 'Kiểm tra cấu hình db.local.properties...'
if (-not (Test-Path -LiteralPath $exampleConfig -PathType Leaf)) {
    throw "Thiếu tệp mẫu $exampleConfig."
}
if ($ResetConfig -or -not (Test-Path -LiteralPath $localConfig -PathType Leaf)) {
    Copy-Item -LiteralPath $exampleConfig -Destination $localConfig -Force
    Write-Host "  Đã tạo $localConfig từ db.local.example.properties" -ForegroundColor Green
} else {
    Write-Host "  Đang dùng tệp sẵn có: $localConfig"
}

if ($PSBoundParameters.ContainsKey('Server')) { Set-PropertyValue $localConfig 'db.server' $Server }
if ($PSBoundParameters.ContainsKey('Instance')) { Set-PropertyValue $localConfig 'db.instance' $Instance }
if ($PSBoundParameters.ContainsKey('Port')) { Set-PropertyValue $localConfig 'db.port' $Port }
if ($PSBoundParameters.ContainsKey('Database')) { Set-PropertyValue $localConfig 'db.database' $Database }
if ($PSBoundParameters.ContainsKey('User')) {
    Set-PropertyValue $localConfig 'db.user' $User
    if (-not $Auth -and $User) { $Auth = 'sql' }
}
if ($PSBoundParameters.ContainsKey('Password')) { Set-PropertyValue $localConfig 'db.password' $Password }
if ($Auth) { Set-PropertyValue $localConfig 'db.auth' $Auth }

$cfg = Read-Properties $localConfig
$dbServer = if ($cfg['db.server']) { $cfg['db.server'] } else { 'localhost' }
$dbInstance = if ($cfg.ContainsKey('db.instance')) { $cfg['db.instance'] } else { '' }
$dbPort = if ($cfg.ContainsKey('db.port')) { $cfg['db.port'] } else { '1433' }
$dbName = if ($cfg['db.database']) { $cfg['db.database'] } else { 'QuanLyCongVu' }
$dbUser = if ($cfg.ContainsKey('db.user')) { $cfg['db.user'] } else { '' }
$dbPass = if ($cfg.ContainsKey('db.password')) { $cfg['db.password'] } else { '' }
$dbAuth = if ($cfg['db.auth']) { $cfg['db.auth'].ToLower() } elseif ($dbUser) { 'sql' } else { 'windows' }
$isWindowsAuth = ($dbAuth -eq 'windows' -or $dbAuth -eq 'integrated')

Write-Host "  Server: $dbServer | Instance: $(if ($dbInstance) { $dbInstance } else { '(mac dinh)' }) | Port: $(if ($dbPort) { $dbPort } else { '(dong)' }) | DB: $dbName | Auth: $dbAuth"

# [3/6] Kiểm tra cổng TCP SQL Server
Write-Step '3/6' 'Kiểm tra kết nối TCP tới SQL Server...'
if ($dbPort -and ($dbPort -match '^\d+$')) {
    $tcpOk = Test-TcpPort -hostName $dbServer -portNumber ([int]$dbPort)
    if (-not $tcpOk) {
        Write-Host "  [LOI] Không kết nối được tới ${dbServer}:${dbPort}." -ForegroundColor Red
        Write-Host "  Hướng dẫn khắc phục nhanh:" -ForegroundColor Yellow
        Write-Host "    1. Mở SQL Server Configuration Manager -> SQL Server Network Configuration -> Protocols."
        Write-Host "    2. Bật TCP/IP -> tab IP Addresses -> mục IPAll đặt TCP Port = $dbPort -> OK."
        Write-Host "    3. Khởi động lại dịch vụ SQL Server (SQL Server Services -> Restart)."
        Write-Host "    4. Nếu máy cài SQLEXPRESS cổng động, thử chạy: .\scripts\Setup-MemberDb.ps1 -Instance SQLEXPRESS -Port `"`""
        exit 1
    }
    Write-Host "  TCP ${dbServer}:${dbPort} đang mở." -ForegroundColor Green
} else {
    Write-Host "  Bỏ qua kiểm tra cổng cố định vì đang dùng instance động ($dbInstance)."
}

# [4/6] Chuẩn bị DLL xác thực Windows (chỉ cần cho Windows Authentication)
Write-Step '4/6' 'Kiểm tra thư viện xác thực Windows (mssql-jdbc_auth)...'
$dllDestRoot = Join-Path $projectDir $dllName
if ($isWindowsAuth) {
    $foundDll = $null
    $searchPaths = @(
        $DllPath,
        $dllDestRoot,
        (Join-Path $projectDir ".tools\maven-repository\com\microsoft\sqlserver\mssql-jdbc_auth\13.6.2.x64\$dllName"),
        (Join-Path $env:USERPROFILE ".m2\repository\com\microsoft\sqlserver\mssql-jdbc_auth\13.6.2.x64\$dllName"),
        (Join-Path $projectDir ".tools\apache-tomcat-11.0.29\bin\$dllName")
    )
    foreach ($candidate in $searchPaths) {
        if ($candidate -and (Test-Path -LiteralPath $candidate -PathType Leaf)) {
            $foundDll = (Resolve-Path -LiteralPath $candidate).ProviderPath
            break
        }
    }
    if (-not $foundDll) {
        Write-Host "  Chưa thấy $dllName trên máy; đang tải từ Maven Central..." -ForegroundColor Yellow
        $mavenCentralUrl = "https://repo1.maven.org/maven2/com/microsoft/sqlserver/mssql-jdbc_auth/13.6.2.x64/$dllName"
        try {
            Invoke-WebRequest -Uri $mavenCentralUrl -OutFile $dllDestRoot -UseBasicParsing
            $foundDll = $dllDestRoot
            Write-Host "  Đã tải xong $dllDestRoot" -ForegroundColor Green
        } catch {
            throw "Không tìm thấy và không tải được $dllName. Chép thủ công tệp này vào $projectDir hoặc truyền -DllPath <duong-dan>, hoặc chuyển sang tài khoản SQL (-Auth sql -User sa -Password ...)."
        }
    }
    if ($foundDll -ne $dllDestRoot) {
        Copy-Item -LiteralPath $foundDll -Destination $dllDestRoot -Force
    }
    Write-Host "  Đã sẵn sàng: $dllDestRoot" -ForegroundColor Green

    $tomcatBin = Join-Path $projectDir '.tools\apache-tomcat-11.0.29\bin'
    if (Test-Path -LiteralPath $tomcatBin -PathType Container) {
        Copy-Item -LiteralPath $dllDestRoot -Destination (Join-Path $tomcatBin $dllName) -Force
        Write-Host "  Đã đồng bộ sang Tomcat bin: $tomcatBin"
    }
} else {
    Write-Host "  Đang dùng tài khoản SQL ($dbUser) — không cần tệp $dllName."
}

# [5/6] Khởi tạo CSDL QuanLyCongVu và 7 bảng
Write-Step '5/6' 'Khởi tạo cơ sở dữ liệu QuanLyCongVu (docs\database\database.sql)...'
if ($SkipSchema) {
    Write-Host '  Đã bỏ qua bước chạy SQL theo cờ -SkipSchema.'
} else {
    if (-not (Test-Path -LiteralPath $sqlScript -PathType Leaf)) {
        throw "Không tìm thấy tệp SQL: $sqlScript"
    }
    $sqlcmd = Get-Command sqlcmd -ErrorAction SilentlyContinue
    if ($sqlcmd) {
        $target = if ($dbInstance) {
            if ($dbPort) { "$dbServer\$dbInstance,$dbPort" } else { "$dbServer\$dbInstance" }
        } elseif ($dbPort) {
            "$dbServer,$dbPort"
        } else {
            $dbServer
        }
        $sqlArgs = @('-S', $target, '-C', '-f', '65001', '-b', '-i', $sqlScript)
        if ($isWindowsAuth) {
            $sqlArgs += '-E'
        } else {
            if (-not $dbUser) { throw 'Chế độ db.auth=sql cần điền db.user và db.password trong db.local.properties.' }
            $sqlArgs += @('-U', $dbUser, '-P', $dbPass)
        }
        Write-Host "  Chạy: sqlcmd -S $target -i docs\database\database.sql"
        & $sqlcmd.Source @sqlArgs
        if ($LASTEXITCODE -ne 0) {
            throw "Chạy docs\database\database.sql thất bại (mã thoát $LASTEXITCODE). Kiểm tra lại quyền/mật khẩu SQL Server."
        }
        Write-Host '  Đã khởi tạo/xác minh xong CSDL QuanLyCongVu (7 bảng).' -ForegroundColor Green
    } else {
        Write-Host '  [CANH BAO] Không tìm thấy lệnh sqlcmd trong PATH.' -ForegroundColor Yellow
        Write-Host "  Hãy mở tệp $sqlScript trong SSMS và nhấn Execute (F5), sau đó bước 6 sẽ kiểm tra kết nối JDBC." -ForegroundColor Yellow
    }
}

# [6/6] Kiểm tra kết nối JDBC qua DBContext.main
Write-Step '6/6' 'Kiểm tra kết nối Java JDBC qua DBContext.main...'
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
    (Join-Path $localRepo "com\microsoft\sqlserver\mssql-jdbc\$jdbcVersion\mssql-jdbc-$jdbcVersion.jar"),
    (Join-Path $env:USERPROFILE ".m2\repository\com\microsoft\sqlserver\mssql-jdbc\$jdbcVersion\mssql-jdbc-$jdbcVersion.jar")
) | Where-Object { Test-Path -LiteralPath $_ -PathType Leaf } | Select-Object -First 1

if (-not $jdbcJar) {
    throw "Không tìm thấy mssql-jdbc-$jdbcVersion.jar trong kho Maven."
}

$libPaths = @($projectDir)
$repoDllDir = Join-Path $localRepo 'com\microsoft\sqlserver\mssql-jdbc_auth\13.6.2.x64'
if (Test-Path -LiteralPath $repoDllDir -PathType Container) { $libPaths += $repoDllDir }
$libPathArg = ($libPaths | Select-Object -Unique) -join ';'

& $javaExe --enable-native-access=ALL-UNNAMED "-Djava.library.path=$libPathArg" "-Dubnd.db.config=$localConfig" -cp "$classesDir;$jdbcJar" vn.ubnd.doan.dal.DBContext
if ($LASTEXITCODE -ne 0) {
    throw 'Kiểm tra kết nối JDBC (DBContext.main) thất bại. Xem thông báo lỗi phía trên.'
}

Write-Host ""
Write-Host "============================================================" -ForegroundColor Green
Write-Host "  [DAT GATE 0] CSDL SQL Server cục bộ đã kết nối thành công!" -ForegroundColor Green
Write-Host "============================================================" -ForegroundColor Green
Write-Host "Bước tiếp theo:"
Write-Host "  1. Chụp màn hình kết quả trên gửi Trưởng nhóm xác nhận Gate 0."
Write-Host "  2. Chạy ứng dụng nối SQL Server bằng 1 lệnh:"
Write-Host "       .\scripts\Start-Doan.ps1 -SqlServer" -ForegroundColor Cyan
Write-Host "  3. Mở trình duyệt: http://127.0.0.1:8081"
