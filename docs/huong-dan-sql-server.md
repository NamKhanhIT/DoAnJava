# Hướng dẫn cấu hình SQL Server cho dự án Doan

Dự án hỗ trợ **2 adapter lưu trữ** qua cùng một giao diện `vn.ubnd.doan.dal.StateStore`:
- **Mặc định (`JsonFileStore`):** Lưu tệp `data/state.json` (dùng cho unit test, chạy nhanh không cần mở SQL Server và triển khai trên VPS Ubuntu `phanmemcongvu.com`).
- **SQL Server (`SqlServerStore` + `DBContext` + bộ `*DAO`):** Lưu vào CSDL `QuanLyCongVu` và đồng bộ 6 bảng quan hệ (`communes`, `departments`, `users`, `documents`, `tasks`, `calendar_events`) cùng `app_snapshot`.

## 1. Tạo cơ sở dữ liệu

Mở [database.sql](../database.sql) trong SSMS rồi nhấn **Execute (F5)**, hoặc chạy lệnh:

```powershell
sqlcmd -S localhost -E -C -f 65001 -i database.sql
```

## 2. Đặt file DLL xác thực Windows (giống `Test/demo`)

Driver trong `pom.xml` là `com.microsoft.sqlserver:mssql-jdbc:13.6.2.jre11`. Chép file `mssql-jdbc_auth-13.6.2.x64.dll` vào:
1. Thư mục gốc dự án `E:\University\Java\Doan\` (để chạy `DBContext.main` trong VS Code).
2. Thư mục `bin\` của Tomcat (kèm `-Djava.library.path=%CATALINA_HOME%\bin` trong `setenv.bat`).

## 3. Kiểm tra kết nối

Mở [DBContext.java](../src/main/java/vn/ubnd/doan/dal/DBContext.java) trong VS Code và bấm **Run** ở hàm `main`. Thấy `Ket noi thanh cong` là đạt.

## 4. Chạy ứng dụng với SQL Server

```powershell
$env:UBND_STORAGE = 'sqlserver'
.\scripts\Start-Doan.ps1
```

Nếu dùng tài khoản SQL (không dùng Windows Authentication), đặt thêm:

```powershell
$env:UBND_DB_URL = 'jdbc:sqlserver://localhost:1433;databaseName=QuanLyCongVu;encrypt=true;trustServerCertificate=true'
$env:UBND_DB_USER = 'sa'
$env:UBND_DB_PASSWORD = 'MatKhauCuaBan'
```

Khi không đặt `UBND_STORAGE=sqlserver` và `UBND_DB_URL` (như trên VPS Ubuntu), ứng dụng tự dùng `JsonFileStore` bình thường.
