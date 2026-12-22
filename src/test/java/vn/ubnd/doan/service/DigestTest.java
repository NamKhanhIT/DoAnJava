package vn.ubnd.doan.service;

import static org.junit.jupiter.api.Assertions.*;
import static vn.ubnd.doan.service.UxClockTest.command;
import static vn.ubnd.doan.service.UxClockTest.login;
import static vn.ubnd.doan.service.UxClockTest.rejected;

import com.google.gson.*;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

// Công tắc theo nhóm và bản tin
class DigestTest {
    private static final Path SEED = Path.of("src/main/resources/demo/seed.json");
    @TempDir Path data;
    private final UxClockTest.MutableClock clock = new UxClockTest.MutableClock();
    private WorkspaceService s;

    @BeforeEach void open() throws Exception { s = new WorkspaceService(data, SEED, true, clock); }
    @AfterEach void close() throws Exception { s.close(); }

    private long count(JsonObject who, String prefix) {
        return J.a(J.o(s.workspaceResult(who), "workspace"), "notifs").asList().stream().filter(n -> J.s(n.getAsJsonObject(), "title").startsWith(prefix)).count();
    }

    @Test
    void morningDigestOncePerDayEvenAfterRestart() throws Exception {
        JsonObject lan = login(s, "lan.ttm@namdan.example");
        command(s, lan, "setPref", "digest", "at", "08:30");
        s.processDigests();
        assertEquals(1, count(lan, "Bản tin sáng"));
        assertEquals(0, s.processDigests());
        s.close();
        s = new WorkspaceService(data, SEED, true, clock);
        s.processDigests();
        lan = login(s, "lan.ttm@namdan.example");
        assertEquals(1, count(lan, "Bản tin sáng"));
    }

    @Test
    void lateRestartDoesNotCatchUp() throws Exception {
        JsonObject lan = login(s, "lan.ttm@namdan.example");
        command(s, lan, "setPref", "digest", "at", "07:45");
        s.processDigests();
        assertEquals(0, count(lan, "Bản tin sáng"));
    }

    @Test
    void weeklySummaryOnFridayAfternoon() throws Exception {
        clock.advance(32 * 3600);
        s.processDigests();
        assertEquals(1, count(login(s, "lan.ttm@namdan.example"), "Tổng kết tuần"));
    }

    @Test
    void masterSwitchStopsTheGroupButKeepsChoices() throws Exception {
        JsonObject lan = login(s, "lan.ttm@namdan.example"), duc = login(s, "duc.hm@namdan.example");
        command(s, duc, "setPref", "types", "review", J.obj("app", false));
        command(s, duc, "setPref", "master", "types", false);
        String id = UxClockTest.task(s, lan, "u5", "Khi đã tắt nhóm", "2026-10-30T10:00");
        assertEquals(0, count(duc, "Khi đã tắt nhóm") + J.a(J.o(s.workspaceResult(duc), "workspace"), "notifs").asList().stream()
            .filter(n -> J.s(J.o(n.getAsJsonObject(), "target"), "id").equals(id)).count());
        command(s, duc, "setPref", "master", "types", true);
        for (JsonElement raw : J.a(J.o(J.o(s.workspaceResult(duc), "workspace"), "prefs"), "types")) {
            JsonObject row = raw.getAsJsonObject();
            if (J.s(row, "key").equals("review")) assertFalse(J.b(row, "app"));
            if (J.s(row, "key").equals("assign")) assertTrue(J.b(row, "app"));
        }
        command(s, lan, "setPref", "digest", "at", "08:30");
        command(s, lan, "setPref", "master", "digest", false);
        s.processDigests();
        assertEquals(0, count(lan, "Bản tin sáng"));
    }
}
