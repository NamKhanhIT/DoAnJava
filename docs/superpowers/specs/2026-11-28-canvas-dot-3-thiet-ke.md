# Đợt vẽ thứ ba trên canvas: Hỏi trợ lý, phân quyền, danh bạ, lịch, cài đặt, kho văn bản có iOffice

Ngày 28/11/2026. Bản thiết kế cho phần vẽ trên canvas, chưa động tới code Java.

## Mục đích

"Hệ thống quản lý công vụ" là phần mềm dùng chung cho nhiều xã, phường. Phần giao diện được vẽ trước trên canvas để duyệt, rồi mới làm code Java.

- Canvas: https://claude.ai/artifact/9Y8Cw5JF9NWvLhzKwgZH9w, trang "Bộ giao diện B+F", hiện ở phiên bản 12.
- Đợt này bổ sung bảy phần chủ dự án yêu cầu ngày 27/11/2026.
- Lý do chung của cả bảy phần là cho cán bộ xã thấy ngay việc cần làm, không bắt đọc nhiều. Cụ thể:
  - bản tin đang quá nhiều chữ;
  - trang cán bộ chưa có công dụng rõ;
  - lịch phải bấm chuyển tuần liên tục;
  - văn bản phải nhập tay trong khi đã có sẵn trên VNPT iOffice;
  - tài khoản đang phải chờ bộ phận phần mềm tạo.

## Mục tiêu

1. Trang **Hỏi trợ lý** riêng.
2. **Phân quyền** cho từng người trong xã. Khu quản trị có thêm khôi phục tài khoản và cấp lại liên kết.
3. Vẽ lại **Bản tin hôm nay** cho gọn.
4. Thay trang Cán bộ và phòng ban bằng **Danh bạ và lịch cán bộ**, có công dụng thật.
5. **Lịch công tác** có vùng chọn ngày. Thêm trang **Hiển thị** riêng.
6. **Cài đặt cá nhân** đủ bốn mục, trong đó Thông báo có bốn kênh.
7. **Kho văn bản** có trợ lý: extension kéo văn bản từ iOffice, nạp file tay, hàng chờ cho trợ lý phân tích.

## Không làm trong đợt này

- Không viết code Java, JSP hay extension thật. Chỉ vẽ các khung trên canvas.
- Không vẽ lại các trang đã ổn: Tổng quan, Công việc, Chi tiết và duyệt, Thông báo, Đăng nhập, các trang Trợ lý khác.
- Không làm kênh tin nhắn SMS.

## Điều cấm

Vi phạm một trong các điều sau thì coi như hỏng, dù các khung vẫn hiển thị đúng:

- Giao diện trông như AI làm: biểu tượng lấp lánh, chữ in hoa nhỏ phía trên tiêu đề, gạch ngang trong câu.
- Trợ lý tự quyết thay người. Trợ lý chỉ soạn nháp và gợi ý, luôn kèm nguồn.
- Cho người được mời nhận quyền rộng hơn quyền của người mời.
- Để cấp dưới thấy khối lượng việc hay lịch riêng của người khác.
- Để bộ phận phần mềm đọc dữ liệu nghiệp vụ của xã khi xã chưa đồng ý.
- Kéo văn bản mật từ iOffice về.

## Ràng buộc

- Công cụ vẽ nằm ở thư mục scratchpad `dirs/`:
  - `gen.py` dựng khung từ `src/*.html`;
  - `relayout.py` xếp hàng trên canvas;
  - `shot.ps1` chụp ảnh để kiểm tra;
  - `measure.py` đo chiều cao.
