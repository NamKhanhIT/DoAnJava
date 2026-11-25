package vn.ubnd.doan.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonObject;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DemoStartupTest {
    private static final Path SEED = Path.of("src/main/resources/demo/seed.json");
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-25T02:15:00Z"), ZoneOffset.UTC);

    @TempDir
    Path data;

    @Test
    void browserDemoUsesVietnamTimeAcrossRestart() throws Exception {
        try (WorkspaceService service = WorkspaceService.browserDemo(data, SEED, CLOCK, Map.of())) {
            assertEquals("2026-11-25T09:15", service.currentBusinessTime().toString());
        }
        try (WorkspaceService service = WorkspaceService.browserDemo(data, SEED, CLOCK, Map.of())) {
            assertEquals("2026-11-25T09:15", service.currentBusinessTime().toString());
        }
    }

    @Test
    void groupModeRejectsFixturePasswordAndCreatesRealSessionWithoutOtp() throws Exception {
        Map<String, String> accounts = Map.of("u2", "Doan-test-Long-Password-01");
        try (WorkspaceService service = WorkspaceService.browserDemo(data, SEED, CLOCK, accounts)) {
            JsonObject result = service.login(J.obj(
                "email", "lan.ttm@namdan.example", "password", accounts.get("u2")
            ));
            assertEquals("", J.s(J.o(result, "result"), "demoOtp"));
            JsonObject session = service.authenticateToken(J.s(result, "cookie"));
            assertEquals("u2", J.s(session, "uid"));
            org.junit.jupiter.api.Assertions.assertThrows(ApiError.class, () ->
                service.login(J.obj("email", "lan.ttm@namdan.example", "password", "DemoNamDan!2026"))
            );
        }
    }
}
