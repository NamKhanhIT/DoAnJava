# Đưa bản Doan lên VPS để kiểm thử nhóm

Bản demo chạy tại **https://phanmemcongvu.com** (DNS quản lý ở ZoneDNS). VPS cũ `160.250.181.201` đã ngừng dùng; các lệnh dưới đây viết `<IP>` cho địa chỉ VPS mới.

## Cài lên VPS mới

**Cần có:** VPS Ubuntu 24.04 hoặc 26.04 (64-bit, bản 22.04 dùng PostgreSQL 14 cũ hơn) cài mới, từ 2 GB RAM, ổ đĩa trống từ 10 GB, đăng nhập được bằng `root`. Không cài thêm gì trên VPS, script tự cài.

### Bước 1. Mở cổng trên trang quản lý của nhà cung cấp

Nếu nhà cung cấp có tường lửa riêng (Firewall, Security Group), mở TCP **22, 80, 443**. Không mở 5432: PostgreSQL chỉ phục vụ ứng dụng ngay trên VPS.

### Bước 2. Cho máy của bạn đăng nhập bằng khóa SSH

Xem khóa công khai trên máy Windows:

```powershell
Get-Content "$env:USERPROFILE\.ssh\doan_vps_ed25519.pub"
```

Dán dòng đó vào mục **SSH Key** trên trang nhà cung cấp. Nếu trang không có mục này, chạy lệnh sau và nhập mật khẩu root một lần (thay `<IP>`):

```powershell
Get-Content "$env:USERPROFILE\.ssh\doan_vps_ed25519.pub" | ssh root@<IP> "mkdir -p ~/.ssh && chmod 700 ~/.ssh && tr -d '\r' >> ~/.ssh/authorized_keys && chmod 600 ~/.ssh/authorized_keys"
```

Kiểm tra: lệnh sau phải in thông tin Ubuntu và RAM mà không hỏi mật khẩu.

```powershell
ssh -i "$env:USERPROFILE\.ssh\doan_vps_ed25519" root@<IP> "lsb_release -ds; free -h; df -h /"
```

### Bước 3. Trỏ tên miền về VPS mới

Trong trang quản lý ZoneDNS, sửa hai bản ghi **A** `@` và `www` thành `<IP>`. Kiểm tra đến khi cả hai trả về IP mới:

```powershell
Resolve-DnsName phanmemcongvu.com, www.phanmemcongvu.com -Type A -Server 1.1.1.1
```

Phải xong bước này mới triển khai, vì Let's Encrypt kiểm tra tên miền khi cấp chứng chỉ HTTPS.

### Bước 4. Triển khai

```powershell
.\scripts\Deploy-Doan.ps1 -HostName <IP>
```

Script chạy kiểm thử, đóng gói, tải lên và chạy [deploy/install-vps.sh](../deploy/install-vps.sh): cài JDK, Tomcat, PostgreSQL, Nginx, chứng chỉ HTTPS, tường lửa và sao lưu hằng ngày. Nếu dừng giữa chừng, sửa lỗi được báo rồi chạy lại đúng lệnh đó.

### Bước 5. Kiểm tra

Mở https://phanmemcongvu.com, đăng nhập bằng một tài khoản nhóm và tạo thử một việc. Sau đó xem dữ liệu trong PostgreSQL:

```powershell
ssh -i "$env:USERPROFILE\.ssh\doan_vps_ed25519" root@<IP> "systemctl is-active doan postgresql nginx; cd /; runuser -u postgres -- psql -d doan -c 'SELECT version_no, updated_at FROM app_snapshot'"
```

## Ổ đĩa đầy

Một số VPS mới cấp ổ lớn nhưng hệ thống tệp chưa được nới ra. Xem trên VPS:

```bash
lsblk        # kích thước ổ và phân vùng
df -h /      # kích thước đang dùng được
```

Nếu `lsblk` ghi `vda1` 30G còn `df` chỉ báo vài GB, nới hệ thống tệp (không mất dữ liệu, không cần khởi động lại):

```bash
resize2fs /dev/vda1
```

## Các thành phần trên VPS

| Thành phần | Trên VPS |
| --- | --- |
| JDK | Temurin 25.0.5.1+2 đã vá Java4Shell, `/opt/java/jdk-25.0.5.1+2` |
| Tomcat | 11.0.29, `CATALINA_HOME=/opt/tomcat/apache-tomcat-11.0.29`, `CATALINA_BASE=/opt/doan/base` |
| Dịch vụ | `systemctl status doan`, chạy bằng tài khoản hệ thống `doan`, chỉ nghe `127.0.0.1:18080` |
| CSDL | PostgreSQL của Ubuntu, chỉ nghe nội bộ cổng 5432, CSDL `doan`, tài khoản `doan` không có quyền quản trị |
| Tệp đính kèm | `/var/lib/doan/data` |
| Cấu hình | `/etc/doan/doan.env`, mật khẩu CSDL sinh tự động `/etc/doan/db-password`, tài khoản nhóm `/etc/doan/team-accounts.json` |
| Sao lưu | 02:30 (giờ của VPS) mỗi ngày và trước mỗi lần cập nhật, giữ 14 ngày trong `/var/backups/doan` |
| HTTPS | Nginx + Let's Encrypt, tự gia hạn bằng `certbot.timer`; `http://` và `www.` chuyển về `https://phanmemcongvu.com` |
| Tường lửa | `ufw` chỉ mở SSH, 80, 443 |
| Bản cũ | 5 WAR gần nhất trong `/opt/doan/releases` |

## Cập nhật bản mới

```powershell
.\scripts\Deploy-Doan.ps1 -HostName <IP>
```

