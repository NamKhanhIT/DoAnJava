# Kiểm tra mã giao diện có hợp với chính sách bảo mật nội dung (CSP) default-src 'self' không:
# không style="" hay <style>, không <script> viết trong trang, không tải tài nguyên từ nguồn ngoài.
param([string]$Root = (Join-Path $PSScriptRoot '..\src\main\webapp'))

$problems = New-Object System.Collections.Generic.List[string]
$pages = Get-ChildItem -LiteralPath $Root -Recurse -File | Where-Object { $_.Extension -in '.jsp', '.jspf', '.tag', '.html' }
foreach ($file in $pages) {
    $text = [System.IO.File]::ReadAllText($file.FullName, [System.Text.Encoding]::UTF8)
    if ($text -match '\sstyle\s*=') { $problems.Add("$($file.Name): có thuộc tính style") }
    if ($text -match '<style[\s>]') { $problems.Add("$($file.Name): có thẻ <style>") }
    # Thẻ script không có src là script viết trong trang. (Không tách theo dấu > vì JSP có <c:url .../> trong src.)
    foreach ($m in [regex]::Matches($text, '(?is)<script(?<tag>[\s>].*?)</script>')) {
        if ($m.Groups['tag'].Value -notmatch '\ssrc\s*=') { $problems.Add("$($file.Name): có script viết trong trang") }
    }
    if ($text -match '(?i)<(link|script|img)[^>]+(href|src)\s*=\s*"https?://') { $problems.Add("$($file.Name): tải tài nguyên từ nguồn ngoài") }
}
foreach ($file in (Get-ChildItem -LiteralPath $Root -Recurse -File | Where-Object { $_.Extension -in '.css', '.js', '.jsp', '.jspf' })) {
    $text = [System.IO.File]::ReadAllText($file.FullName, [System.Text.Encoding]::UTF8)
    if ($text -match '(?i)fonts\.googleapis|fonts\.gstatic') { $problems.Add("$($file.Name): dùng Google Fonts") }
    if ($file.Extension -eq '.css' -and $text -match '(?i)url\(\s*["'']?https?://') { $problems.Add("$($file.Name): url() trỏ ra ngoài") }
}
if ($problems.Count) {
    $problems | Sort-Object -Unique | ForEach-Object { Write-Output $_ }
    exit 1
}
Write-Output 'CSP ok'
