# Hướng dẫn cấu hình PostgreSQL cho dự án Doan

Dự án có hai cách lưu dữ liệu, chọn bằng cấu hình, không phải sửa mã:

- **Tệp JSON (`JsonFileStore`), mặc định trên máy cá nhân:** lưu `data/state.json`. Dùng cho kiểm thử và chạy nhanh khi chưa cài CSDL.
- **PostgreSQL (`PostgresStore` + `DBContext` + bộ `*DAO`), dùng trên VPS:** lưu bản chụp đầy đủ vào bảng `app_snapshot`, đồng thời ghi 6 bảng `communes`, `departments`, `users`, `documents`, `tasks`, `calendar_events`.

Hai nơi lưu này tách biệt: chuyển từ JSON sang PostgreSQL thì ứng dụng bắt đầu lại từ dữ liệu mẫu.

> Ứng dụng đọc CSDL một lần lúc khởi động rồi làm việc trong bộ nhớ, và ghi lại toàn bộ sau mỗi thay đổi. Sửa tay dữ liệu trong pgAdmin khi ứng dụng đang chạy sẽ không hiện lên web và sẽ bị ghi đè. Cũng không chạy hai bản ứng dụng cùng nối vào một CSDL.

## 1. Cài đặt trên máy Windows

1. Tải và cài **PostgreSQL 16 trở lên** từ [trang chủ PostgreSQL](https://www.postgresql.org/download/windows/). Giữ cổng `5432` và nhớ mật khẩu đặt cho tài khoản `postgres`.
2. Mở PowerShell tại thư mục gốc dự án và chạy:

   ```powershell
   .\scripts\Setup-MemberDb.ps1
   ```

   Nhập mật khẩu `postgres` khi script hỏi. Nếu lúc cài chọn cổng khác, thêm `-Port 5433`.

Kịch bản [Setup-MemberDb.ps1](../scripts/Setup-MemberDb.ps1) làm 5 bước: kiểm tra JDK và Maven; tạo `db.local.properties`; kiểm tra cổng; tạo CSDL `quanlycongvu` và 7 bảng từ [database.sql](database/database.sql); thử kết nối Java và in **`Ket noi thanh cong`**.

`db.local.properties` chứa mật khẩu và nằm trong `.gitignore`, không đưa lên Git. Nếu máy còn tệp cũ của SQL Server, script tự đổi tên thành `db.local.properties.sqlserver.bak` rồi tạo tệp mới.

## 2. Chạy ứng dụng

```powershell
.\scripts\Start-Doan.ps1 -Postgres
```

Mở `http://127.0.0.1:8081`. Dòng khởi động phải ghi `[Lưu trữ: PostgreSQL]`. Muốn luôn dùng PostgreSQL, đặt `db.enabled=true` trong `db.local.properties`.

## 3. Xem dữ liệu

Mở **pgAdmin 4** (cài kèm PostgreSQL), vào **Databases → quanlycongvu → Schemas → public → Tables**, hoặc chạy trong Query Tool:

```sql
SELECT ma_viec, tieu_de, trang_thai FROM tasks ORDER BY han_hoan_thanh;
SELECT version_no, updated_at FROM app_snapshot;
```

## 4. Thứ tự ưu tiên cấu hình

1. **Biến môi trường:** `UBND_STORAGE` (`json` hoặc `postgres`), `UBND_DB_URL`, `UBND_DB_USER`, `UBND_DB_PASSWORD`.
2. **Tệp `db.local.properties`** ở máy cá nhân.
3. **Mặc định:** `localhost:5432`, CSDL `quanlycongvu`, tài khoản `postgres`.

Trên VPS (`UBND_DEMO_PROFILE=vps`) ứng dụng chỉ đọc biến môi trường trong `/etc/doan/doan.env`. Xem [hướng dẫn VPS](huong-dan-vps.md).

## 5. Kiểm thử với PostgreSQL thật

`PostgresStoreTest` được bỏ qua khi chưa cấu hình CSDL thử. Ca kiểm thử **xóa và tạo lại các bảng**, nên chỉ chạy với CSDL riêng có tên kết thúc bằng `_test`:

```powershell
$env:UBND_TEST_DB_URL = 'jdbc:postgresql://localhost:5432/doan_test'
$env:UBND_TEST_DB_USER = 'postgres'
$env:UBND_TEST_DB_PASSWORD = '<mật khẩu>'
.\scripts\Test-Doan.ps1 -Test PostgresStoreTest
```
