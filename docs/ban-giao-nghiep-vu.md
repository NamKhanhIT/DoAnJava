# Bàn giao nghiệp vụ Java sang Next.js và .NET

Dự án Doan dùng cùng quy tắc nghiệp vụ từ `ApplicationForWorkspaceUBND/backend-java`. Kiến trúc Servlet/JSP dựa vào `DoAn-main`. Màu nền, bảng và trạng thái tham khảo `QuanLyDuAn`.

| Phạm vi | Quy tắc đối chiếu khi chuyển giao |
| --- | --- |
| Quyền và phiên | Giữ phạm vi xã, phòng, vai trò và ủy nhiệm còn hiệu lực. Nghiệm thu ca sai quyền, hết hạn phiên và thiếu CSRF. |
| Văn bản đến | Văn thư ghi sổ và lưu đề xuất mẫu, sau đó người có quyền mới giao việc. Kiểm trùng theo hồ sơ nguồn và thao tác gửi lại. |
| Công việc | Cần người phụ trách chính và hạn khi giao. Checklist xong mới nộp. Người nộp không tự duyệt. Trả bổ sung lưu lý do, mở lại mục được chọn và giữ các lần nộp. |
| Nhắc việc | Theo đồng hồ Việt Nam. Giữ mốc đã phát trong từng khoảng nhắc, số phút từ 15 tới 10.080 và dừng khi hoàn thành hoặc mất quyền xem. |
| Lịch | Giờ kết thúc sau giờ bắt đầu. Quyền chủ trì và phạm vi người dự được kiểm tra, có phản hồi và lịch sử đổi/hủy. |
| Văn bản đi | Người soạn khác người duyệt. Trình, duyệt, trả, ký và phát hành mô phỏng có trạng thái riêng. |
| Báo cáo | Chờ duyệt lấy mốc lần nộp gần nhất, hoàn thành lấy mốc duyệt cuối. Giữ ca đối chiếu nộp trước hạn và duyệt sau hạn khi thống nhất chính sách KPI. |

Bản .NET chính thức mang theo các quy tắc, ca kiểm thử, hướng dẫn và cấu trúc kết quả phân tích văn bản mẫu. Nguồn mẫu, kho demo và tài khoản thử được quản lý trong giai đoạn Java. Hợp đồng tích hợp AI và dữ liệu thật phát triển sau khi có quyền sử dụng và bộ dữ liệu phù hợp theo đặc tả.
