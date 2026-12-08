# Thiết kế: Trang công khai, Chính sách & Minh bạch và cấu hình gỡ cảnh báo Google Safe Browsing

- **Ngày:** 2026-12-07
- **Tên miền mục tiêu:** `phanmemcongvu.com`
- **Phương án đã chọn:** Phương án 1 (`PublicServlet` riêng + trang chủ `/` tự phân nhánh theo trạng thái đăng nhập)

## 1. Bối cảnh và mục tiêu

Tên miền `phanmemcongvu.com` bị Google Safe Browsing gắn cờ cảnh báo đỏ do kết hợp ba nguyên nhân trong mã nguồn hiện tại:
1. Truy cập gốc `/` chưa đăng nhập bị chuyển hướng `303` thẳng vào form đăng nhập `/dang-nhap`.
2. Trang đăng nhập, trang kích hoạt và menu sử dụng ảnh Quốc huy Việt Nam (`quoc-huy-160.png`), họa tiết trống đồng và câu chữ mang sắc thái cổng chính quyền (`Dành cho chính quyền xã, phường`, `Email công vụ`, ví dụ `lan.ttm@namdan.gov.vn`) trên tên miền `.com`.
3. Chưa có trang giới thiệu công khai, trang Chính sách & Minh bạch, tệp `robots.txt` và thẻ metadata mô tả rõ đây là phần mềm độc lập của một nhóm startup nhỏ.

Mục tiêu:
- Hiển thị trang giới thiệu công khai minh bạch (HTTP `200`) ngay tại `/` cho khách và Googlebot; giữ nguyên trải nghiệm vào thẳng Tổng quan cho người đã đăng nhập.
- Bổ sung trang **Chính sách & Minh bạch** (`/chinh-sach`) có nút truy cập nổi bật từ trang chủ, thanh điều hướng, chân trang và trang đăng nhập.
- Bỏ hoàn toàn Quốc huy và không dùng logo thay thế trên toàn bộ ứng dụng.
- Giữ tên sản phẩm **Phần mềm Quản lý công vụ**, định vị **nhóm startup nhỏ** phát triển độc lập định hướng triển khai cho các xã trong tương lai (không ghi là sinh viên), giữ nguyên thông tin liên hệ (Nguyễn Nam Khánh · Zalo `0369 769 365` · Email `nguyennamkhanh2795@gmail.com`).
- Giữ nguyên 100% chính sách CSP (`default-src 'self'`), toàn bộ nghiệp vụ sau đăng nhập và các bài kiểm thử hiện có.

## 2. Kiến trúc định tuyến và bảo mật

### 2.1. Thành phần mới
- `vn.ubnd.doan.filter.PublicRoutes`: lớp tiện ích thuần hàm phân loại đường dẫn (`isStaticAsset`, `isPublicContent`, `isAuthOrHealth`, `isRoot`) và trả về giá trị `Cache-Control` tương ứng.
- `vn.ubnd.doan.controller.PublicServlet`: ánh xạ `/gioi-thieu` và `/chinh-sach`, trả về `landing.jsp` và `policy.jsp` với thuộc tính `publicPage=true`, `publicNav`, `pageTitle`, `pageDescription`.
- `src/main/webapp/robots.txt`: cho phép Googlebot/Safe Browsing đọc `/`, `/gioi-thieu`, `/chinh-sach`, `/dang-nhap`; chặn các route nghiệp vụ sau đăng nhập, `/kich-hoat` và `/api/`.

### 2.2. Hành vi của `SessionFilter`
- `/assets/*`: cho qua nguyên trạng.
- `/gioi-thieu`, `/chinh-sach`, `/robots.txt`: cho qua không cần cookie, `Cache-Control: public, max-age=300`, giữ đủ các header bảo mật (`CSP`, `X-Content-Type-Options`, `Referrer-Policy`).
- `/dang-nhap`, `/kich-hoat`, `/api/health`: cho qua với `Cache-Control: no-store`.
- Đường dẫn gốc `/` (`""` hoặc `"/"`):
  - `GET`/`HEAD` có phiên hợp lệ → `Cache-Control: no-store`, `Vary: Cookie`, chuyển tiếp sang `WorkspaceServlet` (Tổng quan hoặc `/quan-tri`).
  - `GET`/`HEAD` chưa đăng nhập (`401`) → `Cache-Control: private, no-cache`, `Vary: Cookie`, `forward` nội bộ sang `/gioi-thieu` (trả `HTTP 200` trực tiếp tại `/`).
- Mọi route nghiệp vụ khác chưa đăng nhập: giữ nguyên chuyển hướng `303` về `/dang-nhap`.

## 3. Giao diện, nhận diện và nội dung công khai

- Xóa tệp `src/main/webapp/assets/img/quoc-huy-160.png` và gỡ mọi thẻ `<img>` Quốc huy khỏi `login.jsp`, `activate.jsp`, `header.jspf`.
- Tạo `src/main/webapp/assets/css/cong-khai.css` dùng lại hệ biến màu và font tự lưu trong `khung.css`/`fonts.css`, không inline CSS/JS.
- Tạo `parts/public-header.jspf`, `parts/public-footer.jspf`, `landing.jsp`, `policy.jsp`:
  - Trình bày rõ tên **Phần mềm Quản lý công vụ**, nguồn gốc **nhóm startup nhỏ**, mục tiêu phát triển để triển khai cho các xã trong tương lai, lý do dùng tên miền `.com`, tuyên bố không giả mạo cơ quan nhà nước `.gov.vn`, cam kết không thu thập CCCD/OTP ngân hàng/tài khoản dịch vụ công quốc gia, chính sách bảo mật và thông tin liên hệ.
  - Có nút rõ ràng dẫn tới `/chinh-sach` ở thanh điều hướng, vùng mở đầu trang chủ, chân trang và trang đăng nhập.
- Cập nhật `login.jsp`, `activate.jsp`, `dang-nhap.css`, `header.jspf`, `error.jsp`, `web.xml`, `Views.java`:
  - Gỡ Quốc huy và họa tiết trống đồng trên màn hình đăng nhập/kích hoạt; thay bằng phần giới thiệu sạch theo phong cách phần mềm độc lập.
  - Thay ví dụ `@namdan.gov.vn` thành `ten@donvi.example`; thay nhãn `Email công vụ` thành `Email đăng nhập`.
  - Bổ sung `<meta name="description">` và thẻ Open Graph cơ bản vào `header.jspf`.

## 4. Kiểm thử và xác minh

1. Unit test Java (`PublicRouteTest`) + toàn bộ bộ test Maven (`scripts/Test-Doan.ps1`).
2. Kiểm tra CSP (`scripts/Check-Csp.ps1`).
3. Đóng gói WAR, khởi chạy Tomcat local tạm thời và chạy `scripts/Smoke-Doan.ps1` (mở rộng kiểm chứng `HTTP 200` cho `/`, `/gioi-thieu`, `/chinh-sach`, `/robots.txt`, xác nhận sạch tham chiếu `quoc-huy-160.png` và `gov.vn` trên trang công khai, đồng thời chạy trọn kịch bản nghiệp vụ 3 vai trò).