- Dùng lại `bf.css`, `board.css`, `std.css`, `ai.css` cùng menu chia nhóm trong `gen.py`. Màu đồng (`--ly`) chỉ dùng cho những gì trợ lý làm ra.
- Khung rộng 1440. Kiểm tra bằng `node C:/Users/ADMIN/.claude/skills/hallmark/scripts/sloplint.mjs out/*.html --scope app` phải sạch.
- Số liệu lấy từ `src/main/resources/demo/seed.json`, ngày mẫu 29/10/2026 08:15. Người xem mặc định là Trần Thị Mai Lan, Phó Chủ tịch, được giao theo dõi phòng Văn hóa và Xã hội đến 31/12/2026.
- Các quyền có sẵn trong code (`WorkspaceService.PERMS`) gồm: view, edit, assign, changeDue, changeAssignee, approve, export, regrant, docImport. Bảng quyền phải dựng trên các quyền này.
- Canvas mở được cho bất kỳ ai có liên kết. Mỗi lần đăng lên phải có chủ dự án đồng ý.
- Phải đọc canvas.json đang chạy trước khi đăng lại.

## Cách làm

Đã cân nhắc ba cách:

- **Vẽ thẳng (đã chọn):** vẽ chi tiết ngay bằng bộ khung hiện có.
  - Các trang vẽ lại thay hẳn bản cũ. Bản cũ vẫn xem được ở phiên bản 12 trong lịch sử canvas.
  - Chọn cách này vì bảy phần đã được bàn kỹ, và các khung cần khớp với 23 khung đã có.
- **Phác trước rồi vẽ:** bố cục đổi rẻ hơn nhưng thêm một vòng duyệt. Bỏ.
- **Trang canvas mới để so cũ với mới:** chủ dự án muốn thay bản cũ, không cần so. Bỏ.

## Những gì đã chốt

### Cấp tài khoản và phân quyền (cách A, chốt 27/11)

- **Bộ phận phần mềm** tạo xã và một hoặc hai tài khoản đầu tiên. Sau đó chỉ làm việc kỹ thuật:
  - khóa hoặc mở khóa tài khoản;
  - cấp lại liên kết đặt mật khẩu (dùng được 24 giờ);
  - khôi phục tài khoản khi người quản lý tài khoản của xã nghỉ;
  - xem nhật ký kỹ thuật (đăng nhập, khóa, gửi liên kết). Nhật ký đổi quyền là dữ liệu của xã, bên phần mềm không xem được.
  - Không có bảng quyền nghiệp vụ ở khu quản trị.
  - **Khôi phục:** bình thường chỉ gửi lại liên kết đặt mật khẩu cho tài khoản đã có. Khi xã không còn ai giữ quyền quản lý tài khoản, bên phần mềm trao quyền đó cho đúng người được Chủ tịch xã đề nghị bằng văn bản. Đề nghị đi qua mục Yêu cầu hỗ trợ và được ghi nhật ký. Đây là đề xuất của người thiết kế; chủ dự án chưa phản đối.
- **Trong xã:**
  - Người có quyền "Mời cán bộ" mời đồng nghiệp bằng email. Chuyên viên cũng mời được nếu được giao quyền này.
  - Trưởng phòng chỉ mời người và chia quyền trong phòng mình.
- **Quy tắc:**
  1. Không ai cấp được quyền mình không có. Ô quyền người cấp không có thì hiện xám, không bấm được.
  2. Phạm vi có ba mức: cả xã, phòng mình, chỉ việc của mình.
  3. Bảng quyền là các phân hệ (Công việc, Văn bản, Lịch, Cán bộ) nhân với các thao tác (Xem, Tạo, Sửa, Xóa, Duyệt). Thêm các quyền riêng: giao việc, đổi hạn, đổi người làm, xuất báo cáo, cấp tiếp quyền, mời cán bộ, quản lý tài khoản. Tiếp nhận văn bản (docImport) chính là ô Văn bản, Tạo, vì ai cũng đưa được văn bản vào kho.
  4. Có bốn mẫu quyền: Lãnh đạo, Trưởng phòng, Chuyên viên, Văn thư. Chọn mẫu xong vẫn chỉnh được từng ô.
  5. Xóa không xóa hẳn mà chuyển vào mục Đã hủy, kèm lý do, giữ 30 ngày.
  6. Xã luôn có ít nhất hai người giữ quyền quản lý tài khoản.
  7. Mọi lần mời hay đổi quyền đều ghi nhật ký: ai, lúc nào, đổi gì.
