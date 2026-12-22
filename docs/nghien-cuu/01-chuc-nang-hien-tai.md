# Chức năng hiện tại của phần mềm quản lý công vụ

Đọc mã nhánh `main`, commit `0042ad6`, ngày 22/12/2026. Chỉ đọc mã, không chạy máy chủ và không chạy kiểm thử. Tham chiếu ghi `Tệp:dòng`. Mã Java nằm trong `src/main/java/vn/ubnd/doan/`, trang JSP trong `src/main/webapp/WEB-INF/views/`. "Dữ liệu mẫu" là `src/main/resources/demo/seed.json`.

## 1. Tóm tắt

- Ứng dụng web Servlet/JSP cho UBND cấp xã, nhiều xã dùng chung một bản cài, dữ liệu tách theo `tenantId`.
- Chạy thật: đăng nhập, ủy quyền, giao việc, nộp và duyệt kết quả, nhắc hạn, lịch công tác, bàn giao cán bộ, báo cáo KPI xuất Excel.
- Văn bản đến: ghi sổ được, nhưng **phần nội dung lấy từ hai mẫu cài sẵn**. Không tải lên được tệp gốc, không đọc nội dung tệp.
- Văn bản đi: có soạn, trình, duyệt, trả. Ký và cấp số là mô phỏng.
- "Trợ lý" là tra cứu theo câu hỏi cố định và từ khóa, **không gọi AI**.
- Từ văn bản ra công việc: có, làm thủ công, mỗi lần một việc. Từ cuộc họp ra công việc: **chưa có**.
- Dữ liệu thật là một khối JSON giữ trong bộ nhớ, lưu vào `app_snapshot`. Các bảng quan hệ chỉ là bản sao.

## 2. Vai trò, quyền, phạm vi

### Vai trò

| Vai trò (`role`) | Trong dữ liệu mẫu | Mã dùng để làm gì |
|---|---|---|
| `ct`, `pct` (Chủ tịch, Phó Chủ tịch) | 1 và 2 | Là "lãnh đạo" khi còn quyền `regrant`: bàn giao, cấu hình xã, duyệt yêu cầu hỗ trợ (WorkspaceService.java:785) |
| `tp`, `pp`, `vt`, `cv` | 5, 2, 1, 13 | Vai trò không tự cho quyền, mọi quyền đến từ ủy quyền (WorkspaceService.java:781) |
| `admin` (vận hành nền tảng) | Tạo trong mã (WorkspaceService.java:182) | Quản lý xã. Không có quyền nghiệp vụ (WorkspaceService.java:782), chỉ thấy yêu cầu hỗ trợ và nhật ký của mình (WorkspaceService.java:608) |

### Quyền và ủy quyền

| Nội dung | Quy tắc | Chỗ trong mã |
|---|---|---|
| 9 quyền | `view, edit, assign, changeDue, changeAssignee, approve, export, regrant, docImport` | WorkspaceService.java:31 |
| Phạm vi | Một phòng, hoặc `*` là cả xã | WorkspaceService.java:767 |
| Hiệu lực | Chưa thu hồi, trong thời hạn, người cấp và người nhận còn hoạt động, cả chuỗi cha còn hiệu lực | WorkspaceService.java:768-779 |
| Cấp tiếp | Không rộng hơn, dài hơn quyền đang giữ; không tự cấp; không tạo vòng; bắt buộc có ngày hết hạn | WorkspaceService.java:1034-1102 |
| Thu hồi | Người cấp ở cấp trên trong chuỗi hoặc lãnh đạo; phải có lý do | WorkspaceService.java:1103-1122 |
| Duyệt thay | Người giữ `approve` mà trong chuỗi ủy quyền của họ có người giao | WorkspaceService.java:789-794 |

### Phạm vi nhìn thấy

| Dữ liệu | Ai thấy | Chỗ trong mã |
|---|---|---|
| Công việc | Người liên quan hoặc có `view` ở phòng; bản nháp chỉ người giao thấy | WorkspaceService.java:786-787 |
| Văn bản | Người soạn, người nhận, người duyệt, có `view` ở phòng, hoặc thấy việc/lịch gắn với văn bản | WorkspaceService.java:1713-1721 |
| Lịch | Chủ trì, người tạo, người được mời; lịch cá nhân không hiện cho người được mời | WorkspaceService.java:1601 |
| Đội vận hành | Chỉ xem số liệu tổng hợp, trong phạm vi và thời gian lãnh đạo xã cho phép | WorkspaceService.java:1810-1845 |

