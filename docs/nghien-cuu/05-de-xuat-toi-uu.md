# Đề xuất tối ưu phần mềm quản lý công vụ cấp xã

Ngày 22/12/2026. Tổng hợp từ bốn file nghiên cứu cùng thư mục: [01](01-chuc-nang-hien-tai.md) chức năng hiện tại, [02](02-van-ban-ket-luan-hop.md) văn bản nhà nước, [03](03-phan-mem-tuong-tu.md) phần mềm tương tự, [04](04-tham-khao-d5.md) phần mềm d5. Đây là đề xuất, chưa sửa dòng mã nào của dự án.

## 1. Kết luận

**Nên làm trước một việc: từ kết luận cuộc họp giao được nhiều công việc trong một lần.** Lý do:

- Doan chưa có phần này. Họp xong phải mở form trống và gõ lại từng việc, việc tạo ra không biết đến từ cuộc họp nào.
- Nghị định 315/2025 yêu cầu UBND xã có biên bản, thông báo kết luận, và Văn phòng đôn đốc thực hiện kết luận (Điều 25, 29).
- d5 và phần mềm của xã Hoằng Hóa (Thanh Hóa) đều coi đây là chức năng chính.
- Mã hiện có đã đủ nền: giao việc, checklist, nộp và duyệt, nhắc hạn. Chỉ thiếu đoạn nối.

Tiếp theo là khép kín văn bản đến: chuyển đúng phòng, tách nhiều việc, có điểm kết thúc. Bước này dùng lại màn hình của bước trên.

## 2. Thứ tự nên làm

Độ khó: **Dễ** là thêm vài trường và một form. **Vừa** là thêm màn hình và quy tắc mới.

| # | Đề xuất | Giải quyết điều gì | Độ khó |
|---|---|---|---|
| **Đợt 1. Kết luận họp thành công việc** | | | |
| 1 | Lưu kết luận trong lịch họp | Hiện chỉ có ô "Ghi chú" | Dễ |
| 2 | Tách kết luận thành bảng nháp | Phải gõ lại từng việc | Vừa |
| 3 | Chủ trì xác nhận, giao tất cả một lần | Giao lẻ, dễ sót | Vừa |
| 4 | Trang cuộc họp hiện "xong x/y, quá hạn z" | Không đôn đốc được theo cuộc họp | Dễ |
| **Đợt 2. Khép kín văn bản đến** | | | |
| 5 | Dùng bảng nháp ở mục 2 cho văn bản đến | Một văn bản nhiều việc phải làm form nhiều lần | Dễ |
| 6 | Tải tệp gốc lên; bỏ tóm tắt lấy từ mẫu | Tóm tắt và đề xuất đang **sai** với văn bản thật | Vừa |
| 7 | Chuyển xử lý: 1 chủ trì, nhiều phối hợp, nhiều để biết | Văn bản nằm ở phòng của văn thư | Vừa |
| 8 | Nút "Kết thúc văn bản", ghi kết quả | Văn bản dừng mãi ở "Đã giao việc" | Dễ |
| **Đợt 3. Theo dõi tốt hơn** | | | |
| 9 | "Giao chưa đúng" kèm lý do | Người nhận nhầm việc không có đường trả | Dễ |
| 10 | Báo cáo theo tháng, quý; tách "xong đúng hạn" và "xong trễ" | Báo cáo đang gộp mọi thời gian | Dễ |
| 11 | Gợi ý hạn theo ngày làm việc, bỏ thứ Bảy, Chủ nhật, ngày lễ | Tự nhẩm, dễ sai | Dễ |
| 12 | Nhắc trước nhiều ngày; nhắc cả văn bản chưa giao | Mới nhắc 24 giờ và 3 giờ, chỉ cho công việc | Dễ |
| 13 | Gộp văn bản đi vào trang "Chờ tôi duyệt" | Việc chờ duyệt nằm hai nơi | Dễ |
| **Làm thêm nếu còn thời gian** | | | |
| 14 | AI điền sẵn bảng nháp | Kết luận viết dài, không đánh số | Khó |

