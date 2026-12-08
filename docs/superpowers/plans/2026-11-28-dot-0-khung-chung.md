# Đợt 0, khung chung: kế hoạch thực hiện

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Mọi trang của ứng dụng nằm trong khung B+F: phông và màu mới, menu chia nhóm có số đúng theo người đăng nhập, thanh trên cùng, dải hoa văn, và bốn màn đăng nhập mới. Sau đó đưa lên VPS và nạp lại dữ liệu mẫu.

**Architecture:**
- Menu được dựng từ một lớp Java mới là `model/Nav`. Lớp này nhận dữ liệu đã lọc quyền và trả về danh sách nhóm và mục cho `parts/header.jspf` vẽ ra.
- CSS khung lấy từ `design-template/assets/css`, cắt đúng phần khung, rồi đặt vào `assets/css/`. File `app.css` cũ được đổi bộ màu và phông theo biến mới, để nội dung các trang cũ hiện hài hòa trong khung mới cho tới khi từng đợt sau thay hẳn.
- Bốn màn đăng nhập dùng chung `login.jsp` và `activate.jsp`, CSS riêng trong `assets/css/dang-nhap.css`.

**Tech Stack:** Java 21, Tomcat 11, Jakarta Servlet 6.1, JSP và JSTL, Gson, JUnit 5, Maven (`mvnw.cmd`), PowerShell (`scripts/`).

**Spec:** [docs/superpowers/specs/2026-11-28-code-nghiep-vu-theo-dot-design.md](../specs/2026-11-28-code-nghiep-vu-theo-dot-design.md). Màn mẫu: `design-template/pages/bf-nav.html`, `bf-login.html`, `bf-login-back.html`, `bf-login-err.html`, `bf-expired.html`. Mọi trang có khung đều theo khung của `bf-board.html`.

## Global Constraints

- **CSP:** giữ nguyên `default-src 'self'`.
  - Không có thẻ `<style>`, thuộc tính `style=""` hay `<script>` viết ngay trong trang. Mọi CSS và JS nằm trong `src/main/webapp/assets/`.
  - Không tải gì từ nguồn ngoài, kể cả Google Fonts.
- **Phông chữ:** Merriweather (400, 700), Source Sans 3 (400 đến 700), Charis SIL (400, 700). Mỗi phông có đủ bộ ký tự latin, latin-ext và vietnamese, lưu trong `src/main/webapp/assets/fonts/`.
- **Chữ trên giao diện:**
  - Tên sản phẩm là "Hệ thống quản lý công vụ", không gắn tên riêng của xã.
  - Tên xã chỉ hiện sau khi đăng nhập, lấy từ cấu hình của xã.
  - Không dùng biểu tượng lấp lánh; trợ lý dùng `i-chat` và nhãn "Trợ lý".
- **Phiên bản tài nguyên:** đổi `?v=` trong `parts/header.jspf` thành `2026112801` khi CSS hay JS thay đổi.
- **Chỗ đặt mã:**
  - Quy tắc nghiệp vụ nằm trong `WorkspaceService`.
  - Dựng dữ liệu cho giao diện nằm trong `model/`.
  - Servlet chỉ gắn thuộc tính và chuyển trang.
- **Đưa lên VPS:** chỉ khi chủ dự án đồng ý trong cuộc trò chuyện. Mật khẩu nhóm chỉ nằm trong `.runtime/vps`, không in ra, không commit.
- **Git:** làm trên nhánh `dot-0-khung-chung` tách từ `design-template`. Mỗi task một commit, cuối commit có dòng `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`.

## Review Focus

