package vn.ubnd.doan.model;

import com.google.gson.JsonObject;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import vn.ubnd.doan.service.J;

// Nhãn và trạng thái của yêu cầu hỗ trợ, góp ý
public final class Support {
    public static final Map<String, String> SUPPORT_TYPES = Access.ordered("error", "Lỗi khi sử dụng", "account",
        "Tài khoản, đăng nhập",
        "data", "Số liệu không đúng", "guide", "Hỏi cách làm", "other", "Việc khác");
    public static final Map<String, String> FEEDBACK_TYPES = Access.ordered("idea", "Góp ý", "bug", "Báo lỗi", "complaint",
        "Phản ánh");
    public static final Map<String, String> LEVELS = Access.ordered("low", "Thấp", "med", "Vừa", "high", "Gấp");
    // Các phần dữ liệu quản trị được xin xem
    public static final List<String> SCOPES = List.of("Báo cáo điều hành (chỉ xem)", "Cấu hình hiển thị báo cáo",
        "Cấu hình thông báo email");

    private Support() {}

    public static Map<String, String> types(String kind) { return kind.equals("support") ? SUPPORT_TYPES : FEEDBACK_TYPES; }

    public static String status(String kind, String status) {
        return switch (status) {
            case "new" -> "Mới";
            case "doing" -> kind.equals("support") ? "Đang xử lý" : "Đang xem xét";
            case "waiting" -> "Chờ xã trả lời";
            case "solved" -> "Đã xử lý";
            case "closed" -> "Đã đóng";
            default -> "";
        };
    }

    // Quá giờ mà quản trị chưa trả lời lần nào
    public static boolean late(JsonObject ticket, LocalDateTime now) {
        LocalDateTime due = Views.parse(J.s(ticket, "replyDue"), java.time.LocalTime.MIN);
        return due != null && due.isBefore(now) && J.s(ticket, "firstReplyAt").isBlank()
            && Set.of("new", "doing").contains(J.s(ticket, "status"));
    }

    // Phiếu kèm nhãn để hiện lên trang
    public static Map<String, Object> row(JsonObject ticket, LocalDateTime now) {
        String kind = J.s(ticket, "kind"), status = J.s(ticket, "status");
        Map<String, Object> row = Views.map(ticket);
        row.put("typeLabel", types(kind).getOrDefault(J.s(ticket, "type"), ""));
        row.put("levelLabel", LEVELS.getOrDefault(J.s(ticket, "level"), ""));
        row.put("statusLabel", status(kind, status));
        row.put("glyph", switch (status) {
            case "doing" -> "doing";
            case "waiting" -> "review";
            case "solved", "closed" -> "done";
            default -> "todo";
        });
        row.put("late", late(ticket, now));
        return row;
    }
}
