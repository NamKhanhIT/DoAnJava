package vn.ubnd.doan.model;

import com.google.gson.JsonObject;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import vn.ubnd.doan.service.J;

// Ủy quyền: nhãn quyền, trạng thái hiệu lực và chiều cấp/nhận của từng ủy quyền
public final class Access {
    public static final Map<String, String> PERMS = ordered(
        "view", "Xem", "edit", "Sửa", "assign", "Giao việc", "changeDue", "Đổi hạn", "changeAssignee", "Đổi người làm",
        "approve", "Duyệt kết quả", "export", "Xuất báo cáo", "regrant", "Cấp tiếp quyền", "docImport", "Tiếp nhận văn bản",
        "orgSettings", "Cài đặt đơn vị", "handover", "Bàn giao, khóa tài khoản", "dataAccess", "Cho quản trị xem dữ liệu");
    public static final Map<String, String> ADMIN_PERMS = ordered("qtDonVi", "Quản lý đơn vị", "qtTaiKhoan", "Quản lý tài khoản",
        "qtHoTro", "Xử lý hỗ trợ", "qtGopY", "Xử lý góp ý", "qtCapQuyen", "Cấp quyền quản trị", "qtNhatKy", "Xem nhật ký");

    private Access() {}

    public static String label(String perm) { return PERMS.getOrDefault(perm, ADMIN_PERMS.getOrDefault(perm, perm)); }

    // Danh sách ủy quyền, mới nhất trước
    public static List<Map<String, Object>> grants(List<JsonObject> grants, String uid, LocalDate today) {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (JsonObject grant : grants) {
            Map<String, Object> row = Views.map(grant);
            String state;
            LocalDate start = date(J.s(grant, "start"));
            LocalDate end = date(J.s(grant, "end"));
            if (grant.has("revoked") && grant.get("revoked").isJsonObject()) state = "revoked";
            else if (start != null && start.isAfter(today)) state = "upcoming";
            else if (end != null && end.isBefore(today)) state = "expired";
            else if (grant.has("effective") && !J.b(grant, "effective")) state = "expired";
            else state = "active";
            row.put("state", state);
            row.put("stateLabel", switch (state) {
                case "revoked" -> "Đã thu hồi";
                case "upcoming" -> "Chưa hiệu lực";
                case "expired" -> "Hết hạn";
                default -> "Đang hiệu lực";
            });
            row.put("direction", uid.equals(J.s(grant, "to")) ? "in" : uid.equals(J.s(grant, "from")) ? "out" : "other");
            List<String> labels = new ArrayList<>();
            J.a(grant, "perms").forEach(perm -> labels.add(label(perm.getAsString())));
            row.put("permLabels", labels);
            rows.add(row);
        }
        rows.sort(Comparator.comparing((Map<String, Object> row) -> String.valueOf(row.get("start"))).reversed());
        return rows;
    }

    private static LocalDate date(String raw) {
        if (raw == null || raw.length() < 10) return null;
        try {
            return LocalDate.parse(raw.substring(0, 10));
        } catch (RuntimeException invalid) {
            return null;
        }
    }

    static Map<String, String> ordered(String... pairs) {
        Map<String, String> map = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) map.put(pairs[i], pairs[i + 1]);
        return map;
    }
}
