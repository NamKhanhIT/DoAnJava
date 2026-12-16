# Kiểm thử nghiệm thu Sprint 1 · Trúc

Môi trường dự kiến là https://phanmemcongvu.com vào ngày 6. Ghi mã phiên bản, thời điểm và người kiểm thử trước khi chạy. Kết quả dưới đây chỉ dành cho VPS.

Chuẩn bị tài khoản thử riêng cho từng vai trò, dữ liệu cùng từ khóa ở ba nhóm, một việc chờ duyệt, thông báo ở cả hai trạng thái và một công chức chưa có thông báo. Dùng dữ liệu giả đã được nhóm cho phép. Chụp lại trạng thái ban đầu để khôi phục sau khi thử. Chạy ca 14–16 theo thứ tự.

| Mã | Vai trò | Bước thực hiện | Kết quả mong đợi | Kết quả VPS | Ảnh hoặc mã lỗi |
|---|---|---|---|---|---|
| 01 | Khách | Mở / và /gioi-thieu trong cửa sổ riêng tư, thử nút Đăng nhập | Thấy trang giới thiệu, trống đồng và liên kết đến /dang-nhap | Chưa chạy | — |
| 02 | Khách | Mở /chinh-sach, chọn mục liên hệ rồi quay lại giới thiệu | Đúng mục, tên Nguyễn Nam Khánh, điện thoại và thư trùng trang giới thiệu | Chưa chạy | — |
| 03 | Khách | Xem hai trang công khai ở chiều rộng 360 px và 1366 px | Không cuộn ngang, địa chỉ thư không bị cắt, các nút bấm được | Chưa chạy | — |
| 04 | Khách | Mở /api/health, xem mã phản hồi và nội dung | HTTP 200, JSON có ok bằng true và service bằng doan | Chưa chạy | — |
| 05 | Khách | Mở lần lượt /ho-so, /thong-bao, /tim-kiem và /cong-viec | Từng trang chuyển về đăng nhập, không hiện dữ liệu nội bộ | Chưa chạy | — |
| 06 | Chủ tịch | Đăng nhập, mở / và nhóm Điều hành | Hiện Tổng quan và Bàn giao, không có nhóm Quản trị nền tảng | Chưa chạy | — |
| 07 | Chủ tịch | Mở /huong-dan, đọc mục Chủ tịch và chọn Giao công việc khi có quyền | Thấy hướng dẫn giao, theo dõi, duyệt và mở được biểu mẫu | Chưa chạy | — |
| 08 | Chủ tịch | Tìm từ khóa chung của việc, công văn và lịch thử đã chuẩn bị | Ba nhóm có đúng tiêu đề, số lượng và liên kết chi tiết | Chưa chạy | — |
| 09 | Chủ tịch | Mở Việc tôi giao rồi chọn một việc đã giao trong bộ thử | Đúng người phụ trách, hạn và trạng thái của việc đã chọn | Chưa chạy | — |
| 10 | Chủ tịch | Mở Chờ tôi duyệt, chọn việc thử và trả bổ sung kèm lý do | Người thực hiện nhận đúng lý do, việc rời hàng chờ duyệt | Chưa chạy | — |
| 11 | Chủ tịch | Dùng tài khoản có quyền mời để tạo lời mời cấp thấp hơn với địa chỉ thử | Đúng tên, thư, hạn dùng và liên kết chỉ đọc. Nút quay lại về đúng danh sách | Chưa chạy | — |
| 12 | Phó Chủ tịch | Đăng nhập, mở Điều hành và trang Bàn giao | Đúng mục hiện hành, chỉ thấy dữ liệu trong phạm vi quản lý | Chưa chạy | — |
| 13 | Phó Chủ tịch | Mở Hướng dẫn, đọc mục Phó Chủ tịch và mở Báo cáo | Có hướng dẫn xử lý theo ủy quyền, xem được báo cáo thuộc phạm vi | Chưa chạy | — |
| 14 | Phó Chủ tịch | Mở Thông báo có cả mục đã đọc và chưa đọc, chuyển giữa hai bộ lọc | Tất cả hiện đủ, Chưa đọc chỉ hiện mục chưa đọc, số đếm khớp | Chưa chạy | — |
| 15 | Phó Chủ tịch | Đánh dấu một mục chưa đọc là đã đọc rồi mở lại bộ lọc Chưa đọc | Số giảm một, mục biến mất khỏi bộ lọc nhưng vẫn còn trong Tất cả | Chưa chạy | — |
| 16 | Phó Chủ tịch | Đánh dấu tất cả đã đọc rồi mở lại Chưa đọc | Số còn 0, có thông báo đã đọc hết, không còn nút đánh dấu tất cả | Chưa chạy | — |
| 17 | Phó Chủ tịch | Mở hồ sơ, đổi điện thoại thử và chuyên môn, lưu rồi tải lại | Giá trị đã lưu đúng, dấu tiếng Việt nguyên vẹn. Khôi phục dữ liệu cũ | Chưa chạy | — |
| 18 | Phó Chủ tịch | Mở biểu mẫu mời trong phạm vi được phép, kiểm tra danh sách chức vụ | Không thể mời người có quyền cao hơn mình | Chưa chạy | — |
| 19 | Công chức | Đăng nhập tài khoản không có ủy quyền, kiểm tra Kho văn bản và Điều hành | Không thấy Tiếp nhận văn bản, Bàn giao hoặc Quản trị nền tảng | Chưa chạy | — |
| 20 | Công chức | Mở /huong-dan, đọc mục Công chức rồi chọn Việc của tôi | Thấy hướng dẫn nộp kết quả và danh sách việc cá nhân | Chưa chạy | — |
| 21 | Công chức | Dùng tài khoản thử chưa có thông báo, mở cả hai bộ lọc | Có lời nhắc danh sách trống, không có thao tác đánh dấu đã đọc | Chưa chạy | — |
| 22 | Công chức | Mở /tim-kiem?q=a rồi tìm chuỗi thử không trùng dữ liệu | Lần đầu nhắc tối thiểu hai ký tự, lần sau báo không có kết quả và gợi ý tìm lại | Chưa chạy | — |
| 23 | Công chức | Tìm từ khóa riêng của lịch và việc thử thuộc tài khoản khác ngoài phạm vi | Không lộ tiêu đề, số lượng hay liên kết tới dữ liệu riêng | Chưa chạy | — |
| 24 | Công chức | Xóa họ tên trong hồ sơ, thử lưu rồi nhập toàn dấu cách và thử lại | Biểu mẫu chặn cả hai lần, tên cũ vẫn còn khi tải lại | Chưa chạy | — |
| 25 | Công chức | Mở /ban-giao khi không có quyền, dùng nút Về tổng quan | Trang lỗi giải thích quyền truy cập, không hiện dữ liệu bàn giao, quay về đúng trang | Chưa chạy | — |

Ghi Đạt hoặc Lỗi cho từng lần chạy. Che thông tin cá nhân, mã xác thực và liên kết kích hoạt trong ảnh. Với mỗi lỗi, ghi bước tái hiện, kết quả thực tế, mức độ, người xử lý và kết quả kiểm tra lại. Xác nhận đóng lỗi nghiêm trọng trước buổi demo ngày 7.

| Mã lỗi | Ca | Thực tế | Mức độ | Người xử lý | Phiên bản kiểm tra lại | Kết quả và ngày đóng |
|---|---|---|---|---|---|---|