1. **Người không có quyền** (cán bộ thường, quản trị nền tảng) không thấy mục mình không vào được, và mục không bị trống lỗi. Test `navHidesItemsByRole` ở Task 2.
2. **Trang lỗi 403, 404, 503 và trang khi chưa đăng nhập** vẫn hiện đúng, không dựng menu cho người chưa đăng nhập. Smoke ở Task 6 gọi `/cong-viec` khi chưa đăng nhập và một đường dẫn không có.
3. **Tắt JavaScript:** menu vẫn mở được bằng `<details>`, biểu mẫu đăng nhập vẫn gửi được. Task 3 dùng `<details>`, Task 6 kiểm tra bằng ảnh chụp khi tắt JS.
4. **Màn hình hẹp** (điện thoại, dưới 768px): menu thành ngăn kéo, nút mở có `aria-controls`. Ở trang đăng nhập, phần giới thiệu ẩn và trống đồng xoay làm nền. Ảnh chụp ở 390px trong Task 6.
5. **Liên kết kích hoạt** đã dùng, sai, hoặc quá 24 giờ phải ra đúng màn tương ứng, không lộ thông tin tài khoản. Test `activationExpiredIsDistinct` ở Task 4.

---

### Task 1: Phông chữ và CSS khung

**Files:**
- Create:
  - `src/main/webapp/assets/fonts/` (các file `.woff2`)
  - `src/main/webapp/assets/css/fonts.css`
  - `src/main/webapp/assets/css/khung.css`
  - `scripts/Check-Csp.ps1`
- Modify: `src/main/webapp/assets/app.css` (khối `:root` và các `@font-face` ở đầu file)

**Interfaces:**
- Produces:
  - Các biến màu trong `khung.css`: `:root` chép nguyên từ `design-template/assets/css/bf.css`, gồm `--lam`, `--men`, `--su`, `--muc`, `--ly`, … và `--serif`, `--sans`.
  - Các class khung: `.menu`, `.nav`, `.grp`, `.gbtn`, `.sub`, `.fly`, `.mfoot`, `.fold`, `.unit`, `.topline`, `.find`, `.tools`, `.ask`, `.me`, `.avatar`, `.sen`, `.c` (số), `.c.hot`.
  - `scripts/Check-Csp.ps1` trả mã thoát 1 khi trong `src/main/webapp` có `style="`, `<style` hay `<script>` có nội dung, hoặc có URL `http` trong CSS.

- [ ] **Step 1: Viết `scripts/Check-Csp.ps1`, chạy trên mã hiện tại**
  - Lệnh: `powershell -File scripts/Check-Csp.ps1`.
  - Mong đợi: hiện tại đã sạch, ra `CSP ok`. Script còn tìm `fonts.googleapis` trong mọi file dưới `src/main/webapp`.
- [ ] **Step 2: Lấy phông chữ**
  - Chủ dự án đã đồng ý tải từ Google Fonts. Tải các file `.woff2` của 3 họ phông nói trên, mỗi phông 3 bộ latin, latin-ext, vietnamese.
  - Ghi nguồn và giấy phép OFL vào `src/main/webapp/assets/fonts/OFL.txt`.
  - `fonts.css` khai báo `@font-face` theo đúng `unicode-range` mà Google cấp. Tên họ phông: `"Merriweather"`, `"Source Sans 3"`, `"Charis SIL"`.
- [ ] **Step 3: Viết `khung.css`**
  - Gồm khối `:root` và các thành phần chung (`.btn`, `.inp`, `.field`, `.panel`, `.chip`) chép từ `bf.css`.
  - Cộng thêm phần menu, thanh trên cùng, dải hoa văn chép từ `board.css`.
  - Mọi bộ chọn của menu và thanh trên cùng phải bắt đầu bằng `.menu` hoặc `.topline`, để không đè lên `.btn`, `.chip`, `.page`, `.tabs`, `.seg`, `.rows`, `.crumbs` của `app.css` cũ.
  - Bỏ các luật trong `bf.css` trùng tên với `app.css` mà không cần cho khung. Có thể kiểm tra bằng `comm` như lúc lập kế hoạch: trùng `.bar .board .btn .btn-sm .chip .crumbs .dl .key .num .page .rows .seg .shell .sr-only .tabs`.