Nếu chỉ kịp một đợt, làm đợt 1. Một mình nó đã đủ thành câu chuyện trình bày từ đầu đến cuối.

## 3. Đợt 1: thiết kế

### 3.1. Luồng

```
Họp xong
  -> thư ký dán kết luận vào lịch họp, bấm "Tách nhiệm vụ"
  -> bảng nháp: mỗi dòng một việc, câu gốc nằm bên cạnh, ô chưa chắc để trống
  -> thư ký sửa, bỏ dòng, thêm dòng
  -> người chủ trì họp bấm "Giao tất cả"
  -> sinh công việc thật, báo người nhận
  -> trang cuộc họp theo dõi tiến độ
```

### 3.2. Dữ liệu

Thêm một phần `conclusion` vào lịch họp đang có. Không cần bảng mới vì dữ liệu thật nằm trong `app_snapshot`.

| Trường | Ý nghĩa |
|---|---|
| `text` | Nội dung kết luận |
| `noticeNo`, `noticeDate` | Số và ngày thông báo kết luận, có thể nhập sau |
| `status` | `draft` (đang soạn) hoặc `assigned` (đã giao) |
| `items` | Các dòng nháp |

Mỗi dòng nháp:

| Trường | Bắt buộc khi giao | Ghi chú |
|---|---|---|
| `source` | Có | Câu gốc, không cho sửa |
| `on` | | Bỏ chọn thì không giao |
| `title` | Có | |
| `dept`, `owner` | Có, đúng một | Gợi ý trưởng phòng của phòng chủ trì |
| `collab` | Không | Nhiều người |
| `due` | Có | |
| `product` | Có | Kết quả phải nộp |
| `ask` | | Các điểm máy chưa chắc |
| `taskId` | | Điền sau khi giao |

**Không tạo bảng nhiệm vụ thứ hai như d5.** Giao xong thì chỉ theo dõi công việc thật, tránh hai nơi ghi hai tiến độ khác nhau.

### 3.3. Quy tắc

| Quy tắc | Căn cứ |
|---|---|
| Mỗi việc đúng một phòng và một người chủ trì | Nghị định 315, Quy chế mẫu, Điều 2 khoản 4 |
| Máy chỉ điền nháp, người có thẩm quyền bấm giao | Luật 134/2025, Điều 4 và 27 |
| Chủ trì họp hoặc người tạo lịch được soạn; chỉ chủ trì được giao, và phải có quyền `assign` ở mọi phòng nhận việc | Theo cách phân quyền đang có |
| Một dòng sai thì không giao dòng nào | Lệnh ghi đang tự hoàn tác khi có lỗi (`WorkspaceService.command`) |
| Đã giao thì không tách lại | Tránh việc trùng, học từ d5 |
| Có lời nhắc "Không nhập nội dung mật" ngay trên ô dán | Luật 117/2025, Điều 5 |

Đơn vị ngoài danh sách phòng (thôn, Công an xã, Trạm Y tế) tạm ghi trong nội dung việc, vì hệ thống chưa có tài khoản cho họ. d5 đưa cả các đơn vị này vào danh sách phòng ban; Doan có thể làm vậy sau.

### 3.4. Phải sửa ở đâu

| Chỗ | Việc |
|---|---|
| Lớp mới `TachKetLuan` | Tách bằng luật. Mã chạy được ở [06](06-ma-mau-tach-nhiem-vu.md) |
| `WorkspaceService.dispatch` | Thêm 2 lệnh `saveConclusion`, `assignConclusion` |
| `WorkspaceService.createTask` | Cho nhận trường `event` (đang luôn để rỗng), kiểm tra người giao xem được lịch đó |
| `WorkflowServlet.arguments`, `destination` | Đọc form của 2 lệnh mới, quay về trang lịch |
| `event-detail.jsp` | Khối kết luận, bảng nháp, tiến độ |
| `task-detail.jsp` | Dòng "Từ cuộc họp…" có liên kết |

