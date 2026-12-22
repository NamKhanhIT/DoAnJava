# Chuyển CSDL từ SQL Server sang PostgreSQL

**Trạng thái:** đã được duyệt ngày 21/12/2026 (chọn cách 1).

## Mục đích

Dùng một CSDL mã nguồn mở cho cả máy cá nhân lẫn VPS. Việc này không nhằm tăng tốc: ứng dụng đọc CSDL một lần lúc khởi động và phục vụ mọi màn hình từ bộ nhớ, nên đổi hệ quản trị không làm truy vấn nhanh hơn.

## Các cách đã cân nhắc

1. **Thay hẳn SQL Server (đã chọn):** chỉ một loại CSDL phải bảo trì; đổi lại cả nhóm phải cài PostgreSQL.
2. PostgreSQL trên VPS, SQL Server trên máy cá nhân: phải viết và kiểm thử hai bộ câu lệnh.
3. Giữ nguyên: VPS tiếp tục lưu bằng tệp JSON.

## Phạm vi

- Giữ nguyên `WorkspaceService`, giao diện, 7 bảng và tên cột. Chế độ tệp JSON vẫn là mặc định cho kiểm thử và chạy nhanh.
- `PostgresStore` thay `SqlServerStore`; `DBContext` và 5 DAO dùng driver `org.postgresql:postgresql`.
- Bảng nằm trong schema mặc định `public`, CSDL tên `quanlycongvu` (chữ thường, vì PostgreSQL tự hạ chữ hoa khi không có ngoặc kép).
- `payload_json` để kiểu `TEXT`: cần giữ nguyên văn bản chụp, còn `JSONB` đổi thứ tự khóa và từ chối ký tự `\u0000`.
- VPS: PostgreSQL của Ubuntu, chỉ nghe loopback, tài khoản `doan` có mật khẩu ngẫu nhiên, sao lưu hằng ngày giữ 14 bản.

## Ngoài phạm vi

- Cho màn hình truy vấn thẳng vào bảng (phải viết lại phần nghiệp vụ).
- Chuyển dữ liệu từ SQL Server cục bộ hoặc VPS cũ: bản mới bắt đầu từ dữ liệu mẫu.
- Sửa các tệp phân công Sprint 1 (.docx): đó là hồ sơ của sprint đã qua.
