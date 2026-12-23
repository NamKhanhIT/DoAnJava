package vn.ubnd.doan.service;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.Base64;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

// Đăng nhập, mã xác minh, phiên làm việc và kích hoạt tài khoản
final class DangNhap {
    private final WorkspaceService s;
    private final Map<String, long[]> failedLoginWindows = new HashMap<>();

    DangNhap(WorkspaceService service) { s = service; }

    // Lưu mật khẩu đã băm kèm muối
    void setPassword(String uid, String password) throws GeneralSecurityException {
        String salt = J.token();
        J.o(s.state(), "credentials").add(uid, J.obj("salt", salt, "hash", passwordHash(password, salt), "iterations", 210000));
    }

    // Băm mật khẩu bằng PBKDF2, không lưu mật khẩu gốc
    static String passwordHash(String password, String salt) throws GeneralSecurityException {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), Base64.getUrlDecoder().decode(salt), 210000, 256);
        try {
            return Base64.getEncoder().encodeToString(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded());
        }
        finally { spec.clearPassword(); }
    }

    private JsonObject findByEmail(String email) {
        for (JsonElement raw : s.list("users")) {
            JsonObject candidate = raw.getAsJsonObject();
            if (J.s(candidate, "email").equalsIgnoreCase(email) && !J.s(candidate, "status").equals("cancelled"))
                return candidate;
        }
        return null;
    }

    // Giới hạn số lần thử đăng nhập
    void reserveLogin(String email) {
        long nowEpoch = s.epoch();
        failedLoginWindows.entrySet().removeIf(e -> e.getValue()[0] <= nowEpoch);
        long[] own = failedLoginWindows.getOrDefault(email, new long[]{nowEpoch + 60, 0});
        long[] all = failedLoginWindows.getOrDefault("", new long[]{nowEpoch + 60, 0});
        J.check(own[1] < (s.shared ? 50 : 20) && (!s.shared || all[1] < 200),
            429, "RATE_LIMITED", "Đã đăng nhập sai quá nhiều lần. Vui lòng đợi một phút.");
        own[1]++;
        all[1]++;
        failedLoginWindows.put(email, own);
        failedLoginWindows.put("", all);
    }

    // Mật khẩu đúng thì trả lại chỗ đã giữ, chỉ lần sai mới bị tính
    void releaseLogin(String email) {
        failedLoginWindows.remove(email);
        long[] all = failedLoginWindows.get("");
        if (all != null && all[1] > 0) all[1]--;
    }

    // Bước 1: kiểm tra email, mật khẩu rồi gửi mã xác minh
    JsonObject login(JsonObject input) throws Exception {
        J.allow(input, "email", "password", "remember", "device");
        String email = J.required(input, "email").toLowerCase(Locale.ROOT), password = J.required(input, "password");
        String salt;
        String expectedHash;
        synchronized (s) {
            reserveLogin(email);
            JsonObject u = findByEmail(email);
            JsonObject credential = u == null ? new JsonObject() : J.o(J.o(s.state(), "credentials"), J.s(u, "id"));
            salt = J.s(credential, "salt");
            expectedHash = J.s(credential, "hash");
        }
        boolean matches;
        String sendTo, code;
        JsonObject answer;
        if (!salt.isEmpty()) matches = J.constant(expectedHash, passwordHash(password, salt));
        else {
            passwordHash(password, Base64.getUrlEncoder().withoutPadding().encodeToString(new byte[32]));
            matches = false;
        }
        synchronized (s) {
            JsonObject u = findByEmail(email);
            J.check(s.active(u) && matches,
                401, "INVALID_CREDENTIALS", "Email, mật khẩu hoặc trạng thái tài khoản không hợp lệ.");
            releaseLogin(email);
            J.check(!s.communePaused(u), 403, "COMMUNE_PAUSED", "Đơn vị đang tạm dừng dịch vụ.");
            sendTo = s.mail().ready() ? s.emailCheck.verified(J.s(u, "id")) : "";
            boolean byMail = s.mail().ready();
            if (s.shared && !byMail) {
                return createSession(u, J.b(input, "remember"), "Đăng nhập bằng tài khoản được cấp", J.s(input, "device"));
            }
            J.check(s.demo || byMail,
                501, "INTEGRATION_NOT_CONFIGURED", "Chưa cấu hình gửi mã xác minh qua email, nên chưa đăng nhập được.");
            JsonObject attempts = J.o(s.state(), "challenges");
            int recent = 0;
            for (JsonElement raw : attempts.asMap().values()) {
                JsonObject c = raw.getAsJsonObject();
                if (J.s(c, "uid").equals(J.s(u, "id")) && J.n(c, "created") > s.epoch() - 300) recent++;
            }
            J.check(recent < (byMail ? 5 : 20),
                429, "RATE_LIMITED", "Đã yêu cầu mã xác minh quá nhiều lần. Vui lòng đợi ít phút.");
            String id = J.token();
            code = EmailCheck.newCode();
            // Chưa có email nhận mã thì chưa gửi, hỏi email trước
            boolean askEmail = byMail && sendTo.isBlank();
            JsonObject backup = s.state().deepCopy();
            try {
                attempts.add(id, J.obj("uid", J.s(u, "id"), "hash", askEmail ? "" : J.sha(id + ":" + code), "created", s.epoch(),
                    "expires", s.epoch() + (askEmail ? 600 : 300), "attempts", 0, "remember", J.b(input, "remember"), "used", false,
                    "askEmail", askEmail));
                s.save();
            } catch (Exception err) { s.restore(backup); throw err; }
            if (askEmail) return J.ok(J.obj("challengeId", id, "askEmail", true));
            answer = J.obj("challengeId", id, "maskedEmail", EmailCheck.mask(sendTo.isBlank() ? email : sendTo),
                "expiresInSeconds", 300);
        }
        if (sendTo.isBlank()) answer.addProperty("demoOtp", code);
        else s.emailCheck.deliver(sendTo, "Mã đăng nhập", code, 5); // gửi ngoài khóa để không chặn người khác
        return J.ok(answer);
    }

    // Lần đầu đăng nhập: gửi mã về email người dùng vừa nhập
    JsonObject sendCode(String id, String rawEmail) throws Exception {
        String email = EmailCheck.clean(rawEmail), code = EmailCheck.newCode();
        synchronized (s) {
            J.check(hasLiveChallenge(id), 401, "INVALID_OTP", "Phiên xác minh đã hết hạn. Vui lòng đăng nhập lại.");
            JsonObject c = J.o(J.o(s.state(), "challenges"), id);
            J.check(J.b(c, "askEmail"), 409, "WORKFLOW_CONFLICT", "Tài khoản này đã có email nhận mã.");
            JsonObject backup = s.state().deepCopy();
            try {
                s.emailCheck.countSend(J.s(c, "uid"));
                c.addProperty("email", email);
                c.addProperty("hash", J.sha(id + ":" + code));
                c.addProperty("expires", s.epoch() + 300);
                s.save();
            } catch (IOException err) { s.restore(backup); throw err; }
        }
        s.emailCheck.deliver(email, "Mã đăng nhập", code, 5);
        return J.ok(J.obj("challengeId", id, "maskedEmail", EmailCheck.mask(email)));
    }

    // Bước 2: kiểm tra mã xác minh rồi mở phiên
    JsonObject verify(JsonObject input) throws Exception {
        J.allow(input, "challengeId", "code", "device");
        String id = J.required(input, "challengeId"), code = J.required(input, "code");
        JsonObject c = J.o(J.o(s.state(), "challenges"), id);
        JsonObject u = s.user(J.s(c, "uid"));
        J.check(c.has("uid") && !J.b(c, "used") && J.n(c, "attempts") < 5 && J.n(c, "expires") > s.epoch() && s.active(u),
            401, "INVALID_OTP", "Mã xác minh không hợp lệ, đã hết hạn hoặc đã dùng.");
        J.check(!s.communePaused(u), 403, "COMMUNE_PAUSED", "Đơn vị đang tạm dừng dịch vụ.");
        JsonObject backup = s.state().deepCopy();
        try {
            c.addProperty("attempts", J.n(c, "attempts") + 1);
            if (!J.constant(J.s(c, "hash"), J.sha(id + ":" + code))) {
                s.save();
                throw new ApiError(401, "INVALID_OTP", "Mã xác minh không hợp lệ, đã hết hạn hoặc đã dùng.");
            }
            c.addProperty("used", true);
            if (!J.s(c, "email").isBlank()) s.emailCheck.remember(u, J.s(c, "email")); // lần sau gửi thẳng về đây
            return createSession(u, J.b(c, "remember"), "Đăng nhập và nhập mã xác minh", J.s(input, "device"));
        } catch (IOException err) { s.restore(backup); throw err; }
    }

    private JsonObject createSession(JsonObject user, boolean remember, String action, String device) throws IOException {
        JsonObject backup = s.state().deepCopy();
        try {
            String token = J.token(), sessionId = "ss_" + J.token(), csrf = J.token();
            long duration = remember ? 14L * 86400 : 12L * 3600;
            JsonObject session = J.obj("id", sessionId, "uid", J.s(user, "id"), "csrf", csrf,
                "created", s.epoch(), "expires", s.epoch() + duration, "revoked", false, "device", device);
            J.o(s.state(), "sessions").add(J.sha(token), session);
            user.addProperty("last", s.now());
            s.audit(user, action, sessionId, s.tenant(user));
            s.save();
            JsonObject result = s.sessionResult(session);
            result.addProperty("cookie", token);
            result.addProperty("maxAge", duration);
            return result;
        } catch (IOException err) { s.restore(backup); throw err; }
    }

    // Trạng thái của liên kết kích hoạt
    boolean hasLiveChallenge(String id) {
        if (id == null || id.isBlank()) {
            return false;
        }
        JsonObject c = J.o(J.o(s.state(), "challenges"), id);
        return c.has("uid") && !J.b(c, "used") && J.n(c, "attempts") < 5 && J.n(c, "expires") > s.epoch();
    }

    // Liên kết kích hoạt còn dùng được không
    JsonObject invitationStatus(String token) {
        JsonObject invitation = token == null || token.isBlank() ? new JsonObject()
            : J.o(J.o(s.state(), "invitations"), J.sha(token));
        JsonObject target = invitation.has("uid") ? s.user(J.s(invitation, "uid")) : null;
        if (target == null) return J.obj("state", "invalid");
        if (J.b(invitation, "used") || !J.s(target, "status").equals("invited")) return J.obj("state", "used");
        long expires = J.n(invitation, "expires");
        long sent = invitation.has("created") ? J.n(invitation, "created") : expires - LoiMoi.INVITATION_SECONDS;
        if (expires > s.epoch()) return J.obj("state", "valid");
        return J.obj("state", "expired", "email", J.s(target, "email"), "sentEpoch", sent, "expiresEpoch", expires);
    }

    // Người được mời đặt mật khẩu lần đầu
    JsonObject activate(JsonObject input) throws Exception {
        J.allow(input, "token", "password");
        String token = J.required(input, "token"), password = J.required(input, "password");
        J.check(password.length() >= 10 && password.length() <= 256 && password.chars().anyMatch(Character::isUpperCase)
            && password.chars().anyMatch(Character::isLowerCase) && password.chars().anyMatch(Character::isDigit),
            400, "VALIDATION", "Mật khẩu cần ít nhất 10 ký tự, có chữ hoa, chữ thường và chữ số.");
        synchronized (s) {
            JsonObject invitation = J.o(J.o(s.state(), "invitations"), J.sha(token));
            JsonObject target = s.user(J.s(invitation, "uid"));
            boolean pending = invitation.has("uid") && !J.b(invitation, "used") && target != null
                && J.s(target, "status").equals("invited");
            J.check(!pending || J.n(invitation, "expires") > s.epoch(),
                410, "ACTIVATION_EXPIRED", "Liên kết kích hoạt đã quá 24 giờ.");
            J.check(pending, 400, "INVALID_ACTIVATION", "Liên kết kích hoạt không hợp lệ, đã dùng hoặc đã hết hạn.");
            J.check(!s.communePaused(target), 403, "COMMUNE_PAUSED", "Đơn vị đang tạm dừng dịch vụ.");
        }
        String salt = J.token();
        String hash = passwordHash(password, salt);
        synchronized (s) {
            JsonObject invitation = J.o(J.o(s.state(), "invitations"), J.sha(token));
            JsonObject target = s.user(J.s(invitation, "uid"));
            boolean pending = invitation.has("uid") && !J.b(invitation, "used") && target != null
                && J.s(target, "status").equals("invited");
            J.check(!pending || J.n(invitation, "expires") > s.epoch(),
                410, "ACTIVATION_EXPIRED", "Liên kết kích hoạt đã quá 24 giờ.");
            J.check(pending, 400, "INVALID_ACTIVATION", "Liên kết kích hoạt không hợp lệ, đã dùng hoặc đã hết hạn.");
            J.check(!s.communePaused(target), 403, "COMMUNE_PAUSED", "Đơn vị đang tạm dừng dịch vụ.");
            JsonObject backup = s.state().deepCopy();
            try {
                J.o(s.state(), "credentials").add(J.s(target, "id"), J.obj("salt", salt, "hash", hash, "iterations", 210000));
                target.addProperty("status", "active");
                invitation.addProperty("used", true);
                invitation.addProperty("usedAt", s.epoch());
                for (JsonElement raw : s.list("leaders")) {
                    JsonObject l = raw.getAsJsonObject();
                    if (s.tenant(target).equals(J.s(l, "tenantId")) && J.s(target, "email").equalsIgnoreCase(J.s(l, "email"))) {
                        l.addProperty("status", "Đang dùng");
                    }
                }
                s.state().addProperty("version", s.version() + 1);
                s.audit(target, "Kích hoạt tài khoản từ liên kết thủ công", J.s(target, "id"), s.tenant(target));
                s.save();
                return J.obj("ok", true, "result", J.obj("email", J.s(target, "email")), "version", s.version());
            } catch (Exception err) { s.restore(backup); throw err; }
        }
    }

    // Tìm phiên theo mã trong cookie
    JsonObject authenticateToken(String token) {
        J.check(token != null && !token.isBlank() && token.length() <= 128,
            401, "UNAUTHENTICATED", "Vui lòng đăng nhập lại.");
        JsonObject session = J.o(J.o(s.state(), "sessions"), J.sha(token));
        JsonObject user = s.me(session);
        J.check(session.has("uid") && !J.b(session, "revoked") && J.n(session, "expires") > s.epoch()
            && s.active(user) && !s.communePaused(user), 401, "UNAUTHENTICATED", "Vui lòng đăng nhập lại.");
        return session.deepCopy();
    }

    // Đăng xuất phiên đang dùng
    void logout(JsonObject session) throws IOException {
        JsonObject stored = s.ensureSession(session);
        JsonObject backup = s.state().deepCopy();
        try {
            stored.addProperty("revoked", true);
            s.save();
        } catch (IOException err) { s.restore(backup); throw err; }
    }

    // Đăng xuất tài khoản khỏi mọi nơi, trừ nơi đang bấm
    JsonElement logoutOthers(JsonObject session, JsonObject u) {
        for (JsonElement raw : J.o(s.state(), "sessions").asMap().values()) {
            JsonObject other = raw.getAsJsonObject();
            if (J.s(other, "uid").equals(J.s(u, "id")) && !J.s(other, "id").equals(J.s(session, "id")))
                other.addProperty("revoked", true);
        }
        return new JsonPrimitive(true);
    }

    // Đăng xuất một phiên ở máy khác
    JsonElement revokeSession(JsonObject u, String id) {
        JsonObject target = null;
        for (JsonElement raw : J.o(s.state(), "sessions").asMap().values())
            if (J.s(raw.getAsJsonObject(), "id").equals(id)) target = raw.getAsJsonObject();
        J.check(target != null && (J.s(target, "uid").equals(J.s(u, "id")) || s.user(J.s(target, "uid")) != null
            && s.tenant(s.user(J.s(target, "uid"))).equals(s.tenant(u))
            && s.has(u, "handover", J.s(s.user(J.s(target, "uid")), "dept"))),
            404, "NOT_FOUND", "Không tìm thấy phiên đăng nhập trong phạm vi của bạn.");
        target.addProperty("revoked", true);
        return new JsonPrimitive(true);
    }
}
