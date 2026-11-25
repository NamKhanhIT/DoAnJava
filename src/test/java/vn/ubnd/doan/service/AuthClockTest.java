package vn.ubnd.doan.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.google.gson.*;
import java.nio.file.*;
import java.time.*;

/** Real WorkspaceService with an injectable clock: security expiry never follows the frozen demo date. */
public class AuthClockTest {
    static final class MutableClock extends Clock {
        Instant current = Instant.parse("2026-10-26T00:00:00Z");
        public ZoneId getZone() { return ZoneOffset.UTC; }
        public Clock withZone(ZoneId zone) { return this; }
        public Instant instant() { return current; }
        void advance(long seconds) { current = current.plusSeconds(seconds); }
    }
    static void require(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
    static void denied(Runnable action, String message) {
        try { action.run(); } catch (ApiError err) { require(err.status == 401, message + ": wrong status " + err.status); return; }
        throw new AssertionError(message);
    }
    static JsonObject challenge(WorkspaceService e, boolean remember) throws Exception { return J.o(e.login(J.obj("email", "lan.ttm@namdan.example", "password", "DemoNamDan!2026", "remember", remember)), "result"); }
    static JsonObject verify(WorkspaceService e, JsonObject c) throws Exception { return e.verify(J.obj("challengeId", J.s(c, "challengeId"), "code", J.s(c, "demoOtp"))); }
    @Test
    void preservesLegacyBehavior(@TempDir Path testPath) throws Exception {
        Path data = Files.createDirectories(testPath.resolve( "clock-" + System.nanoTime())); MutableClock clock = new MutableClock();
        try (WorkspaceService e = new WorkspaceService(data, Path.of("src/main/resources/demo/seed.json"), true, clock)) {
            JsonObject expired = challenge(e, false); clock.advance(301);
            denied(() -> { try { verify(e, expired); } catch (ApiError err) { throw err; } catch (Exception err) { throw new RuntimeException(err); } }, "OTP must expire after five real minutes");
            JsonObject c = challenge(e, false), v = verify(e, c); String cookie = "ubnd_session=" + J.s(v, "cookie");
            require(J.n(v, "maxAge") == 43200, "ordinary session duration"); e.authenticate(cookie); clock.advance(43201);
            denied(() -> e.authenticate(cookie), "ordinary session must expire with real clock");
            JsonObject r = verify(e, challenge(e, true)); String remembered = "ubnd_session=" + J.s(r, "cookie");
            require(J.n(r, "maxAge") == 1209600, "remembered session duration"); clock.advance(43201); e.authenticate(remembered); clock.advance(1209600);
            denied(() -> e.authenticate(remembered), "remembered session must also expire");
        }
        System.out.println("PASS: OTP 5-minute expiry; 12-hour session; remembered 14-day session; all use actual injected server clock.");
    }
}
