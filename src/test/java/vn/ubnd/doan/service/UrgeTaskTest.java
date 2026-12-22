package vn.ubnd.doan.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static vn.ubnd.doan.service.UxClockTest.command;
import static vn.ubnd.doan.service.UxClockTest.login;
import static vn.ubnd.doan.service.UxClockTest.rejected;
import static vn.ubnd.doan.service.UxClockTest.task;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import vn.ubnd.doan.model.TaskBoard;

// Nhắc khẩn việc quá hạn và đăng xuất khỏi các nơi khác
class UrgeTaskTest {
    @TempDir Path data;
    private final UxClockTest.MutableClock clock = new UxClockTest.MutableClock();
    private WorkspaceService service;
    private JsonObject leader, owner;
    private String id;

    @BeforeEach
    void open() throws Exception {
        service = new WorkspaceService(data, Path.of("src/main/resources/demo/seed.json"), true, clock);
        leader = login(service, "mao.ns@namdan.example");
        owner = login(service, "quyen.nh@namdan.example");
        id = task(service, leader, "u5", "Sửa loa xóm", "2026-10-29T10:00");
    }

    @AfterEach
    void close() throws Exception { service.close(); }

    private JsonObject seen() {
        for (JsonElement raw : J.a(J.o(service.workspaceResult(owner), "workspace"), "tasks"))
            if (J.s(raw.getAsJsonObject(), "id").equals(id)) return raw.getAsJsonObject();
        return new JsonObject();
    }

    private long urgeNotes() {
        return J.a(J.o(service.workspaceResult(owner), "workspace"), "notifs").asList().stream()
            .filter(raw -> J.s(raw.getAsJsonObject(), "type").equals("urge")).count();
    }

    @Test
    void onlyAssignerUrgesOverdueTaskOncePerHour() throws Exception {
        assertFalse(J.b(service.taskActions(leader, id), "mayUrge"));
        rejected(403, () -> command(service, leader, "urgeTask", id, ""), "chưa quá hạn");
        clock.advance(4 * 3600);
        assertTrue(J.b(service.taskActions(leader, id), "mayUrge"));
        assertFalse(J.b(service.taskActions(owner, id), "mayUrge"));
        rejected(403, () -> command(service, owner, "urgeTask", id, ""), "người phụ trách không tự nhắc");

        command(service, leader, "urgeTask", id, "Nộp trước 16 giờ");
        JsonObject t = seen();
        assertEquals("urgent", J.s(t, "pr"));
        assertEquals("Nộp trước 16 giờ", J.s(J.o(t, "urged"), "note"));
        assertTrue(TaskBoard.urged(t));
        assertEquals(1, urgeNotes());

        rejected(409, () -> command(service, leader, "urgeTask", id, ""), "vừa nhắc xong");
        clock.advance(61 * 60);
        command(service, leader, "urgeTask", id, "");
        assertEquals(2, J.n(J.o(seen(), "urged"), "count"));

        command(service, owner, "submitResult", id, J.obj("text", "Xong"));
        assertFalse(TaskBoard.urged(seen()));
    }

    @Test
    void logoutOthersKeepsCurrentSession() throws Exception {
        JsonObject second = login(service, "quyen.nh@namdan.example");
        command(service, second, "logoutOthers");
        assertFalse(J.a(J.o(service.workspaceResult(second), "workspace"), "users").isEmpty());
        rejected(401, () -> service.workspaceResult(owner), "phiên cũ đã bị đăng xuất");
        assertFalse(J.a(J.o(service.workspaceResult(leader), "workspace"), "users").isEmpty());
    }

    @Test
    void mailErrorsSayWhatToFix() {
        assertTrue(MailSender.loi(401, "{\"message\":\"Key not found\"}").contains("mail.key"));
        assertTrue(MailSender.loi(401, "{\"message\":\"We have detected you are using an unrecognised IP address\"}").contains("địa chỉ mạng"));
        assertTrue(MailSender.loi(400, "{\"message\":\"sender is not valid\"}").contains("mail.from"));
    }
}
