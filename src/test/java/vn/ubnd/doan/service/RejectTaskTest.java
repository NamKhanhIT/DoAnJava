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
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** "Giao chưa đúng" và sửa việc đã giao. */
class RejectTaskTest {
    private static final String DUE = "2026-11-05T17:00";

    @TempDir Path data;
    private final UxClockTest.MutableClock clock = new UxClockTest.MutableClock();
    private WorkspaceService service;
    private JsonObject leader, owner;
    private String id;

    @BeforeEach
    void open() throws Exception {
        service = new WorkspaceService(data, Path.of("src/main/resources/demo/seed.json"), true, clock);
        leader = login(service, "lan.ttm@namdan.example");
        owner = login(service, "duc.hm@namdan.example");
        id = task(service, leader, "u5", "Sửa loa xóm", DUE);
    }

    @AfterEach
    void close() throws Exception { service.close(); }

    private JsonObject seen(JsonObject session) {
        for (JsonElement raw : J.a(J.o(service.workspaceResult(session), "workspace"), "tasks")) {
            if (J.s(raw.getAsJsonObject(), "id").equals(id)) return raw.getAsJsonObject();
        }
        return new JsonObject();
    }

    private long notes(JsonObject session) {
        return J.a(J.o(service.workspaceResult(session), "workspace"), "notifs").asList().stream()
            .filter(raw -> J.s(J.o(raw.getAsJsonObject(), "target"), "id").equals(id)).count();
    }

    @Test
    void ownerReportsWrongAssignmentWithReason() throws Exception {
        assertTrue(J.b(service.taskActions(owner, id), "mayReject"));
        assertFalse(J.b(service.taskActions(leader, id), "mayReject"));
        rejected(400, () -> command(service, owner, "rejectTask", id, "  "), "bắt buộc lý do");
        rejected(403, () -> command(service, leader, "rejectTask", id, "Không phải tôi"), "chỉ người phụ trách");
        command(service, owner, "rejectTask", id, "Việc này của Trung tâm dịch vụ công");
        JsonObject wrong = J.o(seen(leader), "wrong");
        assertEquals("u5", J.s(wrong, "by"));
        assertEquals("Việc này của Trung tâm dịch vụ công", J.s(wrong, "reason"));
        assertFalse(J.s(wrong, "at").isBlank());
        assertEquals(1, notes(leader));
        rejected(409, () -> command(service, owner, "rejectTask", id, "Báo lại"), "đã báo, đang chờ người giao");
    }

    @Test
    void cannotRejectAfterSubmitting() throws Exception {
        command(service, owner, "submitResult", id, J.obj("text", "Xong"));
        assertFalse(J.b(service.taskActions(owner, id), "mayReject"));
        rejected(409, () -> command(service, owner, "rejectTask", id, "Muộn rồi"), "đã nộp");
    }

    @Test
    void assignerAnswersByChangingOwnerOrSavingAgain() throws Exception {
        command(service, owner, "rejectTask", id, "Nhầm người");
        command(service, leader, "updateTask", id, J.obj("owner", "u6"), "");
        assertEquals("u6", J.s(seen(leader), "owner"));
        assertFalse(seen(leader).get("wrong").isJsonObject());

        id = task(service, leader, "u5", "Việc thứ hai", DUE);
        command(service, owner, "rejectTask", id, "Chưa rõ nội dung");
        long before = notes(owner);
        rejected(403, () -> command(service, owner, "updateTask", id, J.obj("title", "Sửa loa xóm"), ""), "người nhận không tự sửa");
        rejected(403, () -> command(service, owner, "updateTask", id, J.obj(), ""), "lưu không đổi gì cũng cần quyền");
        command(service, leader, "updateTask", id, J.obj("title", "Việc thứ hai", "due", DUE), "");
        assertFalse(seen(leader).get("wrong").isJsonObject());
        assertEquals(before + 1, notes(owner), "người phụ trách được báo là đã xem lại");
    }

    @Test
    void fullEditFormMovesTaskToAnotherDepartment() throws Exception {
        JsonObject chair = login(service, "hoa.nv@namdan.example");
        id = task(service, chair, "u5", "Việc giao nhầm phòng", DUE);
        assertTrue(J.b(service.taskActions(chair, id), "mayEdit"));
        assertFalse(J.b(service.taskActions(owner, id), "mayEdit"));
        rejected(400, () -> command(service, chair, "updateTask", id, J.obj("dept", "kt"), ""), "người phụ trách phải thuộc phòng mới");
        command(service, chair, "updateTask", id, J.obj("title", "Sửa mương", "desc", "Đoạn qua xóm 3", "dept", "kt", "owner", "u17",
            "collab", List.of("u18"), "due", DUE), "");
        JsonObject t = seen(chair);
        assertEquals("kt", J.s(t, "dept"));
        assertEquals("u17", J.s(t, "owner"));
        assertEquals("Đoạn qua xóm 3", J.s(t, "desc"));
        assertEquals("u18", J.s(J.a(t, "collabParts").get(0).getAsJsonObject(), "uid"));
        rejected(400, () -> command(service, chair, "updateTask", id, J.obj("due", "2026-11-09T17:00"), ""), "đổi hạn cần lý do");
    }

    @Test
    void cannotMoveTaskToADepartmentOutsideYourRight() throws Exception {
        rejected(403, () -> command(service, leader, "updateTask", id, J.obj("dept", "kt", "owner", "u17"), ""), "không có quyền giao ở phòng mới");
        assertEquals("vhxh", J.s(seen(leader), "dept"));
    }
}
