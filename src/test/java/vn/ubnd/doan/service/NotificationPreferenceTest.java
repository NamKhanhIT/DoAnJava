package vn.ubnd.doan.service;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static vn.ubnd.doan.service.UxClockTest.command;
import static vn.ubnd.doan.service.UxClockTest.login;
import static vn.ubnd.doan.service.UxClockTest.rejected;
import static vn.ubnd.doan.service.UxClockTest.task;

/** Công tắc "Trong ứng dụng" ở trang Cấu hình phải quyết định người dùng có nhận thông báo hay không. */
class NotificationPreferenceTest {
    private static final Path SEED = Path.of("src/main/resources/demo/seed.json");
    private static final String DUE = "2026-10-29T10:00";

    @TempDir Path data;
    private final UxClockTest.MutableClock clock = new UxClockTest.MutableClock();
    private WorkspaceService service;
    private JsonObject leader, owner;

    @BeforeEach
    void open() throws Exception {
        service = new WorkspaceService(data, SEED, true, clock);
        leader = login(service, "lan.ttm@namdan.example");
        owner = login(service, "duc.hm@namdan.example");
    }

    @AfterEach
    void close() throws Exception { service.close(); }

    private void app(JsonObject session, String type, boolean on) throws Exception {
        command(service, session, "setPref", "types", type, J.obj("app", on));
    }

    private long notes(JsonObject session, String targetId) {
        long count = 0;
        for (JsonElement raw : J.a(J.o(service.workspaceResult(session), "result"), "notifs")) {
            if (J.s(J.o(raw.getAsJsonObject(), "target"), "id").equals(targetId)) count++;
        }
        return count;
    }

    @Test
    void switchingAssignOffStopsAndOnResumes() throws Exception {
        assertEquals(1, notes(owner, task(service, leader, "u5", "Mặc định bật", DUE)));
        app(owner, "assign", false);
        assertEquals(0, notes(owner, task(service, leader, "u5", "Đã tắt", DUE)));
        app(owner, "assign", true);
        assertEquals(1, notes(owner, task(service, leader, "u5", "Bật lại", DUE)));
    }

    @Test
    void switchAffectsOnlyThatTypeAndThatPerson() throws Exception {
        app(owner, "assign", false);
        String id = task(service, leader, "u5", "Chỉ tắt loại giao việc", DUE);
        command(service, owner, "submitResult", id, J.obj("text", "Xong"));
        assertEquals(1, notes(leader, id), "người giao vẫn nhận yêu cầu duyệt");
        command(service, leader, "approve", id, J.obj());
        assertEquals(1, notes(owner, id), "loại 'review' của người phụ trách vẫn bật");
    }

    @Test
    void switchingReviewOffSilencesApprover() throws Exception {
        app(leader, "review", false);
        String id = task(service, leader, "u5", "Tắt chờ duyệt", DUE);
        command(service, owner, "submitResult", id, J.obj("text", "Xong"));
        assertEquals(0, notes(leader, id));
    }

    @Test
    void switchingDueOffPausesTaskReminders() throws Exception {
        String id = task(service, leader, "u5", "Nhắc việc", DUE);
        command(service, owner, "setTaskReminder", id,
            J.obj("enabled", true, "startAt", "2026-10-29T08:30", "intervalMinutes", 15));
        app(owner, "due", false);
        assertEquals(0, service.processReminders());
        clock.advance(1800);
        assertEquals(0, service.processReminders());
        app(owner, "due", true);
        assertEquals(1, service.processReminders(), "bật lại chỉ nhắc một lần, không dồn các lần đã bỏ qua");
    }

    @Test
    void permissionChangesAreSecurityNotices() throws Exception {
        JsonObject head = login(service, "huy.lq@namdan.example");
        app(owner, "assign", false);
        String id = J.s(command(service, head, "createGrant", J.obj("to", "u5", "title", "Theo dõi công việc",
            "perms", J.GSON.toJsonTree(List.of("view")), "dept", "vhxh", "start", "2026-10-29", "end", "2026-12-31",
            "regrant", false, "reason", "Kiểm thử")).getAsJsonObject(), "id");
        assertEquals(1, notes(owner, id), "được cấp quyền");
        command(service, head, "revokeGrant", id, "Kết thúc");
        assertEquals(2, notes(owner, id), "bị thu hồi quyền");
        rejected(400, () -> app(owner, "system", false), "không tắt được thông báo bảo mật");
    }

    @Test
    void quietHoursKeepAssignmentForTheMorning() throws Exception {
        clock.advance(13 * 3600); // 21:30, trong giờ yên lặng mặc định 21:00 đến 06:30
        leader = login(service, "lan.ttm@namdan.example");
        owner = login(service, "duc.hm@namdan.example");
        assertEquals(1, notes(owner, task(service, leader, "u5", "Giao việc buổi tối", "2026-10-30T17:00")));
    }

    @Test
    void choiceSurvivesRestart() throws Exception {
        app(owner, "assign", false);
        service.close();
        service = new WorkspaceService(data, SEED, true, clock);
        assertEquals(0, notes(owner, task(service, leader, "u5", "Sau khi khởi động lại", DUE)));
    }
}
