[CmdletBinding()]
param(
    [string]$HostName = '160.250.181.201',
    [string]$Domain = 'phanmemcongvu.com',
    [string]$User = 'root',
    [string]$KeyFile = (Join-Path $env:USERPROFILE '.ssh\doan_vps_ed25519'),
    [string]$Accounts,
    [switch]$NoBuild,
    # Sao lưu state.json trên VPS rồi nạp lại dữ liệu mẫu (mỗi đợt làm lại từ đầu).
    [switch]$ResetData
)
# Build WAR, đẩy WAR + tệp tài khoản nhóm lên VPS rồi chạy deploy/install-vps.sh.
# Chạy lại để cập nhật bản mới; dữ liệu trong /var/lib/doan/data được giữ nguyên, trừ khi có -ResetData.

$ErrorActionPreference = 'Stop'
$projectDir = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '..')).ProviderPath
if (!$Accounts) { $Accounts = Join-Path $projectDir '.runtime\vps\team-accounts.json' }
foreach ($required in @($KeyFile, $Accounts)) {
    if (!(Test-Path -LiteralPath $required -PathType Leaf)) { throw "Thiếu tệp $required. Xem docs/huong-dan-vps.md." }
}

Push-Location -LiteralPath $projectDir
try {
    if (!$NoBuild) {
        $env:JAVA_HOME = Resolve-Path '.tools\jdk-25.0.5.1+2'
        $env:MAVEN_USER_HOME = Join-Path $projectDir '.tools\maven-home'
        $portableMaven = Join-Path $projectDir '.tools\apache-maven-3.10.2\bin\mvn.cmd'
        $maven = if (Test-Path -LiteralPath $portableMaven) { $portableMaven } else { Join-Path $projectDir 'mvnw.cmd' }
        & $maven -B -ntp "-Dmaven.repo.local=$(Join-Path $projectDir '.tools\maven-repository')" clean verify
        if ($LASTEXITCODE -ne 0) { throw 'Build hoặc kiểm thử thất bại; chưa đẩy lên VPS.' }
    }
    # Windows PowerShell 5.1 biến stderr của ssh/scp thành lỗi khi chuyển hướng; dùng mã thoát để xét lỗi.
    $ErrorActionPreference = 'Continue'
    $target = "$User@$HostName"
    $ssh = @('-i', $KeyFile, '-o', 'BatchMode=yes', '-o', 'StrictHostKeyChecking=accept-new')
    & ssh @ssh $target 'rm -rf /tmp/doan-upload && mkdir -m 700 /tmp/doan-upload'
    & scp @ssh 'target\doan.war' 'deploy\install-vps.sh' $Accounts "${target}:/tmp/doan-upload/"
    if ($LASTEXITCODE -ne 0) { throw 'Không tải được tệp lên VPS.' }
    $reset = if ($ResetData) { '1' } else { '0' }
    $accountsName = Split-Path -Leaf $Accounts
    if ($accountsName -ne 'team-accounts.json') {
        & ssh @ssh $target "mv /tmp/doan-upload/$accountsName /tmp/doan-upload/team-accounts.json"
    }
    & ssh @ssh $target "sed -i 's/\r$//' /tmp/doan-upload/install-vps.sh && DOMAIN=$Domain RESET_DATA=$reset bash /tmp/doan-upload/install-vps.sh /tmp/doan-upload; rc=`$?; rm -rf /tmp/doan-upload; exit `$rc"
    if ($LASTEXITCODE -ne 0) { throw 'Cài đặt trên VPS thất bại. Xem log phía trên.' }
    "Đã triển khai: https://$Domain"
} finally {
    Pop-Location
}