- Trang Phân quyền nằm trong nhóm menu Điều hành.
- **Quan hệ với quyền trong code (người thiết kế tự quyết):** bảng quyền trên canvas là mô hình mới. Phía Java sẽ phải bổ sung các quyền chưa có: Tạo, Xóa, phạm vi theo từng phân hệ, Mời cán bộ.
  - 9 quyền hiện có được xếp vào bảng: view thành Xem, edit thành Sửa, approve thành Duyệt; còn assign, changeDue, changeAssignee, export, docImport, regrant thành các quyền riêng.
  - "Quản lý tài khoản" ở quy tắc 6 là một quyền riêng, gồm mời cán bộ, khóa và mở khóa tài khoản trong xã. Quyền này rộng hơn "Mời cán bộ", vì Mời cán bộ chỉ được mời người.
- **Quan hệ với ủy quyền (người thiết kế tự quyết):** Phân quyền là quyền thường trực, không có ngày hết hạn. Ủy quyền có thời hạn (từ ngày, đến ngày, lý do, duyệt thay) vẫn là màn riêng như trong dự án cũ.
  - Trên `bf-perm`, quyền đến từ ủy quyền hiện thành dòng riêng, ví dụ "Được ủy quyền đến 31/12/2026", kèm liên kết sang màn ủy quyền, không sửa tại chỗ.
  - Ủy quyền đã hết hạn hoặc đã thu hồi chỉ nằm trong nhật ký.

### Danh bạ và lịch cán bộ

- **Ai cũng xem được:**
  - sơ đồ phòng ban;
  - tên, chức vụ, điện thoại và email công vụ;
  - tình trạng hôm nay lấy từ lịch: đang họp, đi công tác, nghỉ phép;
  - lịch công tác chung của lãnh đạo.
  - Lịch riêng của người khác chỉ hiện chữ "Bận".
- **Người quản lý phòng thấy thêm:** số việc đang làm và quá hạn của từng người, nút "Giao việc" trên từng dòng.
- Thay cho mục "Cán bộ và phòng ban" trong menu Điều hành.

### Lịch công tác

- **Trang lịch:**
  - Có lịch tháng nhỏ bên trái, bấm ngày nào thì nhảy tới ngày đó.
  - Có ô chọn khoảng "Từ ngày, đến ngày", gõ tay được.
  - Có nút chọn nhanh: Hôm nay, Tuần này, Tuần sau, Tháng này.
  - Giữ các chế độ xem Ngày, Tuần, Tháng, Danh sách.
- **Nút "Hiển thị"** mở trang riêng, ví dụ `lichcongtac.phanmemcongvu.com`. Tên miền chỉ là ví dụ của chủ dự án.
  - Trang dành cho từng cán bộ đã đăng nhập, không có chế độ trình chiếu ở sảnh (chốt 28/11).
  - Đặt dễ nhìn nhất lên đầu: dải giờ hôm nay chữ lớn, việc đang diễn ra và việc tiếp theo nổi bật.
  - Cột "Cần bạn trả lời" có nút thao tác ngay tại chỗ:
    - lời mời họp: Tham gia, Từ chối, Cử người đi thay;
    - việc mới giao: Nhận việc;
    - thông báo mới: Đã xem.

### Cài đặt cá nhân

