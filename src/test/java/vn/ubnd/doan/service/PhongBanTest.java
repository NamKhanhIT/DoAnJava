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

// Tạo, sửa, ngừng dùng phòng ban
class PhongBanTest {
    @TempDir Path data;
    private WorkspaceService service;
    private JsonObject chairman, officer;

    @BeforeEach
    void open() throws Exception {
        service = new WorkspaceService(data, Path.of("src/main/resources/demo/seed.json"), true, new UxClockTest.MutableClock());
        chairman = login(service, "khanh.nn@namdan.example");
        officer = login(service, "quyen.nh@namdan.example");
    }

    @AfterEach
    void close() throws Exception { service.close(); }

    private JsonObject dept(String name, String code, String head, String... members) {
        return J.obj("name", name, "code", code, "head", head, "members", List.of(members));
    }

    private JsonObject row(String list, String id) {
        for (JsonElement raw : J.a(J.o(service.workspaceResult(chairman), "workspace"), list))
            if (J.s(raw.getAsJsonObject(), "id").equals(id)) return raw.getAsJsonObject();
        return new JsonObject();
    }

    private boolean assignable(String id) {
        return service.permittedDepartments(chairman, "assign", false).asList().stream()
            .anyMatch(d -> J.s(d.getAsJsonObject(), "id").equals(id));
    }

    @Test
    void createMovesPeopleAndTheirOpenTasks() throws Exception {
        String taskId = task(service, chairman, "u5", "Sửa loa xóm", "2026-10-30T10:00");
        String id = J.s(command(service, chairman, "saveDept", dept("Phòng Truyền thông", "tt", "u5")).getAsJsonObject(), "id");
        assertEquals("TT", J.s(row("depts", id), "code"));
        assertEquals("u5", J.s(row("depts", id), "head"));
        assertEquals(id, J.s(row("users", "u5"), "dept"));
        assertEquals(id, J.s(row("tasks", taskId), "dept"));
        assertTrue(assignable(id));

        command(service, chairman, "saveDept", J.obj("id", id, "name", "Phòng Thông tin", "code", "TT", "head", ""));
        assertEquals("Phòng Thông tin", J.s(row("depts", id), "name"));
        assertEquals("", J.s(row("depts", id), "head"));
        assertEquals(id, J.s(row("users", "u5"), "dept"));
    }

    @Test
    void movingTheHeadClearsOldDepartment() throws Exception {
        command(service, chairman, "saveDept", dept("Phòng Truyền thông", "TT", "", "u3"));
        assertEquals("", J.s(row("depts", "vhxh"), "head"));
    }

    @Test
    void rejectsWrongInputAndPeopleWithoutRight() throws Exception {
        rejected(403, () -> command(service, officer, "saveDept", dept("Phòng Mới", "PM", "")), "chuyên viên không có quyền");
        rejected(409, () -> command(service, chairman, "saveDept", dept("Phòng Mới", "vhxh", "")), "trùng ký hiệu");
        rejected(409, () -> command(service, chairman, "saveDept", dept(J.s(row("depts", "kt"), "name").toUpperCase(), "PM", "")), "trùng tên");
        rejected(400, () -> command(service, chairman, "saveDept", dept(" ", "PM", "")), "thiếu tên");
        rejected(400, () -> command(service, chairman, "saveDept", dept("Phòng Mới", "P M", "")), "ký hiệu sai");
        rejected(400, () -> command(service, chairman, "saveDept", dept("Phòng Mới", "PM", "mh_u1")), "người của xã khác");
        rejected(400, () -> command(service, chairman, "saveDept", dept("Phòng Mới", "PM", "u1")), "không chuyển Chủ tịch");
        rejected(404, () -> command(service, chairman, "saveDept", J.obj("id", "mh_ld", "name", "Phòng Mới", "code", "PM")), "phòng của xã khác");
    }

    @Test
    void closeOnlyEmptyDepartmentThenReopen() throws Exception {
        rejected(409, () -> command(service, chairman, "closeDept", "vhxh"), "phòng còn người");
        String id = J.s(command(service, chairman, "saveDept", dept("Phòng Mới", "PM", "")).getAsJsonObject(), "id");
        command(service, chairman, "closeDept", id);
        assertFalse(assignable(id));
        rejected(409, () -> command(service, chairman, "inviteUser", J.obj("name", "Trần An", "dept", id, "email", "an@namdan.example")), "phòng đã ngừng dùng");
        rejected(409, () -> command(service, chairman, "saveDept", J.obj("id", id, "name", "Phòng Mới", "code", "PM")), "phải mở lại trước");
        command(service, chairman, "openDept", id);
        assertTrue(assignable(id));
    }

    @Test
    void outgoingDocumentUsesDepartmentCode() throws Exception {
        String id = J.s(command(service, chairman, "saveDept", dept("Phòng Truyền thông", "TT", "u5")).getAsJsonObject(), "id");
        JsonObject doc = command(service, officer, "saveOutgoing", J.obj("title", "Về việc sửa loa", "date", "2026-10-29", "dept", id,
            "approver", "u1", "body", "Nội dung")).getAsJsonObject();
        assertEquals("TT", J.s(doc, "deptCode"));
    }
}
