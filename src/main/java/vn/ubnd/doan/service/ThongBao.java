package vn.ubnd.doan.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.time.LocalTime;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.UUID;

// Gửi thông báo trong phần mềm theo cài đặt của từng người
final class ThongBao {
    private final WorkspaceService s;

    ThongBao(WorkspaceService service) { s = service; }

    // Người nhận có bật loại thông báo này không
    boolean wantsInApp(String userId, String type) {
        JsonObject prefs = prefsOf(userId);
        boolean groupOn = groupOn(prefs, "types");
        for (JsonElement raw : J.a(prefs, "types")) {
            JsonObject row = raw.getAsJsonObject();
            if (J.s(row, "key").equals(type)) return J.b(row, "locked") || groupOn && J.b(row, "app");
        }
        return groupOn;
    }

    // Lựa chọn của một người; chưa chỉnh gì thì dùng mặc định
    JsonObject prefsOf(String uid) {
        JsonObject own = J.o(J.o(s.state(), "userPrefs"), uid);
        return own.isEmpty() ? J.o(s.workspace(), "prefs") : own;
    }

    // Công tắc chính của nhóm types, remind hoặc digest
    static boolean groupOn(JsonObject prefs, String group) {
        return !prefs.has("master") || J.b(J.o(prefs, "master"), group);
    }

    // Đang trong giờ yên lặng của người này
    boolean inQuietHours(JsonObject u) {
        if (u == null || s.admin(u)) return false;   // quản trị không có mục giờ yên lặng
        JsonObject prefs = J.o(J.o(s.state(), "userPrefs"), J.s(u, "id"));
        if (prefs.size() == 0) prefs = J.o(s.workspace(), "prefs");
        JsonObject quiet = J.o(prefs, "quiet");
        if (!J.b(quiet, "on")) return false;
        try {
            LocalTime from = LocalTime.parse(J.s(quiet, "from"));
            LocalTime to = LocalTime.parse(J.s(quiet, "to"));
            LocalTime nowTime = s.businessNow().toLocalTime();
            if (from.equals(to)) return false;
            return from.isBefore(to)
                ? !nowTime.isBefore(from) && nowTime.isBefore(to)
                : !nowTime.isBefore(from) || nowTime.isBefore(to);
        } catch (RuntimeException invalid) {
            return false;
        }
    }

    // Thêm thông báo cho từng người, bỏ qua người vừa thao tác
    void notifyUsers(JsonObject u, Collection<String> to, String type, String title, String kind, String id) {
        for (String target : new LinkedHashSet<>(to)) {
            if (target.isBlank() || target.equals(J.s(u, "id")) || s.user(target) == null || !wantsInApp(target, type)) continue;
            s.list("notifs").add(J.obj("id", "n_" + UUID.randomUUID(), "to", target, "type", type, "title", title, "body", "",
                "at", s.now(), "read", false, "tenantId", s.tenant(s.user(target)), "target", J.obj("kind", kind, "id", id)));
        }
    }

    // Đánh dấu đã đọc thông báo hoặc văn bản
    JsonElement markRead(JsonObject u, String action, JsonArray args) {
        if (action.equals("markDocSeen")) {
            JsonObject d = s.vanBan.document(u, J.argString(args, 0));
            if (!J.contains(J.a(d, "seenBy"), J.s(u, "id"))) J.a(d, "seenBy").add(J.s(u, "id"));
            JsonObject route = s.vanBan.routeOf(d, J.s(u, "id"));
            if (route != null && J.s(route, "seenAt").isBlank()) route.addProperty("seenAt", s.now());
        }
        else if (action.equals("markAllRead")) {
            for (JsonElement raw : s.list("notifs"))
                if (s.tenant(u).equals(J.s(raw.getAsJsonObject(), "tenantId"))
                    && J.s(raw.getAsJsonObject(), "to").equals(J.s(u, "id")))
                    raw.getAsJsonObject().addProperty("read", true);
        }
        else {
            JsonObject n = s.find("notifs", J.argString(args, 0));
            J.check(n != null && J.s(n, "to").equals(J.s(u, "id")), 404, "NOT_FOUND", "Không tìm thấy thông báo của bạn.");
            n.addProperty("read", true);
        }
        return new JsonPrimitive(true);
    }
}