## 3. Chức năng theo phân hệ

Trạng thái: **Thật** = lưu và xử lý được; **Mô phỏng** = có luồng nhưng bước chính là giả; **Chưa có** = không có, hoặc chỉ có ở tầng dịch vụ mà không có đường dùng trên web. Mọi thao tác ghi đi qua `POST /thao-tac` (WorkflowServlet.java:20, 66-118) trừ đăng nhập và tải tệp.

### Tài khoản và quản trị

| Chức năng | Đường dẫn / action | Người dùng | Quy tắc chính | Trạng thái | Chỗ trong mã |
|---|---|---|---|---|---|
| Đăng nhập | `/dang-nhap` | Tất cả | Bản cục bộ: nhập mật khẩu, rồi nhập mã 6 số (mã hiện sẵn trên màn hình). Bản dùng chung: chỉ mật khẩu | Thật; gửi mã là mô phỏng | WorkspaceService.java:371-388; AuthServlet.java:102 |
| Mời cán bộ | `/can-bo`, `inviteUser` | Có `regrant` ở phòng đó | Tài khoản mới luôn là `cv`; liên kết kích hoạt phải tự chuyển, không gửi thư | Thật | WorkspaceService.java:1123-1143 |
| Ủy quyền | `/uy-quyen`, `createGrant`, `revokeGrant` | Có `regrant` | Xem mục 2 | Thật | WorkspaceService.java:1034, 1115 |
| Bàn giao | `/ban-giao`, `confirmHandover` | Lãnh đạo | Chuyển hết việc đang mở và vai trò duyệt, rồi tạm ngưng tài khoản | Thật | WorkspaceService.java:1448-1548 |
| Quản lý xã, yêu cầu hỗ trợ | `/quan-tri`, `createCommune`, `adminRequest` | `admin` | Lãnh đạo xã quyết định phạm vi và số giờ được xem | Thật | AdminServlet.java:27; WorkspaceService.java:1761-1803 |
| Cài đặt cá nhân, cấu hình xã | `/cai-dat`, `setPref`, `saveOrgSettings` | Tất cả; cấu hình xã chỉ lãnh đạo | Web chỉ sửa giờ làm, nhắc trước hạn, báo trễ | Thật; email, Zalo, đẩy chưa kết nối | WorkflowServlet.java:104-106; WorkspaceService.java:1884-1898 |

### Công việc

| Chức năng | Đường dẫn / action | Người dùng | Quy tắc chính | Trạng thái | Chỗ trong mã |
|---|---|---|---|---|---|
| Danh sách, bảng | `/cong-viec` | Tất cả | Lọc theo phạm vi; "sắp hạn" là trong 48 giờ | Thật | TaskBoard.java:41-49, 76-98 |
| Giao việc, lưu nháp | `/cong-viec/giao`, `createTask` | Có `assign` | Một người phụ trách, thuộc đúng phòng được giao; hạn bắt buộc khi giao | Thật | WorkspaceService.java:831-875 |
| Đổi hạn, hoàn thiện nháp | `updateTask` | Có `changeDue`, `changeAssignee` | Đổi hạn phải có lý do và lưu lịch sử. Web chỉ sửa hạn và người phụ trách của bản nháp | Thật, web chưa dùng hết | WorkspaceService.java:876-900; WorkflowServlet.java:176-180 |
| Checklist, phần phối hợp | `toggleCheck`, `togglePart` | Người phụ trách, phối hợp | Phải xong checklist mới được nộp | Thật | WorkspaceService.java:928-954 |
| Nộp, duyệt, trả | `submitResult`, `approve`, `returnTask` | Phụ trách; người giao hoặc người duyệt thay | Không tự duyệt; trả phải có lý do | Thật | WorkspaceService.java:957-1003 |
| Chờ tôi duyệt | `/cho-duyet` | Người duyệt | Chỉ gồm kết quả công việc, không gồm văn bản đi | Thật | TaskServlet.java:48-61 |
| Đính kèm tệp | `POST /tep` | Người liên quan | Tối đa 5 MiB, kiểm tra nội dung theo định dạng; web chỉ gắn vào công việc | Thật | FilesServlet.java:57-59; WorkspaceService.java:2144-2169 |
| Nhắc hạn | Bộ hẹn giờ 30 giây | Người phụ trách, người giao | Trước 24 giờ, 3 giờ, khi quá hạn; báo người giao nếu xã bật | Thật, trong ứng dụng | WorkspaceService.java:1344-1406 |

