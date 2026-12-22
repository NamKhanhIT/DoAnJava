package vn.ubnd.doan.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

// Ủy quyền: cấp, cấp tiếp, thu hồi
final class UyQuyen {
    private final WorkspaceService s;

    UyQuyen(WorkspaceService service) { s = service; }

    // Những quyền người đăng nhập được cấp lại cho người khác
    Set<String> grantablePerms(JsonObject session) {
        s.ensureSession(session);
        JsonObject u = s.me(session);
        Set<String> result = new HashSet<>();
        for (JsonElement raw : s.list("grants")) {
            JsonObject g = raw.getAsJsonObject();
            if (!J.s(g, "to").equals(J.s(u, "id")) || !J.b(g, "regrant") || !s.live(g)) continue;
            List<String> perms = J.strings(J.a(g, "perms"));
            if (g.has("grantable")) perms.retainAll(J.strings(J.a(g, "grantable")));
            result.addAll(perms);
        }
        return result;
    }

    // Ủy quyền cho người khác trong cùng xã
    JsonObject createGrant(JsonObject u, JsonObject f, String clientId) {
        J.allow(f, "to", "title", "perms", "dept", "start", "end", "regrant", "grantable", "reason", "parentId");
        String recipient = J.required(f, "to");
        String dept = J.required(f, "dept");
        if (s.admin(u))
            J.check(s.has(u, "qtCapQuyen", null) && s.active(s.user(recipient)) && s.admin(s.user(recipient)),
                403, "FORBIDDEN", "Quyền quản trị chỉ cấp cho quản trị viên đang hoạt động.");
        else s.participant(u, recipient); // người nhận phải cùng xã
        J.check(!recipient.equals(J.s(u, "id")), 403, "FORBIDDEN", "Không được tự cấp hoặc tạo vòng ủy quyền.");

        // 1. Kiểm tra danh sách quyền và thời hạn.
        J.check(f.has("perms") && f.get("perms").isJsonArray() && !J.a(f, "perms").isEmpty(),
            400, "VALIDATION", "Phải chọn ít nhất một quyền.");
        List<String> perms = new ArrayList<>(J.strings(J.a(f, "perms")));
        for (String p : perms)
            J.check((s.admin(u) ? WorkspaceService.ADMIN_PERMS : WorkspaceService.PERMS).contains(p),
                400, "VALIDATION", "Quyền không được hỗ trợ.");
        boolean allowRegrant = s.admin(u) ? perms.contains("qtCapQuyen") : J.b(f, "regrant");
        if (!s.admin(u) && allowRegrant && !f.has("grantable") && !perms.contains("regrant")) perms.add("regrant");
        LocalDateTime start = J.date(J.required(f, "start"), false);
        String endText = J.required(f, "end");
        LocalDateTime end = J.date(endText, true);
        J.check(end.isAfter(start), 400, "VALIDATION", "Ngày hết hạn phải sau ngày bắt đầu.");
        if (!dept.equals("*")) s.phongBan.checkOpen(u, dept); // quản trị viên không có phòng nên chỉ dùng "*"

        // 2. Tìm ủy quyền cha bao trùm được lần cấp này. Không có thì là cấp vượt quyền.
        JsonObject parent = null;
        for (JsonElement raw : s.list("grants")) {
            JsonObject g = raw.getAsJsonObject();
            if (!J.s(f, "parentId").isBlank() && !J.s(g, "id").equals(J.s(f, "parentId"))) continue;
            if (coversGrant(u, g, perms, allowRegrant, dept, start, end)) {
                parent = g;
                break;
            }
        }
        J.check(parent != null, 403, "FORBIDDEN", "Không được cấp rộng hơn, lâu hơn hoặc vượt quyền được phép cấp tiếp.");

        // 3. Không được tạo vòng: người nhận không được là người đã cấp ở bất kỳ cấp nào phía trên.
        JsonObject cursor = parent;
        Set<String> ancestors = new HashSet<>();
        while (cursor != null && ancestors.add(J.s(cursor, "id"))) {
            J.check(!J.s(cursor, "from").equals(recipient), 403, "FORBIDDEN", "Không được tạo vòng ủy quyền.");
            cursor = s.find("grants", J.s(cursor, "parentId"));
        }

        // 4. Quyền người nhận được cấp tiếp phải nằm trong quyền vừa cấp.
        JsonArray grantable = f.has("grantable") ? J.a(f, "grantable") : allowRegrant ? J.GSON.toJsonTree(perms).getAsJsonArray()
            : new JsonArray();
        for (String p : J.strings(grantable))
            J.check(perms.contains(p), 400, "VALIDATION", "Quyền được cấp tiếp phải là tập con của quyền vừa cấp.");
        J.check(allowRegrant || grantable.isEmpty(),
            403, "FORBIDDEN", "Không được khai báo quyền cấp tiếp khi chưa cho phép ủy quyền tiếp.");

        // 5. Lưu ủy quyền và báo cho người nhận.
        JsonObject grant = J.obj("id", s.newId("g", clientId), "from", J.s(u, "id"), "to", recipient,
            "title", !J.s(f, "title").isBlank() ? J.s(f, "title") : s.admin(u) ? "Quyền quản trị"
                : "Ủy quyền", "perms", perms, "dept", dept,
            "start", J.s(f, "start"), "end", endText, "regrant", allowRegrant, "grantable", grantable,
            "reason", J.s(f, "reason"), "revoked", null, "parentId", J.s(parent, "id"),
            "onBehalf", perms.contains("approve") ? J.s(u, "id") : null, "tenantId", s.tenant(u));
        s.list("grants").add(grant);
        s.thongBao.notifyUsers(u, List.of(recipient), "system", "Bạn được cấp quyền: " + J.s(grant, "title"), "access",
            J.s(grant, "id"));
        return grant;
    }

