package vn.ubnd.doan.model;

import com.google.gson.JsonObject;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import vn.ubnd.doan.service.J;

/**
 * Cán bộ, phòng ban và bàn giao: dựng dữ liệu hiển thị từ danh sách đã lọc quyền.
 * Số liệu việc chỉ tính trên các việc người xem được thấy.
 */
public final class People {
    public static final Map<String, String> STATUS = Map.of("active", "Đang làm việc", "invited", "Chờ kích hoạt",
        "suspended", "Tạm ngưng", "cancelled", "Đã hủy lời mời");
    private static final Set<String> CLOSED = Set.of("done", "draft");

    private People() {}

    /** Mỗi phòng kèm thành viên và khối lượng việc: đang mở, trễ hạn, chờ duyệt, đã xong. */
    public static List<Map<String, Object>> departments(List<JsonObject> depts, List<JsonObject> users,
            List<JsonObject> tasks, LocalDateTime now) {
        List<Map<String, Object>> result = new ArrayList<>();
        for (JsonObject dept : depts) {
            String id = J.s(dept, "id");
            List<Map<String, Object>> members = new ArrayList<>();
            int open = 0;
            int late = 0;
            for (JsonObject user : users) {
                if (!id.equals(J.s(user, "dept")) || J.s(user, "role").equals("admin")) continue;
                Map<String, Object> row = member(user, tasks, now);
                row.put("head", J.s(user, "id").equals(J.s(dept, "head")));
                open += (int) row.get("open");
                late += (int) row.get("late");
                members.add(row);
            }
            members.sort((a, b) -> Boolean.compare((boolean) b.get("head"), (boolean) a.get("head")));
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", id);
            row.put("name", J.s(dept, "name"));
            row.put("head", J.s(dept, "head"));
            row.put("members", members);
            row.put("open", open);
            row.put("late", late);
            result.add(row);
        }
        return result;
    }

    /** Một cán bộ kèm số việc theo trạng thái. */
    public static Map<String, Object> member(JsonObject user, List<JsonObject> tasks, LocalDateTime now) {
        String uid = J.s(user, "id");
        int open = 0;
        int late = 0;
        int review = 0;
        int done = 0;
        for (JsonObject task : tasks) {
            if (!uid.equals(J.s(task, "owner"))) continue;
            String status = J.s(task, "st");
            if (status.equals("done")) done++;
            else if (!status.equals("draft")) {
                open++;
                if (status.equals("review")) review++;
                if (TaskBoard.dueState(task, now).equals("late")) late++;
            }
        }
        Map<String, Object> row = Views.map(user);
        row.put("open", open);
        row.put("late", late);
        row.put("review", review);
        row.put("done", done);
        row.put("statusLabel", STATUS.getOrDefault(J.s(user, "status"), J.s(user, "status")));
        row.put("load", open >= 5 ? "high" : open >= 3 ? "mid" : "low");
        return row;
    }

    /**
     * Phần việc đang mở của một cán bộ cần bàn giao trước khi tạm ngưng tài khoản,
     * kèm người nhận hợp lệ (đang làm việc, cùng phòng với việc, khác người bàn giao).
     */
    public static List<Map<String, Object>> handover(String uid, List<JsonObject> users, List<JsonObject> tasks) {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (JsonObject task : tasks) {
            String status = J.s(task, "st");
            if (CLOSED.contains(status)) continue;
            boolean owner = uid.equals(J.s(task, "owner"));
            if (!owner && !J.contains(J.a(task, "collab"), uid)) continue;
            List<Map<String, Object>> candidates = new ArrayList<>();
            for (JsonObject user : users) {
                if (J.s(user, "id").equals(uid) || !J.s(user, "status").equals("active")
                    || !J.s(user, "dept").equals(J.s(task, "dept"))) continue;
                if (status.equals("review") && owner && J.s(user, "id").equals(J.s(task, "assigner"))) continue;
                candidates.add(Map.of("id", J.s(user, "id"), "name", J.s(user, "name"), "title", J.s(user, "title")));
            }
            if (candidates.isEmpty()) {
                for (JsonObject user : users) {
                    if (J.s(user, "id").equals(uid) || !J.s(user, "status").equals("active")
                        || !Set.of("ct", "pct").contains(J.s(user, "role"))) continue;
                    if (status.equals("review") && owner && J.s(user, "id").equals(J.s(task, "assigner"))) continue;
                    candidates.add(Map.of("id", J.s(user, "id"), "name", J.s(user, "name"), "title", J.s(user, "title") + " (lãnh đạo)"));
                }
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", J.s(task, "id"));
            row.put("code", J.s(task, "code"));
            row.put("title", J.s(task, "title"));
            row.put("st", J.s(task, "st"));
            row.put("due", J.s(task, "due"));
            row.put("role", owner ? "Phụ trách chính" : "Phối hợp");
            row.put("candidates", candidates);
            rows.add(row);
        }
        return rows;
    }
}
