# Kế hoạch: giao diện mới và chức năng mới

**Thiết kế:** [2026-12-22-giao-dien-moi-design.md](../specs/2026-12-22-giao-dien-moi-design.md)

**Cách làm:** khung chung và phần xử lý làm trước, sau đó các trang làm song song, mỗi phần giữ file riêng.

**Công nghệ:** Java 21, Servlet 6.1, JSP/JSTL, JSON trong `app_snapshot`. Không thêm thư viện.

## Điểm dễ sai cần có kiểm thử

1. Bấm "Giao tất cả" hai lần, hoặc hai người cùng bấm: lần sau bị chặn.
2. Dòng thứ ba thiếu người phụ trách: hai dòng đầu cũng không được tạo.
3. Sửa lịch gắn nhiều văn bản: không được mất văn bản nào.
4. Người được chuyển văn bản ở phòng khác phải xem được văn bản đó; người ngoài thì không.
5. Khoảng ngày báo cáo ngược hoặc để trống một đầu: báo lỗi dễ hiểu hoặc hiểu là không giới hạn.

## Hợp đồng dữ liệu

Lệnh gửi `POST /thao-tac` với `action`, `csrf`, `version`, `commandId` như hiện nay.

| `action` | Trường form | Kết quả |
|---|---|---|
| `saveConclusion` | `kind` = `event` hoặc `doc`, `id`, `text`, `noticeNo`, `noticeDate`, các dòng, `split=1` để tách lại từ `text`, `addRow=1` để thêm dòng trống | Lưu `conclusion` vào lịch hoặc văn bản |
| `assignConclusion` | như trên | Lưu các dòng rồi giao tất cả |
| `routeDocument` | `id`, `lead`, `collab` (nhiều), `inform` (nhiều), `note` | `routes[]` trong văn bản |
| `closeDocument` | `id`, `result` | trạng thái `Đã kết thúc`, `closed{by,at,result}` |
| `rejectTask` | `id`, `reason` | `wrong{by,at,reason}` trong việc, báo người giao |
| `updateTask` | `id`, `title`, `desc`, `dept`, `owner`, `collab` (nhiều), `due`, `reason` | sửa việc đã giao, xóa `wrong` |

Dòng nháp thứ i (từ 0, tổng số ở `rowCount`): `on_i`, `source_i`, `title_i`, `dept_i`, `owner_i`, `collab_i`, `due_i`, `product_i`.

`conclusion` = `{text, noticeNo, noticeDate, status: draft|assigned, by, at, items: [{source, on, title, dept, owner, collab[], due, product, ask[], taskId}]}`. Việc sinh ra có `event` hoặc `doc`.

Báo cáo: `/bao-cao?ky=thang|quy|nam|tuy-chon|tat-ca&tu=yyyy-MM-dd&den=yyyy-MM-dd&phong=&nguoi=`.

## Các phần

- [ ] **1. Khung chung.** `fonts.css`, `khung.css`, `app.css` (biến màu và thành phần chung), `header.jspf`, `footer.jspf`, `tro-ly-noi.jspf` và `robot.js`, `Nav.java`. Kiểm chứng: `NavTest`, ảnh chụp.
- [ ] **2. Xử lý kết luận và văn bản.** `TachKetLuan`, `WorkspaceService`, `WorkflowServlet`, `FilesServlet`. Kiểm chứng: `TachKetLuanTest`, `ConclusionTest`, `DocumentRoutingTest`, `RejectTaskTest`.
- [ ] **3. Báo cáo theo kỳ, ngày làm việc, lỗi nhỏ.** `Reports`, `ReportServlet`, `NgayLamViec`, `Assistant`. Kiểm chứng: `ReportPeriodTest`, `NgayLamViecTest`.
- [ ] **4. Tổng quan và Việc cần xử lý.** `home.jsp`, `can-xu-ly.jsp`, `Dashboard`, `search.jsp`, `notifications.jsp`, `tong-quan.css`.
- [ ] **5. Công việc.** `tasks.jsp`, `task-form.jsp`, `approvals.jsp`, `task-detail.jsp`, `TaskServlet`, `cong-viec.css`.
- [ ] **6. Văn bản.** `documents.jsp`, `incoming.jsp`, `outgoing.jsp`, `document-detail.jsp`, `parts/bang-nhap.jspf` (bảng nháp dùng chung), `DocumentServlet`, `van-ban.css`.
- [ ] **7. Lịch, kết luận họp, báo cáo.** `calendar.jsp`, `event-detail.jsp`, `event-fields.jspf`, `report.jsp`, `kpi-*.jspf`, `lich.css`, `bao-cao.css`.
- [ ] **8. Công khai và quản trị.** `login.jsp`, `activate.jsp`, `invite-result.jsp`, `landing.jsp`, `policy.jsp`, `error.jsp`, `admin.jsp`, `admin-commune.jsp`, `dang-nhap.css`, `cong-khai.css`, `quan-tri.css`.
- [ ] **9. Điều hành và cá nhân.** `staff.jsp`, `access.jsp`, `handover.jsp`, `settings.jsp`, `profile.jsp`, `guide.jsp`, `assistant.jsp`, `dieu-hanh.css`, `tro-ly.css`.
- [ ] **10. Soát toàn bộ.** Kiểm thử, `Check-Csp.ps1`, `Smoke-Doan.ps1`, đi hết luồng bằng trình duyệt, ảnh 1440px và 390px, đẩy nhánh.
