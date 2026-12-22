package vn.ubnd.doan.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.math.BigInteger;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.interfaces.ECPublicKey;
import java.security.spec.ECGenParameterSpec;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.Duration;
import java.util.Base64;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

// Thông báo đẩy ra trình duyệt. Tin gửi đi không có nội dung: trình duyệt nhận tín hiệu rồi tự hỏi lại máy chủ,
// nên dịch vụ đẩy của hãng trình duyệt không đọc được thông báo của cán bộ
class WebPush {
    static final int MAX_BROWSERS = 5;
    // Chỉ gửi tới dịch vụ đẩy của các trình duyệt lớn
    private static final List<String> HOSTS = List.of("fcm.googleapis.com", ".push.services.mozilla.com",
        ".notify.windows.com", "web.push.apple.com");
    private static final Base64.Encoder B64 = Base64.getUrlEncoder().withoutPadding();

    private final WorkspaceService s;
    private Set<String> known;   // các thông báo đã có, null khi đang khởi động

    WebPush(WorkspaceService service) { s = service; }

    static boolean allowed(String endpoint) {
        try {
            URI uri = URI.create(endpoint);
            String host = uri.getHost();
            return endpoint.length() <= 1000 && "https".equals(uri.getScheme()) && host != null && uri.getPort() == -1
                && uri.getUserInfo() == null
                    && HOSTS.stream().anyMatch(h -> h.startsWith(".") ? host.endsWith(h) : host.equals(h));
        } catch (IllegalArgumentException wrong) { return false; }
    }

    // Tạo cặp khóa một lần rồi giữ trong kho dữ liệu
    private JsonObject keys() throws Exception {
        JsonObject push = J.o(s.state(), "push");
        if (!push.has("publicKey")) {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("EC");
            generator.initialize(new ECGenParameterSpec("secp256r1"));
            KeyPair pair = generator.generateKeyPair();
            var point = ((ECPublicKey) pair.getPublic()).getW();
            byte[] raw = new byte[65];
            raw[0] = 4;
            put(raw, 1, point.getAffineX());
            put(raw, 33, point.getAffineY());
            push = J.obj("publicKey", B64.encodeToString(raw), "privateKey", B64.encodeToString(pair.getPrivate().getEncoded()),
                "browsers", new JsonObject());
            s.state().add("push", push);
            s.save();
        }
        return push;
    }

    // Chép một số vào đúng 32 byte
    private static void put(byte[] out, int at, BigInteger number) {
        byte[] bytes = number.toByteArray();
        int length = Math.min(32, bytes.length);
        System.arraycopy(bytes, bytes.length - length, out, at + 32 - length, length);
    }

    String publicKey() throws Exception { return J.s(keys(), "publicKey"); }

    void turnOn(String uid, String endpoint) throws Exception {
        J.check(allowed(endpoint), 400, "VALIDATION", "Trình duyệt này chưa dùng được thông báo đẩy.");
        JsonObject browsers = J.o(keys(), "browsers");
        forget(browsers, endpoint); // một trình duyệt chỉ báo cho người bật sau cùng
        JsonArray mine = J.a(browsers, uid);
        while (mine.size() >= MAX_BROWSERS) mine.remove(0);
        mine.add(endpoint);
        browsers.add(uid, mine);
        s.save();
    }

    void turnOff(String endpoint) throws IOException {
        forget(J.o(J.o(s.state(), "push"), "browsers"), endpoint);
        s.save();
    }

    private static void forget(JsonObject browsers, String endpoint) {
        for (JsonElement list : browsers.asMap().values())
            for (int i = list.getAsJsonArray().size() - 1; i >= 0; i--)
                if (list.getAsJsonArray().get(i).getAsString().equals(endpoint)) list.getAsJsonArray().remove(i);
    }

    void start() { known = ids(); }

    private Set<String> ids() {
        Set<String> ids = new HashSet<>();
        for (JsonElement note : s.list("notifs")) ids.add(J.s(note.getAsJsonObject(), "id"));
        return ids;
    }

    // Gọi sau mỗi lần lưu: có thông báo mới thì báo tới trình duyệt của người nhận
    void afterSave() {
        if (known == null) return;
        Set<String> old = known, people = new HashSet<>(), urgent = new HashSet<>();
        known = ids();
        for (JsonElement raw : s.list("notifs")) {
            JsonObject note = raw.getAsJsonObject();
            if (!old.contains(J.s(note, "id")) && !J.b(note, "read")) {
                people.add(J.s(note, "to"));
                if (J.s(note, "type").equals("urge")) urgent.add(J.s(note, "to"));
            }
        }
        JsonObject push = J.o(s.state(), "push"), browsers = J.o(push, "browsers");
        for (String uid : people) {
            JsonObject u = s.user(uid);
            if (!s.active(u) || s.thongBao.inQuietHours(u) && !urgent.contains(uid)) continue;
            for (JsonElement endpoint : J.a(browsers, uid)) {
                String to = endpoint.getAsString();
                String key = J.s(push, "publicKey"), secret = J.s(push, "privateKey");
                long now = s.epoch();
                Thread.startVirtualThread(() -> send(to, key, secret, now));
            }
        }
    }

    private void send(String endpoint, String key, String secret, long now) {
        try {
            int status = post(endpoint, "vapid t=" + ticket(endpoint, secret, now) + ", k=" + key);
            // trình duyệt đã gỡ đăng ký
            if (status == 404 || status == 410) synchronized (s) {
                turnOff(endpoint);
            }
            else if (status / 100 != 2)
                System.getLogger("doan").log(System.Logger.Level.WARNING, "Thông báo đẩy trả mã " + status);
        } catch (Exception failure) {
            System.getLogger("doan").log(System.Logger.Level.WARNING,
                "Chưa gửi được thông báo đẩy: " + failure.getClass().getSimpleName());
        }
    }

    // Vé ký bằng khóa riêng để dịch vụ đẩy biết ai gửi, dùng trong 12 giờ
    static String ticket(String endpoint, String secret, long now) throws Exception {
        URI uri = URI.create(endpoint);
        String head = text("{\"typ\":\"JWT\",\"alg\":\"ES256\"}");
        String body = text(J.GSON.toJson(J.obj("aud", uri.getScheme() + "://" + uri.getHost(), "exp", now + 43200,
            "sub", "mailto:no-reply@example.com")));
        PrivateKey key = KeyFactory.getInstance("EC")
            .generatePrivate(new PKCS8EncodedKeySpec(Base64.getUrlDecoder().decode(secret)));
        Signature signature = Signature.getInstance("SHA256withECDSAinP1363Format");
        signature.initSign(key);
        signature.update((head + "." + body).getBytes(StandardCharsets.UTF_8));
        return head + "." + body + "." + B64.encodeToString(signature.sign());
    }

    private static String text(String json) { return B64.encodeToString(json.getBytes(StandardCharsets.UTF_8)); }

    int post(String endpoint, String authorization) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(endpoint)).timeout(Duration.ofSeconds(10))
            .header("Authorization", authorization).header("TTL", "86400").POST(HttpRequest.BodyPublishers.noBody()).build();
        // HTTP/1.1 thì Java mới gửi Content-Length: 0, thiếu nó Edge trả mã 411
        try (HttpClient client = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).connectTimeout(Duration.ofSeconds(5)).build()) {
            return client.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
        }
    }
}