- **Hồ sơ:** ảnh, chức vụ, số điện thoại, chữ ký.
- **Đăng nhập và bảo mật:** đổi mật khẩu, các máy đang đăng nhập, đăng xuất từ xa.
- **Thông báo:**
  - Một bảng: mỗi hàng là một loại việc (được giao việc, sắp đến hạn, văn bản mới, lời mời họp, kết quả được duyệt), mỗi cột là một kênh.
  - Bốn kênh (chốt 28/11):
    - **Trong hệ thống:** luôn bật.
    - **Email:** gửi về email công vụ.
    - **Zalo OA:** cán bộ quan tâm OA rồi bấm "Liên kết Zalo". Chưa liên kết thì cột hiện nút liên kết thay cho các ô chọn.
    - **Điện thoại:** thông báo đẩy khi web được thêm ra màn hình chính trên iPhone hoặc Android. Có hướng dẫn riêng cho từng loại máy, nút "Bật thông báo trên máy này", danh sách máy đã bật. Ghi rõ iPhone cần iOS 16.4 trở lên.
  - Thêm giờ yên lặng và email tóm tắt lúc 7:30.
- **Hiển thị:** kiểu chữ (Merriweather, Charis SIL) và cỡ chữ.

### Hỏi trợ lý

- Cột trái là các cuộc hỏi trước đây, ở giữa là khung hỏi đáp.
- Trên ô hỏi có chọn phạm vi: Công việc, Văn bản, Lịch, Tất cả trong quyền của tôi.
- Câu trả lời luôn có nguồn. Có nút "Tạo việc từ câu trả lời", "Đưa vào báo cáo".
- Đính kèm được file.
- Khi chưa hỏi gì thì hiện vài câu gợi ý theo việc của người xem.

### Bản tin hôm nay (vẽ lại)

- Trên cùng một câu: "Hôm nay có 4 việc cần quyết, 3 cuộc họp, 5 văn bản mới".
- Ba khối, mỗi mục một dòng:
  - Cần quyết: tên việc, hạn, nút xử lý.
  - Lịch hôm nay: dải giờ, chỗ trùng giờ tô đỏ.
  - Văn bản mới: tiêu đề và tóm tắt khoảng 15 chữ. Bấm vào mới xem đầy đủ.
- Bỏ cột thông tin bên phải và dãy câu hỏi gợi ý. Ô đánh giá thu thành nút nhỏ.

### Kho văn bản và iOffice (cách 3, chốt 28/11)

- **Extension:** là chức năng của từng tài khoản, vì cán bộ nào cũng có tài khoản iOffice riêng.
  - Biểu tượng extension hiện số văn bản mới trong hộp iOffice của người đó.
  - Bảng của extension: các văn bản mới đã tích sẵn, văn bản mật bị khóa và bỏ qua, nút "Kéo 4 văn bản".
- **Trùng văn bản:** gộp theo số, ký hiệu và cơ quan ban hành thành một văn bản, ghi "Có trong iOffice của 3 người".
- **Hàng chờ "Mới kéo về":** mỗi người có hàng chờ riêng, nằm trong Kho văn bản, Văn bản đến. Mỗi dòng ghi nguồn (iOffice hay nạp tay) và trạng thái của trợ lý: đang đọc, đã tóm tắt, cần kiểm tra.
- **Nạp file tay:** kéo thả PDF, Word, ảnh chụp. Trợ lý điền sẵn phiếu (số, ký hiệu, cơ quan, ngày, hạn, trích yếu). Ô chưa chắc thì tô màu "Cần kiểm tra".
- **Ai cũng đưa được văn bản vào kho chung của xã** (chốt 28/11), không cần qua văn thư, vì mỗi người có nhiệm vụ riêng. Điều kiện là văn bản phải kéo đúng và kiểm tra đủ trước khi xác nhận. Nút "Đưa vào kho" chỉ bấm được khi đã qua hết các bước kiểm tra sau:
  - đủ các trường bắt buộc: số, ký hiệu, cơ quan ban hành, ngày, trích yếu;
  - mọi ô "Cần kiểm tra" đã được người dùng xác nhận hoặc sửa;
  - file đủ trang, đọc được;
  - không trùng với văn bản đã có trong kho. Nếu trùng thì gắn vào văn bản đó, không tạo mới;
  - không phải văn bản mật.
