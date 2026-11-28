# Làm nghiệp vụ theo từng đợt, khớp bộ giao diện B+F

Ngày 28/11/2026. Bản thiết kế chung cho phần code. Mỗi đợt sẽ có kế hoạch riêng khi bắt đầu.

## Mục đích

Bộ giao diện mẫu đã được duyệt:
- canvas phiên bản 14: https://claude.ai/artifact/9Y8Cw5JF9NWvLhzKwgZH9w;
- bản xuất: thư mục `design-template/`, gồm 40 màn HTML tĩnh.

Việc bây giờ là biến bộ giao diện đó thành ứng dụng chạy thật trong dự án Java Servlet/JSP này. Ứng dụng được đưa lên `https://phanmemcongvu.com` theo từng đợt để nhóm dùng thử.

Dự án này là bản demo của môn học. Về sau sản phẩm thật chuyển sang Next.js và .NET. Vì vậy nghiệp vụ và các tình huống kiểm thử viết ở đây cũng là tài liệu bàn giao cho bản sau.

## Mục tiêu

- Mọi màn trên canvas đều có trang JSP tương ứng, giống bản mẫu và dùng dữ liệu thật của ứng dụng chứ không cố định như bản mẫu.
- Nghiệp vụ của từng màn chạy được: phân quyền theo phạm vi, kéo văn bản về rồi kiểm tra trước khi vào kho, văn bản đi soạn từ kết quả việc, lịch có vùng chọn ngày, cài đặt cá nhân, trợ lý ở mọi phân hệ, nhiều xã.
- Sau mỗi đợt, ứng dụng đều chạy được, có test, và đã đưa lên VPS khi chủ dự án đồng ý.

## Không làm

- Không gọi dịch vụ AI, không kết nối iOffice thật, không gửi Zalo OA thật. Ba phần này **giả lập** (chủ dự án chốt ngày 28/11):
  - **Trợ lý:** trả lời bằng luật viết sẵn, chạy trên dữ liệu người dùng được xem. Giao diện vẫn có nhãn "Trợ lý" và luôn ghi nguồn.
  - **iOffice:** một trang iOffice giả nằm ngay trong ứng dụng, cùng một extension trình duyệt đọc trang giả đó, và một nút giả lập kéo về để dùng khi chưa cài extension.
  - **Zalo OA:** chỉ có giao diện liên kết và bảng chọn kênh, không gửi tin.
- Không ký số, không cấp số văn bản đi trong hệ thống. Hai việc này làm trên iOffice, ở đây cũng giả lập.
- Không chuyển sang Next.js hay .NET.

## Làm thật

- **Thông báo trên điện thoại:**
  - Web thêm được ra màn hình chính (có `manifest.webmanifest` và service worker).
  - Gửi thông báo đẩy theo chuẩn Web Push, ký bằng khóa VAPID do máy chủ tự tạo. Không qua dịch vụ trung gian nào ngoài máy chủ đẩy của trình duyệt.
  - iPhone cần iOS 16.4 trở lên và web đã được thêm ra màn hình chính.
- **Email kích hoạt:**
  - Gửi qua Brevo khi có cấu hình. Chủ dự án sẽ gửi cấu hình sau.
  - Chưa có cấu hình thì thư được ghi vào một hộp thư giả lập mà quản trị xem được. Liên kết kích hoạt dùng được trong 24 giờ.
  - Không ghi chữ "Brevo" ở bất kỳ đâu trên giao diện.

## Điều cấm

Vi phạm một trong các điều sau thì coi như hỏng, dù trang vẫn chạy:

- Trợ lý tự quyết thay người, hoặc đưa ra nội dung không ghi nguồn.
- Người được mời nhận quyền rộng hơn người mời. Cấp dưới thấy khối lượng việc hay lịch riêng của người khác.
- Bộ phận phần mềm đọc dữ liệu nghiệp vụ của xã khi xã chưa đồng ý.
- Kéo văn bản mật về hệ thống.
- Đổi thể thức văn bản ngay trong một văn bản cụ thể (chỉ sửa ở mẫu).
- Một đợt làm hỏng chức năng của đợt trước, hoặc xóa dữ liệu nhóm đang dùng thử trên VPS mà không sao lưu và không báo trước.

## Ràng buộc

- **Công nghệ:** Java 21 (chạy trên Temurin 25), Tomcat 11, Jakarta Servlet 6.1, JSP và JSTL, Gson, JUnit, Maven (`mvnw.cmd`). Không thêm framework giao diện.
- **CSP:** giữ nguyên `default-src 'self'`.
  - Không tải phông chữ hay script từ nguồn ngoài.
  - Không viết `<style>` hay `style=""` ngay trong trang.
  - Không viết script ngay trong trang. CSS và JS nằm trong `assets/`.
  - Phông Merriweather, Source Sans 3, Charis SIL (giấy phép OFL) được lưu trên máy chủ.
  - Mọi chỗ bản mẫu đang dùng `style=""` (vị trí trên lịch, độ rộng thanh tiến độ) đổi sang class, hoặc thuộc tính SVG như cách đang làm.
  - Đổi `?v=` của tài nguyên trong `parts/header.jspf` mỗi khi CSS hoặc JS thay đổi.
