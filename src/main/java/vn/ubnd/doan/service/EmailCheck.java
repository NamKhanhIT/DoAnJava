package vn.ubnd.doan.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.util.Locale;

// Xác minh email nhận mã đăng nhập
final class EmailCheck {
    static final int CODE_SECONDS = 600, MAX_WRONG = 5, MAX_SENDS_PER_HOUR = 5;

    private final WorkspaceService s;

    EmailCheck(WorkspaceService service) { s = service; }

    static String newCode() { return String.format(Locale.ROOT, "%06d", J.RANDOM.nextInt(1_000_000)); }
    static String mask(String email) {
        return email.isBlank() ? "" : email.charAt(0) + "***" + email.substring(email.indexOf('@'));
    }

    // Bỏ khoảng trắng, đổi chữ thường và kiểm tra email
    static String clean(String raw) {
        String email = raw.trim().toLowerCase(Locale.ROOT);
        J.check(email.length() <= 200 && email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s.]+"), 400, "VALIDATION", "Email không hợp lệ.");
        return email;
    }

    // Mỗi người nhận tối đa 5 mã trong một giờ
    JsonArray countSend(String uid) {
        JsonObject all = J.o(s.state(), "emailChecks"), old = J.o(all, uid);
        JsonArray sent = new JsonArray();
        for (JsonElement at : J.a(old, "sent")) if (at.getAsLong() > s.epoch() - 3600) sent.add(at);
        J.check(sent.size() < MAX_SENDS_PER_HOUR, 429, "RATE_LIMITED", "Bạn đã nhận 5 mã trong một giờ. Hãy thử lại sau.");
        sent.add(s.epoch());
        old.add("sent", sent);
        all.add(uid, old);
        return sent;
    }

    // Nhớ email nhận mã của một người
    void remember(JsonObject u, String email) {
        J.o(s.state(), "otpEmails").add(J.s(u, "id"), J.obj("email", email, "at", s.now()));
        tellOwner(u, "Mã đăng nhập từ nay gửi về " + mask(email));
        s.audit(u, "Xác minh email nhận mã", mask(email), s.tenant(u));
    }

    // Email đã xác minh của một người, chưa có thì trống
    String verified(String uid) { return J.s(J.o(J.o(s.state(), "otpEmails"), uid), "email"); }

    // Email đang chờ nhập mã
    String pending(String uid) {
        JsonObject check = J.o(J.o(s.state(), "emailChecks"), uid);
        return usable(check) ? J.s(check, "email") : "";
    }

    private boolean usable(JsonObject check) {
        return !J.s(check, "hash").isBlank() && J.n(check, "expires") > s.epoch() && J.n(check, "wrong") < MAX_WRONG;
    }

    // Gửi mã tới địa chỉ mới; chạy trên máy mà chưa có dịch vụ thư thì trả mã để hiện lên màn hình
    JsonObject send(JsonObject session, String rawEmail, String password) throws Exception {
        String email = clean(rawEmail), code = newCode();
        boolean byMail = s.mail().ready();
        J.check(byMail || !s.isShared(),
            501, "INTEGRATION_NOT_CONFIGURED", "Hệ thống chưa bật gửi thư nên chưa xác minh được email.");
        checkPassword(session, password);
        synchronized (s) {
            JsonObject u = s.me(s.ensureSession(session));
            JsonObject backup = s.state().deepCopy();
            try {
                JsonArray sent = countSend(J.s(u, "id"));
                J.o(s.state(), "emailChecks").add(J.s(u, "id"), J.obj("email", email, "hash", J.sha(J.s(u, "id") + ":" + code),
                    "expires", s.epoch() + CODE_SECONDS, "wrong", 0, "sent", sent));
                s.save();
            } catch (IOException failure) { s.restore(backup); throw failure; }
        }
        if (byMail) deliver(email, "Mã xác minh email", code, CODE_SECONDS / 60);
        return byMail ? J.obj("email", email) : J.obj("email", email, "demoCode", code);
    }