- [ ] **Step 4: Đổi màu và phông của `app.css` cũ theo biến mới**
  - Bỏ các `@font-face` Literata và JetBrains Mono.
  - `--font` thành `var(--sans)`, `--primary` thành `var(--lam)`, `--primary-h` thành `var(--lam-900)`, `--primary-text` thành `var(--lam)`.
  - `--primary-50`, `--primary-100`, `--primary-200` lần lượt thành `var(--lam-mist)`, `var(--lam-soft)`, `var(--lam-soft)`.
  - `--bg` thành `var(--su)`, `--surface` thành `var(--men)`, `--ink` thành `var(--muc)`, `--ink-3` thành `var(--muc-2)`, `--line` thành `var(--rule)`.
  - Tiêu đề `h1` và `h2` dùng `var(--serif)`.
  - Xóa các file phông cũ trong `assets/fonts`.
- [ ] **Step 5: Chạy `Check-Csp.ps1` và `mvnw.cmd -q test`**
  - Mong đợi: `CSP ok`, `BUILD SUCCESS`.
- [ ] **Step 6: Commit**
  - Thông điệp: "Đợt 0: phông tự lưu và CSS khung B+F".

### Task 2: Mô hình menu `model/Nav`

**Files:**
- Create: `src/main/java/vn/ubnd/doan/model/Nav.java`
- Test: `src/test/java/vn/ubnd/doan/model/NavTest.java`

**Interfaces:**
- Produces:
  - `record Nav.Item(String key, String label, String href, String icon, long count, boolean hot)`
  - `record Nav.Group(String key, String label, String icon, List<Item> items, boolean open, long count, boolean hot)`. Một mục đơn lẻ là Group có `items` rỗng và `href` của chính nó lấy qua `Group.href()`. Viết thêm trường `String href` vào Group cho trường hợp này.
  - `static Nav.Menu Nav.build(JsonObject workspace, JsonObject account, String current, boolean canImport, LocalDateTime now)` trả về `record Menu(List<Group> groups, List<Item> foot)`.

Các nhóm và đường dẫn ở Đợt 0. Mục chưa có trang thì chưa hiện, đợt sau mới thêm.

| Nhóm (key) | Mục: key, nhãn, đường dẫn |
|---|---|
| mục đơn `bang` | Tổng quan `/` |
| `ly` Trợ lý, icon `i-chat` | `ai-ask` Hỏi trợ lý `/tro-ly` |
| `viec` Công việc, `i-tasks` | `viec-giao` Việc tôi giao `/cong-viec?pham-vi=assigned`; `duyet` Chờ tôi duyệt `/cho-duyet`; `viec-toi` Việc của tôi `/cong-viec?pham-vi=mine`; `viec-phong` Việc của phòng ban `/cong-viec?pham-vi=all` |
| `vb` Kho văn bản, `i-inbox` | `vb-den` Văn bản đến `/van-ban?huong=in`; `vb-tiep` Tiếp nhận văn bản `/van-ban/tiep-nhan` (chỉ khi `canImport`); `vb-di` Văn bản đi `/van-ban?huong=out` |
| mục đơn `lich` | Lịch công tác `/lich` |
| `dh` Điều hành, `i-chart` | `bao-cao` Báo cáo điều hành `/bao-cao`; `can-bo` Danh bạ và lịch cán bộ `/can-bo`; `uy-quyen` Ủy quyền `/uy-quyen`; `ban-giao` Bàn giao `/ban-giao` |
| chân menu | `thong-bao` Thông báo `/thong-bao`; `cai-dat` Cài đặt `/cai-dat`; `huong-dan` Hướng dẫn `/huong-dan` |

Quản trị nền tảng (`role` là `admin`) chỉ có nhóm `qt`, gồm: Các xã `/quan-tri`, Yêu cầu hỗ trợ `/quan-tri/ho-tro`, Nhật ký `/quan-tri/nhat-ky`.