### Văn bản, lịch, điều hành

| Chức năng | Đường dẫn / action | Người dùng | Quy tắc chính | Trạng thái | Chỗ trong mã |
|---|---|---|---|---|---|
| Sổ văn bản | `/van-ban` | Theo phạm vi | Lọc đến/đi, chưa đọc, từ khóa; không lọc theo trạng thái hay hạn | Thật | DocumentServlet.java:57-79 |
| Tiếp nhận văn bản đến | `/van-ban/tiep-nhan`, `registerIncoming` | Có `docImport` | Chọn 1 trong 2 mẫu, chống trùng, lấy số đến | **Mô phỏng** nội dung và tệp; ghi sổ thật | WorkspaceService.java:1934-2015; IncomingSample.java:4-10 |
| Phân luồng, bút phê, chuyển phòng | Không có | | Có trường `recipient` nhưng form tiếp nhận không gửi | **Chưa có** | WorkspaceService.java:1945-1946, 1994 |
| Tải văn bản gốc lên | Không có | | Dịch vụ nhận được tệp cho văn bản, web không gọi | **Chưa có** | WorkspaceService.java:2112-2114; FilesServlet.java:58 |
| Soạn, trình, duyệt văn bản đi | `/van-ban/soan`, `saveOutgoing`, `transitionOutgoing` | Mọi cán bộ; người duyệt | Người soạn không tự duyệt; chỉ sửa khi còn dự thảo | Thật | WorkspaceService.java:2017-2065 |
| Ký, cấp số văn bản đi | `sign-simulated`, `issue-simulated` | Người duyệt; văn thư cấp số | Lệnh ký thật trả lỗi 501 | **Mô phỏng** | WorkspaceService.java:2066-2086 |
| Lịch công tác | `/lich`, `createEvent`, `updateEvent` | Tất cả | Trùng giờ chỉ cảnh báo; đổi giờ phải có lý do | Thật | WorkspaceService.java:1616-1664; Agenda.java:384 |
| Phản hồi, hủy lịch | `respond`, `cancelEvent` | Người được mời; người tổ chức | Từ chối phải có lý do | Thật | WorkspaceService.java:1665-1687 |
| Tài liệu họp, xác nhận đã đọc | `eventRead` | Người dự | Dịch vụ có, không trang nào hiện hoặc gửi | **Chưa có** trên web | WorkspaceService.java:1688-1694 |
| Kết luận, biên bản họp | Không có | | | **Chưa có** | Mục 6 |
| Báo cáo KPI, xuất Excel | `/bao-cao`, `/bao-cao/xuat` | Xem theo phạm vi; xuất cần `export` | Đúng hạn 50, hoàn thành 30, chất lượng 20; không chọn được kỳ | Thật | Reports.java:41-43, 122-128; ReportServlet.java:20-32 |
| Trợ lý | `/tro-ly`, `/tro-ly/hoi` | Tất cả | Xem mục 5 | Tra cứu thật, không AI | Assistant.java:23-34 |

## 4. Vòng đời trạng thái

### Công việc

| Từ | Đến | Ai, điều kiện | Chỗ trong mã |
|---|---|---|---|
| (mới) | `draft` hoặc `todo` | Có `assign` ở phòng | WorkspaceService.java:859, 864 |
| `draft` | `todo` | Chính người giao, đủ người phụ trách và hạn; lúc này mới cấp mã và gắn vào văn bản | WorkspaceService.java:905-918 |
| `todo` | `doing` và ngược lại | Phụ trách, người giao, hoặc có `edit` | WorkspaceService.java:903-904 |
| `todo`, `doing` | `review` | Phụ trách nộp; có mô tả hoặc tệp; checklist xong | WorkspaceService.java:957-971 |
| `review` | `done` | Người giao hoặc người duyệt thay, không phải người phụ trách | WorkspaceService.java:983, 992 |
| `review` | `doing` | Như trên, bắt buộc lý do; mở lại mục checklist được chọn | WorkspaceService.java:985, 995-996 |
| `done` | (không đổi) | Không mở lại, không sửa | WorkspaceService.java:795 |