Phần cốt lõi của lệnh giao, để cả nhóm thấy nó ngắn (mã phác thảo, **chưa biên dịch trong dự án**):

```java
private JsonObject assignConclusion(JsonObject u, String eventId) {
    JsonObject e = event(u, eventId);
    JsonObject c = J.o(e, "conclusion");
    J.check(J.s(e, "host").equals(J.s(u, "id")), 403, "FORBIDDEN", "Chỉ người chủ trì được giao việc.");
    J.check(J.s(c, "status").equals("draft"), 409, "WORKFLOW_CONFLICT", "Kết luận này đã giao việc.");

    int count = 0;
    for (JsonElement raw : J.a(c, "items")) {
        JsonObject item = raw.getAsJsonObject();
        if (!J.b(item, "on")) continue;
        JsonObject form = J.obj(
            "title", J.required(item, "title"),
            "desc", "Căn cứ: " + J.s(item, "source"),
            "dept", J.required(item, "dept"),
            "owner", J.required(item, "owner"),
            "collab", J.a(item, "collab"),
            "due", J.required(item, "due"),
            "cl", List.of(J.required(item, "product")),
            "event", eventId);
        JsonObject task = createTask(u, form, "");   // dùng lại kiểm tra quyền và thông báo
        item.addProperty("taskId", J.s(task, "id"));
        count++;
    }
    J.check(count > 0, 400, "VALIDATION", "Chưa chọn việc nào để giao.");
    c.addProperty("status", "assigned");
    return e;
}
```

### 3.5. Tách bằng luật có đủ dùng không

Đã viết thử và chạy trên 3 kết luận mẫu trong file 02, tổng cộng 12 ý:

| Kiểm tra | Kết quả |
|---|---|
| Phân biệt việc và lời ghi nhận chung | Đúng 12/12 (9 việc, 3 ý bỏ qua) |
| Đơn vị chủ trì | 6 ý điền đúng; 3 ý để trống và hỏi lại, không điền sai |
| Hạn | Điền 2 ý. 1 ý gán nhầm: câu có hai việc, máy lấy hạn của việc sau cho việc trước. Máy có báo "Có thể gồm nhiều việc" |
| Hạn mơ hồ ("trong tháng", "trước mùa mưa") | Để trống và hỏi lại |

Mẫu do chính người viết soạn và luật được viết khi đã biết mẫu, nên **con số này chỉ chứng minh cách làm chạy được, không phải độ chính xác thực tế**. Luật chạy tốt khi mỗi ý được đánh số hoặc xuống dòng. Vì vậy ô nhập nên nhắc "mỗi ý một dòng".

**Khi nào mới cần AI (mục 14):** khi muốn dán cả thông báo dài không đánh số. AI chỉ điền vào cùng bảng nháp, các bước sau giữ nguyên. Chỉ dùng dữ liệu giả vì không được gửi văn bản nội bộ của xã ra dịch vụ ngoài.

### 3.6. Coi là xong khi

1. Mẫu 1 trong file 02 tách ra 3 việc và 1 ý bỏ qua.
2. Mẫu 2 ý 2 có hai đơn vị chủ trì thì không giao được cho đến khi chọn một.
3. Một dòng thiếu người phụ trách: bấm giao thì báo lỗi và **không việc nào** được tạo.
4. Bấm giao lần hai bị chặn.
5. Người dự họp không phải chủ trì không thấy nút giao.
6. Mở công việc thấy cuộc họp nguồn; mở cuộc họp thấy đủ các việc và tiến độ.
7. Người ở xã khác không xem được kết luận.

## 4. Đợt 2 và 3: cách làm gọn