Cách đếm số trên menu (`now` là giờ nghiệp vụ):
- **`viec-giao`:** việc có `assigner` là người xem, `st` thuộc `todo`, `doing` hoặc `review`.
- **`duyet`:** đúng tập việc mà `TaskBoard` phạm vi `review` đang lọc; luôn `hot` khi lớn hơn 0.
- **`viec-toi`:** việc người xem làm chính, chưa xong; `hot` khi có việc quá hạn, theo `TaskBoard.dueState(...)` bằng `late`.
- **`vb-den`:** văn bản `dir` là `in` mà `seenBy` chưa có người xem.
- **`vb-di`:** văn bản `dir` là `out`, `status` là `Chờ trình duyệt`, `approver` là người xem.
- **`thong-bao`:** thông báo gửi tới người xem chưa đọc.
- **Nhóm đóng** hiện tổng số các mục con, `hot` khi có mục con `hot`. Nhóm chứa mục `current` thì `open` là true.

- [ ] **Step 1: Viết `NavTest`, dùng `seed.json` qua `WorkspaceService.browserDemo` với đồng hồ cố định như `DemoStartupTest`**
  - `navCountsForLeader`: người xem u2.
    - Nhóm `viec`: `viec-giao` bằng số việc `assigner` u2 chưa xong trong seed, `duyet` lớn hơn 0 và `hot`.
    - `vb-den` bằng 5.
    - Chân menu: `thong-bao` bằng số thông báo chưa đọc của u2 trong seed.
    - Assert bằng số tính lại từ seed ngay trong test, không gõ cứng.
  - `navHidesItemsByRole`:
    - u5 (chuyên viên, `canImport` là false) không có `vb-tiep`.
    - ad1 (quản trị) chỉ có nhóm `qt`.
  - `navOpensCurrentGroup`: với `current` là `vb-di`, nhóm `vb` có `open` true, nhóm `viec` có `open` false và `count` bằng tổng các mục con.
- [ ] **Step 2: Chạy test**
  - Lệnh: `mvnw.cmd -q test -Dtest=NavTest`.
  - Mong đợi: lỗi biên dịch vì chưa có `Nav`.
- [ ] **Step 3: Viết `Nav.java`**
  - Đếm bằng `Views.rows(...)` và `TaskBoard`, không đếm lại theo cách khác.
- [ ] **Step 4: Chạy lại test**
  - Mong đợi: 3 test đều qua.
- [ ] **Step 5: Commit**
  - Thông điệp: "Đợt 0: mô hình menu chia nhóm".

### Task 3: Khung trang (header, footer, JS menu)

**Files:**
- Modify:
  - `src/main/java/vn/ubnd/doan/controller/WorkspaceServlet.java`: chỗ gắn thuộc tính chung, khoảng dòng 55 đến 90, thêm `menu` và `tenant`.
  - `src/main/webapp/WEB-INF/views/parts/header.jspf`, `parts/footer.jspf`, `parts/icons.jspf`.
  - `src/main/webapp/assets/app.js`.
- Create: `src/main/webapp/WEB-INF/views/parts/sen.jspf` (khối SVG dải hoa văn, chép từ `gen.py sen()` trong `design-template/_nguon`).

**Interfaces:**
- Consumes: `Nav.build(...)` từ Task 2.
- Produces:
  - Thuộc tính request `menu` (kiểu `Nav.Menu`) và `tenant`, là `Map` gồm `name` (ví dụ "UBND xã Nam Đàn"), `province` ("Nghệ An").
  - `tenant` lấy theo `tenantId` của tài khoản. Tài khoản cũ chưa có thì mặc định `nd`. Bảng tên xã đặt trong `Views.TENANTS`.

Markup khung theo `design-template/pages/bf-board.html`:
- `nav.menu` gồm:
  - `a.unit`: quốc huy và tên xã;
  - `ul.nav`: mỗi nhóm là `<li class="grp"><details [open]><summary class="gbtn">…</summary><ul class="sub">…</ul></details></li>`;
  - `ul.nav.mfoot` ở chân;
  - nút `button.fold` "Thu gọn menu".
