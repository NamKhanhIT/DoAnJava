package vn.ubnd.doan.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.time.Instant;
import java.util.Base64;
import java.util.Locale;
import java.util.Set;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

// Mời cán bộ, tạo tài khoản lãnh đạo xã và liên kết kích hoạt
final class LoiMoi {
    private final WorkspaceService s;
    // Liên kết kích hoạt dùng được 24 giờ kể từ lúc gửi
    static final long INVITATION_SECONDS = 24 * 3600;

    LoiMoi(WorkspaceService service) { s = service; }

    // Mời một cán bộ mới vào phòng
    JsonObject inviteUser(JsonObject session, JsonObject u, JsonObject f, String clientId) throws Exception {
        J.check(!s.communePaused(u), 403, "COMMUNE_PAUSED", "Đơn vị đang tạm dừng dịch vụ.");
        J.allow(f, "name", "title", "dept", "email", "skills", "phone");
        String dept = J.required(f, "dept");
        s.phongBan.checkOpen(u, dept);
        J.check(s.has(u, "regrant", dept), 403, "FORBIDDEN", "Bạn không có quyền mời tài khoản trong phòng này.");
        String email = newEmail(J.required(f, "email"));

        JsonObject invited = J.obj("id", s.newId("u", clientId), "name", J.required(f, "name"), "title", J.s(f, "title"),
            "dept", dept, "role", "cv", "email", email, "status", "invited", "skills", J.strings(J.a(f, "skills")),
            "cf", J.obj("Mã cán bộ", "(chờ cấp)"), "color", 0, "last", "—", "phone", J.s(f, "phone"),
            "tenantId", s.tenant(u), "commune", WorkspaceService.communeId(s.tenant(u)), "invitationDelivery", "manual");
        s.list("users").add(invited);
        JsonObject comm = s.find("communes", WorkspaceService.communeId(s.tenant(u)));
        if (comm != null) comm.addProperty("accounts", J.n(comm, "accounts") + 1);
        return withActivationLink(session, u, invited);
    }

    // Quản trị tạo tài khoản Chủ tịch hoặc Phó Chủ tịch xã
    JsonObject inviteLeader(JsonObject session, JsonObject u, JsonObject f, String clientId) throws Exception {
        J.check(s.has(u, "qtTaiKhoan", null), 403, "FORBIDDEN", "Bạn chưa có quyền tạo tài khoản lãnh đạo xã.");
        J.allow(f, "commune", "name", "email", "role");

        // 1. Xã phải tồn tại và không bị tạm dừng.
        JsonObject commune = s.find("communes", J.required(f, "commune"));
        J.check(commune != null, 404, "NOT_FOUND", "Không tìm thấy xã.");
        J.check(!J.s(commune, "status").equals("paused"),
            409, "COMMUNE_PAUSED", "Xã đang tạm dừng. Hãy mở lại xã trước khi tạo tài khoản lãnh đạo.");

        // 2. Chỉ tạo Chủ tịch (ct) hoặc Phó Chủ tịch (pct); email chưa ai dùng.
        String role = J.required(f, "role");
        J.check(role.equals("ct") || role.equals("pct"), 400, "VALIDATION", "Hãy chọn Chủ tịch hoặc Phó Chủ tịch.");
        String name = J.required(f, "name");
        String email = newEmail(J.required(f, "email"));
        boolean chairman = role.equals("ct");
        String tenantId = s.tenantAlias(J.s(commune, "id"));

        // 3. Xã mới chưa có phòng hay cấu hình thì tạo sẵn.
        String dept = leaderDepartment(tenantId);
        ensureOrgSettings(tenantId);

        // 4. Thêm tài khoản lãnh đạo, chờ kích hoạt.
        JsonObject leader = J.obj("id", s.newId("u", clientId), "name", name,
            "title", chairman ? "Chủ tịch UBND xã" : "Phó Chủ tịch UBND xã", "dept", dept, "role", role,
            "email", email, "status", "invited", "skills", new JsonArray(), "cf", new JsonObject(), "color", 0, "last", "—",
            "tenantId", tenantId, "commune", J.s(commune, "id"), "invitationDelivery", "manual");
        s.list("users").add(leader);

        // 5. Cấp quyền toàn xã: mọi phòng, mọi quyền, được ủy quyền tiếp. Người cấp là "platform".
        s.list("grants").add(J.obj("id", s.newId("g", ""), "from", "platform", "to", J.s(leader, "id"),
            "title", chairman ? "Chủ tài khoản xã" : "Quyền lãnh đạo xã", "perms", WorkspaceService.PERMS, "dept", "*",
            "start", s.businessNow().toLocalDate().toString(), "end", null, "regrant", true, "revoked", null,
            "platformRoot", true, "tenantId", tenantId));
        s.list("leaders").add(J.obj("id", s.newId("a", ""), "name", name, "title", chairman ? "Chủ tịch" : "Phó Chủ tịch",
            "commune", J.s(commune, "id"), "email", email, "status", "Chờ kích hoạt", "last", "—",
            "auth", "Mật khẩu và mã xác minh", "tenantId", tenantId));
        commune.addProperty("accounts", J.n(commune, "accounts") + 1);
        commune.addProperty("leaders", J.n(commune, "leaders") + 1);
        s.audit(u, "Tạo tài khoản lãnh đạo xã", name + " · " + J.s(commune, "name"), tenantId);
        return withActivationLink(session, u, leader);
    }