- Số đến do hệ thống tự cấp theo thứ tự khi đưa vào kho, ví dụ 1047, nên không ai phải gõ số. Nhật ký ghi rõ ai đưa văn bản vào, lúc nào, từ nguồn nào. Người thiết kế tự quyết điểm này để sổ chính thức không nhảy số.
- Sau khi văn bản vào kho là tóm tắt, rút việc, gợi ý người xử lý như khung `bf-ai-doc`.

## Danh sách khung và hàng trên canvas

| Khung | Mới hay vẽ lại | Hàng |
|---|---|---|
| `bf-ai-ask` Hỏi trợ lý | mới | Trợ lý ở mọi phân hệ |
| `bf-ai-brief` Bản tin hôm nay | vẽ lại | Trợ lý ở mọi phân hệ |
| `bf-perm` Phân quyền trong xã | mới | Phân quyền và cán bộ (hàng mới) |
| `bf-invite` Mời cán bộ | mới | Phân quyền và cán bộ |
| `bf-staff` Danh bạ, người xem thường | vẽ lại | Phân quyền và cán bộ |
| `bf-staff-lead` Danh bạ, người quản lý phòng | mới | Phân quyền và cán bộ |
| `ad-accounts` Tài khoản cán bộ của xã (quản trị) | vẽ lại | Khu quản trị |
| `bf-cal` Lịch công tác có vùng chọn ngày | vẽ lại | Lịch, cài đặt |
| `bf-cal-show` Trang Hiển thị lịch | mới | Lịch, cài đặt |
| `bf-settings` Hồ sơ | vẽ lại | Lịch, cài đặt |
| `bf-set-security` Đăng nhập và bảo mật | mới | Lịch, cài đặt |
| `bf-set-notify` Thông báo | mới | Lịch, cài đặt |
| `bf-set-display` Hiển thị | mới | Lịch, cài đặt |
| `bf-ext` Bảng của extension iOffice | mới | Kho văn bản và iOffice (hàng mới) |
| `bf-docs-inbox` Hàng chờ Mới kéo về | mới | Kho văn bản và iOffice |
| `bf-docs-upload` Phiếu vào kho do trợ lý điền | mới | Kho văn bản và iOffice |

Menu trong `gen.py` cần đổi theo:

- Nhóm Điều hành có thêm "Phân quyền".
- "Cán bộ và phòng ban" đổi tên thành "Danh bạ và lịch cán bộ".
- Nhóm Trợ lý trỏ "Hỏi trợ lý" tới khung mới.
- Kho văn bản có thêm số "Mới kéo về".

Ghi chú giới thiệu đầu trang canvas cần cập nhật theo.

## Để lại cho người làm

- Bố cục chi tiết, khoảng cách và chiều cao từng khung, miễn theo đúng các thành phần và token đang có.
- Dữ liệu mẫu cho các khung mới, miễn khớp với seed.json. Gợi ý người xem cho từng khung:
  - Phân quyền: Lê Quang Huy, trưởng phòng, chỉnh quyền cho Đặng Thị Ngọc Anh.
  - Danh bạ, người xem thường: Ngọc Anh.
  - Danh bạ, người quản lý phòng: Huy.
  - Các khung còn lại: Mai Lan.
- Văn bản mẫu trong hàng chờ có thể dùng g1 đến g5. Một văn bản trùng phải chỉ ra được người nào cũng đã kéo về.
- Trang Hiển thị lịch có thể vẽ trong khung trình duyệt có thanh địa chỉ để thấy là trang riêng. Không bắt buộc.
- Bảng extension vẽ dạng bảng bật ra từ thanh công cụ trình duyệt, đặt trên nền trang iOffice đã làm mờ. Không chép giao diện hay nhãn hiệu của VNPT.
