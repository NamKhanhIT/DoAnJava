package vn.ubnd.doan.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Set;

// Tài khoản và số liệu của khu quản trị
final class AdminDesk {
    private static final DateTimeFormatter OLD_TIME = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");
    private final WorkspaceService s;

    AdminDesk(WorkspaceService service) { s = service; }

    // Thêm quản trị viên, chưa có quyền nào cho tới khi được cấp
    JsonObject invite(JsonObject session, JsonObject u, JsonObject f) throws Exception {
        checkAccounts(u);
        J.allow(f, "name", "email", "title");
        String email = s.loiMoi.newEmail(J.required(f, "email"));
        JsonObject invited = J.obj("id", s.newId("ad", ""), "name", J.required(f, "name"),
            "title", J.s(f, "title").isBlank() ? "Quản trị viên" : J.s(f, "title"), "dept", "platform", "role", "admin",
            "email", email, "status", "invited", "tenantId", null, "skills", new JsonArray(), "cf", new JsonObject(),
            "color", 0, "last", "—", "invitationDelivery", "manual");
        s.list("users").add(invited);
        return s.loiMoi.withActivationLink(session, u, invited);
    }

    JsonElement lock(JsonObject u, String id) {
        JsonObject target = target(u, id);
        J.check(s.active(target), 409, "WORKFLOW_CONFLICT", "Chỉ khóa được tài khoản đang dùng.");
        target.addProperty("status", "suspended");
        target.addProperty("lockedByAdmin", true);
        endSessions(id);
        return new JsonPrimitive(true);
    }

    JsonElement unlock(JsonObject u, String id) {
        JsonObject target = target(u, id);
        J.check(J.s(target, "status").equals("suspended"), 409, "WORKFLOW_CONFLICT", "Tài khoản này không bị khóa.");
        J.check(J.b(target, "lockedByAdmin"), 409, "WORKFLOW_CONFLICT", "Tài khoản do xã tạm ngưng nên xã tự mở lại.");
        target.addProperty("status", "active");
        target.remove("lockedByAdmin");
        return new JsonPrimitive(true);
    }

    JsonElement logout(JsonObject u, String id) {
        target(u, id);
        endSessions(id);
        return new JsonPrimitive(true);
    }

    private void checkAccounts(JsonObject u) {
        J.check(s.has(u, "qtTaiKhoan", null), 403, "FORBIDDEN", "Bạn chưa có quyền quản lý tài khoản.");
    }

    private JsonObject target(JsonObject u, String id) {
        checkAccounts(u);
        JsonObject target = s.user(id);
        J.check(target != null, 404, "NOT_FOUND", "Không tìm thấy tài khoản.");
        J.check(mayTouch(u, target),
            403, "FORBIDDEN", "Không thao tác được với chính mình, quản trị viên gốc hoặc người đã cấp quyền cho bạn.");
        return target;
    }

    private boolean mayTouch(JsonObject u, JsonObject target) {
        String id = J.s(target, "id");
        return !id.equals(J.s(u, "id")) && !id.equals(WorkspaceService.ROOT_ADMIN) && !s.uyQuyen.isAncestorGrantor(u, id);
    }

    private void endSessions(String uid) {
        for (JsonElement raw : J.o(s.state(), "sessions").asMap().values()) {
            if (J.s(raw.getAsJsonObject(), "uid").equals(uid)) raw.getAsJsonObject().addProperty("revoked", true);
        }
    }

    // Số liệu cho các trang quản trị, chỉ trả phần người này được xem
    JsonObject read(JsonObject u) {
        J.check(s.admin(u), 403, "FORBIDDEN", "Khu này chỉ dành cho quản trị viên.");
        JsonObject result = J.obj("admins", new JsonArray(), "accounts", new JsonArray(), "communes", new JsonObject());
        boolean seesAccounts = s.has(u, "qtTaiKhoan", null);
        for (JsonElement raw : s.list("users")) {
            JsonObject user = raw.getAsJsonObject();
            if (s.admin(user))
                J.a(result, "admins").add(J.obj("id", J.s(user, "id"), "name", J.s(user, "name"), "title", J.s(user, "title"),
                "status", J.s(user, "status"), "hoTro", s.has(user, "qtHoTro", null), "gopY", s.has(user, "qtGopY", null)));
            if (seesAccounts && !J.s(user, "status").equals("cancelled")) J.a(result, "accounts").add(account(u, user));
        }
        if (s.has(u, "qtDonVi", null)) {
            for (JsonElement raw : s.list("communes")) {
                String id = J.s(raw.getAsJsonObject(), "id");
                J.o(result, "communes").add(id, communeNumbers(s.tenantAlias(id)));
            }
        }
        return result;
    }

    private JsonObject account(JsonObject u, JsonObject user) {
        int sessions = 0;
        for (JsonElement raw : J.o(s.state(), "sessions").asMap().values()) {
            JsonObject session = raw.getAsJsonObject();
            if (J.s(session, "uid").equals(J.s(user, "id")) && !J.b(session, "revoked") && J.n(session, "expires") > s.epoch())
                sessions++;
        }
        return J.obj("id", J.s(user, "id"), "name", J.s(user, "name"), "title", J.s(user, "title"), "email", J.s(user, "email"),
            "role", J.s(user, "role"), "status", J.s(user, "status"), "lockedByAdmin", J.b(user, "lockedByAdmin"),
            "commune", s.admin(user) ? "" : WorkspaceService.communeId(s.tenant(user)), "last", iso(J.s(user, "last")),
            "sessions", sessions, "mayTouch", mayTouch(u, user));
    }

    // Đếm từ dữ liệu thật của xã
    private JsonObject communeNumbers(String tenantId) {
        int accounts = 0, leaders = 0;
        long bytes = 0;
        String last = "";
        for (JsonElement raw : s.list("users")) {
            JsonObject user = raw.getAsJsonObject();
            if (!s.tenant(user).equals(tenantId) || J.s(user, "status").equals("cancelled")) continue;
            accounts++;
            if (Set.of("ct", "pct").contains(J.s(user, "role"))) leaders++;
            String seen = iso(J.s(user, "last"));
            if (seen.compareTo(last) > 0) last = seen;
        }
        for (JsonElement raw : J.a(s.state(), "fileRecords")) {
            if (J.s(raw.getAsJsonObject(), "tenantId").equals(tenantId)) bytes += J.n(raw.getAsJsonObject(), "bytes");
        }
        return J.obj("accounts", accounts, "leaders", leaders, "last", last, "size", size(bytes));
    }

    private static String size(long bytes) {
        if (bytes < 1024 * 1024) return Math.round(bytes / 1024.0) + " KB";
        return String.format(java.util.Locale.forLanguageTag("vi"), "%.1f MB", bytes / 1024.0 / 1024);
    }

    // Dữ liệu mẫu ghi "29-10-2026 07:31", dữ liệu thật ghi dạng ISO
    private static String iso(String value) {
        try { return LocalDateTime.parse(value, OLD_TIME).toString(); }
        catch (DateTimeParseException other) { return value.matches("\\d{4}-.*") ? value : ""; }
    }
}
