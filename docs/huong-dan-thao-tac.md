# Hướng dẫn thao tác từng chức năng

Mỗi phần có ba ý: chức năng làm được gì, ai dùng được, và bấm theo thứ tự nào. Đọc cả tài liệu rồi làm theo mục 1 là chạy hết một vòng công việc.

Tài khoản mẫu để thử nằm ở [README](../README.md#dữ-liệu-thử-trên-máy-cá-nhân). Nên mở mỗi vai trò trong một cửa sổ riêng.

## 1. Một vòng công việc từ đầu đến cuối

```
Văn thư ghi sổ văn bản đến
        |
        v
Lãnh đạo giao việc từ văn bản
        |
        v
Chuyên viên làm, nộp kết quả
        |
        v
Lãnh đạo duyệt ----> chưa đạt thì trả lại, chuyên viên làm tiếp
        |
        v
Kết thúc văn bản, việc được tính vào báo cáo
```

Thử với tài khoản mẫu:

1. **Văn thư** vào Kho văn bản, bấm Tiếp nhận văn bản, thả một tệp Word vào, xem lại các ô rồi bấm Ghi sổ đến.
2. **Phó Chủ tịch** mở văn bản đó, chọn giao việc, chọn phòng, người phụ trách và hạn.
3. **Chuyên viên** mở Việc của tôi, đánh dấu các đầu việc, kèm tệp rồi nộp kết quả.
4. **Phó Chủ tịch** mở Chờ tôi duyệt, xem kết quả rồi duyệt hoặc trả lại.
5. Quay lại văn bản, ghi kết quả xử lý và bấm kết thúc.
6. Mở Báo cáo, chấm KPI để thấy việc vừa xong.

## 2. Đăng nhập và tài khoản

**Làm được gì:** vào phần mềm bằng mật khẩu và mã 6 số, xem các máy đang đăng nhập, đăng xuất từ xa.

**Ai dùng:** tất cả.

1. Nhập email và mật khẩu.
2. Lần đầu, nhập email bạn đang dùng để nhận mã. Từ lần sau mã tự gửi về email đó.
3. Nhập mã 6 số trong thư. Máy chưa cài gửi thư thì mã hiện ngay trên màn hình.
4. Bấm vào tên mình ở góc phải trên để mở hồ sơ, thông báo, giao diện.
5. Ở Email và bảo mật: đổi email nhận mã, xem danh sách máy đang đăng nhập và đăng xuất từng máy.

## 3. Phòng ban

**Làm được gì:** lập phòng mới, đổi tên, chọn trưởng phòng, chuyển người giữa các phòng, ngừng dùng phòng cũ.

**Ai dùng:** người có quyền Cài đặt đơn vị cho cả xã, thường là Chủ tịch.

1. Ở menu trái, nhóm Điều hành, chọn Phòng ban.
2. Bấm Thêm phòng ban, nhập tên và ký hiệu. Ký hiệu được ghi vào số văn bản đi.
3. Chọn trưởng phòng và những người chuyển về, rồi lưu.
4. Muốn đổi thì bấm Sửa ở phòng đó.
5. Muốn ngừng dùng thì chuyển hết người đi trước. Phòng còn người hoặc còn việc đang mở thì phần mềm không cho ngừng.

Khi chuyển người, việc đang mở của họ đi theo sang phòng mới.

## 4. Cán bộ

**Làm được gì:** xem ai đang rảnh, ai đang họp, mỗi người giữ bao nhiêu việc; mời người mới.

**Ai dùng:** ai cũng xem được. Mời người mới cần quyền Cấp tiếp quyền.

1. Vào Danh bạ, tìm theo tên hoặc phòng.
2. Bấm Mời cán bộ, nhập họ tên, email, phòng.
3. Gửi liên kết kích hoạt cho người đó. Họ mở liên kết và tự đặt mật khẩu.

Tài khoản mới chưa có quyền gì, cần cấp quyền ở mục 5.

## 5. Cấp quyền (Ủy quyền)

**Làm được gì:** cho một người được giao việc, duyệt, tiếp nhận văn bản, v.v. trong một phòng hoặc cả xã, có ngày bắt đầu và kết thúc.

**Ai dùng:** người có quyền Cấp tiếp quyền. Không ai cấp được quyền mình không có.

1. Vào Ủy quyền, bấm Cấp ủy quyền.
2. Chọn người nhận, quyền, phạm vi, thời gian, ghi lý do.
3. Đến ngày kết thúc quyền tự hết. Cần dừng sớm thì bấm Thu hồi và ghi lý do.

Nút nào không hiện nghĩa là tài khoản chưa có quyền đó.

## 6. Văn bản đến

**Làm được gì:** ghi sổ, tự đọc tệp để điền thông tin, chuyển cho người xử lý, giao việc, kết thúc.

**Ai dùng:** ghi sổ cần quyền Tiếp nhận văn bản, thường là văn thư.

1. Bấm Tiếp nhận văn bản, thả tệp Word, PDF hoặc txt vào.
2. Phần mềm điền số, ngày, nơi gửi, trích yếu, hạn. Kiểm tra lại từng ô. Bản quét chỉ có ảnh thì phải tự nhập.
3. Bấm Ghi sổ đến.
4. Mở văn bản, chọn chuyển xử lý: một người chủ trì, thêm người phối hợp và người nhận để biết.
5. Giao việc từ văn bản, hoặc tách nội dung chỉ đạo thành nhiều việc.
6. Khi mọi việc đã xong, ghi kết quả và kết thúc.

## 7. Giao việc

**Làm được gì:** giao một việc cho đúng một người phụ trách, có đầu việc, hạn, tệp kèm.

**Ai dùng:** người có quyền Giao việc.

1. Vào Công việc, bấm Giao việc.
2. Ghi tên việc, kết quả cần nộp, các đầu việc.
3. Chọn phòng, người phụ trách, người phối hợp. Bên cạnh tên có số việc người đó đang giữ.
4. Chọn hạn và mức ưu tiên.
5. Bấm Giao việc, hoặc Lưu nháp để làm sau.

**Nhắc khẩn:** việc quá hạn mà chưa nộp thì người giao thấy nút Nhắc khẩn. Bấm vào, việc được đổi sang mức Khẩn và người làm nhận thông báo ngay. Mỗi giờ nhắc được một lần cho một việc.

## 8. Làm và nộp việc

**Làm được gì:** theo dõi tiến độ, trao đổi, nộp kết quả.

**Ai dùng:** người phụ trách. Người phối hợp đánh dấu được phần của mình.

1. Vào Công việc, chọn Việc của tôi. Việc trễ có hạn màu đỏ.
2. Giao nhầm người thì bấm báo giao chưa đúng và ghi lý do.
3. Đánh dấu từng đầu việc khi làm xong.
4. Kèm tệp, viết vài dòng kết quả rồi nộp. Còn đầu việc chưa đánh dấu thì chưa nộp được.
5. Bị trả lại thì đọc lý do, sửa rồi nộp lần nữa.

## 9. Duyệt kết quả

**Làm được gì:** xác nhận việc hoàn thành hoặc yêu cầu làm lại.

**Ai dùng:** người giao, hoặc người được ủy quyền duyệt. Người làm không tự duyệt việc của mình.

1. Vào Chờ tôi duyệt, chọn một việc ở danh sách bên trái.
2. Xem tệp và các đầu việc ở bên phải.
3. Đạt thì duyệt. Chưa đạt thì đánh dấu đầu việc cần làm lại, ghi lý do rồi trả lại.

## 10. Văn bản đi

**Làm được gì:** soạn trên trang A4 theo mẫu Nghị định 30/2020/NĐ-CP, trình duyệt, cấp số, in hoặc tải Word.

**Ai dùng:** ai cũng soạn được. Duyệt cần quyền Duyệt. Cấp số cần quyền Tiếp nhận văn bản hoặc quyền Duyệt.

1. Bấm Soạn văn bản đi, chọn mẫu.
2. Gõ thẳng trên trang giấy. Xem mục Soát thể thức để biết còn thiếu gì.
3. Bấm Lưu và trình duyệt.
4. Lãnh đạo duyệt nội dung hoặc trả lại, sau đó ký duyệt.
5. Văn thư cấp số. Số tự tăng theo sổ, kèm ký hiệu phòng.
6. In hoặc tải Word.

Ký duyệt ở đây là bước xác nhận trong phần mềm, không phải chữ ký số. Bản chính thức vẫn ký và đóng dấu tại văn thư.

## 11. Lịch công tác và kết luận họp

**Làm được gì:** đặt lịch, mời họp, báo trùng giờ, biến kết luận họp thành các việc.

**Ai dùng:** ai cũng xem và đặt được lịch. Giao việc từ kết luận cần quyền Giao việc.

1. Vào Lịch công tác, xem theo ngày, tuần, tháng hoặc danh sách.
2. Bấm Tạo lịch, nhập giờ, địa điểm, người dự, kèm giấy mời nếu có.
3. Người được mời chọn tham dự hoặc từ chối kèm lý do.
4. Họp xong, người chủ trì mở lịch và dán kết luận vào.
5. Phần mềm tách từng dòng thành việc và gợi ý phòng, người, hạn. Kiểm tra lại rồi giao tất cả một lần.

## 12. Báo cáo và chấm KPI

**Làm được gì:** xem kết quả theo tháng, quý, năm; chấm điểm từng người và từng phòng; xuất Excel, Word, in.

**Ai dùng:** ai cũng xem được trong phạm vi quyền của mình. Xuất tệp cần quyền Xuất báo cáo.

1. Vào Báo cáo, chọn kỳ, phòng, cán bộ.
2. Xem bảng điểm. Điểm = 50% đúng hạn + 30% hoàn thành + 20% chất lượng, trong đó chất lượng là không bị trả lại.
3. Bấm hình con mắt để xem từng việc được tính.
4. Xuất Excel hoặc in.

Điểm chỉ để tham khảo khi đánh giá.

## 13. Bàn giao

**Làm được gì:** chuyển hết việc đang mở của một người sang người khác rồi tạm ngưng tài khoản.

**Ai dùng:** người có quyền Bàn giao, khóa tài khoản.

1. Vào Bàn giao, chọn người nghỉ hoặc chuyển công tác.
2. Chọn người nhận cho từng việc.
3. Xác nhận. Người đó quay lại thì mở lại tài khoản ở Danh bạ.

Chỉ vắng vài ngày thì dùng Ủy quyền, không cần bàn giao.

## 14. Thông báo và nhắc hạn

**Làm được gì:** báo khi có việc mới, việc cần duyệt, sắp đến hạn, kể cả khi đã đóng trang.

**Ai dùng:** tất cả.

1. Bấm chuông ở góc phải để xem.
2. Vào tên mình, chọn Thông báo để bật hoặc tắt từng loại và bật thông báo đẩy.
3. Trong một việc có thể đặt giờ nhắc riêng cho mình.

## 15. Hỗ trợ, góp ý và trợ lý

**Làm được gì:** hỏi quản trị khi gặp lỗi, gửi góp ý, hỏi nhanh trợ lý.

**Ai dùng:** tất cả cán bộ.

- **Hỗ trợ:** chọn loại, mức độ, mô tả, kèm ảnh. Trao đổi ngay trong phiếu, xong thì chấm điểm.
- **Góp ý:** chỉ người gửi và quản trị đọc được.
- **Trợ lý:** bấm robot ở góc phải dưới, hỏi như "việc nào đang trễ hạn". Trợ lý chỉ tra trong dữ liệu bạn được xem.

## 16. Khu quản trị

**Làm được gì:** quản lý các xã, tài khoản, phiếu hỗ trợ, quyền của quản trị viên, xem nhật ký.

**Ai dùng:** tài khoản quản trị. Mỗi trang cần một quyền riêng.

1. **Đơn vị:** thêm xã, mời lãnh đạo xã, mở hoặc tạm dừng xã.
2. **Tài khoản:** khóa, mở khóa, tạo lại liên kết kích hoạt.
3. **Hỗ trợ, Góp ý:** nhận phiếu, trả lời, đổi trạng thái.
4. **Cấp quyền:** cấp hoặc thu hồi quyền của quản trị viên khác.
5. **Nhật ký:** xem ai đã làm gì, không sửa hay xóa được.

Quản trị không tự xem được công việc, văn bản của xã. Muốn xem số liệu phải xin, người có quyền ở xã đồng ý thì xem được trong số giờ đã cho, tối đa 24 giờ.

## Khi bấm mà không được

| Phần mềm báo | Cách xử lý |
| --- | --- |
| Không có quyền | Nhờ lãnh đạo cấp quyền ở mục Ủy quyền |
| Dữ liệu vừa được người khác thay đổi | Tải lại trang rồi làm lại |
| Cần hoàn thành checklist trước khi nộp | Đánh dấu đủ các đầu việc |
| Đăng nhập sai quá nhiều lần | Đợi một phút |
