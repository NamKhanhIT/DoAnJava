# Hướng dẫn đọc code

Tài liệu này dành cho người mới mở dự án lần đầu. Đọc hết khoảng 15 phút là biết sửa một chức năng thì mở tệp nào.

## 1. Phần mềm chạy như thế nào

Người dùng bấm một nút, yêu cầu đi qua năm chỗ:

```
Trình duyệt
   |
   v
SessionFilter          đã đăng nhập chưa, form có hợp lệ không
   |
   v
...Servlet             nhận yêu cầu (thư mục controller)
   |
   v
WorkspaceService       kiểm tra quyền, sửa dữ liệu (thư mục service)
   |
   v
StateStore             lưu xuống tệp JSON hoặc PostgreSQL (thư mục dal)
   |
   v
Trang .jsp             hiện kết quả (thư mục WEB-INF/views)
```

Có hai loại yêu cầu:

- **Mở trang (GET)**: Servlet lấy dữ liệu, gửi sang JSP. Không sửa gì.
- **Bấm nút lưu (POST)**: gần như mọi nút gửi tới một địa chỉ là `/thao-tac`, kèm tên lệnh, ví dụ `createTask`. Lưu xong thì quay về trang đang xem.

## 2. Mỗi thư mục làm gì

Tất cả nằm trong `src/main/java/vn/ubnd/doan/`.

| Thư mục | Làm gì |
| --- | --- |
| `controller` | Nhận yêu cầu từ trình duyệt, chọn trang JSP để hiện |
| `service` | Quy tắc nghiệp vụ: ai được làm gì, làm xong thì dữ liệu đổi ra sao |
| `model` | Sắp xếp dữ liệu để hiện lên trang: bảng việc, lịch, báo cáo, menu |
| `dal` | Đọc và ghi dữ liệu |
| `filter` | Chặn người chưa đăng nhập |
| `config` | Chạy khi phần mềm khởi động, hẹn giờ nhắc việc |

Phần giao diện nằm trong `src/main/webapp/`:

| Thư mục | Làm gì |
| --- | --- |
| `WEB-INF/views` | Các trang `.jsp` |
| `WEB-INF/views/parts` | Mảnh dùng chung: đầu trang, cuối trang, biểu mẫu |
| `WEB-INF/tags` | Thẻ tự viết, ví dụ ô chọn nhiều cán bộ |
| `assets` | CSS, JavaScript, ảnh, phông chữ |

## 3. Các tệp trong `service`

`WorkspaceService` giữ dữ liệu, kiểm tra quyền và nhận lệnh. Mỗi chức năng nằm ở một tệp riêng:

| Tệp | Chức năng |
| --- | --- |
| `DangNhap` | Đăng nhập, mã xác minh, đăng xuất, kích hoạt tài khoản |
| `CongViec` | Giao, làm, nộp, duyệt, trả lại, nhắc khẩn |
| `VanBan` | Quyền xem văn bản, chuyển xử lý, kết thúc |
| `VanBanDen` | Ghi sổ văn bản đến |
| `VanBanDi` | Soạn, trình, duyệt, ký, cấp số |
| `KetLuanHop` | Tách kết luận thành các việc |
| `LichHop` | Lịch công tác, trả lời lời mời |
| `PhongBan` | Tạo, sửa, ngừng dùng phòng ban |
| `LoiMoi` | Mời cán bộ, liên kết kích hoạt |
| `UyQuyen` | Cấp quyền, thu hồi quyền |
| `BanGiao` | Bàn giao việc của người nghỉ |
| `NhacViec` | Nhắc hạn tự động, nhắc theo giờ riêng |
| `ThongBao` | Gửi thông báo trong phần mềm |
| `CaiDat` | Hồ sơ, cài đặt cá nhân, cài đặt đơn vị |
| `TepTin` | Tải tệp lên, kiểm tra, tải về |
| `Tickets` | Phiếu hỗ trợ, góp ý |
| `XemDuLieuXa` | Quản trị xin xem dữ liệu của xã |
| `AdminDesk` | Khóa, mở khóa tài khoản, số liệu khu quản trị |
| `DuLieuBanDau` | Nạp dữ liệu mẫu ở lần chạy đầu |

Các tệp này viết giống nhau: có một biến `s` là `WorkspaceService`, cần dữ liệu thì gọi `s`.

## 4. Vài cách viết gặp nhiều

`J` là lớp phụ để đọc JSON. Nhớ mấy hàm này là đọc được hầu hết code:

| Viết | Nghĩa |
| --- | --- |
| `J.s(viec, "title")` | Lấy chữ ở ô `title`, không có thì trả chuỗi rỗng |
| `J.n(viec, "progress")` | Lấy số |
| `J.b(viec, "read")` | Lấy đúng hoặc sai |
| `J.a(viec, "files")` | Lấy danh sách |
| `J.o(viec, "returned")` | Lấy đối tượng con |
| `J.obj("ten", "An", "tuoi", 20)` | Tạo đối tượng mới |
| `J.check(dieuKien, 403, "FORBIDDEN", "Câu báo lỗi")` | Điều kiện sai thì dừng và báo lỗi |

