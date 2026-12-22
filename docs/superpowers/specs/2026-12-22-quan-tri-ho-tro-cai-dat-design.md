# Thiết kế: khu quản trị, hỗ trợ, góp ý, menu người dùng và cài đặt

Khánh duyệt ngày 22/12/2026 ("Cách bạn đề xuất", phân quyền theo cách A). Nhánh `namkhanh/giaodienmoi`.

## Mục đích

Khu quản trị hiện chỉ có ba trang, xã không gửi được yêu cầu hỗ trợ, và nhiều chức năng xét theo chức danh thay vì theo quyền được cấp. Phần này làm khu quản trị đầy đủ, cho cán bộ gửi hỗ trợ và góp ý, gom việc cá nhân vào menu người dùng, và đưa mọi chức năng mới vào cơ chế Ủy quyền.

## Không làm

Đặt lại mật khẩu, nhắn tin Zalo và SMS, gửi bản tin qua email, đổi email đăng nhập, sao lưu dữ liệu từ trang web.

## Các cách phân quyền đã cân nhắc

| Cách | Được | Mất |
|---|---|---|
| **A. Thêm quyền vào Ủy quyền đang có (chọn)** | Một cơ chế duy nhất, có thời hạn và thu hồi, ai được cấp thì làm được | Phải chuyển dữ liệu cũ |
| B. Bảng vai trò cố định | Dễ vẽ | Không ủy quyền được khi đi vắng, trùng với Ủy quyền |

## Quyền mới

| Mã | Tên hiện trên trang | Mở việc gì |
|---|---|---|
| `orgSettings` | Cài đặt đơn vị | Trang Cài đặt |
| `handover` | Bàn giao, khóa tài khoản | Bàn giao, khôi phục tài khoản, đăng xuất phiên của cán bộ |
| `dataAccess` | Cho quản trị xem dữ liệu | Duyệt, thu hồi quyền xem; thấy mọi yêu cầu hỗ trợ của xã |
| `qtDonVi` | Quản lý đơn vị | Thêm, sửa, tạm dừng xã |
| `qtTaiKhoan` | Quản lý tài khoản | Tạo lãnh đạo xã, thêm quản trị viên, khóa, mở, đăng xuất |
| `qtHoTro` | Xử lý hỗ trợ | Yêu cầu hỗ trợ, xin xem dữ liệu |
| `qtGopY` | Xử lý góp ý | Góp ý, phản ánh |
| `qtCapQuyen` | Cấp quyền quản trị | Trang Cấp quyền |
| `qtNhatKy` | Xem nhật ký | Thao tác của mọi quản trị viên |

- Không cấp được quyền mình không có, không cấp lâu hơn hạn của mình, không tự cấp cho mình.
- Lãnh đạo xã đang có quyền cấp tiếp được thêm ba quyền đầu khi nâng dữ liệu cũ. Quản trị viên đầu tiên (`ad1`) có đủ quyền quản trị.
- Quyền quản trị chỉ cấp cho quản trị viên, quyền của xã chỉ cấp trong xã. Quản trị viên không bao giờ thấy công việc, văn bản, lịch của xã.
- Ba quyền của xã trừ `handover` có hiệu lực cho cả xã, không theo phòng.

## Hỗ trợ và góp ý

Dùng chung một loại hồ sơ `tickets`, khác nhau ở `kind`: `support` hoặc `feedback`.

- Hỗ trợ: chọn loại, mức độ (Thấp, Vừa, Gấp), tiêu đề, mô tả, một ảnh. Hạn trả lời lần đầu: Gấp 4 giờ, Vừa 24 giờ, Thấp 72 giờ.
- Góp ý: chọn Góp ý, Báo lỗi hoặc Phản ánh, tiêu đề, nội dung, một ảnh.
- Trạng thái hỗ trợ: Mới, Đang xử lý, Chờ xã trả lời, Đã xử lý, Đóng. Góp ý: Mới, Đang xem xét, Đã xử lý, Đóng.
- Quản trị trả lời, chuyển người xử lý, đổi trạng thái. Chuyển sang Chờ xã trả lời, Đã xử lý hoặc Đóng thì phải ghi nội dung.
- Xã trả lời khi đang chờ hoặc đã xử lý thì hồ sơ quay về Đang xử lý. Đã đóng thì không trả lời được.
- Người gửi chấm 1 đến 5 điểm khi đã xử lý; chấm xong thì đóng. Người gửi cũng tự đóng được.
- Người gửi thấy hồ sơ của mình. Người có `dataAccess` thấy mọi yêu cầu hỗ trợ của xã. Góp ý chỉ người gửi và quản trị thấy.
- Cần xem dữ liệu thì quản trị xin ngay trong yêu cầu: phạm vi, số giờ. Người có `dataAccess` cho phép hoặc từ chối, thu hồi lúc nào cũng được.
- Mỗi lần có trả lời hoặc đổi trạng thái thì báo cho bên kia trong phần mềm.

## Menu người dùng

Bấm tên mở menu: Hồ sơ, Email và bảo mật, Thông báo, Giao diện, Quyền của tôi, Góp ý, Đăng xuất. Quản trị viên có cùng menu, trừ Góp ý.

**Xác minh email.** Nhập email nhận mã và mật khẩu hiện tại, nhận mã 6 số, hết hạn sau 10 phút, sai 5 lần thì phải gửi lại, 5 lần gửi trong một giờ. Xác minh xong thì mã đăng nhập gửi về địa chỉ đó. Khóa dịch vụ gửi thư nằm trong `mail.local.properties` do Khánh tự điền, không đưa lên Git. Chưa có khóa thì bản chạy trên máy hiện mã trên màn hình như hiện nay.

## Thông báo và Cài đặt

- Thông báo (cá nhân): bốn nhóm Báo trong phần mềm, Nhắc hạn, Giờ yên lặng, Bản tin. Mỗi nhóm có công tắc chính; tắt thì các mục con mờ đi và không có tác dụng, nhưng giữ nguyên lựa chọn. Gạt là lưu ngay.
- Bản tin sáng gửi các ngày làm việc theo giờ đã chọn, tổng kết tuần gửi 16:30 thứ Sáu. Không có gì để báo thì không gửi.
- Cài đặt (đơn vị): giờ làm việc; nhóm Nhắc hạn cho cả xã (báo người giao khi quá hạn, nhắc văn bản chưa giao); Trợ lý. Mục nào không có tác dụng thì bỏ khỏi trang.

## Khu quản trị

Tổng quan (việc cần làm, tình hình các xã, hoạt động gần đây; không dùng dãy thẻ số), Đơn vị, Tài khoản, Hỗ trợ, Góp ý, Cấp quyền, Nhật ký. Mục không có quyền thì ẩn khỏi menu và trả 403. Số tài khoản, dung lượng, lần dùng gần nhất tính từ dữ liệu thật. Không khóa được chính mình và quản trị viên gốc.

## Coi là xong khi

Kiểm thử, `Check-Csp.ps1`, `Smoke-Doan.ps1` đạt; mọi trang mới đã xem ảnh ở 1440px và 390px, không tràn ngang; đã đi hết luồng hỗ trợ bằng hai vai trên trình duyệt.