Quá hạn không phải trạng thái, được tính từ hạn khi hiển thị (TaskBoard.java:41-49). Không có trạng thái hủy hoặc tạm dừng việc.

### Văn bản đến

| Từ | Đến | Điều kiện | Chỗ trong mã |
|---|---|---|---|
| (mới) | Chờ xử lý | Ghi sổ thành công | WorkspaceService.java:1999 |
| Bất kỳ | Đã giao việc | Giao một việc gắn văn bản, hoặc phát hành bản nháp có gắn | WorkspaceService.java:870, 916 |

Dữ liệu mẫu còn có "Đang xử lý" (5), "Đã xử lý xong" (13), "Để biết" (6). **Không lệnh nào trong mã đặt ba trạng thái này**; chúng chỉ được tô màu (tags/docstatus.tag:6-7). Văn bản tạo trên hệ thống dừng ở "Đã giao việc" mãi mãi. Giao thêm việc cho văn bản "Đã xử lý xong" sẽ kéo nó về "Đã giao việc", vì mã không xét trạng thái cũ.

### Văn bản đi

| Từ | Đến | Ai, điều kiện | Chỗ trong mã |
|---|---|---|---|
| (mới) | Dự thảo | Người soạn, đã chọn người duyệt hợp lệ | WorkspaceService.java:2022-2026 |
| Dự thảo | Chờ trình duyệt | Người soạn | WorkspaceService.java:2043-2045 |
| Chờ trình duyệt | Đã duyệt nội dung | Người duyệt hoặc người duyệt thay | WorkspaceService.java:2055-2057 |
| Chờ trình duyệt | Dự thảo | Như trên, bắt buộc lý do | WorkspaceService.java:2061-2063 |
| Đã duyệt nội dung | Đã ký duyệt | Người duyệt; ký mô phỏng | WorkspaceService.java:2067-2069 |
| Đã ký duyệt | Đã ban hành | Người duyệt hoặc có `docImport`; lấy số từ sổ đi | WorkspaceService.java:2079-2083 |

### Lịch họp

| Từ | Đến | Điều kiện | Chỗ trong mã |
|---|---|---|---|
| (mới) | `scheduled` | Chủ trì là mình, hoặc có `assign` ở phòng người chủ trì | WorkspaceService.java:1619-1623 |
| `scheduled`, `changed` | `changed` | Người tổ chức đổi giờ; phản hồi của người dự trở về chờ | WorkspaceService.java:1660-1662 |
| Chưa hủy | `cancelled` | Người tổ chức, có lý do; không khôi phục được | WorkspaceService.java:1666-1668 |

Không có trạng thái "đang họp", "đã họp" hay "đã có kết luận" (nhãn trạng thái: WorkspacePage.java:35-36).

## 5. Trợ lý thực sự làm gì

**Không có AI.** Mô tả lớp ghi rõ "Không gọi dịch vụ AI nào" (Assistant.java:25). Tìm trong mã Java không thấy lời gọi HTTP ra ngoài, và `pom.xml` không có thư viện AI.

| Khả năng | Thực tế | Chỗ trong mã |
|---|---|---|
| Câu hỏi gợi ý | 8 câu cố định, mỗi câu là một bộ lọc viết sẵn | Assistant.java:44-52 |
| Câu hỏi tự gõ | Trình duyệt dò vài cụm từ để chuyển về câu cố định; không khớp thì máy chủ tìm **nguyên cả câu** trong tên, mô tả, trích yếu | assets/tro-ly.js:60-71; Assistant.java:279-311, 364-366 |
| Hiểu câu hỏi | Không. Không tách từ và không bỏ dấu, nên câu dài thường không ra kết quả | Assistant.java:364-366 |
| Tệp đính kèm | Chỉ đếm và xem trước trong trình duyệt, không gửi lên máy chủ, không đọc nội dung. Lịch sử hỏi cũng chỉ lưu ở trình duyệt, 90 ngày | assets/tro-ly.js:4, 74, 117-129 |
| Đôn đốc | Điền câu mẫu cho việc trễ do mình giao, gửi thành ý kiến trong việc | Assistant.java:478-485; assistant.jsp:131-134 |
| Tóm tắt văn bản, tách nhiệm vụ, tạo việc | Không có | |

