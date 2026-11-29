# Đưa bản Doan lên VPS để kiểm thử nhóm

Bản demo đang chạy tại **https://phanmemcongvu.com** (VPS Ubuntu 26.04, IP `160.250.181.201`, DNS quản lý ở ZoneDNS).

| Thành phần | Trên VPS |
| --- | --- |
| JDK | Temurin 25.0.5.1+2 đã vá Java4Shell, `/opt/java/jdk-25.0.5.1+2` |
| Tomcat | 11.0.29, `CATALINA_HOME=/opt/tomcat/apache-tomcat-11.0.29`, `CATALINA_BASE=/opt/doan/base` |
| Dịch vụ | `systemctl status doan`, chạy bằng tài khoản hệ thống `doan`, chỉ nghe `127.0.0.1:18080` |
| Dữ liệu | `/var/lib/doan/data` (giữ nguyên qua các lần cập nhật) |
| Cấu hình | `/etc/doan/doan.env`, tài khoản nhóm `/etc/doan/team-accounts.json` |
| HTTPS | Nginx + Let's Encrypt, tự gia hạn bằng `certbot.timer`; `http://` và `www.` chuyển về `https://phanmemcongvu.com` |
| Tường lửa | `ufw` chỉ mở SSH, 80, 443 |
| Bản cũ | 5 WAR gần nhất trong `/opt/doan/releases` |

## Cập nhật bản mới

Từ thư mục dự án trên máy Windows có khóa `~/.ssh/doan_vps_ed25519`:

```powershell
.\scripts\Deploy-Doan.ps1
```

Script build và chạy toàn bộ kiểm thử, tải WAR cùng tệp tài khoản lên VPS rồi chạy [deploy/install-vps.sh](../deploy/install-vps.sh). Script cài đặt chạy lại được nhiều lần: lần đầu cài JDK, Tomcat, Nginx, chứng chỉ; các lần sau chỉ thay WAR, tài khoản và cấu hình. Thêm `-NoBuild` nếu WAR vừa build xong. Khi đổi CSS/JS, tăng số `?v=` trong `WEB-INF/views/parts/header.jspf` để trình duyệt của nhóm tải bản mới.

Muốn cài lên VPS khác: thêm khóa công khai vào `~/.ssh/authorized_keys` của root, trỏ bản ghi A của tên miền về VPS, rồi chạy `.\scripts\Deploy-Doan.ps1 -HostName <IP> -Domain <tên miền>`.

## Nạp lại dữ liệu mẫu

Mỗi đợt làm nghiệp vụ mới, dữ liệu trên VPS được làm lại từ đầu để các màn mới có đủ số liệu:

```powershell
.\scripts\Deploy-Doan.ps1 -ResetData
```

Script dừng dịch vụ, đổi tên `/var/lib/doan/data/state.json` thành `state.<ngày giờ>.bak.json` trong cùng thư mục, rồi khởi động lại để ứng dụng nạp dữ liệu mẫu mới. Tài khoản nhóm vẫn lấy từ `team-accounts.json`. Báo trước cho nhóm rằng dữ liệu thử sẽ về như mẫu. Muốn quay lại dữ liệu cũ: dừng dịch vụ, đổi tên file sao lưu về `state.json`, rồi khởi động lại.

## Tài khoản nhóm

Bản VPS dùng `UBND_DEMO_PROFILE=vps`: không có OTP mô phỏng, không hiện mật khẩu mẫu, chỉ nhận HTTPS. Mỗi người dùng mẫu có một mật khẩu riêng (12–256 ký tự, không trùng nhau).

- Tệp gốc nằm trên máy triển khai tại `.runtime/vps/team-accounts.json` (không đưa lên Git). Bảng đọc được để gửi cho từng người nằm ở `.runtime/vps/TAI-KHOAN-NHOM.md`.
- Gửi mật khẩu riêng cho từng người, không đăng vào nhóm chat chung.
- Đổi hoặc thu hồi: sửa `team-accounts.json` (xóa mục để thu hồi) rồi chạy lại `Deploy-Doan.ps1 -NoBuild`. Phiên đăng nhập của tài khoản bị đổi sẽ bị thu hồi.
- Vai trò chính: `u7` văn thư, `u2` lãnh đạo (Phó Chủ tịch), `u5` cán bộ. Mẫu tệp: [deploy/team-accounts.example.json](../deploy/team-accounts.example.json).

## Vận hành

```bash
systemctl status doan                      # trạng thái
journalctl -u doan -n 50                   # log dịch vụ
tail -f /opt/doan/base/logs/catalina.out   # log Tomcat
tail -f /opt/doan/base/logs/access.*.log   # truy cập
```

- **Quay lại bản trước:** `cp /opt/doan/releases/<bản cũ>.war /opt/doan/base/webapps/ROOT.war && rm -rf /opt/doan/base/webapps/ROOT /opt/doan/base/work/Catalina && systemctl restart doan`.
- **Làm mới dữ liệu mẫu:** `systemctl stop doan && mv /var/lib/doan/data /var/lib/doan/data.bak-$(date +%F) && mkdir /var/lib/doan/data && chown doan:doan /var/lib/doan/data && systemctl start doan`.

## Kịch bản kiểm thử nhóm qua tên miền

1. Mở https://phanmemcongvu.com từ thiết bị ngoài VPS, kiểm tra ổ khóa HTTPS hợp lệ.
2. Văn thư vào **Tiếp nhận văn bản**, ghi sổ công văn mẫu. Lãnh đạo mở văn bản, **Xác nhận đề xuất và giao việc** cho cán bộ.
3. Cán bộ làm checklist, nộp kết quả. Lãnh đạo trả bổ sung, cán bộ nộp lại, lãnh đạo duyệt. Mỗi người tải lại trang để thấy cùng trạng thái và lịch sử.
4. Hai người cùng lưu một hồ sơ: người gửi sau với phiên bản cũ phải nhận thông báo tải lại.
5. Sau khi `systemctl restart doan`, dữ liệu vẫn còn.

## Chuyển sang bản chính thức sau học phần

Chạy thử Next.js + .NET ở địa chỉ kiểm thử, xác nhận đăng nhập, phân quyền, tải tệp và các luồng chính, rồi đổi `proxy_pass` trong `/etc/nginx/sites-available/doan.conf` sang dịch vụ .NET và `nginx -t && systemctl reload nginx`. Giữ WAR và cấu hình này để có thể quay lại.
