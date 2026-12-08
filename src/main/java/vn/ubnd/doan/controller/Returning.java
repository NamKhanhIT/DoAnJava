package vn.ubnd.doan.controller;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.Map;

/**
 * Trợ giúp cho màn đăng nhập (design-template bf-login, bf-login-back, bf-login-err):
 * nhớ người đã vào trên máy này để hiện "Chào mừng quay trở lại", kiểm tra dạng email trước khi gửi đi.
 */
final class Returning {
    static final String COOKIE = "da_vao";
    private static final int ONE_YEAR = 365 * 24 * 3600;
    private static final DateTimeFormatter VN = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.of("Asia/Ho_Chi_Minh"));

    private Returning() {}

    /** Email phải có phần tên, dấu @ và tên miền có ít nhất một dấu chấm. */
    static boolean emailLooksValid(String email) {
        return email != null && email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s.]+");
    }

    /** Chỉ nhớ người đã vào khi họ tích "Ghi nhớ đăng nhập 14 ngày" (máy ở UBND thường dùng chung). */
    static boolean keepsReturning(String rememberParam) {
        return "true".equals(rememberParam);
    }

    static String encode(String name, String email) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString((name + "\n" + email).getBytes(StandardCharsets.UTF_8));
    }

    /** Tên, email và hai chữ đầu của tên gọi; null khi cookie không hợp lệ. */
    static Map<String, String> decode(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            String[] parts = new String(Base64.getUrlDecoder().decode(value), StandardCharsets.UTF_8).split("\n", 2);
            if (parts.length != 2 || !emailLooksValid(parts[1]) || parts[0].isBlank()) return null;
            String[] words = parts[0].trim().split("\\s+");
            String initials = words.length == 1 ? words[0].substring(0, 1)
                : words[words.length - 2].substring(0, 1) + words[words.length - 1].substring(0, 1);
            return Map.of("name", parts[0], "email", parts[1], "initials", initials.toUpperCase());
        } catch (IllegalArgumentException invalid) {
            return null;
        }
    }

    static Map<String, String> read(HttpServletRequest request) {
        return decode(Web.cookie(request, COOKIE));
    }

    static void remember(HttpServletRequest request, HttpServletResponse response, String name, String email) {
        set(request, response, encode(name, email), ONE_YEAR);
    }

    static void clear(HttpServletRequest request, HttpServletResponse response) {
        set(request, response, "", 0);
    }

    private static void set(HttpServletRequest request, HttpServletResponse response, String value, int age) {
        Cookie cookie = new Cookie(COOKIE, value);
        String context = request.getContextPath();
        cookie.setPath(context.isEmpty() ? "/" : context);
        cookie.setMaxAge(age);
        cookie.setHttpOnly(true);
        cookie.setSecure(request.isSecure());
        cookie.setAttribute("SameSite", "Lax");
        response.addCookie(cookie);
    }

    static String vnTime(long epochSecond) {
        return VN.format(Instant.ofEpochSecond(epochSecond));
    }
}
