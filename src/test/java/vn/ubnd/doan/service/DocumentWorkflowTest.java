package vn.ubnd.doan.service;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Kiểm thử hồi quy quy trình văn bản đến, văn bản đi và xuất bản việc bản nháp. */
final class DocumentWorkflowTest {
    private static final Path SEED = Path.of("src/main/resources/demo/seed.json");
    private static final ZoneId VN = ZoneId.of("Asia/Ho_Chi_Minh");

    private static WorkspaceService start(Path dir) throws Exception {
        Clock clock = Clock.fixed(Instant.parse("2026-10-29T02:00:00Z"), VN);
        return new WorkspaceService(dir, SEED, true, clock);
    }

    private static JsonObject login(WorkspaceService svc, String email) throws Exception {
        JsonObject ch = J.o(svc.login(J.obj("email", email, "password", "DemoNamDan!2026")), "result");
        JsonObject res = svc.verify(J.obj("challengeId", J.s(ch, "challengeId"), "code", J.s(ch, "demoOtp")));
        return svc.authenticateToken(J.s(res, "cookie"));
    }

    private static JsonObject ws(WorkspaceService svc, JsonObject session) throws Exception {
        return J.o(svc.workspaceResult(session), "workspace");
    }

    private static JsonObject cmd(WorkspaceService svc, JsonObject session, String action, Object... args) throws Exception {
        JsonArray arr = new JsonArray();
        for (Object arg : args) {
            arr.add(arg instanceof JsonElement je ? je : J.GSON.toJsonTree(arg));
        }
        long ver = J.n(svc.workspaceResult(session), "version");
        return svc.command(session, J.obj("commandId", J.token(), "action", action, "args", arr, "expectedVersion", ver));
    }

    @Test
    void u2CanImportIncomingDocumentRejectsDueBeforeIssuedAndEmitsDocNotif(@TempDir Path dir) throws Exception {
        WorkspaceService svc = start(dir);
        JsonObject u2 = login(svc, "lan.ttm@namdan.example");

        JsonObject imp = cmd(svc, u2, "addImportFile", "cv-test-u2.pdf", "pdf", "upload").getAsJsonObject("result");
        String imId = J.s(imp, "id");
        cmd(svc, u2, "runImport", imId);

        ApiError invalidDates = assertThrows(ApiError.class, () ->
            cmd(svc, u2, "approveImport", imId, J.obj(
                "so", "999/UBND-TEST",
                "trichyeu", "Văn bản kiểm thử hạn trước ngày ban hành",
                "coquan", "UBND tỉnh",
                "ngayIso", "2026-10-29",
                "hanIso", "2026-10-20")));
        assertEquals(400, invalidDates.status);

        JsonObject approved = cmd(svc, u2, "approveImport", imId, J.obj(
            "so", "999/UBND-TEST",
            "trichyeu", "Văn bản kiểm thử u2 nhập",
            "coquan", "UBND tỉnh",
            "ngayIso", "2026-10-29",
            "hanIso", "2026-11-05",
            "recipient", "u3")).getAsJsonObject("result");
        String docId = J.s(J.o(approved, "doc"), "id");
        assertFalse(docId.isBlank());

        JsonObject u3 = login(svc, "huy.lq@namdan.example");
        JsonArray u3Notifs = J.a(ws(svc, u3), "notifs");
        boolean gotDocNotif = false;
        for (JsonElement raw : u3Notifs) {
            JsonObject n = raw.getAsJsonObject();
            if (J.s(n, "type").equals("doc") && J.s(J.o(n, "target"), "id").equals(docId)) {
                gotDocNotif = true;
                break;
            }
        }
        assertTrue(gotDocNotif, "Người nhận / người có quyền giao việc phải nhận thông báo doc.");
    }

