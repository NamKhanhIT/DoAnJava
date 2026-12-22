[CmdletBinding()]
param([uri]$BaseUrl = 'http://127.0.0.1:8081')

$ErrorActionPreference = 'Stop'
if (!$BaseUrl.IsLoopback -or $BaseUrl.Scheme -ne 'http') {
    throw 'Smoke-Doan dùng máy chủ HTTP loopback.'
}
Add-Type -AssemblyName System.Net.Http
$clients = [System.Collections.Generic.List[System.Net.Http.HttpClient]]::new()

function New-DemoClient {
    $handler = [Net.Http.HttpClientHandler]::new()
    $handler.AllowAutoRedirect = $false
    $handler.UseProxy = $false
    $client = [Net.Http.HttpClient]::new($handler)
    $client.BaseAddress = $BaseUrl
    $client.Timeout = [TimeSpan]::FromSeconds(12)
    $clients.Add($client)
    return $client
}

function Invoke-Page($client, [string]$path, [hashtable]$fields, [int]$expected = 200) {
    if ($null -eq $fields) {
        $reply = $client.GetAsync($path).GetAwaiter().GetResult()
    } else {
        $pairs = [System.Collections.Generic.List[System.Collections.Generic.KeyValuePair[string,string]]]::new()
        foreach ($field in $fields.GetEnumerator()) {
            $pairs.Add([Collections.Generic.KeyValuePair[string,string]]::new($field.Key, [string]$field.Value))
        }
        $body = [Net.Http.FormUrlEncodedContent]::new($pairs)
        $reply = $client.PostAsync($path, $body).GetAwaiter().GetResult()
        $body.Dispose()
    }
    try {
        $html = $reply.Content.ReadAsStringAsync().GetAwaiter().GetResult()
        if ([int]$reply.StatusCode -ne $expected) {
            $errorTitle = [regex]::Match($html, '(?s)<h1[^>]*>(.*?)</h1>').Groups[1].Value
            throw "$path trả HTTP $([int]$reply.StatusCode), cần $expected. $errorTitle"
        }
        return @{ Html = $html; Location = [string]$reply.Headers.Location }
    } finally {
        $reply.Dispose()
    }
}

function Read-Input([string]$html, [string]$name) {
    $value = [regex]::Match($html, 'name="' + [regex]::Escape($name) + '"\s+value="([^"]+)"').Groups[1].Value
    if (!$value) { throw "Không tìm thấy trường $name." }
    return [Net.WebUtility]::HtmlDecode($value)
}

function Sign-In([string]$email) {
    $client = New-DemoClient
    $login = Invoke-Page $client '/dang-nhap' $null
    $challenge = Invoke-Page $client '/dang-nhap' @{
        csrf = Read-Input $login.Html 'csrf'
        step = 'login'
        email = $email
        password = 'DemoNamDan!2026'
    }
    $otp = [regex]::Match($challenge.Html, 'data-demo-otp>(\d{6})</output>').Groups[1].Value
    if (!$otp) { throw 'Thiếu OTP trong cấu hình local.' }
    $null = Invoke-Page $client '/dang-nhap' @{
        csrf = Read-Input $challenge.Html 'csrf'
        step = 'verify'
        code = $otp
    } 303
    return $client
}

function Set-Workflow($client,[string]$from,[hashtable]$fields,[int]$expected = 303) {
    $page = Invoke-Page $client $from $null
    foreach ($key in @('csrf','version','commandId')) {
        $fields[$key] = Read-Input $page.Html $key
    }
    return Invoke-Page $client '/thao-tac' $fields $expected
}

