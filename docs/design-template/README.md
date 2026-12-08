# Hệ thống quản lý công vụ: bộ giao diện mẫu

Thư mục này là bản xuất của canvas thiết kế (phiên bản 14, ngày 28/11/2026). Dùng nó làm khuôn khi dựng giao diện thật, bằng JSP hiện tại hay bằng ứng dụng sau này.

Mỗi màn là một file HTML tĩnh, mở thẳng bằng trình duyệt, không cần máy chủ. Nên bắt đầu từ `index.html`, trang này có mục lục mọi màn.

## Cấu trúc

```
design-template/
  index.html          mục lục, xếp theo các hàng trên canvas
  pages/              40 màn, mỗi màn một file
  assets/css/         CSS dùng chung
  assets/img/         quốc huy, trống đồng
  _nguon/             bộ nguồn đã dựng ra canvas và thư mục này (xem _nguon/README.md)
```

| File CSS | Dùng cho |
|---|---|
| `bf.css` | Biến màu, chữ, bo góc và các thành phần chung: nút, ô nhập, bảng, thẻ trạng thái. Trang nào cũng nạp. |
| `board.css` | Khung ứng dụng: menu trái chia nhóm, thanh trên cùng, dải hoa văn, thanh mục Cài đặt, các khối của Tổng quan. |
| `std.css` | Tiêu chuẩn danh sách: tìm, lọc, sắp xếp, phân trang. |
| `ai.css` | Mọi thứ trợ lý làm ra: nhãn Trợ lý, nguồn, bản nháp, ô "Cần kiểm tra". |
| `out.css` | Văn bản đi: chặng xử lý, giấy văn bản có phần thể thức khóa. |
| `dash.css` | Biểu đồ và khối số liệu của trang Tổng quan. |
| `admin.css` | Khu quản trị của bộ phận phần mềm. |

Mỗi trang chỉ nạp những file cần dùng. CSS riêng của từng màn nằm trong thẻ `<style>` của chính màn đó.

Ở các màn có khung ứng dụng, `board.css` được nạp sau CSS riêng của màn. Giữ đúng thứ tự này thì màn mới hiện giống canvas.

## Màu và chữ

Các biến nằm trong `:root` của `bf.css`. Khi viết màn mới chỉ dùng biến, không viết mã màu trực tiếp.

| Biến | Dùng cho |
|---|---|
| `--lam`, `--lam-900`, `--lam-2`, `--lam-soft`, `--lam-mist` | Màu chính: menu, nút chính, liên kết, mục đang chọn |
| `--men`, `--su`, `--rule` | Nền thẻ, nền trang, đường kẻ |
| `--muc`, `--muc-2` | Chữ chính, chữ phụ |
| `--sat`, `--sat-soft` | Quá hạn, lỗi, trùng giờ |
| `--viec`, `--viec-dot`, `--viec-soft` | Công việc, chờ xử lý, ô cần kiểm tra |
| `--lich`, `--lich-dot`, `--lich-soft` | Lịch |
| `--xong`, `--xong-soft` | Đã xong, đạt |
| `--ly`, `--ly-soft`, `--ly-mist`, `--ly-line` | Màu đồng: chỉ dùng cho nội dung trợ lý soạn hoặc gợi ý |
| `--serif`, `--sans` | Merriweather cho tiêu đề, Source Sans 3 cho chữ thường |
| `--r-1`, `--r-2` | Bo góc 6px và 12px |

Khoảng cách theo bội số của 4px.

## Quy ước đã chốt

**Trợ lý**
- Trợ lý chỉ soạn nháp và gợi ý, luôn kèm nguồn, mang nhãn "Trợ lý" và màu đồng.
- Không dùng biểu tượng lấp lánh.

**Chữ**
- Viết hoa đầu câu, không gạch ngang trong câu.
- Không có chữ in hoa nhỏ phía trên tiêu đề.
- Số ký hiệu văn bản (ví dụ 214/BC-UBND) đặt trong thẻ `<abbr>`.