    // Chuẩn hóa email, kiểm tra đúng dạng và chưa ai dùng
    String newEmail(String value) {
        String email = value.toLowerCase(Locale.ROOT);
        J.check(email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s.]+"), 400, "VALIDATION", "Email không hợp lệ.");
        for (JsonElement raw : s.list("users")) {
            JsonObject u = raw.getAsJsonObject();
            J.check(!J.s(u, "email").equalsIgnoreCase(email) || J.s(u, "status").equals("cancelled"),
                409, "ACCOUNT_CONFLICT", "Địa chỉ email đã được sử dụng.");
        }
        return email;
    }

    // Phòng đầu tiên của xã
    private String leaderDepartment(String tenantId) {
        for (JsonElement raw : s.list("depts")) {
            if (tenantId.equals(J.s(raw.getAsJsonObject(), "tenantId")) && !J.b(raw.getAsJsonObject(), "closed"))
                return J.s(raw.getAsJsonObject(), "id");
        }
        String id = tenantId + "_ld";
        s.list("depts").add(J.obj("id", id, "name", "Lãnh đạo UBND", "head", null, "tenantId", tenantId));
        return id;
    }

    // Tạo cấu hình mặc định cho xã mới
    private void ensureOrgSettings(String tenantId) {
        JsonObject all = J.o(s.state(), "orgSettings");
        if (all.has(tenantId)) return;
        JsonObject settings = J.o(s.workspace(), "org").deepCopy();
        for (JsonElement book : J.a(settings, "books")) book.getAsJsonObject().addProperty("next", 1);
        all.add(tenantId, settings);
    }

    // Tạo lời mời dùng một lần, hết hạn sau 24 giờ, và trả về tài khoản kèm liên kết kích hoạt
    JsonObject withActivationLink(JsonObject session, JsonObject creator, JsonObject invited) throws GeneralSecurityException {
        JsonObject invitation = J.obj("id", J.token(), "uid", J.s(invited, "id"), "creatorSessionId", J.s(session, "id"),
            "createdBy", J.s(creator, "id"), "created", s.epoch(), "expires", s.epoch() + INVITATION_SECONDS, "used", false);
        String token = invitationToken(invitation);
        J.o(s.state(), "invitations").add(J.sha(token), invitation);
        JsonObject result = invited.deepCopy();
        result.add("activation", activationDetails(invitation, token));
        return result;
    }

