# Kế hoạch chuyển sang PostgreSQL

**Đặc tả:** [2026-12-21-chuyen-postgresql-design.md](../specs/2026-12-21-chuyen-postgresql-design.md)

**Ràng buộc:** Java 21; driver `org.postgresql:postgresql:42.7.15`; câu lệnh SQL chạy được từ PostgreSQL 16 trở lên; không đụng tới cụm PostgreSQL sẵn có trên máy khi kiểm thử.

## Điểm dễ sai cần có kiểm thử

1. Ký tự NUL trong nội dung người dùng nhập: PostgreSQL từ chối, phải lọc trước khi ghi cột.
2. Cắt chuỗi dài đúng giữa một emoji: không được để lại nửa cặp surrogate.
3. Chuỗi dài hơn cột: độ dài cắt trong DAO phải khớp `database.sql`.
4. Ghi lỗi giữa chừng: bản chụp và các bảng phải giữ nguyên trạng thái cũ.
5. `db.local.properties` còn theo mẫu SQL Server: phải báo rõ cách sửa.

## Các bước

- [x] **1. Lớp lưu trữ.** `DBContext.isDatabaseEnabled(env, config)`, `PostgresStore(Path, DBContext)`, `SqlText.cut(String, int)`, `database.sql`. Kiểm thử: `DBContextTest`, `SqlTextTest`, `PostgresStoreTest` (chạy khi có `UBND_TEST_DB_URL`).
- [x] **2. Script Windows.** `Setup-MemberDb.ps1` tạo CSDL và bảng qua `psql`; `Start-Doan.ps1 -Postgres`. Kiểm chứng: chạy trên cụm tạm, rồi `Smoke-Doan.ps1`.
- [x] **3. VPS.** `install-vps.sh` cài PostgreSQL, tạo tài khoản, bảng, sao lưu hằng ngày; `Deploy-Doan.ps1` bắt buộc `-HostName`. Kiểm chứng: `bash -n`, chạy phần CSDL trên cụm tạm.
- [x] **4. Tài liệu.** `huong-dan-postgresql.md`, `huong-dan-vps.md`, `README.md`, `AGENTS.md`.