    @Test
    void saveOutgoingPreservesTypeOnEditAndDocumentActionsTrackReviewerAndDelegate(@TempDir Path dir) throws Exception {
        WorkspaceService svc = start(dir);
        JsonObject u5 = login(svc, "duc.hm@namdan.example");

        JsonObject created = cmd(svc, u5, "saveOutgoing", J.obj(
            "title", "Báo cáo tình hình tháng 10",
            "type", "Báo cáo",
            "date", "2026-10-29",
            "dept", "vhxh",
            "approver", "u2",
            "to", "UBND xã",
            "body", "Nội dung dự thảo")).getAsJsonObject("result");
        String docId = J.s(created, "id");
        assertEquals("Báo cáo", J.s(created, "type"));

        // Sửa dự thảo mà không gửi lại type -> giữ nguyên "Báo cáo", không reset về "Công văn"
        JsonObject edited = cmd(svc, u5, "saveOutgoing", J.obj(
            "id", docId,
            "title", "Báo cáo tình hình tháng 10 (bản sửa)",
            "date", "2026-10-29",
            "dept", "vhxh",
            "approver", "u2",
            "to", "UBND xã",
            "body", "Nội dung đã cập nhật")).getAsJsonObject("result");
        assertEquals("Báo cáo", J.s(edited, "type"));

        // Cấp ủy quyền approve cho u4 để kiểm tra delegate duyệt văn bản
        JsonObject u1 = login(svc, "hoa.nv@namdan.example");
        cmd(svc, u1, "createGrant", J.obj(
            "to", "u4",
            "dept", "vhxh",
            "start", "2026-10-29",
            "end", "2026-11-10",
            "perms", java.util.List.of("approve"),
            "reason", "Ủy quyền duyệt văn bản"));

        cmd(svc, u5, "transitionOutgoing", docId, "submit", "Trình Trưởng phòng duyệt");

        JsonObject u4 = login(svc, "ha.ptt@namdan.example");
        JsonObject actionsU4 = svc.documentActions(u4, edited);
        assertTrue(J.b(actionsU4, "mayReview"), "Người được ủy quyền approve phải được mayReview.");

        cmd(svc, u4, "transitionOutgoing", docId, "approve", "Đồng ý nội dung");
        cmd(svc, u4, "transitionOutgoing", docId, "sign-simulated", "Ký số");
        // Văn thư u7 được cấp số phát hành ở bước đã ký số
        JsonObject u7 = login(svc, "tam.ntt@namdan.example");
        JsonObject docSigned = null;
        for (JsonElement raw : J.a(ws(svc, u7), "docs")) {
            if (J.s(raw.getAsJsonObject(), "id").equals(docId)) {
                docSigned = raw.getAsJsonObject();
                break;
            }
        }
        assertNotNull(docSigned, "Văn thư u7 cần xem được văn bản sau khi duyệt/ký.");
        assertTrue(J.b(svc.documentActions(u7, docSigned), "mayIssue"));
        JsonObject issued = cmd(svc, u7, "transitionOutgoing", docId, "issue-simulated", "Cấp số").getAsJsonObject("result");
        assertTrue(J.s(issued, "status").startsWith("Đã ban hành"));
    }

    @Test
    void publishingDraftTaskAllocatesCodeLinksDocumentUpdatesDocStatusAndNotifies(@TempDir Path dir) throws Exception {
        WorkspaceService svc = start(dir);
        JsonObject u7 = login(svc, "tam.ntt@namdan.example");
        JsonObject imp = cmd(svc, u7, "addImportFile", "cv-draft-task.pdf", "pdf", "upload").getAsJsonObject("result");
        cmd(svc, u7, "runImport", J.s(imp, "id"));
        JsonObject impRes = cmd(svc, u7, "approveImport", J.s(imp, "id"), J.obj(
            "so", "777/UBND",
            "trichyeu", "Công văn kiểm thử bản nháp việc",
            "coquan", "Sở Nội vụ",
            "ngayIso", "2026-10-29")).getAsJsonObject("result");
        String docId = J.s(J.o(impRes, "doc"), "id");

        JsonObject u3 = login(svc, "huy.lq@namdan.example");
        JsonObject draftTask = cmd(svc, u3, "createTask", J.obj(
            "title", "Rà soát hồ sơ từ công văn 777",
            "dept", "vhxh",
            "owner", "u5",
            "due", "2026-11-02T17:00",
            "collab", java.util.List.of("u6"),
            "doc", docId,
            "draft", true)).getAsJsonObject("result");
        String taskId = J.s(draftTask, "id");
        assertEquals("draft", J.s(draftTask, "st"));
        assertEquals("Bản nháp", J.s(draftTask, "code"));

        JsonObject moveRes = cmd(svc, u3, "moveTask", taskId, "todo").getAsJsonObject("result");
        assertTrue(J.b(moveRes, "ok"));

        JsonObject wsU5 = ws(svc, login(svc, "duc.hm@namdan.example"));
        JsonObject published = J.a(wsU5, "tasks").asList().stream()
            .map(JsonElement::getAsJsonObject)
            .filter(t -> J.s(t, "id").equals(taskId))
            .findFirst().orElseThrow();
        assertEquals("todo", J.s(published, "st"));
        assertTrue(J.s(published, "code").startsWith("CV-"), "Xuất bản bản nháp phải cấp mã CV-...");
        boolean foundLinkedDoc = false;
        for (JsonElement raw : J.a(wsU5, "docs")) {
            JsonObject d = raw.getAsJsonObject();
            if (J.s(d, "id").equals(docId)) {
                assertTrue(J.contains(J.a(d, "tasks"), taskId));
                assertEquals("Đã giao việc", J.s(d, "status"));
                foundLinkedDoc = true;
            }
        }
        assertTrue(foundLinkedDoc);
        assertTrue(J.a(wsU5, "notifs").asList().stream()
            .map(JsonElement::getAsJsonObject)
            .anyMatch(n -> J.s(n, "type").equals("assign") && J.s(J.o(n, "target"), "id").equals(taskId)));
    }
}