**Người xem**
- Thanh trên cùng và số trên menu luôn của đúng người đang xem.
- Người xem mặc định là Trần Thị Mai Lan, Phó Chủ tịch, phụ trách Văn hóa và Xã hội.

**Phân quyền**
- Không ai cấp được quyền mình không có. Ô quyền bị khóa có biểu tượng khóa và `aria-disabled="true"`.

**Văn bản**
- Văn bản đến: kéo từ iOffice hoặc nạp file, phải qua đủ 5 bước kiểm tra rồi mới vào kho.
- Văn bản đi: soạn từ kết quả việc đã duyệt hoặc soạn tự do. Phần thể thức bị khóa. Ký số và cấp số làm trên iOffice.

## Lưu ý khi dựng thật

- Các trang đang nạp phông chữ từ Google Fonts. Ứng dụng JSP có chính sách bảo mật nội dung (CSP) chặn nguồn ngoài, nên khi dựng thật cần tự lưu Merriweather, Source Sans 3 và Charis SIL (giấy phép OFL) trên máy chủ của mình.
- Biểu tượng là một khối SVG đặt ngay trong mỗi trang. Tên biểu tượng dạng `#i-...` khớp với `WEB-INF/views/parts/icons.jspf` của dự án Java, có thêm vài biểu tượng mới: `i-lock`, `i-external`, `i-upload`, `i-phone`, `i-mail`, `i-shield`, `i-sync`.
- Các nút, ô nhập và liên kết chỉ để xem, chưa gắn hành vi.
- Số liệu lấy từ `src/main/resources/demo/seed.json`, thời điểm 29/10/2026 08:15. Những chỗ tự đặt thêm ngoài dữ liệu mẫu được ghi trong `docs/superpowers/specs`.

## Danh sách màn

### Tổng quan, menu trái và cách sắp xếp trang

| File | Màn | Người xem |
|---|---|---|
| `pages/bf-board.html` | Tổng quan (mọi phân hệ) | không có khung ứng dụng |
| `pages/bf-board-edit.html` | Sắp xếp trang Tổng quan: kéo, ẩn, hiện lại | Trần Thị Mai Lan |
| `pages/bf-nav.html` | Menu trái chia nhóm: mở rộng và thu gọn | không có khung ứng dụng |

### Tiêu chuẩn chung cho toàn hệ thống

| File | Màn | Người xem |
|---|---|---|
| `pages/std-list.html` | Tiêu chuẩn danh sách: tìm, lọc, sắp xếp, phân trang | không có khung ứng dụng |
| `pages/std-popup.html` | Tiêu chuẩn thông báo bật lên | không có khung ứng dụng |
| `pages/std-ai.html` | Tiêu chuẩn Trợ lý: nhãn, nguồn, bản nháp, việc ở từng phân hệ | không có khung ứng dụng |

### Trợ lý ở mọi phân hệ

| File | Màn | Người xem |
|---|---|---|
| `pages/bf-ai-brief.html` | Bản tin hôm nay: mỗi mục một dòng | Trần Thị Mai Lan |
| `pages/bf-ai-ask.html` | Hỏi trợ lý: trang riêng | Trần Thị Mai Lan |
| `pages/bf-ai-doc.html` | Văn bản đến: trợ lý tóm tắt, rút việc, gợi ý người xử lý | Trần Thị Mai Lan |
| `pages/bf-ai-assign.html` | Giao việc: trợ lý điền phiếu và gợi ý người làm | Trần Thị Mai Lan |
| `pages/bf-ai-digest.html` | Tổng hợp tuần: nhiệm vụ và văn bản | Trần Thị Mai Lan |

### Các phân hệ, cùng khung menu trái

| File | Màn | Người xem |
|---|---|---|
| `pages/bf-tasks.html` | Công việc theo phạm vi của từng người | Trần Thị Mai Lan |
| `pages/bf-notifs.html` | Thông báo (theo tiêu chuẩn danh sách) | Trần Thị Mai Lan |
| `pages/bf-task.html` | Chi tiết và duyệt | Trần Thị Mai Lan |
| `pages/bf-docs.html` | Văn bản đến | Trần Thị Mai Lan |

