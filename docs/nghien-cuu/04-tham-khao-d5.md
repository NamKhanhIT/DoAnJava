# Tham khảo tính năng phần mềm d5

Ngày khảo sát: 22/12/2026. Địa chỉ: http://d5.ivinh.com/ (website kiểm thử, "Phần mềm quản lý nhiệm vụ nội bộ" cho UBND cấp xã).

## 1. Cách khảo sát và giới hạn

- Nguồn: gói JavaScript công khai mà trang đăng nhập tải về (một file khoảng 2,3 MB, chứa mọi màn hình). Sau đó Khánh đăng nhập và mình xem trực tiếp các màn chính bằng tài khoản quản trị (mục 6). Không tạo, sửa hay xóa dữ liệu nào.
- Công cụ: REA 6.7.0 kiểm kê gói. REA hết bộ nhớ khi phân tích file JavaScript chính (đã thử 1 GB và 4 GB), nên các kết luận dưới đây đến từ việc đọc trực tiếp mã giao diện.
- **Biết chắc:** có màn hình, trường nhập, quyền, thứ tự bước và địa chỉ API trong mã giao diện.
- **Chưa biết:** máy chủ xử lý ra sao, dùng mô hình AI nào, chất lượng tách việc.

## 2. Bản đồ chức năng

| Nhóm | Màn hình | Điểm chính | Quyền |
| --- | --- | --- | --- |
| Tổng quan | Dashboard, Bảng điều khiển tổng hợp | Nhiệm vụ đúng hạn, quá hạn, chưa xong; xu hướng 6 tháng; lịch tuần; thứ hạng và điểm dịch vụ công | |
| Nhiệm vụ | Danh sách, Chi tiết | Số ký hiệu, trích yếu, lãnh đạo phụ trách, phòng chủ trì, cán bộ chủ trì/phối hợp/theo dõi, 3 mốc ngày, tệp | `TASK_VIEW_DETAIL`, `TASK_CREATE`, `TASK_ASSIGN` |
| Nhiệm vụ | Báo cáo tiến độ của chuyên viên | Gộp việc theo nguồn: kết luận cuộc họp, việc cá nhân, việc phân công | `TASK_REPORT_SUBMIT` |
| Nhiệm vụ | Tiến trình công việc | Biểu đồ theo thời gian bắt đầu và kết thúc (kiểu Gantt) | `TASK_VIEW_ALL` |
| Nhiệm vụ | Số liệu theo phòng ban | Tổng việc, quá hạn, số việc theo từng trạng thái, lọc theo phòng và ngày | `TASK_VIEW_ALL` |
| **Kết luận họp** | Loại kết luận, Quản lý kết luận, Nhiệm vụ của kết luận, Theo dõi nhiệm vụ kết luận | Xem mục 3 | `MEETING_MINUTES_VIEW_ALL`, `MEETING_MINUTES_TASK_TRACKING` |
| Văn bản | Dữ liệu từ VNPT iOffice | Kéo văn bản đến và đi theo trang, kéo tệp, chuyển văn bản đến thành nhiệm vụ | `TASK_VIEW_DETAIL` |
| Dịch vụ công | Theo dõi hồ sơ | Gom hồ sơ từ nhiều hệ thống bộ và tỉnh, đánh dấu trễ hạn hoặc sắp đến hạn trong 24 giờ, sửa tay, xuất Excel | `DVC_MONITOR_VIEW` |
| Lịch | Lịch sảnh, tháng cơ quan, tháng các phòng, cá nhân | Nhập dạng bảng, mời thành phần, đính kèm tệp, đồng bộ Google Calendar | `CALENDAR_*` |
| Lịch | Trình chiếu | Lịch sảnh toàn màn hình cho tivi ở trụ sở | `CALENDAR_SANH_VIEW` |
| Quản trị | Người dùng, phòng ban, vai trò, trạng thái công việc, lịch sử hệ thống | Vai trò là tập quyền chọn được | `USER_MANAGE`, `ROLE_MANAGE`, `SYSTEM_LOG_VIEW`... |