    // Kiểm tra ủy quyền này có đủ rộng để cấp tiếp không
    private boolean coversGrant(JsonObject u, JsonObject g, List<String> perms, boolean regrant, String dept,
            LocalDateTime start, LocalDateTime end) {
        boolean mine = J.s(g, "to").equals(J.s(u, "id")) && s.tenant(u).equals(J.s(g, "tenantId"));
        if (!mine || !s.live(g) || !J.b(g, "regrant") || !s.scope(J.s(g, "dept"), dept)) return false;

        JsonArray grantable = g.has("grantable") ? J.a(g, "grantable") : J.a(g, "perms");
        for (String p : perms) {
            if (p.equals("regrant")) continue;
            if (!J.contains(J.a(g, "perms"), p) || !J.contains(grantable, p)) return false;
        }
        if (regrant && !s.admin(u)
            && !(J.b(g, "regrant") && (J.contains(grantable, "regrant") || J.contains(J.a(g, "perms"), "regrant"))))
            return false;

        boolean startsTooEarly = start.isBefore(J.date(J.s(g, "start"), false));
        boolean endsTooLate = !J.s(g, "end").isBlank() && end.isAfter(J.date(J.s(g, "end"), true));
        return !startsTooEarly && !endsTooLate;
    }

    // Người này có được thu hồi ủy quyền không
    boolean canRevokeGrant(JsonObject u, JsonObject grant) {
        if (J.s(grant, "from").equals("platform")) return false;
        if (grant.has("revoked") && !grant.get("revoked").isJsonNull()) return false;
        boolean ancestor = J.s(grant, "from").equals(J.s(u, "id"));
        JsonObject cursor = s.find("grants", J.s(grant, "parentId"));
        Set<String> seen = new HashSet<>();
        while (cursor != null && seen.add(J.s(cursor, "id"))) {
            if (J.s(cursor, "from").equals(J.s(u, "id"))) ancestor = true;
            cursor = s.find("grants", J.s(cursor, "parentId"));
        }
        if (s.admin(u)) return ancestor && s.has(u, "qtCapQuyen", null);
        return (ancestor || s.leader(u)) && s.has(u, "regrant", J.s(grant, "dept"));
    }

    // Thu hồi ủy quyền, phải ghi lý do
    JsonElement revokeGrant(JsonObject u, String id, String reason) {
        JsonObject grant = s.find("grants", id);
        J.check(grant != null && s.tenant(u).equals(J.s(grant, "tenantId")),
            404, "NOT_FOUND", "Không tìm thấy ủy quyền trong phạm vi của bạn.");
        J.check(!J.s(grant, "from").equals("platform"), 403, "FORBIDDEN", "Không thể thu hồi tài khoản gốc bằng thao tác này.");
        J.check(!(grant.has("revoked") && !grant.get("revoked").isJsonNull()),
            409, "ALREADY_REVOKED", "Ủy quyền này đã được thu hồi trước đó.");
        J.check(canRevokeGrant(u, grant), 403, "FORBIDDEN", "Bạn không có quyền thu hồi ủy quyền này.");
        J.check(!reason.trim().isBlank(), 400, "VALIDATION", "Phải nhập lý do thu hồi.");
        grant.add("revoked", J.obj("at", s.now(), "by", J.s(u, "id"), "reason", reason));
        s.thongBao.notifyUsers(u, List.of(J.s(grant, "to")), "system", "Quyền đã bị thu hồi", "access", id);
        return new JsonPrimitive(true);
    }

    // Người kia có phải là người đã cấp quyền cho mình không
    boolean isAncestorGrantor(JsonObject u, String targetUid) {
        if (targetUid == null || targetUid.isBlank()) return false;
        String uid = J.s(u, "id");
        for (JsonElement raw : s.list("grants")) {
            JsonObject g = raw.getAsJsonObject();
            if (!J.s(g, "to").equals(uid) || !s.live(g)) continue;
            JsonObject cursor = g;
            Set<String> seen = new HashSet<>();
            while (cursor != null && seen.add(J.s(cursor, "id"))) {
                if (J.s(cursor, "from").equals(targetUid)) return true;
                cursor = s.find("grants", J.s(cursor, "parentId"));
            }
        }
        return false;
    }
}
