# Kế hoạch: khu quản trị, hỗ trợ, góp ý, menu người dùng và cài đặt

**Thiết kế:** [2026-12-22-quan-tri-ho-tro-cai-dat-design.md](../specs/2026-12-22-quan-tri-ho-tro-cai-dat-design.md)

**Cách làm:** thêm quyền trước, sau đó nghiệp vụ, cuối cùng là các trang. Nghiệp vụ mới nằm trong lớp riêng cùng gói `service`; `WorkspaceService` chỉ gọi sang.

**Công nghệ:** Java 21, Servlet 6.1, JSP/JSTL, JSON. Không thêm thư viện. Chú thích một dòng `//`.

## Điểm dễ sai cần có kiểm thử

1. Dữ liệu cũ chưa có quyền mới: lãnh đạo vẫn bàn giao và sửa cài đặt được sau khi nâng cấp.
2. Quản trị viên chỉ có `qtGopY` mở thẳng đường dẫn trang Hỗ trợ hoặc tải ảnh của yêu cầu: bị chặn.
3. Nhập sai mã email 5 lần rồi nhập đúng: vẫn bị từ chối.
4. Tắt công tắc chính rồi bật lại: lựa chọn của mục con còn nguyên.
5. Máy chủ khởi động lại buổi chiều: không gửi bù bản tin sáng, không gửi hai lần trong ngày.

## Hợp đồng

| Lệnh | Tham số | Ai làm được |
|---|---|---|
| `createTicket` | `{kind,type,level,title,body}` | Cán bộ xã |
| `replyTicket` | `id, {text,status}` | Người gửi, người có `dataAccess`, quản trị có quyền |
| `assignTicket` | `id, uid` | Quản trị có quyền |
| `rateTicket` | `id, stars, comment` | Người gửi |
| `adminRequest` | thêm `ticket` | `qtHoTro` |
| `inviteAdmin` | `{name,email,title}` | `qtTaiKhoan` |
| `lockUser`, `unlockUser`, `logoutUser` | `id` | `qtTaiKhoan` |
| `setOrgSwitch` | `key, bật` | `orgSettings` |

`WorkspaceService`: `may(session, quyền, phòng)` dùng cho cả hai bên; `grantablePerms(session)`; `sendEmailCode(session, email, mật khẩu)`, `confirmEmailCode(session, mã)`, `removeOtpEmail(session, mật khẩu)`; `processDigests()`.

## Các phần

- [ ] **1. Quyền mới.** `WorkspaceService`, `Access`, `Nav`, `WorkspacePage`, `StaffServlet`. Kiểm chứng: `NewPermissionsTest`.
- [ ] **2. Hồ sơ hỗ trợ và góp ý.** `Tickets`, dữ liệu mẫu, tệp ảnh. Kiểm chứng: `TicketsTest`.
- [ ] **3. Email và mã xác minh.** `MailSender`, `EmailCheck`, `AuthServlet`, `mail.local.example.properties`. Kiểm chứng: `EmailCheckTest`.
- [ ] **4. Công tắc và bản tin.** `Digest`, `setPref`, `setOrgSwitch`. Kiểm chứng: `DigestTest`, `NotificationPreferenceTest`.
- [ ] **5. Tài khoản quản trị.** `AdminDesk`. Kiểm chứng: `AdminDeskTest`.
- [ ] **6. Trang của xã.** menu người dùng, `personal.jsp`, `tickets.jsp`, `ticket.jsp`, `settings.jsp`, `congTac.tag`.
- [ ] **7. Khu quản trị.** `AdminServlet`, `admin-*.jsp`, `quan-tri.css`.
- [ ] **8. Soát.** Kiểm thử, CSP, Smoke, liên kết, ảnh hai cỡ, README, đẩy nhánh.