Biểu đồ "Kết quả thực hiện nhiệm vụ được giao, Phần B" được ghi ngay trên màn là dữ liệu demo.

## 3. Luồng kết luận cuộc họp thành nhiệm vụ

Đây là phần đáng học nhất, gồm hai lần dùng AI và hai lần người kiểm tra.

```
Tải tệp PDF/DOC/DOCX
  -> AI đọc tên, số văn bản, loại, tóm tắt     (người sửa rồi mới tạo)
  -> AI tách nhiệm vụ, chạy nền theo hàng đợi  (nhiệm vụ ở trạng thái Chờ duyệt)
  -> người sửa, thêm, xóa từng nhiệm vụ
  -> bấm "Chuyển nhiệm vụ": điền người phụ trách, rồi sinh công việc chính thức
```

**Kết luận** gồm: tên (bắt buộc), số văn bản, nội dung tóm tắt, loại kết luận, tệp.

**Loại kết luận** có tên, mô tả và một câu lệnh AI riêng. Có 3 gợi ý sẵn: kết luận họp hành chính, nghị quyết hoặc thông báo kết luận, biên bản họp dự án. Điểm chung của ba câu lệnh: chỉ lấy việc có hành động rõ, ghi đơn vị chủ trì, phối hợp và thời hạn, bỏ phần nhận định và ý chưa chốt.

**Nhiệm vụ nháp** gồm: tiêu đề, nội dung, một hoặc nhiều đơn vị (hoặc "tất cả phòng ban"), mức ưu tiên, ngày bắt đầu, hạn, tiến độ, cờ "AI sinh ra" và độ tin cậy.

| Quy tắc thấy trong mã | Vì sao đáng học |
| --- | --- |
| AI báo "chưa chắc chắn" kèm phần trăm tin cậy | Người dùng biết chỗ nào phải đọc kỹ |
| Nút tách việc chỉ hiện khi có tệp và chưa có nhiệm vụ nào | Tránh tách hai lần, sinh việc trùng |
| Mã việc = số văn bản + số thứ tự 3 chữ số | Nhìn mã là biết việc từ kết luận nào |
| So khớp tên phòng sau khi bỏ dấu và viết thường | AI ghi lệch tên phòng vẫn chọn đúng |
| Khi chuyển, bắt buộc có tên việc, số ký hiệu, phòng chủ trì | Không sinh việc thiếu người chịu trách nhiệm |
| Ngày bắt đầu không sau hạn | Chặn lỗi nhập |

**Trạng thái nhiệm vụ kết luận:** Chờ duyệt, Đã duyệt, Đang xử lý, Hoàn thành, Từ chối, Quá hạn.

**Trao đổi trên từng nhiệm vụ** có 4 loại do đơn vị gửi: báo cáo tiến độ, thắc mắc, cần hỗ trợ, hoàn thành. Người quản lý gửi phản hồi và trả lời đúng một thắc mắc. Tiến độ hiển thị riêng cho từng đơn vị, đơn vị chưa gửi thì ghi "Chưa báo cáo".

## 4. Luồng giao việc và báo cáo hai cấp

1. Nhiệm vụ giao cho phòng, có lãnh đạo phụ trách.
2. Lãnh đạo phòng chia thành các phân công nhỏ cho chuyên viên. Hạn phân công không được sau hạn nhiệm vụ.
3. Chuyên viên báo cáo phần trăm, nội dung, tệp. Lãnh đạo phòng duyệt hoặc từ chối từng báo cáo.
4. Lãnh đạo phòng gửi báo cáo tổng hợp lên cấp trên.
5. Cấp trên xác nhận kết quả kèm đánh giá. Kết quả tách ba loại: hoàn thành trước hạn, đúng hạn, quá hạn.

## 5. Điều nên học và không nên theo