Hai chỗ khác dễ bị hiểu nhầm là AI. "Đề xuất xử lý" ở trang văn bản là chuỗi cài sẵn của hai mẫu (IncomingSample.java:4-10), chép vào văn bản khi ghi sổ (WorkspaceService.java:1951-1954). "Tóm tắt giao ban" là câu ghép từ số đếm việc, trễ hạn, lịch (DocumentFollowUp.java:61-64).

## 6. Từ văn bản hoặc cuộc họp ra công việc

### 6.1. Trả lời nhanh

| Câu hỏi | Trả lời | Bằng chứng |
|---|---|---|
| Văn bản có ra được công việc không? | Có, người có quyền tự điền form | document-detail.jsp:11-12; WorkspaceService.java:863-872 |
| Một văn bản có nhiều việc được không? | Dữ liệu cho phép, văn bản giữ danh sách `tasks`. Trên web phải lặp lại form từng việc. Dữ liệu mẫu chỉ 1 văn bản có 2 việc | WorkspaceService.java:869 |
| Có tách sẵn nhiều nhiệm vụ từ một văn bản không? | Không. Mỗi mẫu có đúng một đề xuất | WorkspaceService.java:1952-1954 |
| Lịch họp có lưu kết luận không? | Không. Không có trường kết luận, biên bản, nhiệm vụ sau họp | WorkspaceService.java:1617, 1623 |
| Cuộc họp có ra được công việc không? | Không. Việc mới luôn có `event` bằng rỗng, trang lịch không có nút giao việc | WorkspaceService.java:855, 864; event-detail.jsp:36-55 |
| Xong hết việc thì văn bản có đóng không? | Không. Duyệt việc không đụng tới văn bản nguồn | WorkspaceService.java:991-1003 |

### 6.2. Luồng từ văn bản, từng bước

| Bước | Điều đang xảy ra | Hạn chế |
|---|---|---|
| 1. Văn thư ghi sổ | Form điền sẵn theo mẫu "có hạn" hoặc "cần xác nhận hạn" (incoming.jsp:7-29). Hệ thống tạo tên tệp giả, không có tệp thật (WorkspaceService.java:1941, 1999) | Nhập số, trích yếu khác thì **tóm tắt và đề xuất vẫn là của mẫu** (WorkspaceService.java:1951-1954), nên sai với văn bản thật |
| 2. Xác định phòng | Văn bản gán vào phòng văn thư có quyền nhập (WorkspaceService.java:1958-1966, 1999) | Không chọn được phòng xử lý hay người nhận |
| 3. Báo người có thẩm quyền | Báo mọi người có `assign` ở phòng đó (WorkspaceService.java:2001-2009) | Không có ý kiến chỉ đạo hay bút phê đi kèm |
| 4. Xem văn bản | Thẻ "Việc cần làm tiếp theo", đề xuất, việc và lịch liên quan (document-detail.jsp:23-108) | Không có tệp gốc để đối chiếu, chỉ tải được nội dung mẫu (document-detail.jsp:85-86) |
| 5. Giao việc | `/cong-viec/giao?doc=…` điền sẵn tên, kết quả cần nộp, phòng, hạn (task-form.jsp:13-35) | Checklist để trống (task-form.jsp:48). "Giao thêm" lại điền đúng đề xuất cũ. Văn bản không có đề xuất thì tên việc, hạn đều trống, dù văn bản có hạn |
| 6. Lưu | Tạo một việc, thêm vào danh sách việc của văn bản, đổi trạng thái, báo người nhận (WorkspaceService.java:864-874) | Không ghi lịch sử giao việc vào văn bản |
| 7. Làm, nộp, duyệt | Theo vòng đời ở mục 4; trang việc có liên kết về văn bản nguồn (task-detail.jsp:7-8) | Kết quả không tổng hợp ngược về văn bản, chỉ có số đếm |
| 8. Trả lời cơ quan gửi | Soạn văn bản đi riêng | Dịch vụ nhận liên kết tới việc và lịch (WorkspaceService.java:2027), form web không gửi (WorkflowServlet.java:229-233) |

### 6.3. DocumentFollowUp

Lớp này **chỉ đọc và tính lúc mở trang**, không lưu và không đổi trạng thái (DocumentFollowUp.java:15).

- Đếm việc xong, trễ, chờ duyệt trong phạm vi người xem (DocumentFollowUp.java:21-30). Hai người có quyền khác nhau có thể thấy tiến độ khác nhau cho cùng một văn bản.
- Tính nhãn hạn của văn bản (DocumentFollowUp.java:31-45), chọn một câu gợi ý theo luật: chưa có việc, xong hết, chờ duyệt, trễ, còn lại (DocumentFollowUp.java:46-58).
- Khi xong hết việc chỉ nhắc "Đối chiếu kết quả với yêu cầu của văn bản" (DocumentFollowUp.java:51), không có nút kết thúc văn bản.

