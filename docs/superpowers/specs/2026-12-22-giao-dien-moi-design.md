# Thiết kế: giao diện mới và chức năng "từ chỉ đạo đến kết quả"

Khánh duyệt ngày 22/12/2026. Nhánh `namkhanh/giaodienmoi`, không gộp vào `main`.

## Mục đích

Thay toàn bộ giao diện của Doan theo bản vẽ trên Claude Design và thêm các chức năng đã đề xuất trong [05-de-xuat-toi-uu.md](../../nghien-cuu/05-de-xuat-toi-uu.md) (mục 1 đến 13). Người dùng là cán bộ xã, phường; người đọc mã là nhóm sinh viên, nên mã phải ngắn và dễ hiểu.

## Không làm

AI tách việc, ký số thật, nối trục liên thông, gộp nhánh vào `main`, đổi cách lưu dữ liệu.

## Các cách đã cân nhắc

| Cách | Được | Mất |
|---|---|---|
| **Sửa ngay trên JSP đang có, CSS chung (chọn)** | Giữ nguyên form, quyền, đường dẫn | Phải làm lần lượt từng trang |
| Chép HTML của bản vẽ | Nhanh | Đầy style nội dòng, bị CSP chặn, mã rối |
| Làm bộ trang mới song song | Không đụng trang cũ | Nuôi hai giao diện |

## Quy tắc giao diện

- Phông Radio Canada tự lưu trong `assets/fonts`. Không tải gì từ ngoài. Không có thuộc tính `style`, không script trong trang.
- Màu: nền `#F1F6FC`, thanh bên `#2A5480`, chữ `#16233A` và `#52607A`, đường kẻ `#D9E3EF`, xanh chính `#2468B8` và `#143E6E`, nền xanh nhạt `#DCEBFB`, vàng `#F6CB4B`, mòng két `#138A93`, đỏ `#B3261E`.
- Không dùng màu cam, không dùng xanh lá trong phần mềm. Không thẻ có vạch màu bên trái. Không nút nền đậm. Số báo màu đỏ, chữ trắng. Không dãy bốn thẻ số liệu.
- Mỗi việc chỉ làm ở một nơi: duyệt ở trang Duyệt kết quả, giao ở trang Giao việc.
- Logo "Hành chính số". Tên phần mềm để ở một chỗ (`parts/ten.jspf`) để đổi lại dễ.
- Trang chưa có bản vẽ dùng lại thành phần của trang đã vẽ.
- Điện thoại từ 360px không tràn ngang.

## Quy tắc nghiệp vụ mới

- Kết luận họp hoặc văn bản đến tách thành bảng nháp bằng luật; người có quyền sửa rồi giao một lần. Một dòng sai thì không giao dòng nào. Đã giao thì không giao lại.
- Mỗi việc đúng một phòng và một người phụ trách. Chỉ chủ trì họp được giao, và phải có quyền `assign` ở mọi phòng nhận.
- Văn bản đến chuyển cho đúng một người chủ trì, nhiều người phối hợp, nhiều người để biết. Kết thúc văn bản phải ghi kết quả và mọi việc của văn bản đã hoàn thành.
- "Giao chưa đúng": chỉ người phụ trách, khi việc chưa nộp, có lý do, báo người giao.
- Báo cáo theo tháng, quý hoặc từ ngày đến ngày; tách xong đúng hạn và xong trễ.
- Hạn gợi ý bỏ thứ Bảy, Chủ nhật và ngày nghỉ khai trong cấu hình đơn vị.
- Nhắc trước 3 ngày, 24 giờ, 3 giờ; nhắc văn bản có hạn mà chưa giao.

## Coi là xong khi

Toàn bộ kiểm thử và `Smoke-Doan.ps1`, `Check-Csp.ps1` đạt; mọi trang đã xem ảnh ở 1440px và 390px, không tràn ngang; bảy điều kiện ở mục 3.6 của file 05 đều có kiểm thử.