Trong các tệp `service`:

| Viết | Nghĩa |
| --- | --- |
| `u` | Người đang đăng nhập |
| `s.list("tasks")` | Tất cả công việc |
| `s.find("tasks", id)` | Tìm một việc theo mã |
| `s.has(u, "assign", phong)` | Người này có quyền giao việc ở phòng đó không |
| `s.history(viec, u, "edit", "...")` | Thêm một dòng vào lịch sử |

Các danh sách dữ liệu: `users` cán bộ, `depts` phòng ban, `tasks` công việc, `docs` văn bản, `events` lịch, `grants` ủy quyền, `notifs` thông báo, `tickets` phiếu hỗ trợ, `communes` xã.

Trạng thái công việc: `draft` bản nháp, `todo` chưa làm, `doing` đang làm, `review` chờ duyệt, `done` xong.

Quyền: `view` xem, `edit` sửa, `assign` giao việc, `approve` duyệt, `docImport` tiếp nhận văn bản, `regrant` cấp tiếp quyền, `orgSettings` cài đặt đơn vị và phòng ban, `handover` bàn giao, `export` xuất báo cáo. Danh sách đủ ở `model/Access.java`.

## 5. Đọc thử một chức năng: tạo phòng ban

Mở lần lượt sáu chỗ sau. Chức năng này ngắn nhất nên hợp để đọc đầu tiên.

1. `WEB-INF/views/phong-ban.jsp` là trang danh sách.
2. `WEB-INF/views/parts/phong-form.jspf` là biểu mẫu. Dòng `<input name="action" value="saveDept">` cho biết tên lệnh.
3. `controller/WorkflowServlet.java`, hàm `arguments`: tìm `saveDept` để thấy những ô nào được gửi đi.
4. `service/WorkspaceService.java`, hàm `dispatch`: tìm `saveDept` để thấy lệnh gọi hàm nào.
5. `service/PhongBan.java`, hàm `save`: kiểm tra quyền, kiểm tra tên và ký hiệu, rồi thêm phòng.
6. `src/test/java/.../service/PhongBanTest.java`: mỗi ca kiểm thử là một ví dụ về cách dùng.

Hàm `command` trong `WorkspaceService` lo phần còn lại: lưu dữ liệu, ghi nhật ký. Có lỗi giữa chừng thì trả dữ liệu về như cũ.

## 6. Muốn sửa thì mở tệp nào

Cách nhanh nhất: tìm chữ trên nút trong `WEB-INF/views`, xem tên lệnh ở ô `action`, rồi tìm tên lệnh đó trong hàm `dispatch`.

| Muốn sửa | Mở |
| --- | --- |
| Chữ, nút, ô nhập trên trang | Tệp `.jsp` cùng tên trang |
| Màu, khoảng cách | `assets/css`, tệp cùng tên khu vực |
| Menu trái | `model/Nav.java` |
| Câu thông báo màu xanh sau khi lưu | `controller/Web.java`, hàm `successMessage` |
| Điều kiện được phép làm, câu báo lỗi | Tệp chức năng trong `service` |
| Cách tính điểm KPI | `model/Reports.java` |
| Mẫu và thể thức văn bản | `resources/mau-van-ban.json`, `model/TheThuc.java` |
| Các bước ở nút Cách dùng | `model/HuongDan.java` |

## 7. Thêm một nút mới

Ví dụ thêm nút ghim công việc:

1. Trong JSP, viết `<form>` gửi tới `/thao-tac`, có ô ẩn `action` là `pinTask` và ô `id`.
2. Trong `WorkflowServlet.arguments`, thêm `case "pinTask" -> List.of(id);`
3. Trong `WorkspaceService.dispatch`, thêm `case "pinTask" -> congViec.pin(u, J.argString(args, 0));`
4. Trong `CongViec`, viết hàm `pin`: kiểm tra quyền trước, sửa dữ liệu sau.
5. Viết một ca kiểm thử, rồi chạy lại toàn bộ.

## 8. Dữ liệu lưu ở đâu

Toàn bộ dữ liệu là một khối JSON. Trên máy cá nhân nó nằm ở thư mục `data/`, trên máy chủ nằm trong PostgreSQL. `StateStore` là điểm chung, có hai lớp làm việc này: `JsonFileStore` và `PostgresStore`.

Mỗi lần lưu, số phiên bản tăng một. Hai người cùng sửa một lúc thì người lưu sau được báo tải lại trang, không ai ghi đè lên ai.

## 9. Chạy và kiểm thử

- Chạy: xem đầu tệp [README](../README.md).
- Kiểm thử: `.\scripts\Test-Doan.ps1`
- Muốn biết từng chức năng dùng thế nào: [Hướng dẫn thao tác](huong-dan-thao-tac.md).