- **Chỗ đặt mã:**
  - Quy tắc nghiệp vụ nằm trong `WorkspaceService`.
  - Logic hiển thị nằm trong `model/` (TaskBoard, Dashboard, Agenda, Reports, Views và các lớp mới).
  - Servlet chỉ nhận yêu cầu và chuyển trang.
- **Dữ liệu:**
  - Hiện là một file `state.json`; trên VPS nằm ở `/var/lib/doan/data`, không mất khi đưa bản mới lên.
  - **Trên VPS làm lại từ đầu mỗi đợt** (chủ dự án chốt 28/11). Mỗi lần đưa một đợt mới lên:
    - sao lưu `state.json` đang chạy thành `state.<ngày giờ>.bak.json` cùng thư mục;
    - nạp lại toàn bộ dữ liệu mẫu mới.
    - Tài khoản nhóm vẫn được đồng bộ từ `team-accounts.json` như hiện nay. Không cần viết bước nâng cấp cho dữ liệu cũ.
    - Báo trước cho nhóm rằng dữ liệu thử sẽ về lại như mẫu.
  - Dữ liệu mẫu `src/main/resources/demo/seed.json` được bổ sung để mọi màn có đủ số liệu như bản mẫu. Những chỗ bản mẫu tự đặt thêm được ghi trong `docs/superpowers/specs/2026-11-28-*`.
- **Thời gian:** giữ đồng hồ và quy tắc thời gian của bản demo (hiện có `AuthClockTest`, `UxClockTest`).
- **Kiểm tra mỗi đợt:**
  - test JUnit cho các quy tắc mới;
  - `scripts/Smoke-Doan.ps1` chạy trên Tomcat ở máy;
  - chụp ảnh từng trang mới, so với ảnh của `design-template/pages` cùng tên. Không cần giống từng điểm ảnh vì dữ liệu khác, nhưng bố cục và thành phần phải khớp.
- **Đưa lên VPS:** dùng `scripts/Deploy-Doan.ps1` với khóa `doan_vps_ed25519`. Luôn hỏi chủ dự án trước mỗi lần đưa lên. Mật khẩu nhóm chỉ nằm trong `.runtime/vps`, không in ra, không commit.
- **Git:** mỗi đợt một nhánh, commit theo từng phần. Gộp vào main khi chủ dự án đồng ý.

## Cách làm

Đã cân nhắc ba cách:
- **Thay từng trang:** mỗi đợt làm trọn một nhóm màn cả giao diện lẫn nghiệp vụ. Nhưng trang mới và trang cũ sẽ lẫn nhau qua nhiều đợt.
- **Thay khung trước, rồi làm nghiệp vụ theo hàng của canvas (đã chọn):** từ lần đưa lên đầu tiên, cả ứng dụng đã cùng một kiểu.
- **Làm hết rồi đưa lên một lần:** trái với ý đưa lên theo từng đợt.

## Các đợt