| Nên học | Không nên theo |
| --- | --- |
| Tách nháp, người duyệt, rồi mới sinh việc | Hai bảng nhiệm vụ riêng (việc kết luận và việc chính thức), dễ lệch tiến độ giữa hai nơi |
| Loại kết luận có câu lệnh AI riêng | Nhập phần trăm tiến độ bằng tay, dễ khai cho đẹp. Doan đang có checklist, tính tiến độ từ đó đáng tin hơn |
| Gắn việc với số văn bản gốc | Kéo dữ liệu bằng tài khoản iOffice của người dùng: phụ thuộc hệ thống ngoài và phải giữ mật khẩu của họ |
| Loại trao đổi "Thắc mắc", "Cần hỗ trợ" | Gom hồ sơ dịch vụ công từ nhiều bộ: quá lớn cho đồ án |
| Lịch trình chiếu cho màn hình trụ sở | |

## 6. Xem trực tiếp sau khi đăng nhập

Trang kiểm thử gần như trống: 0 công việc, 0 lịch, 1 kết luận họp có tệp PDF nhưng chưa tách nhiệm vụ. Vì vậy xem được bố cục và form, chưa xem được dữ liệu chạy thật.

| Màn | Thấy gì | Bài học cho Doan |
| --- | --- | --- |
| Kết luận họp | Danh sách một bảng, hai nút riêng: "Thêm dữ liệu" và "Tạo từ file (AI)". Hộp tạo từ file chỉ có một ô chọn tệp | Giữ hai đường: nhập tay và tách tự động |
| Tách nhiệm vụ | Chỉ là một biểu tượng ở cột thao tác, không có chữ. Theo mã, bấm là chạy ngay, không hỏi lại | Doan nên có nút ghi rõ "Tách nhiệm vụ" |
| Form công việc | Chỉ "Tên công việc" có dấu bắt buộc; phòng chủ trì và hạn thì không | Doan đang chặt hơn, nên giữ |
| Trạng thái công việc | 5 mục: đang xử lý, quá hạn, hoàn thành trước hạn, đúng hạn, quá hạn. Không có "chờ duyệt" | Học cách tách ba loại hoàn thành cho báo cáo; giữ bước chờ duyệt của Doan |
| Phòng ban | Ngoài khối UBND còn có Đảng ủy, HĐND, Mặt trận, Công an, Quân sự, Trạm Y tế | Doan nên có danh sách đơn vị phối hợp ngoài UBND |
| Phân quyền | Vai trò chuyên viên cũng có quyền duyệt và xem mọi công việc; vai trò Chủ tịch xã chưa gán quyền nào | Có thể do dữ liệu thử. Doan phân quyền theo phòng và thời hạn, tốt hơn |
| Lịch sảnh | Bảng một tuần: thời gian, nội dung, địa điểm, thành phần; nhập thẳng vào ô như bảng tính, có nút trình chiếu | Nhập nhanh cả tuần trên một màn |
| Lịch tháng các phòng | Thêm cột phân công, thời gian hoàn thành, tài liệu, đánh giá kết quả | Gần giống chương trình công tác tháng của xã |
| VNPT iOffice | Yêu cầu nhập tài khoản và mật khẩu iOffice của người dùng để đồng bộ | Không làm theo |
| Lịch sử hệ thống | Có thời gian, người, hành động, IP, địa chỉ gọi, dữ liệu mới | Doan đã có nhật ký |
| Dashboard | Khi mọi số bằng 0, biểu đồ tròn vẫn vẽ ba phần bằng nhau | Không có dữ liệu thì ghi "Chưa có dữ liệu" |

Không thấy mục thông báo hay nhắc hạn trong menu.

## 7. Còn chưa biết

AI tách việc tốt đến đâu, nhất là với hạn mơ hồ như "trong tháng". Muốn biết phải bấm nút tách trên kết luận có sẵn. Thao tác đó tạo dữ liệu mới và gửi tệp cho AI, nên chưa làm.