- `header.topline` gồm:
  - `form.find`, gửi tới `/tim-kiem` như cũ;
  - `a.ask` "Hỏi trợ lý" tới `/tro-ly`;
  - chuông kèm số;
  - `span.me` gồm tên và chức vụ;
  - `a.avatar` tới `/ho-so`;
  - nút Đăng xuất (form POST `/dang-xuat` như cũ).
- Sau `header.topline` là `sen.jspf`.

- [ ] **Step 1: Thêm biểu tượng vào `icons.jspf`**
  - Thêm các biểu tượng có trong `design-template/_nguon/gen.py` (biến `extra`) mà file chưa có: `i-chev-up`, `i-chev-down`, `i-sliders`, `i-info`, `i-x-circle`, `i-ok-circle`, `i-filter`, `i-sort`, `i-panel`, `i-lock`, `i-external`, `i-upload`, `i-phone`, `i-mail`, `i-shield`, `i-sync`.
- [ ] **Step 2: Viết lại `header.jspf` và `footer.jspf` theo markup trên**
  - Giữ: `a.skip`, `main#noi-dung.page`, nhánh trang chưa đăng nhập không dựng menu.
  - Thay link CSS thành `assets/css/fonts.css`, `assets/css/khung.css`, `assets/app.css`, tất cả `?v=2026112801`.
  - Thẻ `<title>` có dạng "<trang>, Hệ thống quản lý công vụ".
- [ ] **Step 3: Sửa `app.js`**
  - Nút `.fold` bật class `mini` trên `#shell` và lưu vào `localStorage` khóa `menuMini`.
  - Khi menu đang `mini`, bấm vào `summary` của nhóm thì mở `.fly` thay cho mở sổ xuống. Bấm ra ngoài hoặc nhấn Esc thì đóng.
  - Nhớ nhóm nào đang mở trong `localStorage` khóa `menuOpen`.
  - Giữ nguyên ngăn kéo trên điện thoại (`data-toggle-sidebar`).
- [ ] **Step 4: Gắn `menu` và `tenant` trong `WorkspaceServlet`**
  - `current` lấy theo trang. Thêm map `section` sang key menu: `home` → `bang`, `tasks` theo `pham-vi` → `viec-giao`, `viec-toi` hoặc `viec-phong`, `approvals` → `duyet`, `docs` theo `huong` → `vb-den` hoặc `vb-di`, `calendar` → `lich`, `report` → `bao-cao`, `staff` → `can-bo`, `access` → `uy-quyen`, `handover` → `ban-giao`, `notifs` → `thong-bao`, `settings` → `cai-dat`, `guide` → `huong-dan`, `assistant` → `ai-ask`, các trang quản trị → key tương ứng trong nhóm `qt`.
- [ ] **Step 5: Chạy thử**
  - Lệnh: `mvnw.cmd -q test`, rồi `powershell -File scripts/Start-Doan.ps1`.
  - Mở `http://127.0.0.1:8080/`, đăng nhập bằng `lan.ttm@namdan.example`.
  - Chụp ảnh trang `/`, `/cong-viec`, `/van-ban?huong=out`.
  - Mong đợi:
    - menu giống `design-template/pages/bf-nav.html` (khung mở rộng), số đúng;
    - Kho văn bản mở khi đang ở Văn bản đi;
    - không có lỗi CSP trong console.
- [ ] **Step 6: Commit**
  - Thông điệp: "Đợt 0: khung trang mới cho mọi trang".

### Task 4: Đăng nhập, quay lại, sai email, liên kết quá hạn

**Files:**
- Modify:
  - `src/main/webapp/WEB-INF/views/login.jsp`, `activate.jsp`;
  - `src/main/java/vn/ubnd/doan/controller/AuthServlet.java`;
  - `src/main/java/vn/ubnd/doan/service/WorkspaceService.java` (hàm `activate`, khoảng dòng 270).
