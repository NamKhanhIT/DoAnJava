# Hướng dẫn cấu hình SQL Server cho dự án Doan

Dự án hỗ trợ **2 adapter lưu trữ** qua cùng một giao diện `vn.ubnd.doan.dal.StateStore`:
- **Mặc định (`JsonFileStore`):** Lưu tệp `data/state.json` (dùng cho unit test, chạy nhanh không cần mở SQL Server và triển khai trên VPS Ubuntu `phanmemcongvu.com`).
- **SQL Server (`SqlServerStore` + `DBContext` + bộ `*DAO`):** Lưu vào CSDL `QuanLyCongVu` và đồng bộ 6 bảng quan hệ (`communes`, `departments`, `users`, `documents`, `tasks`, `calendar_events`) cùng `app_snapshot`.

## 1. Cài đặt & kiểm tra bằng 1 lệnh (Khuyên dùng cho cả 4 thành viên — Gate 0)

Mở PowerShell tại thư mục gốc dự án `Doan\` và chạy đúng **1 lệnh**:

```powershell
# Mặc định: localhost:1433, CSDL QuanLyCongVu, Windows Authentication
.\scripts\Setup-MemberDb.ps1
```

Các trường hợp máy cấu hình khác (vẫn chỉ cần 1 lệnh):

```powershell
# Máy dùng SQL Server Express (SQLEXPRESS cổng động)
.\scripts\Setup-MemberDb.ps1 -Instance SQLEXPRESS -Port ""

# Máy dùng tài khoản SQL (ví dụ sa) thay vì Windows Authentication
.\scripts\Setup-MemberDb.ps1 -Auth sql -User sa -Password "MatKhauSqlCuaBan"
```

Kịch bản [Setup-MemberDb.ps1](../scripts/Setup-MemberDb.ps1) sẽ tự động thực hiện đủ 6 bước:
1. Kiểm tra JDK (>= 21) và Maven.
2. Tạo tệp `db.local.properties` (nằm trong `.gitignore`, **không bao giờ bị commit lên Git**) từ [db.local.example.properties](../db.local.example.properties).
3. Kiểm tra cổng TCP SQL Server (nhắc bật TCP/IP cổng `1433` nếu chưa mở).
4. Tự tìm hoặc tải tệp `mssql-jdbc_auth-13.6.2.x64.dll` (khi dùng Windows Authentication) và đồng bộ sang thư mục gốc + Tomcat `bin\`.
5. Chạy [docs/database/database.sql](database/database.sql) tạo CSDL `QuanLyCongVu` và 7 bảng dữ liệu.
6. Chạy [DBContext.java](../src/main/java/vn/ubnd/doan/dal/DBContext.java) (`main`) và xác nhận in **`Ket noi thanh cong`**.

## 2. Chạy ứng dụng nối SQL Server bằng 1 lệnh

Sau khi đạt Gate 0, chạy ứng dụng Tomcat cục bộ nối thẳng SQL Server:

```powershell
.\scripts\Start-Doan.ps1 -SqlServer
```

Mở trình duyệt tại `http://127.0.0.1:8081`. Cờ `-SqlServer` tự động nạp `db.local.properties`, bật `UBND_STORAGE=sqlserver` và gắn `-Djava.library.path` cho Tomcat mà không cần sửa `setenv.bat`.

## 3. Thứ tự ưu tiên đọc cấu hình trong `DBContext`

1. **Biến môi trường:** `UBND_STORAGE`, `UBND_DB_URL`, `UBND_DB_USER`, `UBND_DB_PASSWORD` (dùng nếu muốn ghi đè tạm thời).
2. **Tệp `db.local.properties` ở máy cá nhân:** mỗi thành viên tự chỉnh thông số máy mình, không sửa `DBContext.java` để tránh xung đột Git.
3. **Mặc định:** `localhost:1433`, `QuanLyCongVu`, Windows Authentication.

> **Lưu ý cho VPS Ubuntu (`phanmemcongvu.com`):** Khi `UBND_DEMO_PROFILE=vps`, ứng dụng bỏ qua `db.local.properties` và tự chạy `JsonFileStore` ổn định như hiện tại.
