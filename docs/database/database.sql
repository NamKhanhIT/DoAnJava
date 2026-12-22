-- Bảng dữ liệu PostgreSQL cho Phần mềm Quản lý công vụ (Doan), chạy được từ PostgreSQL 14.
-- Tạo CSDL trước (một lần):  CREATE DATABASE quanlycongvu;
-- Rồi chạy tệp này trong CSDL đó bằng Query Tool của pgAdmin, hoặc:
--   psql -h localhost -U postgres -d quanlycongvu -f docs/database/database.sql
-- Chạy lại nhiều lần không làm mất dữ liệu.
-- Độ dài cột khớp với độ dài cắt chuỗi trong các lớp *DAO; sửa một bên thì sửa cả bên kia.

-- 1. Đơn vị hành chính (xã, phường)
CREATE TABLE IF NOT EXISTS communes (
    commune_id   VARCHAR(64)  PRIMARY KEY,
    ten_don_vi   VARCHAR(255) NOT NULL,
    ten_ngan     VARCHAR(120),
    tinh_thanh   VARCHAR(120),
    trang_thai   VARCHAR(64)  NOT NULL DEFAULT 'active'
);

-- 2. Phòng ban chuyên môn
CREATE TABLE IF NOT EXISTS departments (
    dept_id      VARCHAR(64)  PRIMARY KEY,
    tenant_id    VARCHAR(64)  NOT NULL,
    ten_phong    VARCHAR(255) NOT NULL
);

-- 3. Cán bộ và tài khoản sử dụng
CREATE TABLE IF NOT EXISTS users (
    user_id      VARCHAR(64)  PRIMARY KEY,
    tenant_id    VARCHAR(64)  NOT NULL,
    dept_id      VARCHAR(64),
    ho_ten       VARCHAR(255) NOT NULL,
    chuc_vu      VARCHAR(255),
    vai_tro      VARCHAR(64)  NOT NULL,
    email        VARCHAR(255) NOT NULL,
    dien_thoai   VARCHAR(64),
    trang_thai   VARCHAR(64)  NOT NULL DEFAULT 'active',
    mau_avatar   INTEGER      NOT NULL DEFAULT 0
);

-- 4. Văn bản đến và văn bản đi
CREATE TABLE IF NOT EXISTS documents (
    doc_id       VARCHAR(64)   PRIMARY KEY,
    tenant_id    VARCHAR(64)   NOT NULL,
    huong        VARCHAR(64)   NOT NULL, -- in / out
    so_ky_hieu   VARCHAR(120),
    trich_yeu    VARCHAR(500)  NOT NULL,
    co_quan      VARCHAR(255),
    ngay_vb      VARCHAR(64),
    han_xu_ly    VARCHAR(64),
    dept_id      VARCHAR(64),
    author_id    VARCHAR(64),
    approver_id  VARCHAR(64),
    trang_thai   VARCHAR(64),
    tom_tat      VARCHAR(2000)
);

-- 5. Công việc và tiến độ xử lý
CREATE TABLE IF NOT EXISTS tasks (
    task_id        VARCHAR(64)   PRIMARY KEY,
    tenant_id      VARCHAR(64)   NOT NULL,
    ma_viec        VARCHAR(64),
    tieu_de        VARCHAR(500)  NOT NULL,
    mo_ta          VARCHAR(2000),
    dept_id        VARCHAR(64),
    owner_id       VARCHAR(64),
    assigner_id    VARCHAR(64),
    doc_id         VARCHAR(64),
    trang_thai     VARCHAR(64)   NOT NULL, -- draft / todo / doing / review / done
    uu_tien        VARCHAR(64)   NOT NULL, -- urgent / high / med / low
    han_hoan_thanh VARCHAR(64)
);

-- 6. Lịch công tác
CREATE TABLE IF NOT EXISTS calendar_events (
    event_id     VARCHAR(64)   PRIMARY KEY,
    tenant_id    VARCHAR(64)   NOT NULL,
    tieu_de      VARCHAR(500)  NOT NULL,
    mo_ta        VARCHAR(2000),
    dia_diem     VARCHAR(255),
    host_id      VARCHAR(64),
    bat_dau      VARCHAR(32),
    ket_thuc     VARCHAR(32),
    trang_thai   VARCHAR(32)   NOT NULL DEFAULT 'scheduled',
    pham_vi      VARCHAR(32)   NOT NULL DEFAULT 'shared'
);

-- 7. Bản chụp trạng thái đầy đủ (giữ nguyên checklist, lịch sử nộp, ủy quyền, phiên đăng nhập và nhật ký)
CREATE TABLE IF NOT EXISTS app_snapshot (
    snapshot_key VARCHAR(64)  PRIMARY KEY,
    version_no   BIGINT       NOT NULL DEFAULT 1,
    payload_json TEXT         NOT NULL,
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT now()
);
