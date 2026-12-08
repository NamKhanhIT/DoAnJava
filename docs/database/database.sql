-- Cơ sở dữ liệu SQL Server cho Phần mềm Quản lý công vụ (Doan)
-- Chạy trong SSMS (F5) hoặc: sqlcmd -S localhost -E -C -f 65001 -i database.sql

IF DB_ID(N'QuanLyCongVu') IS NULL
    CREATE DATABASE QuanLyCongVu;
GO

USE QuanLyCongVu;
GO

-- 1. Đơn vị hành chính (xã, phường)
IF OBJECT_ID(N'dbo.communes', N'U') IS NULL
CREATE TABLE dbo.communes (
    commune_id   NVARCHAR(64)  PRIMARY KEY,
    ten_don_vi   NVARCHAR(255) NOT NULL,
    ten_ngan     NVARCHAR(120) NULL,
    tinh_thanh   NVARCHAR(120) NULL,
    trang_thai   NVARCHAR(40)  NOT NULL DEFAULT N'active'
);
GO

-- 2. Phòng ban chuyên môn
IF OBJECT_ID(N'dbo.departments', N'U') IS NULL
CREATE TABLE dbo.departments (
    dept_id      NVARCHAR(64)  PRIMARY KEY,
    tenant_id    NVARCHAR(64)  NOT NULL,
    ten_phong    NVARCHAR(255) NOT NULL
);
GO

-- 3. Cán bộ và tài khoản sử dụng
IF OBJECT_ID(N'dbo.users', N'U') IS NULL
CREATE TABLE dbo.users (
    user_id      NVARCHAR(64)  PRIMARY KEY,
    tenant_id    NVARCHAR(64)  NOT NULL,
    dept_id      NVARCHAR(64)  NULL,
    ho_ten       NVARCHAR(255) NOT NULL,
    chuc_vu      NVARCHAR(255) NULL,
    vai_tro      NVARCHAR(40)  NOT NULL,
    email        NVARCHAR(255) NOT NULL,
    dien_thoai   NVARCHAR(40)  NULL,
    trang_thai   NVARCHAR(40)  NOT NULL DEFAULT N'active',
    mau_avatar   INT           NOT NULL DEFAULT 0
);
GO

-- 4. Văn bản đến và văn bản đi
IF OBJECT_ID(N'dbo.documents', N'U') IS NULL
CREATE TABLE dbo.documents (
    doc_id       NVARCHAR(64)   PRIMARY KEY,
    tenant_id    NVARCHAR(64)   NOT NULL,
    huong        NVARCHAR(16)   NOT NULL, -- in / out
    so_ky_hieu   NVARCHAR(120)  NULL,
    trich_yeu    NVARCHAR(500)  NOT NULL,
    co_quan      NVARCHAR(255)  NULL,
    ngay_vb      NVARCHAR(32)   NULL,
    han_xu_ly    NVARCHAR(32)   NULL,
    dept_id      NVARCHAR(64)   NULL,
    author_id    NVARCHAR(64)   NULL,
    approver_id  NVARCHAR(64)   NULL,
    trang_thai   NVARCHAR(64)   NULL,
    tom_tat      NVARCHAR(2000) NULL
);
GO

-- 5. Công việc và tiến độ xử lý
IF OBJECT_ID(N'dbo.tasks', N'U') IS NULL
CREATE TABLE dbo.tasks (
    task_id      NVARCHAR(64)   PRIMARY KEY,
    tenant_id    NVARCHAR(64)   NOT NULL,
    ma_viec      NVARCHAR(64)   NULL,
    tieu_de      NVARCHAR(500)  NOT NULL,
    mo_ta        NVARCHAR(2000) NULL,
    dept_id      NVARCHAR(64)   NULL,
    owner_id     NVARCHAR(64)   NULL,
    assigner_id  NVARCHAR(64)   NULL,
    doc_id       NVARCHAR(64)   NULL,
    trang_thai   NVARCHAR(32)   NOT NULL, -- draft / todo / doing / review / done
    uu_tien      NVARCHAR(32)   NOT NULL, -- urgent / high / med / low
    han_hoan_thanh NVARCHAR(32) NULL
);
GO

-- 6. Lịch công tác
IF OBJECT_ID(N'dbo.calendar_events', N'U') IS NULL
CREATE TABLE dbo.calendar_events (
    event_id     NVARCHAR(64)   PRIMARY KEY,
    tenant_id    NVARCHAR(64)   NOT NULL,
    tieu_de      NVARCHAR(500)  NOT NULL,
    mo_ta        NVARCHAR(2000) NULL,
    dia_diem     NVARCHAR(255)  NULL,
    host_id      NVARCHAR(64)   NULL,
    bat_dau      NVARCHAR(32)   NULL,
    ket_thuc     NVARCHAR(32)   NULL,
    trang_thai   NVARCHAR(32)   NOT NULL DEFAULT N'scheduled',
    pham_vi      NVARCHAR(32)   NOT NULL DEFAULT N'shared'
);
GO

-- 7. Bản chụp trạng thái đầy đủ (giữ nguyên checklist, lịch sử nộp, ủy quyền, phiên đăng nhập và nhật ký)
IF OBJECT_ID(N'dbo.app_snapshot', N'U') IS NULL
CREATE TABLE dbo.app_snapshot (
    snapshot_key NVARCHAR(64)   PRIMARY KEY,
    version_no   BIGINT         NOT NULL DEFAULT 1,
    payload_json NVARCHAR(MAX)  NOT NULL,
    updated_at   DATETIME2      NOT NULL DEFAULT SYSUTCDATETIME()
);
GO

-- Kiểm tra nhanh các bảng đã tạo
SELECT name AS bang_du_lieu FROM sys.tables ORDER BY name;
GO
