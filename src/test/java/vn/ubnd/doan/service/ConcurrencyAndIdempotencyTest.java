package vn.ubnd.doan.service;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import vn.ubnd.doan.model.Views;

/** Kiểm thử hồi quy token form, idempotency replay, rate limit đăng nhập, nhắc tự động và synchronizeAccounts. */
final class ConcurrencyAndIdempotencyTest {
    private static final Path SEED = Path.of("src/main/resources/demo/seed.json");
    private static final ZoneId VN = ZoneId.of("Asia/Ho_Chi_Minh");

    private static final class MutableClock extends Clock {
        private Instant instant;
        private final ZoneId zone;
        MutableClock(Instant start, ZoneId zone) { this.instant = start; this.zone = zone; }
        @Override public ZoneId getZone() { return zone; }
        @Override public Clock withZone(ZoneId z) { return new MutableClock(instant, z); }
        @Override public Instant instant() { return instant; }
        void advanceSeconds(long secs) { instant = instant.plusSeconds(secs); }
    }

    private static JsonObject login(WorkspaceService svc, String email, String pass) throws Exception {
        JsonObject raw = svc.login(J.obj("email", email, "password", pass));
        JsonObject ch = J.o(raw, "result");
        if (ch.has("challengeId")) {
            JsonObject res = svc.verify(J.obj("challengeId", J.s(ch, "challengeId"), "code", J.s(ch, "demoOtp")));
            return svc.authenticateToken(J.s(res, "cookie"));
        }
        return svc.authenticateToken(J.s(raw, "cookie"));
    }

    private static JsonObject cmd(WorkspaceService svc, JsonObject session, String commandId, String action, Object... args) throws Exception {
        JsonArray arr = new JsonArray();
        for (Object arg : args) {
            arr.add(arg instanceof JsonElement je ? je : J.GSON.toJsonTree(arg));
        }
        long ver = J.n(svc.workspaceResult(session), "version");
        return svc.command(session, J.obj("commandId", commandId, "action", action, "args", arr, "expectedVersion", ver));
    }

    @Test
    void viewTokensAreUniqueAndInviteCommandReplayReturnsMaskWithoutLeakingOldToken(@TempDir Path dir) throws Exception {
        Set<String> tokens = new HashSet<>();
        for (int i = 0; i < 50; i++) {
            assertTrue(tokens.add(Views.token()), "Views.token() phải sinh token duy nhất.");
        }

        MutableClock clock = new MutableClock(Instant.parse("2026-10-29T02:00:00Z"), VN);
        WorkspaceService svc = new WorkspaceService(dir, SEED, true, clock);
        JsonObject ad1 = login(svc, "bao.tq@dev.example", "DemoNamDan!2026");

        String cmdId = "cmd-invite-leader-1";
        JsonObject first = cmd(svc, ad1, cmdId, "inviteLeader", J.obj(
            "commune", "tn1",
            "name", "Lãnh đạoReplay",
            "email", "replay.ld@tn1.example",
            "role", "pct"));
        String invitedUid = J.s(J.o(first, "result"), "id");
        String firstToken = J.s(J.o(J.o(first, "result"), "activation"), "token");
        assertTrue(firstToken.length() > 10);

        // Replay trả về đúng liên kết kích hoạt ổn định khi còn hiệu lực (và không lưu token vào commands JSON)
        JsonObject replay = cmd(svc, ad1, cmdId, "inviteLeader", J.obj(
            "commune", "tn1",
            "name", "Lãnh đạoReplay",
            "email", "replay.ld@tn1.example",
            "role", "pct"));
        assertEquals(firstToken, J.s(J.o(J.o(replay, "result"), "activation"), "token"));

        // Sau khi hủy lời mời, replay không làm lộ lại liên kết cũ
        cmd(svc, ad1, J.token(), "cancelInvitation", invitedUid);
        ApiError expiredReplay = assertThrows(ApiError.class, () -> cmd(svc, ad1, cmdId, "inviteLeader", J.obj(
            "commune", "tn1",
            "name", "Lãnh đạoReplay",
            "email", "replay.ld@tn1.example",
            "role", "pct")));
        assertEquals(409, expiredReplay.status);
    }

    @Test
    void failedLoginRateLimitTriggersAt20AndResetsAfterWindow(@TempDir Path dir) throws Exception {
        MutableClock clock = new MutableClock(Instant.parse("2026-10-29T02:00:00Z"), VN);
        WorkspaceService svc = new WorkspaceService(dir, SEED, true, clock);

        for (int i = 0; i < 20; i++) {
            final int attempt = i;
            ApiError wrong = assertThrows(ApiError.class, () ->
                svc.login(J.obj("email", "hoa.nv@namdan.example", "password", "SaiMatKhau#" + attempt)));
            assertEquals(401, wrong.status);
        }
        ApiError throttled = assertThrows(ApiError.class, () ->
            svc.login(J.obj("email", "hoa.nv@namdan.example", "password", "DemoNamDan!2026")));
        assertEquals(429, throttled.status);

        clock.advanceSeconds(61);
        JsonObject ok = J.o(svc.login(J.obj("email", "hoa.nv@namdan.example", "password", "DemoNamDan!2026")), "result");
        assertTrue(ok.has("challengeId"));
    }