    JsonObject confirm(JsonObject session, String code) throws Exception {
        synchronized (s) {
            JsonObject u = s.me(s.ensureSession(session));
            String uid = J.s(u, "id");
            JsonObject check = J.o(J.o(s.state(), "emailChecks"), uid);
            J.check(usable(check), 400, "INVALID_OTP", "Mã đã hết hạn hoặc nhập sai quá 5 lần. Hãy gửi lại mã.");
            J.check(code.trim().matches("[0-9]{6}"), 400, "VALIDATION", "Mã gồm đúng 6 chữ số.");
            JsonObject backup = s.state().deepCopy();
            try {
                if (!J.constant(J.s(check, "hash"), J.sha(uid + ":" + code.trim()))) {
                    check.addProperty("wrong", J.n(check, "wrong") + 1);
                    s.save();
                    long left = MAX_WRONG - J.n(check, "wrong");
                    throw new ApiError(400, "INVALID_OTP", left > 0 ? "Mã chưa đúng. Bạn còn " + left + " lần nhập."
                        : "Bạn đã nhập sai 5 lần. Hãy gửi lại mã.");
                }
                String email = J.s(check, "email");
                check.addProperty("hash", "");
                remember(u, email);
                s.save();
                return J.obj("email", email);
            } catch (IOException failure) { s.restore(backup); throw failure; }
        }
    }

    // Thôi dùng email nhận mã
    void remove(JsonObject session, String password) throws Exception {
        checkPassword(session, password);
        synchronized (s) {
            JsonObject u = s.me(s.ensureSession(session));
            JsonObject backup = s.state().deepCopy();
            try {
                J.o(s.state(), "otpEmails").remove(J.s(u, "id"));
                J.o(s.state(), "emailChecks").remove(J.s(u, "id"));
                tellOwner(u, "Đã bỏ email nhận mã đăng nhập");
                s.audit(u, "Bỏ email nhận mã", "", s.tenant(u));
                s.save();
            } catch (IOException failure) { s.restore(backup); throw failure; }
        }
    }

    void deliver(String to, String subject, String code, int minutes) {
        try {
            // Mã nằm ngay trong tiêu đề để đọc được từ thanh thông báo của điện thoại
            s.mail().send(to, code + " là " + subject.toLowerCase(Locale.ROOT) + " của bạn",
                "Mã của bạn là " + code + ", dùng được trong " + minutes
                + " phút.\nKhông đưa mã này cho bất kỳ ai, kể cả người của bộ phận hỗ trợ.", MauThu.ma(subject, code, minutes,
                    s.mail().logo()));
        } catch (IOException failure) {
            // Chạy trên máy thì nói rõ cần sửa gì, bản dùng chung chỉ ghi vào nhật ký máy chủ
            System.getLogger("doan").log(System.Logger.Level.WARNING, "Chưa gửi được thư: " + failure.getMessage());
            throw new ApiError(502, "MAIL_FAILED", s.isShared() ? "Chưa gửi được thư. Hãy thử lại sau ít phút."
                : "Chưa gửi được thư. " + failure.getMessage());
        }
    }

    // Hỏi lại mật khẩu; băm ngoài khóa vì mất thời gian
    private void checkPassword(JsonObject session, String password) throws Exception {
        String email, salt, hash;
        synchronized (s) {
            JsonObject u = s.me(s.ensureSession(session)), credential = J.o(J.o(s.state(), "credentials"), J.s(u, "id"));
            email = J.s(u, "email").toLowerCase(Locale.ROOT);
            s.dangNhap.reserveLogin(email);
            salt = J.s(credential, "salt");
            hash = J.s(credential, "hash");
        }
        boolean right = !salt.isBlank() && password != null && J.constant(hash, DangNhap.passwordHash(password, salt));
        J.check(right, 403, "INVALID_CREDENTIALS", "Mật khẩu hiện tại chưa đúng.");
        synchronized (s) { s.dangNhap.releaseLogin(email); }
    }

    private void tellOwner(JsonObject u, String title) {
        s.list("notifs").add(J.obj("id", "n_" + java.util.UUID.randomUUID(), "to", J.s(u, "id"), "type", "system", "title", title,
            "body",
            "Nếu không phải bạn làm, hãy đổi lại ngay và báo quản trị.", "at", s.now(), "read", false, "tenantId", s.tenant(u),
            "target", J.obj("kind", "email", "id", "")));
    }
}