Dữ liệu và tệp đính kèm được giữ nguyên. Thêm `-NoBuild` nếu WAR vừa build xong. Khi đổi CSS/JS, tăng số `?v=` trong `WEB-INF/views/parts/header.jspf` để trình duyệt của nhóm tải bản mới.

## Gửi mã đăng nhập qua email

Làm một lần, các lần cập nhật sau không phải làm lại. Chạy sau khi đã triển khai bản mới:

```powershell
scp -i "$env:USERPROFILE\.ssh\doan_vps_ed25519" mail.local.properties root@<IP>:/etc/doan/mail.local.properties
```

```powershell
ssh -i "$env:USERPROFILE\.ssh\doan_vps_ed25519" root@<IP> "chown root:doan /etc/doan/mail.local.properties; chmod 640 /etc/doan/mail.local.properties; systemctl restart doan"
```

Từ lúc đó mọi tài khoản phải nhập mã gửi về email. Lần đầu mỗi người tự nhập email của mình. Muốn quay về chỉ dùng mật khẩu thì xóa tệp trên rồi khởi động lại dịch vụ.

## Nạp lại dữ liệu mẫu

```powershell
.\scripts\Deploy-Doan.ps1 -HostName <IP> -ResetData
```

Script sao lưu CSDL, xóa dữ liệu đang dùng rồi để ứng dụng nạp dữ liệu mẫu mới. Tài khoản nhóm vẫn lấy từ `team-accounts.json`. Báo trước cho nhóm vì dữ liệu thử sẽ về như mẫu.

## Sao lưu và khôi phục

Chạy trên VPS:

```bash
doan-backup                                # sao lưu ngay
systemctl list-timers doan-backup.timer    # lần chạy kế tiếp
ls -lh /var/backups/doan
```

Khôi phục một bản (thay `<bản>` bằng ngày giờ trong tên tệp):

```bash
systemctl stop doan
cd / && runuser -u postgres -- pg_restore --clean --if-exists -d doan < /var/backups/doan/doan-<bản>.dump
tar -xzf /var/backups/doan/doan-<bản>.files.tar.gz -C /var/lib/doan/data && chown -R doan:doan /var/lib/doan/data
systemctl start doan
```

Bản sao lưu nằm trên cùng VPS nên mất VPS là mất cả hai. Thỉnh thoảng tải một bản về máy:

```powershell
scp -i "$env:USERPROFILE\.ssh\doan_vps_ed25519" "root@<IP>:/var/backups/doan/*" .runtime\vps\
```

## Tài khoản nhóm

Bản VPS dùng `UBND_DEMO_PROFILE=vps`: không có OTP mô phỏng, không hiện mật khẩu mẫu, chỉ nhận HTTPS. Mỗi người dùng mẫu có một mật khẩu riêng (12–256 ký tự, không trùng nhau).

- Tệp gốc nằm trên máy triển khai tại `.runtime/vps/team-accounts.json` (không đưa lên Git). Bảng đọc được để gửi cho từng người nằm ở `.runtime/vps/TAI-KHOAN-NHOM.md`.
- Gửi mật khẩu riêng cho từng người, không đăng vào nhóm chat chung.
- Đổi hoặc thu hồi: sửa `team-accounts.json` (xóa mục để thu hồi) rồi chạy lại `Deploy-Doan.ps1 -HostName <IP> -NoBuild`. Phiên đăng nhập của tài khoản bị đổi sẽ bị thu hồi.
- Vai trò chính: `u7` văn thư, `u2` lãnh đạo (Phó Chủ tịch), `u5` cán bộ. Mẫu tệp: [deploy/team-accounts.example.json](../deploy/team-accounts.example.json).

## Vận hành

```bash
systemctl status doan                      # trạng thái
journalctl -u doan -n 50                   # log dịch vụ
tail -f /opt/doan/base/logs/catalina.out   # log Tomcat
tail -f /opt/doan/base/logs/access.*.log   # truy cập
```

- **Quay lại bản trước:** `cp /opt/doan/releases/<bản cũ>.war /opt/doan/base/webapps/ROOT.war && rm -rf /opt/doan/base/webapps/ROOT /opt/doan/base/work/Catalina && systemctl restart doan`.
- **Làm mới dữ liệu mẫu:** xem mục "Nạp lại dữ liệu mẫu" ở trên.

## Kịch bản kiểm thử nhóm qua tên miền

1. Mở https://phanmemcongvu.com từ thiết bị ngoài VPS, kiểm tra ổ khóa HTTPS hợp lệ.
2. Văn thư vào **Tiếp nhận văn bản**, ghi sổ công văn mẫu. Lãnh đạo mở văn bản, **Xác nhận đề xuất và giao việc** cho cán bộ.
3. Cán bộ làm checklist, nộp kết quả. Lãnh đạo trả bổ sung, cán bộ nộp lại, lãnh đạo duyệt. Mỗi người tải lại trang để thấy cùng trạng thái và lịch sử.
4. Hai người cùng lưu một hồ sơ: người gửi sau với phiên bản cũ phải nhận thông báo tải lại.
5. Sau khi `systemctl restart doan`, dữ liệu vẫn còn.

## Chuyển sang bản chính thức sau học phần

Chạy thử Next.js + .NET ở địa chỉ kiểm thử, xác nhận đăng nhập, phân quyền, tải tệp và các luồng chính, rồi đổi `proxy_pass` trong `/etc/nginx/sites-available/doan.conf` sang dịch vụ .NET và `nginx -t && systemctl reload nginx`. Giữ WAR và cấu hình này để có thể quay lại.
