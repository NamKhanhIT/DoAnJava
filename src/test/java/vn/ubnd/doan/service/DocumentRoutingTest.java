package vn.ubnd.doan.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static vn.ubnd.doan.service.UxClockTest.command;
import static vn.ubnd.doan.service.UxClockTest.login;
import static vn.ubnd.doan.service.UxClockTest.rejected;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Chuyển văn bản đến cho người xử lý và kết thúc văn bản. Văn bản g1 thuộc phòng vhxh, chưa giao việc. */
class DocumentRoutingTest {
    private static final String DOC = "g1";

    @TempDir Path data;
    private final UxClockTest.MutableClock clock = new UxClockTest.MutableClock();
    private WorkspaceService service;
    private JsonObject clerk, khang, tung, lan;

    @BeforeEach
    void open() throws Exception {
        service = new WorkspaceService(data, Path.of("src/main/resources/demo/seed.json"), true, clock);
        clerk = login(service, "tam.ntt@namdan.example");       // u7: văn thư, docImport ở vhxh
        khang = login(service, email("u8"));                    // u8: trưởng phòng Kinh tế, không xem được vhxh
        tung = login(service, email("u18"));                    // u18: chuyên viên Kinh tế
        lan = login(service, "lan.ttm@namdan.example");         // u2: có quyền giao ở vhxh
    }

    @AfterEach
    void close() throws Exception { service.close(); }

    private String email(String uid) throws Exception {
        for (JsonElement raw : J.a(J.o(service.workspaceResult(login(service, "hoa.nv@namdan.example")), "workspace"), "users")) {
            if (J.s(raw.getAsJsonObject(), "id").equals(uid)) return J.s(raw.getAsJsonObject(), "email");
        }
        throw new AssertionError(uid);
    }

    private JsonObject doc(JsonObject session) {
        for (JsonElement raw : J.a(J.o(service.workspaceResult(session), "workspace"), "docs")) {
            if (J.s(raw.getAsJsonObject(), "id").equals(DOC)) return raw.getAsJsonObject();
        }
        return null;
    }

    private long notes(JsonObject session) {
        return J.a(J.o(service.workspaceResult(session), "workspace"), "notifs").asList().stream()
            .filter(raw -> J.s(J.o(raw.getAsJsonObject(), "target"), "id").equals(DOC)).count();
    }

    private static JsonObject route(String lead, List<String> collab, List<String> inform) {
        return J.obj("lead", lead, "collab", collab, "inform", inform, "note", "Xem và xử lý");
    }

    @Test
    void routedPeopleSeeTheDocumentAndItsFiles() throws Exception {
        assertEquals(null, doc(khang));
        command(service, clerk, "routeDocument", DOC, route("u8", List.of("u5"), List.of("u18")));
        assertEquals("lead", J.s(J.a(doc(khang), "routes").get(0).getAsJsonObject(), "role"));
        assertEquals(1, notes(khang));
        assertEquals(1, notes(tung));
        String file = J.s(J.a(doc(khang), "files").get(0).getAsJsonObject(), "id");
        assertTrue(service.download(tung, file).bytes().length > 0);
        JsonObject outsider = login(service, email("u17"));
        assertEquals(null, doc(outsider));
        assertThrows(ApiError.class, () -> service.download(outsider, file));
    }

    @Test
    void exactlyOneLeadNoDuplicatesSameCommuneAndRights() throws Exception {
        rejected(400, () -> command(service, clerk, "routeDocument", DOC, route("", List.of("u5"), List.of())), "thiếu chủ trì");
        rejected(400, () -> command(service, clerk, "routeDocument", DOC, route("u8", List.of("u8"), List.of())), "trùng vai trò");
        rejected(400, () -> command(service, clerk, "routeDocument", DOC, route("u8", List.of("u5"), List.of("u5"))), "trùng vai trò");
        rejected(403, () -> command(service, clerk, "routeDocument", DOC, route("mh_u1", List.of(), List.of())), "khác xã");
        JsonObject duc = login(service, "duc.hm@namdan.example");  // u5 không xem được văn bản này
        rejected(404, () -> command(service, duc, "routeDocument", DOC, route("u8", List.of(), List.of())), "ngoài phạm vi thì như không có");
        assertTrue(J.a(doc(clerk), "routes").isEmpty());
    }

