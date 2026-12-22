package vn.ubnd.doan.service;

import com.google.gson.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;

public final class J {
    public static final Gson GSON = new GsonBuilder().serializeNulls().setStrictness(Strictness.STRICT).create();
    static final SecureRandom RANDOM = new SecureRandom();
    public static JsonObject obj(Object... pairs) {
        JsonObject o = new JsonObject();
        for (int i = 0; i < pairs.length; i += 2) o.add((String) pairs[i], GSON.toJsonTree(pairs[i + 1]));
        return o;
    }
    public static JsonObject ok(Object value) { return obj("ok", true, "result", value); }
    public static JsonObject error(String code, String message) { return obj("ok", false, "error", obj("code", code, "message", message, "fields", new JsonObject())); }
    public static String s(JsonObject o, String key) { JsonElement v = o.get(key); return v == null || v.isJsonNull() ? "" : v.getAsString(); }
    public static boolean b(JsonObject o, String key) { return o.has(key) && !o.get(key).isJsonNull() && o.get(key).getAsBoolean(); }
    public static long n(JsonObject o, String key) { return o.has(key) && !o.get(key).isJsonNull() ? o.get(key).getAsLong() : 0; }
    public static JsonArray a(JsonObject o, String key) { return o.has(key) && o.get(key).isJsonArray() ? o.getAsJsonArray(key) : new JsonArray(); }
    public static JsonObject o(JsonObject o, String key) { return o.has(key) && o.get(key).isJsonObject() ? o.getAsJsonObject(key) : new JsonObject(); }
    public static boolean contains(JsonArray a, String s) { for (JsonElement v : a) if (v.isJsonPrimitive() && v.getAsString().equals(s)) return true; return false; }
    public static void check(boolean condition, int status, String code, String message) { if (!condition) throw new ApiError(status, code, message); }
    public static String token() { byte[] bytes = new byte[32]; RANDOM.nextBytes(bytes); return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes); }
    public static String sha(String value) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8))); }
        catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }
    public static boolean constant(String a, String b) { return a != null && b != null && MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8)); }
    /** Tên dễ hiểu của các ô hay bị bỏ trống, dùng trong câu báo lỗi. */
    private static final Map<String, String> LABELS = Map.ofEntries(Map.entry("title", "tên hoặc trích yếu"), Map.entry("name", "họ tên"),
        Map.entry("reason", "lý do"), Map.entry("dept", "phòng"), Map.entry("owner", "người phụ trách"), Map.entry("due", "hạn"),
        Map.entry("start", "ngày bắt đầu"), Map.entry("end", "ngày kết thúc"), Map.entry("startAt", "giờ bắt đầu"), Map.entry("date", "ngày"),
        Map.entry("email", "email"), Map.entry("password", "mật khẩu"), Map.entry("host", "người chủ trì"), Map.entry("no", "số, ký hiệu"),
        Map.entry("issuer", "cơ quan gửi"), Map.entry("issued", "ngày ban hành"), Map.entry("to", "nơi nhận"), Map.entry("approver", "người duyệt"));
    public static String required(JsonObject o, String key) {
        String s = s(o, key).trim(), label = LABELS.getOrDefault(key, key);
        check(!s.isBlank(), 400, "VALIDATION", "Bạn chưa nhập " + label + ".");
        check(s.length() <= 10_000, 400, "VALIDATION", "Nội dung quá dài ở ô " + label + ".");
        return s;
    }
    public static void allow(JsonObject o, String... keys) {
        Set<String> allowed = Set.of(keys);
        for (String k : o.keySet()) check(allowed.contains(k), 400, "VALIDATION", "Trường không được phép: " + k + ".");
    }
}
