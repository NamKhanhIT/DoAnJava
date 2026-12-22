# AGENTS.md — Phần mềm Quản lý công vụ (`Doan`)

Ứng dụng web Java thuần **Maven + Jakarta Servlet 6.1 + JSP/JSTL** (đóng gói `target/doan.war`, chạy trên Tomcat 11, biên dịch đích Java 21).

## Cấu trúc mã nguồn

- `src/main/java/vn/ubnd/doan/controller/` — các `HttpServlet` tách theo phân hệ (`PublicServlet`, `AuthServlet`, `DashboardServlet`, `TaskServlet`, `DocumentServlet`, `CalendarServlet`, `ReportServlet`, `StaffServlet`, `AdminServlet`, `WorkflowServlet`, `FilesServlet`, `HealthServlet`).
- `src/main/java/vn/ubnd/doan/filter/` — `SessionFilter`, `PublicRoutes` (xác thực phiên, CSRF, CSP `default-src 'self'`, tuyến công khai).
- `src/main/java/vn/ubnd/doan/model/` — các thực thể POJO (`Commune`, `Department`, `UserAccount`, `DocumentRecord`, `TaskRecord`, `CalendarEvent`) và view-model (`Dashboard`, `TaskBoard`, `Agenda`, `People`, `Access`, `Reports`, `Assistant`, `Nav`, `Views`).
- `src/main/java/vn/ubnd/doan/dal/` — seam lưu trữ `StateStore` với hai adapter: `JsonFileStore` (mặc định cho test và máy cá nhân) và `PostgresStore` + `DBContext` + bộ `*DAO` (`UserDAO`, `DocumentDAO`, `TaskDAO`, `CalendarEventDAO`, `CommuneDAO`) cho PostgreSQL (`database.sql`, dùng trên VPS).
- `src/main/java/vn/ubnd/doan/service/` — `WorkspaceService` (dữ liệu, quyền, nhận lệnh), mỗi chức năng một lớp (`CongViec`, `VanBan`, `PhongBan`…), `ApiError`, `J`.
- `src/main/webapp/WEB-INF/views/` — giao diện JSP, giữ ẩn trong `WEB-INF` để mọi truy cập đi qua `SessionFilter` và Servlet.

## Lệnh kiểm thử bắt buộc trước khi hoàn tất

- Kiểm tra CSP: `.\scripts\Check-Csp.ps1` (phải trả `CSP ok`, không inline style/script, không tài nguyên ngoài).
- Unit test & đóng gói WAR: `.\scripts\Test-Doan.ps1` hoặc `mvn clean verify` với `.tools/maven-repository`.
- Kiểm thử HTTP trên Tomcat local: `.\scripts\Smoke-Doan.ps1`.

## Agent skills

### Issue tracker

Issues and specs for this repo are tracked in GitHub Issues on `NamKhanhIT/DoAnJava` via the `gh` CLI. See `docs/agents/issue-tracker.md`.

### Triage labels

Canonical five-label triage vocabulary (`needs-triage`, `needs-info`, `ready-for-agent`, `ready-for-human`, `wontfix`). See `docs/agents/triage-labels.md`.

### Domain docs

Single-context layout (`GLOSSARY.md` and `docs/adr/` at the repo root, created lazily when resolved). See `docs/agents/domain.md`.