    @Test
    void currentLeadMayPassItOnAndHistoryIsKept() throws Exception {
        command(service, clerk, "routeDocument", DOC, route("u8", List.of(), List.of("u18")));
        assertTrue(J.b(service.documentActions(khang, doc(khang)), "mayRoute"));
        assertFalse(J.b(service.documentActions(tung, doc(tung)), "mayRoute"));
        rejected(403, () -> command(service, tung, "routeDocument", DOC, route("u18", List.of(), List.of())), "người để biết không được chuyển");
        command(service, khang, "routeDocument", DOC, route("u18", List.of(), List.of()));
        JsonObject d = doc(tung);
        assertEquals(1, J.a(d, "routes").size());
        assertEquals("u18", J.s(J.a(d, "routes").get(0).getAsJsonObject(), "to"));
        assertEquals(2, J.a(J.a(d, "routeHistory").get(0).getAsJsonObject(), "routes").size());
        assertEquals(null, doc(khang), "không còn trong danh sách thì không xem được nữa");
    }

    @Test
    void openingTheDocumentRecordsSeenTime() throws Exception {
        command(service, clerk, "routeDocument", DOC, route("u8", List.of(), List.of()));
        assertEquals("", J.s(J.a(doc(clerk), "routes").get(0).getAsJsonObject(), "seenAt"));
        command(service, khang, "markDocSeen", DOC);
        assertFalse(J.s(J.a(doc(clerk), "routes").get(0).getAsJsonObject(), "seenAt").isBlank());
    }

    @Test
    void closingNeedsAResultAndNoOpenTask() throws Exception {
        String task = J.s(command(service, lan, "createTask", J.obj("title", "Việc của văn bản", "owner", "u5",
            "dept", "vhxh", "due", "2026-11-05T17:00", "doc", DOC)).getAsJsonObject(), "id");
        rejected(400, () -> command(service, clerk, "closeDocument", DOC, J.obj("result", " ")), "thiếu kết quả");
        ApiError open = assertThrows(ApiError.class, () -> command(service, clerk, "closeDocument", DOC, J.obj("result", "Đã xong")));
        assertEquals(409, open.status);
        assertTrue(open.getMessage().contains("1 công việc"), open.getMessage());
        assertEquals(1, J.n(service.documentActions(clerk, doc(clerk)), "openTasks"));

        JsonObject duc = login(service, "duc.hm@namdan.example");
        command(service, duc, "submitResult", task, J.obj("text", "Xong"));
        command(service, lan, "approve", task, J.obj());
        rejected(403, () -> command(service, duc, "closeDocument", DOC, J.obj("result", "Đã xong")), "không có quyền kết thúc");
        command(service, clerk, "closeDocument", DOC, J.obj("result", "Đã trả lời Sở"));
        JsonObject d = doc(clerk);
        assertEquals("Đã kết thúc", J.s(d, "status"));
        assertEquals("Đã trả lời Sở", J.s(J.o(d, "closed"), "result"));
        assertEquals("u7", J.s(J.o(d, "closed"), "by"));
    }

    @Test
    void closedDocumentTakesNoMoreWork() throws Exception {
        String draft = J.s(command(service, lan, "createTask", J.obj("title", "Nháp", "owner", "u5", "dept", "vhxh",
            "due", "2026-11-05T17:00", "doc", DOC, "draft", true)).getAsJsonObject(), "id");
        command(service, clerk, "closeDocument", DOC, J.obj("result", "Lưu hồ sơ"));
        rejected(409, () -> command(service, clerk, "closeDocument", DOC, J.obj("result", "Lần hai")), "đã kết thúc");
        rejected(409, () -> command(service, clerk, "routeDocument", DOC, route("u8", List.of(), List.of())), "không chuyển nữa");
        rejected(409, () -> command(service, lan, "createTask", J.obj("title", "Thêm", "owner", "u5", "dept", "vhxh",
            "due", "2026-11-05T17:00", "doc", DOC)), "không giao thêm");
        rejected(409, () -> command(service, lan, "moveTask", draft, "todo"), "không phát hành nháp");
        JsonObject actions = service.documentActions(clerk, doc(clerk));
        assertFalse(J.b(actions, "mayRoute") || J.b(actions, "mayClose") || J.b(actions, "maySplit"));
    }
}
