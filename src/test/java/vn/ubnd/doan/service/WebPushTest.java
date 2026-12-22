package vn.ubnd.doan.service;

import static org.junit.jupiter.api.Assertions.*;
import static vn.ubnd.doan.service.UxClockTest.command;
import static vn.ubnd.doan.service.UxClockTest.login;
import static vn.ubnd.doan.service.UxClockTest.rejected;

import com.google.gson.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

// Thông báo đẩy ra trình duyệt
class WebPushTest {
    private static final Path SEED = Path.of("src/main/resources/demo/seed.json");
    private static final String A = "https://fcm.googleapis.com/fcm/send/a", B = "https://updates.push.services.mozilla.com/b";
    @TempDir Path data;
    private final UxClockTest.MutableClock clock = new UxClockTest.MutableClock();
    private final BlockingQueue<String> sent = new LinkedBlockingQueue<>();
    private volatile int answer = 201;
    private WorkspaceService s;

    @BeforeEach void open() throws Exception {
        s = new WorkspaceService(data, SEED, true, clock);
        s.usePush(new WebPush(s) {
            @Override int post(String endpoint, String authorization) { sent.add(endpoint + " " + authorization); return answer; }
        });
    }
    @AfterEach void close() throws Exception { s.close(); }

    private void note(String uid) throws Exception {
        synchronized (s) {
            s.list("notifs").add(J.obj("id", "n_" + UUID.randomUUID(), "to", uid, "type", "system", "title", "Thử", "body", "", "at", s.now(), "read", false));
            s.save();
        }
    }

    @Test
    void onlyKnownPushServicesAreAccepted() {
        assertTrue(WebPush.allowed(A) && WebPush.allowed(B));
        for (String bad : List.of("http://fcm.googleapis.com/x", "https://localhost/x", "https://fcm.googleapis.com.xau.vn/x", "https://fcm.googleapis.com:8080/x", "https://a@fcm.googleapis.com/x", "không phải địa chỉ"))
            assertFalse(WebPush.allowed(bad), bad);
    }

    @Test
    void newNotificationReachesOnlyTheReceiver() throws Exception {
        JsonObject duc = login(s, "quyen.nh@namdan.example");
        s.setPush(duc, A, true);
        note("u2");
        note("u5");
        String got = sent.poll(5, TimeUnit.SECONDS);
        assertTrue(got.startsWith(A + " vapid t=") && got.endsWith("k=" + s.pushKey()));
        String body = new String(Base64.getUrlDecoder().decode(got.split("\\.")[3]), StandardCharsets.UTF_8);
        assertTrue(body.contains("\"aud\":\"https://fcm.googleapis.com\""), body);
        assertNull(sent.poll(200, TimeUnit.MILLISECONDS), "người khác có thông báo thì không gửi");
        s.setPush(duc, A, false);
        note("u5");
        assertNull(sent.poll(200, TimeUnit.MILLISECONDS), "đã tắt");
    }

    @Test
    void aBrowserBelongsToTheLastPersonAndDeadOnesAreDropped() throws Exception {
        s.setPush(login(s, "quyen.nh@namdan.example"), A, true);
        s.setPush(login(s, "mao.ns@namdan.example"), A, true);
        note("u5");
        assertNull(sent.poll(200, TimeUnit.MILLISECONDS));
        answer = 410;
        note("u2");
        assertNotNull(sent.poll(5, TimeUnit.SECONDS));
        for (int i = 0; i < 50 && left() > 0; i++) Thread.sleep(20);
        assertEquals(0, left(), "trình duyệt đã gỡ thì bỏ khỏi danh sách");
    }

    private int left() { synchronized (s) { return J.a(J.o(J.o(s.state(), "push"), "browsers"), "u2").size(); } }

    @Test
    void theSecretNeverLeavesTheServer() throws Exception {
        JsonObject duc = login(s, "quyen.nh@namdan.example");
        s.pushKey();
        assertFalse(s.workspaceResult(duc).toString().contains("privateKey"));
        rejected(400, () -> s.setPush(duc, "https://localhost/x", true), "địa chỉ lạ");
    }
}