try {
    $anonymous = New-DemoClient
    $health = Invoke-Page $anonymous '/api/health' $null
    if (!(($health.Html | ConvertFrom-Json).ok)) { throw 'Health endpoint chưa sẵn sàng.' }
    $landing = Invoke-Page $anonymous '/' $null
    if (!$landing.Html.Contains('Hành chính số') -or !$landing.Html.Contains('Nguyễn Nam Khánh') -or !$landing.Html.Contains('/chinh-sach') -or !$landing.Html.Contains('logo-nho.webp') -or !$landing.Html.Contains('không phải cổng dịch vụ công')) {
        throw 'Trang chủ công khai thiếu tên phần mềm, người phát triển, logo, câu nói rõ không phải cổng của nhà nước hoặc liên kết Chính sách bảo mật.'
    }
    if ($landing.Html.Contains('quoc-huy') -or $landing.Html.Contains('startup') -or $landing.Html.Contains('HttpOnly') -or $landing.Html.Contains('CSP')) {
        throw 'Trang chủ công khai vẫn còn tham chiếu cũ hoặc thuật ngữ kỹ thuật.'
    }
    $null = Invoke-Page $anonymous '/gioi-thieu' $null
    $policy = Invoke-Page $anonymous '/chinh-sach' $null
    if (!$policy.Html.Contains('phanmemcongvu.com') -or !$policy.Html.Contains('Nguyễn Nam Khánh') -or !$policy.Html.Contains('data-scrollspy') -or !$policy.Html.Contains('không phải cổng dịch vụ công')) {
        throw 'Trang Chính sách bảo mật thiếu nội dung công bố hoặc mục lục cuộn.'
    }
    if ($policy.Html.Contains('startup') -or $policy.Html.Contains('kinh phí') -or $policy.Html.Contains('HttpOnly') -or $policy.Html.Contains('HSTS') -or $policy.Html.Contains('CSP')) {
        throw 'Trang Chính sách bảo mật vẫn còn lý do tên miền .com hoặc thuật ngữ kỹ thuật.'
    }
    $null = Invoke-Page $anonymous '/chinh-sach' @{} 405
    $robots = Invoke-Page $anonymous '/robots.txt' $null
    if (!$robots.Html.Contains('Allow: /chinh-sach')) { throw 'robots.txt thiếu cấu hình trang công khai.' }
    $loginPage = Invoke-Page $anonymous '/dang-nhap' $null
    if (!$loginPage.Html.Contains('logo-nho.webp') -or !$loginPage.Html.Contains('lang-que.svg') -or !$loginPage.Html.Contains('Hành chính số') -or !$loginPage.Html.Contains('/chinh-sach') -or !$loginPage.Html.Contains('Nguyễn Nam Khánh') -or $loginPage.Html.Contains('quoc-huy') -or $loginPage.Html.Contains('namdan.gov.vn') -or $loginPage.Html.Contains('startup')) {
        throw 'Trang đăng nhập chưa đạt yêu cầu nhận diện hoặc vẫn còn nội dung cũ.'
    }
    $null = Invoke-Page $anonymous '/cong-viec' $null 303

    $clerk = Sign-In 'truc.ptt@namdan.example'
    $clerkHome = Invoke-Page $clerk '/' $null
    if (!$clerkHome.Html.Contains('Tổng quan') -or $clerkHome.Html.Contains('quoc-huy')) {
        throw 'Trang chủ sau đăng nhập chưa vào Tổng quan hoặc vẫn còn ảnh quốc huy.'
    }
    $leader = Sign-In 'mao.ns@namdan.example'
    $owner = Sign-In 'quyen.nh@namdan.example'
    $today = [TimeZoneInfo]::ConvertTimeBySystemTimeZoneId([DateTimeOffset]::UtcNow, 'SE Asia Standard Time')
    $deadline = $today.AddDays(2).ToString("yyyy-MM-dd'T'HH:mm")
    $serial = 'SMOKE-' + [guid]::NewGuid().ToString('N').Substring(0, 8)

    $doc = Set-Workflow $clerk '/van-ban/tiep-nhan' @{
        action = 'registerIncoming'
        variant = 'dated'
        no = "$serial/CV-MAU"
        issuer = 'Cơ quan cấp tỉnh mô phỏng'
        issued = $today.ToString('yyyy-MM-dd')
        title = "Kiểm thử công văn $serial"
        due = $deadline
    }
    if (!$doc.Location.StartsWith('/van-ban/chi-tiet?id=')) { throw 'Ghi sổ chưa chuyển về chi tiết.' }
    $docId = ([uri]::UnescapeDataString(($doc.Location -split 'id=', 2)[1]))
    $leaderDoc = Invoke-Page $leader $doc.Location $null
    if (!$leaderDoc.Html.Contains($serial)) { throw 'Lãnh đạo chưa đọc được văn bản vừa ghi sổ.' }

    $task = Set-Workflow $leader "/cong-viec/giao?doc=$docId" @{
        action = 'createTask'
        doc = $docId
        title = "Báo cáo $serial"
        dept = 'vhxh'
        owner = 'u5'
        due = $deadline
        priority = 'med'
        checklist = 'Đã kiểm tra số liệu'
    }
    if (!$task.Location.StartsWith('/cong-viec/chi-tiet?id=')) { throw 'Giao việc chưa chuyển về chi tiết.' }
    $taskId = ([uri]::UnescapeDataString(($task.Location -split 'id=', 2)[1]))

    $null = Invoke-Page $owner '/thao-tac' @{ action = 'toggleCheck'; id = $taskId; item = 'c1' } 403
    $null = Set-Workflow $owner $task.Location @{
        action = 'submitResult'; id = $taskId; note = 'Nộp khi checklist còn thiếu'
    } 409
    $null = Set-Workflow $owner $task.Location @{ action = 'toggleCheck'; id = $taskId; item = 'c1' }
    $null = Set-Workflow $owner $task.Location @{ action = 'submitResult'; id = $taskId; note = 'Nộp lần một' }
    $null = Set-Workflow $owner $task.Location @{ action = 'approve'; id = $taskId } 403
    $null = Set-Workflow $leader $task.Location @{
        action = 'returnTask'; id = $taskId; reason = 'Bổ sung kết quả'; items = 'c1'
    }
    $null = Set-Workflow $owner $task.Location @{ action = 'toggleCheck'; id = $taskId; item = 'c1' }
    $null = Set-Workflow $owner $task.Location @{ action = 'submitResult'; id = $taskId; note = 'Nộp lại' }
    $null = Set-Workflow $leader $task.Location @{ action = 'approve'; id = $taskId }
    $done = Invoke-Page $owner $task.Location $null
    if (!$done.Html.Contains('Hoàn thành') -or !$done.Html.Contains('Nộp lại')) {
        throw 'Thiếu trạng thái hoàn thành hoặc lịch sử nộp.'
    }
    $null = Invoke-Page $leader '/lich' $null
    $null = Invoke-Page $leader '/bao-cao' $null
    'PASS HTTP: login 3 roles, receive, assign, CSRF, checklist, submit, return, resubmit, approve, calendar and reports.'
} finally {
    foreach ($client in $clients) { $client.Dispose() }
}