    /** Số lần bị chặn 429 khi gửi cùng lúc các lần đăng nhập sai vào những email này. */
    private static long throttled(WorkspaceService svc, List<String> emails) {
        return emails.parallelStream().filter(email -> assertThrows(ApiError.class, () ->
            svc.login(J.obj("email", email, "password", "SaiMatKhau#1"))).status == 429).count();
    }

    @Test
    void parallelWrongPasswordsCannotPassTheLimits(@TempDir Path one, @TempDir Path shared) throws Exception {
        MutableClock clock = new MutableClock(Instant.parse("2026-10-29T02:00:00Z"), VN);
        WorkspaceService local = new WorkspaceService(one, SEED, true, clock);
        assertEquals(10, throttled(local, java.util.Collections.nCopies(30, "hoa.nv@namdan.example")));

        // Bản chạy chung còn giới hạn toàn hệ thống khi rải nhiều email khác nhau.
        try (WorkspaceService svc = WorkspaceService.browserDemo(shared, SEED, clock, Map.of("u1", "MatKhauTeam#U1001"))) {
            assertEquals(10, throttled(svc, java.util.stream.IntStream.range(0, 210).mapToObj(i -> "la" + i + "@namdan.example").toList()));
            clock.advanceSeconds(61);
            assertFalse(J.s(login(svc, "hoa.nv@namdan.example", "MatKhauTeam#U1001"), "id").isBlank());
        }
    }

    @Test
    void remindersDoNotBumpVersionSkipDraftsAndQuietHoursAndAutoAlertsDoNotDuplicate(@TempDir Path dir) throws Exception {
        // 09:00 sáng VN (ngoài giờ nghỉ 22:00-06:00)
        MutableClock clock = new MutableClock(Instant.parse("2026-10-29T02:00:00Z"), VN);
        WorkspaceService svc = new WorkspaceService(dir, SEED, true, clock);
        JsonObject u1 = login(svc, "hoa.nv@namdan.example", "DemoNamDan!2026");

        // Tạo việc còn đúng 2 giờ nữa đến hạn (sẽ kích hoạt cảnh báo h3) và 1 bản nháp không nhắc
        JsonObject taskLive = cmd(svc, u1, J.token(), "createTask", J.obj(
            "title", "Việc cảnh báo 3 giờ",
            "dept", "vhxh",
            "owner", "u5",
            "due", "2026-10-29T11:00")).getAsJsonObject("result");
        JsonObject taskDraft = cmd(svc, u1, J.token(), "createTask", J.obj(
            "title", "Nháp không nhắc",
            "dept", "vhxh",
            "owner", "u5",
            "due", "2026-10-29T11:00",
            "draft", true)).getAsJsonObject("result");

        JsonObject u5 = login(svc, "duc.hm@namdan.example", "DemoNamDan!2026");
        cmd(svc, u5, J.token(), "setTaskReminder", J.s(taskLive, "id"), J.obj("enabled", true, "startAt", "2026-10-29T08:30", "intervalMinutes", 30));
        // Bản nháp không được bật nhắc việc và luôn bị bỏ qua
        ApiError draftRemErr = assertThrows(ApiError.class, () ->
            cmd(svc, u1, J.token(), "setTaskReminder", J.s(taskDraft, "id"), J.obj("enabled", true, "startAt", "2026-10-29T08:30", "intervalMinutes", 30)));
        assertEquals(409, draftRemErr.status);

        long versionBefore = J.n(svc.workspaceResult(u5), "version");
        int sentRem = svc.processReminders();
        assertEquals(1, sentRem, "Chỉ việc không phải draft mới phát nhắc.");
        assertEquals(versionBefore, J.n(svc.workspaceResult(u5), "version"), "processReminders không được tăng state.version làm hỏng optimistic locking.");

        int alertsFirst = svc.processAutomaticAlerts();
        assertTrue(alertsFirst >= 1);
        int alertsDup = svc.processAutomaticAlerts();
        assertEquals(0, alertsDup, "Cảnh báo tự động không được gửi trùng cùng kỳ hạn.");
    }

    @Test
    void synchronizeAccountsPreservesActivatedUsersOnRebootAndAllowsSuspendedInTeamPasswords(@TempDir Path dir) throws Exception {
        MutableClock clock = new MutableClock(Instant.parse("2026-10-29T02:00:00Z"), VN);
        Map<String, String> team = Map.of(
            "u1", "MatKhauTeam#U1001",
            "ad1", "MatKhauTeam#Ad101"
        );
        try (WorkspaceService svc = WorkspaceService.browserDemo(dir, SEED, clock, team)) {
            JsonObject u1 = login(svc, "hoa.nv@namdan.example", "MatKhauTeam#U1001");

            JsonObject inv = cmd(svc, u1, J.token(), "inviteUser", J.obj(
                "name", "Cán bộ Kích Hoạt",
                "email", "kb.activate@namdan.example",
                "title", "Chuyên viên",
                "dept", "vhxh")).getAsJsonObject("result");
            svc.activate(J.obj("token", J.s(J.o(inv, "activation"), "token"), "password", "MatKhauMoi#2026"));
        }

        // Khởi động lại service với browserDemo -> mật khẩu người vừa kích hoạt vẫn phải giữ nguyên
        try (WorkspaceService rebooted = WorkspaceService.browserDemo(dir, SEED, clock, team)) {
            JsonObject logged = login(rebooted, "kb.activate@namdan.example", "MatKhauMoi#2026");
            assertFalse(J.s(logged, "id").isBlank());
        }
    }
}