### Kho văn bản và iOffice: kéo về, trợ lý đọc, kiểm tra rồi mới vào kho

| File | Màn | Người xem |
|---|---|---|
| `pages/bf-ext.html` | Extension kéo văn bản từ iOffice | không có khung ứng dụng |
| `pages/bf-docs-inbox.html` | Hàng chờ Mới kéo về và nạp file | Trần Thị Mai Lan |
| `pages/bf-docs-upload.html` | Phiếu đưa vào kho do trợ lý điền | Trần Thị Mai Lan |

### Văn bản đi: soạn từ kết quả việc và mẫu, duyệt nội dung, ký số trên iOffice

| File | Màn | Người xem |
|---|---|---|
| `pages/bf-out-list.html` | Văn bản đi theo chặng và sổ văn bản đi | Trần Thị Mai Lan |
| `pages/bf-out-start.html` | Soạn mới: chọn mẫu, lấy từ kết quả | Phạm Thị Thu Hà |
| `pages/bf-out-compose.html` | Soạn văn bản đi: thể thức khóa, đoạn có nguồn | Phạm Thị Thu Hà |
| `pages/bf-out-review.html` | Duyệt nội dung: chỉ đọc phần mới | Trần Thị Mai Lan |
| `pages/bf-out-ioffice.html` | Đẩy sang iOffice và kéo bản phát hành về | không có khung ứng dụng |
| `pages/bf-out-templates.html` | Mẫu văn bản của xã | Ngô Thị Thanh Tâm |

### Phân quyền và cán bộ

| File | Màn | Người xem |
|---|---|---|
| `pages/bf-perm.html` | Phân quyền: trưởng phòng chia quyền cho chuyên viên | Lê Quang Huy |
| `pages/bf-invite.html` | Mời cán bộ vào phòng | Lê Quang Huy |
| `pages/bf-staff.html` | Danh bạ và lịch cán bộ: người xem thường | Đặng Thị Ngọc Anh |
| `pages/bf-staff-lead.html` | Danh bạ và lịch cán bộ: người quản lý phòng | Lê Quang Huy |

### Lịch công tác

| File | Màn | Người xem |
|---|---|---|
| `pages/bf-cal.html` | Lịch công tác tuần, chọn ngày xem | Trần Thị Mai Lan |
| `pages/bf-cal-show.html` | Trang Hiển thị lịch riêng | không có khung ứng dụng |

### Cài đặt cá nhân

| File | Màn | Người xem |
|---|---|---|
| `pages/bf-settings.html` | Hồ sơ | Trần Thị Mai Lan |
| `pages/bf-set-security.html` | Đăng nhập và bảo mật | Trần Thị Mai Lan |
| `pages/bf-set-notify.html` | Thông báo: trong hệ thống, email, Zalo OA, điện thoại | Trần Thị Mai Lan |
| `pages/bf-set-display.html` | Hiển thị: kiểu chữ, cỡ chữ | Trần Thị Mai Lan |

### Đăng nhập và kích hoạt

| File | Màn | Người xem |
|---|---|---|
| `pages/bf-login.html` | Đăng nhập lần đầu | không có khung ứng dụng |
| `pages/bf-login-back.html` | Đăng nhập khi quay lại: Chào mừng quay trở lại | không có khung ứng dụng |
| `pages/bf-expired.html` | Liên kết kích hoạt quá 24 giờ | không có khung ứng dụng |
| `pages/bf-login-err.html` | Đăng nhập khi nhập sai email | không có khung ứng dụng |

### Khu quản trị: phân vùng theo xã, phường

| File | Màn | Người xem |
|---|---|---|
| `pages/ad-units.html` | Tất cả xã | không có khung ứng dụng |
| `pages/ad-accounts.html` | Tài khoản cán bộ của một xã: chỉ phần kỹ thuật | không có khung ứng dụng |
