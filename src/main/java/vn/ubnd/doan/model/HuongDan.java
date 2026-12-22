package vn.ubnd.doan.model;

import java.util.List;
import java.util.Map;

// Cách dùng từng trang, hiện khi bấm nút Cách dùng trang này. Khóa là tên tệp JSP; muc là phần đọc thêm ở trang Hướng dẫn
public record HuongDan(String ten, List<String> buoc, String muc) {
    private static final Map<String, HuongDan> TRANG = Map.ofEntries(
        trang("home", "Tổng quan", "", "Việc cần làm ngay nằm ở giữa trang, trễ hạn xếp trước.",
            "Bấm vào tên việc, văn bản hoặc lịch để mở chi tiết.", "Số đỏ ở menu trái là số mục đang chờ bạn.",
            "Muốn xem hết các mục đang chờ thì mở Việc cần xử lý."),
        trang("can-xu-ly", "Việc cần xử lý", "", "Trang gom mọi thứ đang chờ bạn: việc trễ, việc chờ duyệt, văn bản và lời mời họp.",
            "Bấm một dòng để mở và xử lý.", "Xử lý xong thì dòng đó tự biến mất."),
        trang("tasks", "Công việc", "lam", "Chọn phạm vi ở menu trái: việc tôi giao, việc của tôi hoặc việc của phòng.",
            "Lọc theo trạng thái, mức ưu tiên, hoặc gõ từ khóa để tìm.", "Đổi giữa dạng danh sách và dạng bảng cột ở góc phải.",
            "Bấm tên việc để xem đầu việc, tệp và trao đổi."),
        trang("task-form", "Giao công việc", "giao", "Ghi tên việc, kết quả cần nộp và các đầu việc.",
            "Chọn văn bản nguồn trong kho hoặc thêm tệp từ máy, bấm Xem trước để kiểm tra.", "Chọn một người phụ trách, thêm người phối hợp nếu cần.",
            "Đặt hạn và mức ưu tiên rồi bấm Giao việc. Chưa xong thì Lưu nháp."),
        trang("task-detail", "Chi tiết công việc", "lam", "Đọc yêu cầu, hạn và tệp kèm theo.",
            "Đánh dấu từng đầu việc khi làm xong. Cần hỏi thêm thì viết ở mục Trao đổi.", "Người phụ trách đính kèm tệp rồi nộp kết quả.",
            "Người duyệt chọn duyệt hoặc trả lại, trả lại phải ghi lý do."),
        trang("approvals", "Chờ tôi duyệt", "duyet", "Chọn một mục ở danh sách.", "Xem tệp kết quả và các đầu việc đã làm.",
            "Bấm duyệt nếu đạt. Chưa đạt thì trả lại và ghi rõ cần bổ sung gì."),
        trang("documents", "Kho văn bản", "van-ban", "Chọn văn bản đến hoặc văn bản đi ở menu trái.",
            "Tìm theo số hiệu, trích yếu, nơi gửi, hoặc lọc theo trạng thái.", "Bấm vào văn bản để đọc, chuyển xử lý hoặc giao việc từ văn bản đó."),
        trang("incoming", "Tiếp nhận văn bản đến", "van-ban", "Thả tệp Word, PDF hoặc .txt vào khung trên cùng.",
            "Phần mềm đọc tệp rồi điền số ký hiệu, ngày, nơi gửi, trích yếu, hạn và các nhiệm vụ.",
            "Kiểm tra lại từng ô, sửa chỗ chưa đúng.", "Bấm Ghi sổ đến. Tệp gốc được lưu cùng văn bản."),
        trang("document-detail", "Chi tiết văn bản", "van-ban", "Bấm Xem trước để đọc tệp ngay trên trang.",
            "Người có quyền chuyển xử lý chọn một người chủ trì và những người phối hợp.", "Giao việc từ văn bản để việc và văn bản nối với nhau.",
            "Mọi việc xong thì ghi kết quả và kết thúc văn bản."),
        trang("outgoing", "Soạn văn bản đi", "van-ban-di", "Chọn mẫu theo loại văn bản rồi gõ thẳng trên trang giấy A4.",
            "Bấm nút chỗ trống trên thanh công cụ để đi tới từng dấu ba chấm cần điền.", "Xem mục Soát thể thức, đủ hết thì bấm Lưu và trình duyệt.",
            "Lãnh đạo ký xong, văn thư cấp số và ngày. In hoặc tải Word ở trang chi tiết văn bản."),
        trang("calendar", "Lịch công tác", "lich", "Đổi giữa ngày, tuần, tháng và danh sách ở góc phải.",
            "Bấm Tạo lịch, khung nhập trượt ra từ bên phải.", "Kèm giấy mời: chọn văn bản trong kho hoặc tệp từ máy.",
            "Bấm vào một lịch để xem, trả lời mời hoặc ghi kết luận."),
        trang("event-detail", "Chi tiết lịch", "hop", "Xem giờ, địa điểm, người dự và tệp kèm theo.",
            "Người được mời chọn tham dự hoặc báo vắng kèm lý do.", "Sau cuộc họp, người chủ trì dán kết luận vào để tách thành các việc.",
            "Bấm Lịch công tác ở đầu trang để quay lại đúng ngày."),
        trang("report", "Báo cáo và chấm KPI", "bao-cao", "Chọn kỳ, phòng, cán bộ rồi bấm Xem.",
            "Bảng chấm điểm xếp từ cao xuống thấp, có ba phần: đúng hạn, hoàn thành, chất lượng.",
            "Bấm nút hình con mắt để xem từng việc đã được tính điểm.", "Xuất Excel hoặc in để đưa vào hồ sơ đánh giá."),
        trang("staff", "Danh bạ và lịch cán bộ", "", "Tìm theo tên, chức danh hoặc phòng.",
            "Xem ai đang rảnh, đang họp và giữ bao nhiêu việc.", "Người có quyền có thể mời cán bộ mới hoặc sửa thông tin."),
        trang("handover", "Bàn giao", "vang", "Chọn người bàn giao và người nhận.", "Xem lại danh sách việc, văn bản, lịch sẽ chuyển.",
            "Xác nhận để chuyển tất cả trong một lần."),
        trang("access", "Ủy quyền", "vang", "Bấm Cấp ủy quyền, khung nhập trượt ra từ bên phải.",
            "Chọn người nhận, quyền được giao, ngày bắt đầu và kết thúc, ghi lý do.", "Quyền tự hết khi đến ngày kết thúc. Cần dừng sớm thì bấm Thu hồi."),
        trang("settings", "Cài đặt đơn vị", "", "Các mục ở đây áp dụng cho cả đơn vị.", "Bấm công tắc là lưu ngay.",
            "Tắt công tắc chính của một nhóm thì các mục bên trong tạm dừng theo."),
        trang("personal", "Hồ sơ và cài đặt của tôi", "", "Chọn mục ở menu của trang: hồ sơ, bảo mật, thông báo, giao diện, quyền.",
            "Ở Email và bảo mật, xác minh email để nhận mã đăng nhập.", "Ở Thông báo, bật thông báo đẩy để được báo cả khi đã đóng trang.",
            "Ở Giao diện, đổi cỡ chữ và nền tối."),
        trang("notifications", "Thông báo", "", "Thông báo mới nằm trên cùng, chưa đọc có chấm đỏ.",
            "Bấm vào thông báo để mở việc, văn bản hoặc lịch liên quan.", "Đổi loại thông báo muốn nhận ở menu tên bạn, mục Thông báo."),
        trang("search", "Tìm kiếm", "", "Gõ ít nhất 2 ký tự: tên việc, số hiệu văn bản, tên lịch hoặc cán bộ.",
            "Kết quả chia theo loại và chỉ gồm những gì bạn được xem."),
        trang("assistant", "Trợ lý công vụ", "meo", "Bấm một câu gợi ý hoặc tự gõ câu hỏi.",
            "Bấm dấu cộng để thêm tệp hoặc ảnh. Trợ lý đọc được chữ trong tệp Word, PDF và .txt.", "Kết quả tra cứu nằm ở khung bên phải, bấm để mở."),
        trang("tickets", "Hỗ trợ và góp ý", "", "Bấm tạo mới, chọn loại và mô tả vấn đề.", "Kèm ảnh chụp màn hình nếu có.",
            "Theo dõi câu trả lời ngay trong phiếu."),
        trang("ticket", "Chi tiết phiếu", "", "Đọc trao đổi từ trên xuống, mới nhất ở cuối.", "Viết thêm nếu cần bổ sung thông tin.",
            "Đã ổn thì đóng phiếu, chưa ổn thì mở lại."),
        trang("guide", "Hướng dẫn", "", "Chọn phần cần đọc ở cột trái.", "Trong mỗi trang khác cũng có nút Cách dùng cho riêng trang đó."),
        trang("admin-home", "Tổng quan quản trị", "", "Xem số đơn vị, tài khoản và phiếu đang chờ.", "Bấm vào mục cần xử lý để mở."),
        trang("admin-communes", "Đơn vị", "", "Tìm xã, phường trong danh sách.", "Bấm tên đơn vị để xem tài khoản và tình trạng dùng."),
        trang("admin-commune", "Chi tiết đơn vị", "", "Xem thông tin và lãnh đạo của đơn vị.", "Tạm dừng đơn vị khi cần, cán bộ của đơn vị đó sẽ không vào được."),
        trang("admin-accounts", "Tài khoản", "", "Tìm theo tên, email hoặc đơn vị.", "Khóa, mở khóa hoặc mời lại tài khoản ở cuối mỗi dòng."),
        trang("admin-tickets", "Phiếu từ các đơn vị", "", "Phiếu mới nằm trên cùng.", "Mở phiếu để nhận xử lý, trả lời và đổi trạng thái."),
        trang("admin-grants", "Cấp quyền", "", "Chọn quản trị viên, quyền và thời hạn.", "Thu hồi khi không còn cần. Mọi lần cấp đều được ghi nhật ký."),
        trang("admin-logs", "Nhật ký", "", "Lọc theo ngày, người hoặc thao tác.", "Nhật ký chỉ để xem, không sửa hay xóa được."));

    // Hướng dẫn của một trang, trang không có thì trả null
    public static HuongDan cua(String trang) { return TRANG.get(trang); }

    private static Map.Entry<String, HuongDan> trang(String khoa, String ten, String muc, String... buoc) {
        return Map.entry(khoa, new HuongDan(ten, List.of(buoc), muc));
    }
}