- Create: `src/main/webapp/assets/css/dang-nhap.css`
- Test: `src/test/java/vn/ubnd/doan/service/ActivationTest.java`

**Interfaces:**
- Produces:
  - Mã lỗi `ACTIVATION_EXPIRED` (HTTP 410) khi liên kết còn nguyên và chưa dùng nhưng `expires` đã qua. Các trường hợp khác giữ mã `INVALID_ACTIVATION`.
  - Cookie `da_vao=1` (Path=/, HttpOnly, SameSite=Lax, Max-Age 1 năm, Secure khi chạy HTTPS) đặt khi đăng nhập thành công.

Markup và chữ lấy theo `design-template/pages/bf-login.html`:
- Bố cục hai cột 58/42.
- Trống đồng màu gốc tràn ra ngoài, xoay một vòng mỗi 240 giây. Dùng `assets/img/trong-dong.png` (trống đồng màu gốc) thay file cũ.
- Quốc huy, tiêu đề "Đăng nhập", phần liên hệ hỗ trợ: Nguyễn Nam Khánh, Zalo 0369 769 365, email đã có sẵn trong bản mẫu.
- Màn quay lại có tiêu đề "Chào mừng quay trở lại".
- Màn sai email có `aria-invalid="true"` và dòng "Email chưa đúng dạng, cần đủ tên miền, ví dụ lan.ttm@namdan.gov.vn."
- Màn liên kết quá hạn theo `bf-expired.html`.
- Bước mã OTP (khi chạy trên máy cá nhân) và hộp "Tài khoản kiểm thử trên máy này" giữ nguyên nội dung, chỉ đổi kiểu cho hợp khung mới.

- [ ] **Step 1: Viết `ActivationTest`**
  - `activationExpiredIsDistinct`: tạo lời mời, chỉnh `expires` về quá khứ, gọi `activate`, mong đợi `ApiError` có `code()` bằng `ACTIVATION_EXPIRED` và `status()` bằng 410.
  - Một token không có thật vẫn ra `INVALID_ACTIVATION`.
  - Nếu `ApiError` chưa có `code()` thì đọc theo cách các test hiện có đang làm.
- [ ] **Step 2: Chạy test**
  - Lệnh: `mvnw.cmd -q test -Dtest=ActivationTest`.
  - Mong đợi: lỗi, vì hiện chỉ có một mã chung.
- [ ] **Step 3: Tách điều kiện trong `activate`**
  - Liên kết đã quá hạn (còn nguyên, chưa dùng, người được mời còn ở trạng thái `invited`) thì ném `ApiError(410, "ACTIVATION_EXPIRED", "Liên kết kích hoạt đã quá 24 giờ.")`.
- [ ] **Step 4: Chạy lại test**
  - Mong đợi: qua.
- [ ] **Step 5: Sửa `AuthServlet`**
  - `showLogin` đặt thuộc tính `returning` bằng true khi có cookie `da_vao`.
  - Lỗi đăng nhập do email sai dạng (không có `@`, hoặc phần sau `@` không có dấu chấm) đặt thuộc tính `emailInvalid` bằng true kèm câu thông báo trên, và không gọi `service.login`.
  - `/kich-hoat` gặp `ACTIVATION_EXPIRED` thì hiện màn quá hạn, đặt thuộc tính `expired` bằng true.
  - Đăng nhập thành công thì đặt cookie `da_vao`.
- [ ] **Step 6: Viết lại `login.jsp`, `activate.jsp` và `dang-nhap.css`**
  - Chép từ bản mẫu, đưa toàn bộ CSS trong `<style>` của bản mẫu vào `dang-nhap.css`.
  - `header.jspf` nạp `dang-nhap.css` khi `empty account`.
- [ ] **Step 7: Chạy `Check-Csp.ps1` và `mvnw.cmd -q test`, rồi chụp ảnh 4 màn ở 1440px và 390px**
  - Bốn màn: đăng nhập lần đầu, quay lại, sai email, liên kết quá hạn.
  - So bố cục với 4 file mẫu tương ứng.