### 6.4. Luồng từ cuộc họp

- Từ văn bản có thể mở form tạo lịch và chọn sẵn văn bản đó (document-detail.jsp:13-14; parts/event-fields.jspf:22-27). Hai bên được liên kết (WorkspaceService.java:1625-1628).
- Sau khi tạo, trang chi tiết lịch **không hiện văn bản liên quan** ở phần xem; chỉ người tổ chức thấy nó trong ô chọn của form sửa.
- Ô duy nhất có thể ghi kết quả họp là "Ghi chú" của lịch (parts/event-fields.jspf:28). Đây là văn bản tự do, chỉ người tổ chức sửa, không gắn người chịu trách nhiệm hay hạn.
- 7 công việc trong dữ liệu mẫu có mã lịch ở trường `event`, nhưng không trang nào đọc trường này và `createTask` không nhận nó (WorkspaceService.java:855).
- Muốn giao việc sau họp, người dùng phải mở form giao việc trống và gõ lại. Việc tạo ra không truy được về cuộc họp.

### 6.5. Phần đã có trong mã nhưng chưa nối ra web

| Phần có sẵn | Làm được gì | Vì sao chưa dùng được |
|---|---|---|
| `sugTasks`, `sugEvents` trong `approveImport` | Tạo **nhiều việc và lịch trong một lần** duyệt nhập, mỗi mục có người, hạn, phối hợp riêng (WorkspaceService.java:2010-2013) | Khởi tạo rỗng (WorkspaceService.java:1977); `registerIncoming` không truyền (WorkspaceService.java:1945-1948); form web không gọi `approveImport` (WorkflowServlet.java:68-117) |
| `recipient` của văn bản | Chỉ định người nhận và báo cho họ (WorkspaceService.java:1994, 2002) | Form tiếp nhận không có ô này |
| Tệp cho văn bản và lịch | Kiểm tra quyền và lưu tệp (WorkspaceService.java:2112-2117) | Web cố định loại là công việc (FilesServlet.java:58); hàm `upload` không có nơi gọi trên web (WorkspaceService.java:2136) |
| `requireRead`, `readBy` của lịch | Bắt người dự xác nhận đã đọc tài liệu (WorkspaceService.java:1614, 1688-1694) | Không có ô nhập và nút xác nhận |

### 6.6. Còn thiếu để đi trọn từ chỉ đạo đến kết quả

1. Tệp gốc của văn bản và nội dung đọc được từ tệp.
2. Bước lãnh đạo cho ý kiến và chuyển phòng xử lý.
3. Màn tách một văn bản thành nhiều nhiệm vụ, giao trong một lần, mỗi nhiệm vụ có phòng, người, hạn, căn cứ.
4. Kết luận họp có cấu trúc và liên kết hai chiều giữa cuộc họp với công việc.
5. Điều kiện và thao tác kết thúc văn bản; nhánh "để biết", không cần giao việc.
6. Liên kết văn bản đi trả lời với văn bản đến và công việc đã làm.
7. Nhắc hạn cho **văn bản** chưa giao việc: bộ nhắc chỉ duyệt danh sách công việc (WorkspaceService.java:1350).

## 7. Lưu trữ

| Nơi lưu | Vai trò thật | Chỗ trong mã |
|---|---|---|
| Biến `state` trong bộ nhớ | Nguồn xử lý cho mọi trang và lệnh; ghi toàn bộ ra kho sau mỗi lệnh | WorkspaceService.java:301-304, 674-682 |
| `app_snapshot` (PostgreSQL) | **Nguồn dữ liệu duy nhất được đọc lại** khi khởi động | PostgresStore.java:55-66 |
| `communes`, `departments`, `users`, `documents`, `tasks`, `calendar_events` | Bản sao: mỗi lần lưu xóa hết và chèn lại trong cùng giao dịch | PostgresStore.java:81-91 |
| `state.json` | Thay cho PostgreSQL khi không cấu hình cơ sở dữ liệu | config/DemoApplication.java:61-63 |
| Thư mục `files/` | Nội dung tệp đính kèm, cả khi dùng PostgreSQL; phải sao lưu riêng | WorkspaceService.java:2153-2157 |