    // Tạo mã trong liên kết kích hoạt
    private String invitationToken(JsonObject invitation) throws GeneralSecurityException {
        JsonObject creator = null;
        for (JsonElement raw : J.o(s.state(), "sessions").asMap().values())
            if (J.s(raw.getAsJsonObject(), "id").equals(J.s(invitation, "creatorSessionId"))) creator = raw.getAsJsonObject();
        J.check(creator != null, 409, "INVITATION_EXPIRED", "Không thể lấy lại liên kết kích hoạt này.");
        Mac hmac = Mac.getInstance("HmacSHA256");
        hmac.init(new SecretKeySpec(J.s(creator, "csrf").getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return Base64.getUrlEncoder().withoutPadding()
            .encodeToString(hmac.doFinal(("activation:" + J.s(invitation, "id") + ":" + J.s(creator,
            "id")).getBytes(StandardCharsets.UTF_8)));
    }

    private JsonObject activationDetails(JsonObject invitation, String token) {
        return J.obj("token", token, "expiresAt", Instant.ofEpochSecond(J.n(invitation, "expires")).toString(),
            "delivery", "manual");
    }

    // Lời mời còn hạn của một người
    private JsonObject liveInvitation(String uid) {
        for (JsonElement raw : J.o(s.state(), "invitations").asMap().values()) {
            JsonObject invitation = raw.getAsJsonObject();
            if (J.s(invitation, "uid").equals(uid) && !J.b(invitation, "used") && J.n(invitation, "expires") > s.epoch())
                return invitation;
        }
        return null;
    }

    // Người này có được quản lý lời mời không
    private boolean mayInvite(JsonObject u, JsonObject target) {
        return s.admin(u) ? s.has(u, "qtTaiKhoan", null) : s.has(u, "regrant", J.s(target, "dept"));
    }

    // Xem lại liên kết kích hoạt
    JsonObject getInvitation(JsonObject u, String id) throws GeneralSecurityException {
        JsonObject target = s.admin(u) ? s.find("users", id) : s.tenantObject(u, "users", id);
        J.check(target != null && mayInvite(u, target),
            403, "FORBIDDEN", "Bạn không có quyền lấy liên kết kích hoạt trong phòng này.");
        JsonObject invitation = liveInvitation(id);
        J.check(J.s(target, "status").equals("invited") && invitation != null,
            409, "INVITATION_EXPIRED", "Liên kết kích hoạt đã hết hạn hoặc tài khoản không còn chờ kích hoạt.");
        JsonObject result = target.deepCopy();
        result.add("activation", activationDetails(invitation, invitationToken(invitation)));
        return result;
    }

    // Tạo lại liên kết, liên kết cũ hết tác dụng
    JsonObject reinviteUser(JsonObject session, JsonObject u, String id) throws GeneralSecurityException {
        JsonObject target = s.admin(u) ? s.find("users", id) : s.tenantObject(u, "users", id);
        J.check(target != null && mayInvite(u, target), 403, "FORBIDDEN", "Bạn không có quyền tạo lại liên kết kích hoạt.");
        J.check(J.s(target, "status").equals("invited"),
            409, "WORKFLOW_CONFLICT", "Chỉ tạo lại liên kết cho tài khoản đang chờ kích hoạt.");
        for (JsonElement raw : J.o(s.state(), "invitations").asMap().values()) {
            JsonObject inv = raw.getAsJsonObject();
            if (J.s(inv, "uid").equals(id)) inv.addProperty("used", true);
        }
        return withActivationLink(session, u, target);
    }

    // Hủy lời mời
    JsonElement cancelInvitation(JsonObject u, String id) {
        JsonObject target = s.admin(u) ? s.find("users", id) : s.tenantObject(u, "users", id);
        J.check(target != null && mayInvite(u, target), 403, "FORBIDDEN", "Bạn không có quyền hủy lời mời này.");
        J.check(J.s(target, "status").equals("invited"),
            409, "WORKFLOW_CONFLICT", "Chỉ hủy lời mời cho tài khoản đang chờ kích hoạt.");
        target.addProperty("status", "cancelled");
        JsonObject commune = s.find("communes", WorkspaceService.communeId(s.tenant(target)));
        if (commune != null) {
            commune.addProperty("accounts", Math.max(0, J.n(commune, "accounts") - 1));
            if (Set.of("ct", "pct").contains(J.s(target, "role")))
                commune.addProperty("leaders", Math.max(0, J.n(commune, "leaders") - 1));
        }
        for (JsonElement raw : J.o(s.state(), "invitations").asMap().values()) {
            JsonObject inv = raw.getAsJsonObject();
            if (J.s(inv, "uid").equals(id)) inv.addProperty("used", true);
        }
        return new JsonPrimitive(true);
    }

    JsonElement replayResult(JsonObject session, String action, JsonElement receipt) throws GeneralSecurityException {
        if (!WorkspaceService.INVITE_ACTIONS.contains(action) || !receipt.isJsonObject()) return receipt;
        return getInvitation(s.me(session), J.s(receipt.getAsJsonObject(), "id"));
    }
}