- [ ] **Step 8: Commit**
  - Thông điệp: "Đợt 0: bốn màn đăng nhập theo bản mẫu".

### Task 5: Nạp lại dữ liệu mẫu khi đưa lên VPS

**Files:**
- Modify:
  - `scripts/Deploy-Doan.ps1`: thêm tham số `[switch]$ResetData`, truyền `RESET_DATA=1` khi có.
  - `deploy/install-vps.sh`: khi `RESET_DATA=1` và có `$DATA/state.json`, sau khi dừng dịch vụ thì đổi tên thành `$DATA/state.$(date +%Y%m%d-%H%M%S).bak.json`.
  - `docs/huong-dan-vps.md`: thêm mục "Nạp lại dữ liệu mẫu".

- [ ] **Step 1: Sửa hai script**
  - Đổi tên file chỉ xảy ra sau bước dừng Tomcat và trước bước khởi động lại trong `install-vps.sh`.
  - In ra đường dẫn file sao lưu.
- [ ] **Step 2: Kiểm tra cú pháp**
  - Lệnh: `bash -n deploy/install-vps.sh` và `powershell -NoProfile -Command "& { $null = [System.Management.Automation.Language.Parser]::ParseFile('scripts/Deploy-Doan.ps1',[ref]$null,[ref]$e); $e.Count }"`.
  - Mong đợi: không lỗi, và số lỗi in ra là `0`.
- [ ] **Step 3: Commit**
  - Thông điệp: "Đợt 0: tùy chọn nạp lại dữ liệu mẫu khi triển khai".

### Task 6: Kiểm tra toàn đợt, rồi hỏi trước khi đưa lên VPS

**Files:**
- Modify: `scripts/Smoke-Doan.ps1`, chỉ khi phần đọc mã OTP hay tiêu đề trang cần đổi theo markup mới.

- [ ] **Step 1: Chạy kiểm tra trên máy**
  - Lệnh: `mvnw.cmd -q test`, `powershell -File scripts/Check-Csp.ps1`, Tomcat chạy bằng `scripts/Start-Doan.ps1`, rồi `powershell -File scripts/Smoke-Doan.ps1 -BaseUrl http://127.0.0.1:8080`.
  - Mong đợi: tất cả qua.
  - Smoke có gọi `/cong-viec` khi chưa đăng nhập (ra 303) và một đường dẫn không có (ra 404, trang lỗi không có menu).
- [ ] **Step 2: Chụp ảnh**
  - Chụp mọi trang có trong menu với 3 người xem: u2 (lãnh đạo), u5 (chuyên viên), ad1 (quản trị). Thêm ảnh `/` ở 390px, và ảnh `/` khi tắt JavaScript (Chrome `--blink-settings=scriptEnabled=false`).
  - Mong đợi:
    - không có trang nào vỡ khung;
    - ở 390px, menu là ngăn kéo;
    - khi tắt JS, nhóm menu vẫn mở được.
- [ ] **Step 3: Hỏi chủ dự án**
  - Gửi ảnh chụp, xin đồng ý đưa lên VPS.
  - Nhắc báo nhóm rằng dữ liệu thử sẽ về như mẫu.
- [ ] **Step 4: Đưa lên VPS khi chủ dự án đồng ý**
  - Lệnh: `powershell -File scripts/Deploy-Doan.ps1 -ResetData`, kèm các tham số như `docs/huong-dan-vps.md` ghi.
  - Sau đó kiểm tra `https://phanmemcongvu.com/api/health` và `/dang-nhap` đều trả 200. Không chạy Smoke trên VPS, vì Smoke cần mã OTP chỉ có ở máy cá nhân.
  - Nhờ chủ dự án đăng nhập thử bằng tài khoản của mình. Không dùng mật khẩu của nhóm.
  - Ghi lại tên file sao lưu dữ liệu cũ.