- Sửa trực tiếp bảng `tasks` hay `documents` không có tác dụng, và sẽ mất ở lần lưu sau. Các hàm đọc DAO chỉ thấy được gọi trong kiểm thử (PostgresStoreTest.java:66-71).
- Bảng quan hệ không có checklist, lần nộp, lịch sử, phối hợp, người dự họp, ủy quyền, thông báo, tệp. `tasks.doc_id` có (docs/database/database.sql:65) nhưng không có khóa ngoại.

## 8. Điểm nghẽn, trùng lặp, thiếu sót

### Quan sát được trong mã

| # | Vấn đề | Bằng chứng |
|---|---|---|
| 1 | Một số phiên bản chung cho toàn hệ thống. Hai người ở hai xã sửa hai việc khác nhau, người gửi sau vẫn bị báo "Dữ liệu đã thay đổi" | WorkspaceService.java:673, 677 |
| 2 | Mỗi lệnh khóa toàn dịch vụ, chép toàn bộ dữ liệu rồi ghi lại toàn bộ; mở trang cũng chép toàn bộ | WorkspaceService.java:655-657, 674, 603 |
| 3 | Văn bản đến không có điểm kết thúc | WorkspaceService.java:870, 916, 991-1003 |
| 4 | Tóm tắt và đề xuất không theo văn bản đã nhập | WorkspaceService.java:1951-1954 |
| 5 | Sửa lịch gắn nhiều văn bản chỉ giữ lại một, vì form gửi một văn bản. Dữ liệu mẫu có 1 lịch như vậy | WorkflowServlet.java:189-193; WorkspaceService.java:1647 |
| 6 | Bỏ văn bản khỏi lịch không xóa liên kết ở phía văn bản, mã chỉ thêm | WorkspaceService.java:1655-1658 |
| 7 | Người duyệt thay không thấy văn bản đi trong số đếm ở menu, dù có quyền duyệt | Nav.java:47-48; WorkspaceService.java:2040 |
| 8 | Việc chờ duyệt nằm hai nơi: `/cho-duyet` chỉ có kết quả công việc, văn bản đi ở trang riêng | TaskServlet.java:48-61; Nav.java:54, 68 |
| 9 | Đã giao rồi thì web không sửa được tên, nội dung, ưu tiên, người phối hợp, người phụ trách, dù dịch vụ cho phép | WorkflowServlet.java:176-180; task-detail.jsp:209-216; WorkspaceService.java:877 |
| 10 | Trợ lý đọc `createdBy` của văn bản đi, dữ liệu lưu `author`, nên không hiện người soạn | Assistant.java:505; WorkspaceService.java:2022 |
| 11 | Báo cáo tính trên mọi việc từ trước tới nay, không chọn tháng, quý | ReportServlet.java:21-24 |
| 12 | Mã phòng `vhxh` viết cứng làm giá trị dự phòng, xã khác không có phòng này | WorkspaceService.java:615, 1711, 1965, 1979 |
| 13 | Viết trùng: gắn văn bản với việc (2 nơi), nhãn trạng thái việc (2 nơi, chữ khác nhau), tìm kiếm (3 nơi) | WorkspaceService.java:866-872, 911-918; Assistant.java:67-68, 278-311; WorkspacePage.java:29-30; DashboardServlet.java:28-59; DocumentServlet.java:70-71 |
| 14 | Bàn giao không chuyển văn bản đến có người nghỉ là người nhận; mã chỉ xét văn bản đi | WorkspaceService.java:1525-1533 |

### Suy đoán, chưa kiểm chứng

- Vấn đề 1 và 2 sẽ gây khó chịu khi nhiều người dùng cùng lúc. Chưa đo tải nên chưa biết ngưỡng.
- Tóm tắt sai (vấn đề 4) có thể khiến lãnh đạo giao nhầm việc. Chưa quan sát người dùng thật.
- Các trạng thái chỉ có trong dữ liệu mẫu có vẻ là ý định thiết kế ban đầu chưa làm xong. Không có tài liệu xác nhận.
- `sugTasks` có vẻ là phần còn lại của ý tưởng đọc văn bản tự động. Không thấy kiểm thử cho nhánh tạo nhiều việc.
- Bản đang chạy trên máy chủ có thể khác commit này. Chưa đối chiếu.