| # | Cách làm |
|---|---|
| 5 | Nút "Tách nhiệm vụ" ở trang văn bản mở cùng bảng nháp, chỉ thay `event` bằng `doc` |
| 6 | Cho `FilesServlet` nhận loại `document`, dịch vụ đã hỗ trợ. Ô tóm tắt do văn thư nhập. Chưa cần đọc chữ trong tệp |
| 7 | Thêm danh sách `routes` vào văn bản, mỗi dòng gồm người nhận, vai trò (chủ trì, phối hợp, để biết), ý kiến chỉ đạo, thời điểm mở. Chặn khi có 0 hoặc 2 chủ trì |
| 8 | Lệnh `closeDocument`: phải ghi kết quả; còn việc chưa xong thì không cho kết thúc. Người nhận "để biết" không cần thao tác gì |
| 9 | Chỉ người phụ trách, khi việc chưa nộp. Có lý do, báo lại người giao để giao lại |
| 10 | Thêm "từ ngày", "đến ngày" vào `/bao-cao`, lọc trước khi tính. So ngày duyệt xong với hạn để ra "xong trễ" |
| 11 | Một hàm cộng ngày làm việc và danh sách ngày nghỉ trong cấu hình xã |
| 12 | Thêm mốc nhắc trong cấu hình; bộ nhắc quét thêm văn bản có hạn mà chưa có việc |
| 13 | Trang `/cho-duyet` thêm thẻ "Văn bản đi", dùng lại quy tắc người duyệt đang có |

## 5. Lỗi nhỏ nên sửa kèm

Lấy từ mục 8 của file 01, đều là đọc mã thấy, chưa chạy thử lại.

| Lỗi | Hậu quả |
|---|---|
| Form sửa lịch chỉ gửi một văn bản | Lịch gắn nhiều văn bản bị mất bớt khi sửa. **Nên sửa trước đợt 1** vì cùng trang lịch |
| Mã phòng `vhxh` viết cứng | Xã khác không có phòng này |
| Đã giao rồi thì web không sửa được tên, nội dung, phối hợp | Giao sai phải làm lại, dù dịch vụ cho sửa |
| Trợ lý đọc `createdBy`, dữ liệu lưu `author` | Không hiện người soạn văn bản đi |
| Người duyệt thay không thấy số văn bản chờ ở menu | Dễ bỏ sót |
| Một số phiên bản dữ liệu chung cho mọi xã | Hai người ở hai xã cùng lưu thì người sau bị báo lỗi. Demo ít người chưa cần sửa, nhưng nên biết để trả lời khi bị hỏi |

## 6. Không nên làm

Ký số thật, nối trục liên thông quốc gia, kéo dữ liệu từ iOffice bằng tài khoản người dùng, xử lý văn bản mật, để AI tự giao việc, gom hồ sơ dịch vụ công, ứng dụng di động riêng. Lý do từng mục ở phần 5 file 03 và phần 5 file 04.

Phần ký và cấp số đang mô phỏng thì giữ nguyên, ghi rõ là mô phỏng. "Trợ lý" không gọi AI, nên khi trình bày đừng gọi là AI.

## 7. Còn phải xác nhận

- **Tên "nghị quyết mới về kết luận cuộc họp".** Không tìm thấy nghị quyết nào có tên này. Trong báo cáo nên dẫn Nghị định 315/2025/NĐ-CP làm căn cứ chính cho cấp xã.
- **Mức kiểm tra pháp lý.** Điều 2, 15, 20, 25, 29 của Nghị định 315 đã đối chiếu với bản đăng Công báo. Các văn bản khác lấy theo file 02, chưa đối chiếu lần hai; cần mở lại bản gốc trước khi trích vào báo cáo.
- **d5** đã xem qua mã giao diện và sau khi đăng nhập. Chưa thấy AI của họ tách việc tốt đến đâu, vì bấm nút tách sẽ tạo dữ liệu mới.