| Đợt | Nội dung | Màn mẫu |
|---|---|---|
| 0. Khung chung | CSS và phông tự lưu, menu chia nhóm (đúng số theo người đăng nhập), thanh trên cùng có nút Hỏi trợ lý, dải hoa văn, đăng nhập mới (lần đầu, quay lại, sai email, liên kết quá 24 giờ). Các trang cũ vào khung mới. | bf-nav, bf-login, bf-login-back, bf-login-err, bf-expired |
| 1. Tổng quan | Tổng quan theo khối, sắp xếp trang (kéo, ẩn, hiện lại, rộng hay hẹp, lưu theo từng người). Trang Thông báo theo tiêu chuẩn danh sách. Thành phần chung: danh sách (tìm, lọc, sắp xếp, phân trang), thông báo bật lên. | bf-board, bf-board-edit, bf-notifs, std-list, std-popup |
| 2. Công việc | Việc chia theo phạm vi (Việc tôi giao, Chờ tôi duyệt, Việc của tôi, Việc của phòng ban), chi tiết và duyệt, nạp kết quả, lưu kết quả đã duyệt để dùng soạn văn bản đi. | bf-tasks, bf-task |
| 3. Phân quyền và cán bộ | Mô hình quyền mới (phân hệ nhân thao tác, phạm vi, mẫu quyền, quyền riêng, không cấp quá quyền mình có, mục Đã hủy 30 ngày, ít nhất 2 người quản lý tài khoản, nhật ký). Mời cán bộ và email kích hoạt thật. Danh bạ hai mức xem. Ủy quyền có thời hạn giữ như cũ. | bf-perm, bf-invite, bf-staff, bf-staff-lead |
| 4. Văn bản đến | Trang iOffice giả và extension, hàng chờ Mới kéo về, nạp file, gộp văn bản trùng, 5 bước kiểm tra trước khi Đưa vào kho, tự cấp số đến. Văn bản đến có trợ lý (giả lập). | bf-docs, bf-ext, bf-docs-inbox, bf-docs-upload, bf-ai-doc |
| 5. Văn bản đi | Chặng xử lý, soạn mới từ mẫu và kết quả việc, soạn trên web (phần thể thức khóa, mở bằng Word), duyệt nội dung, đẩy sang iOffice giả có mã nhận diện, kéo bản phát hành về, mẫu văn bản của xã. | bf-out-* |
| 6. Lịch và cài đặt | Lịch có vùng chọn ngày, trang Hiển thị có thao tác nhanh, cài đặt cá nhân bốn mục, thông báo bốn kênh, thông báo điện thoại thật. | bf-cal, bf-cal-show, bf-settings, bf-set-* |
| 7. Trợ lý | Bản tin hôm nay, Hỏi trợ lý (phạm vi, lịch sử, tạo việc từ câu trả lời), giao việc có gợi ý người làm, tổng hợp tuần. Tiêu chuẩn Trợ lý áp dụng cho mọi trang. | bf-ai-*, std-ai |
| 8. Nhiều xã | Mỗi xã một file `data/xa/<mã>.json` và một file nền tảng. Đăng nhập chung, xã xác định theo email. Khu `/quan-tri` có đăng nhập riêng: phân vùng, tài khoản cán bộ (chỉ phần kỹ thuật), khôi phục quyền quản lý tài khoản theo yêu cầu hỗ trợ, nhật ký kỹ thuật. | ad-units, ad-accounts |

Mỗi đợt đi theo các bước:
1. Viết kế hoạch.
2. Code và test.
3. Chạy thử trên máy, chụp ảnh so với bản mẫu.
4. Hỏi chủ dự án.
5. Đưa lên VPS và kiểm tra trên `phanmemcongvu.com`.
6. Gộp vào main khi chủ dự án đồng ý.

## Người thiết kế tự quyết (sau khi đọc thử)

- **Trang cũ không có trên canvas:**
  - Chờ duyệt (`approvals.jsp`) gộp vào Công việc, Chờ tôi duyệt.
  - Báo cáo (`report.jsp`) là mục Báo cáo điều hành.
  - Ủy quyền (`access.jsp`) và Bàn giao (`handover.jsp`) đưa vào nhóm Điều hành.
  - Tìm kiếm (`search.jsp`) đi theo ô tìm trên thanh trên cùng.
  - Hướng dẫn (`guide.jsp`) là liên kết ở chân menu.
  - Trang quản trị cũ (`admin.jsp`) giữ nguyên cho quản trị nền tảng tới Đợt 8.
  - Không bỏ chức năng nào.
- **Thư viện:** được thêm thư viện không phải giao diện, có ghi phiên bản và lý do trong `pom.xml`. Ví dụ: thư viện Web Push và BouncyCastle cho mã hóa thông báo đẩy. Email gọi Brevo bằng `HttpClient` có sẵn của Java.
- **Mã đăng nhập 6 số:** giữ như hiện nay. Trên VPS không bật bước nhập mã. Trên máy cá nhân thì mã hiện ngay trên màn hình. Chỉ email kích hoạt là gửi thật.
- **Extension:** dùng Manifest V3 cho Chrome và Edge. Ứng dụng có trang tải gói .zip và hướng dẫn cài dạng giải nén. Extension tìm địa chỉ ứng dụng qua một ô cấu hình, mặc định là địa chỉ đang mở trang tải.
- **Nhiều xã:** từ Đợt 0, mọi dịch vụ nhận mã xã từ phiên đăng nhập; hiện chỉ có một xã là `nd`. Đến Đợt 8 chỉ còn phải tách kho lưu và làm khu `/quan-tri`, không phải sửa lại các dịch vụ.

## Để lại cho người làm

- Cách chia lớp trong `model/` và tên các thao tác mới trong `WorkflowServlet`, miễn đúng chỗ đặt mã nêu trên.
- Cách viết JS cho kéo thả, mở bảng nổi, chọn ngày, miễn không dùng thư viện ngoài và chạy được khi tắt JS ở mức cơ bản: biểu mẫu vẫn gửi được.
- Đường dẫn URL tiếng Việt không dấu cho trang mới, theo kiểu đang dùng (`/cong-viec`, `/van-ban`).
