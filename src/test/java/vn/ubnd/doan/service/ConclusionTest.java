package vn.ubnd.doan.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static vn.ubnd.doan.service.UxClockTest.command;
import static vn.ubnd.doan.service.UxClockTest.login;
import static vn.ubnd.doan.service.UxClockTest.rejected;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Kết luận họp hoặc văn bản đến -> bảng nháp -> giao một lần. Lịch họp do u1 tạo, u2 chủ trì, u3 dự. */
class ConclusionTest {
    private static final String KET_LUAN = "(1) Ghi nhận kết quả thu ngân sách. "
        + "(2) Phòng Văn hóa - Xã hội rà soát hộ nghèo, báo cáo trước ngày 10/11/2026. "
        + "(3) Phòng Văn hóa - Xã hội sửa loa truyền thanh trong tháng.";

    @TempDir Path data;
    private final UxClockTest.MutableClock clock = new UxClockTest.MutableClock();
    private WorkspaceService service;
    private JsonObject creator, host, guest;
    private String meeting;

    @BeforeEach
    void open() throws Exception {
        service = new WorkspaceService(data, Path.of("src/main/resources/demo/seed.json"), true, clock);
        creator = login(service, "hoa.nv@namdan.example");   // u1
        host = login(service, "lan.ttm@namdan.example");     // u2, chỉ có quyền giao ở vhxh
        guest = login(service, "huy.lq@namdan.example");     // u3
        meeting = J.s(command(service, creator, "createEvent", J.obj("title", "Họp giao ban", "host", "u2",
            "att", List.of("u1", "u2", "u3"), "start", "2026-10-29T07:00", "end", "2026-10-29T08:00")).getAsJsonObject(), "id");
    }

    @AfterEach
    void close() throws Exception { service.close(); }

    private JsonObject row(JsonObject session, String list, String id) {
        for (JsonElement raw : J.a(J.o(service.workspaceResult(session), "workspace"), list)) {
            if (J.s(raw.getAsJsonObject(), "id").equals(id)) return raw.getAsJsonObject();
        }
        return null;
    }

    private int taskCount(JsonObject session) { return J.a(J.o(service.workspaceResult(session), "workspace"), "tasks").size(); }
    private JsonObject conclusion() { return J.o(row(host, "events", meeting), "conclusion"); }
    private void split(String text) throws Exception { command(service, creator, "saveConclusion", "event", meeting, J.obj("text", text, "split", true)); }

    /** Các dòng đang lưu, điền đủ hạn và kết quả như người dùng làm trên bảng nháp. */
    private JsonArray filled() {
        JsonArray rows = new JsonArray();
        for (JsonElement raw : J.a(conclusion(), "items")) {
            JsonObject item = raw.getAsJsonObject();
            rows.add(J.obj("on", J.b(item, "on"), "title", J.s(item, "title"), "dept", J.s(item, "dept"), "owner", J.s(item, "owner"),
                "collab", J.a(item, "collab"), "due", J.s(item, "due").isBlank() ? "2026-11-20" : J.s(item, "due"), "product", "Báo cáo"));
        }
        return rows;
    }

    @Test
    void splittingFillsWhatIsCertainAndAsksForTheRest() throws Exception {
        split(KET_LUAN);
        JsonArray items = J.a(conclusion(), "items");
        assertEquals("draft", J.s(conclusion(), "status"));
        assertEquals(3, items.size());
        assertFalse(J.b(items.get(0).getAsJsonObject(), "on"));
        JsonObject second = items.get(1).getAsJsonObject();
        assertEquals("vhxh", J.s(second, "dept"));
        assertEquals("u3", J.s(second, "owner"), "gợi ý trưởng phòng");
        assertEquals("2026-11-10", J.s(second, "due"));
        assertTrue(J.a(items.get(2).getAsJsonObject(), "ask").toString().contains("Hạn"));
    }

    @Test
    void editsAreKeptSourceIsNotEditableAndAnsweredQuestionsDisappear() throws Exception {
        split(KET_LUAN);
        JsonArray rows = filled();
        rows.get(2).getAsJsonObject().addProperty("title", "Sửa cụm loa");
        rows.get(2).getAsJsonObject().addProperty("source", "Câu bị sửa");
        command(service, creator, "saveConclusion", "event", meeting, J.obj("noticeNo", "12/TB-UBND", "noticeDate", "2026-10-29", "items", rows, "addRow", true));
        JsonArray items = J.a(conclusion(), "items");
        JsonObject third = items.get(2).getAsJsonObject();
        assertEquals("Sửa cụm loa", J.s(third, "title"));
        assertTrue(J.s(third, "source").startsWith("Phòng Văn hóa"));
        assertFalse(J.a(third, "ask").toString().contains("Hạn"));
        assertEquals(4, items.size());
        assertTrue(J.s(conclusion(), "text").startsWith("(1)"), "không gửi nội dung thì giữ nội dung cũ");
        command(service, creator, "saveConclusion", "event", meeting, J.obj("items", filled().deepCopy()));
        rows = filled();
        rows.remove(0);
        JsonArray tooFew = rows;
        rejected(400, () -> command(service, creator, "saveConclusion", "event", meeting, J.obj("items", tooFew)), "thiếu dòng");
    }

    @Test
    void onlyHostAndCreatorDraftOnlyHostAssigns() throws Exception {
        split(KET_LUAN);
        rejected(403, () -> command(service, guest, "saveConclusion", "event", meeting, J.obj("text", "x")), "người dự không được soạn");
        rejected(403, () -> command(service, creator, "assignConclusion", "event", meeting, J.obj("items", filled())), "người tạo lịch không được giao");
        assertFalse(J.b(service.eventActions(guest, row(guest, "events", meeting)), "maySplit"));
        JsonObject byCreator = service.eventActions(creator, row(creator, "events", meeting));
        assertTrue(J.b(byCreator, "maySplit"));
        assertFalse(J.b(byCreator, "mayAssignAll"));
        assertTrue(J.b(service.eventActions(host, row(host, "events", meeting)), "mayAssignAll"));

        JsonObject outsider = login(service, "duc.hm@namdan.example");
        assertNull(row(outsider, "events", meeting));
        rejected(404, () -> command(service, outsider, "saveConclusion", "event", meeting, J.obj("text", "x")), "ngoài danh sách dự");
        JsonObject otherCommune = login(service, "hoa.nv@minhhoa.example");
        assertNull(row(otherCommune, "events", meeting));
        rejected(404, () -> command(service, otherCommune, "assignConclusion", "event", meeting, J.obj()), "xã khác");
        assertFalse(service.workspaceResult(otherCommune).toString().contains("rà soát hộ nghèo"));
    }

    @Test
    void oneBadRowCreatesNoTask() throws Exception {
        split(KET_LUAN);
        int before = taskCount(creator);
        JsonArray rows = filled();
        rows.get(2).getAsJsonObject().addProperty("owner", "");
        ApiError error = assertThrows(ApiError.class, () -> command(service, host, "assignConclusion", "event", meeting, J.obj("items", rows)));
        assertEquals(400, error.status);
        assertTrue(error.getMessage().startsWith("Dòng 3: "), error.getMessage());
        assertTrue(error.getMessage().contains("người phụ trách"), error.getMessage());
        assertEquals(before, taskCount(creator));
        assertEquals("draft", J.s(conclusion(), "status"));
    }

    @Test
    void assignsTickedRowsOnce() throws Exception {
        split(KET_LUAN);
        int before = taskCount(creator);
        JsonObject result = command(service, host, "assignConclusion", "event", meeting, J.obj("items", filled())).getAsJsonObject();
        assertEquals(2, J.n(result, "count"));
        assertEquals(before + 2, taskCount(creator));
        assertEquals("assigned", J.s(conclusion(), "status"));
        JsonObject item = J.a(conclusion(), "items").get(1).getAsJsonObject();
        JsonObject task = row(guest, "tasks", J.s(item, "taskId"));
        assertEquals(meeting, J.s(task, "event"));
        assertEquals("u2", J.s(task, "assigner"));
        assertEquals("Báo cáo", J.s(J.a(task, "cl").get(0).getAsJsonObject(), "text"));
        assertTrue(J.s(task, "desc").contains("rà soát hộ nghèo"));
        rejected(409, () -> command(service, host, "assignConclusion", "event", meeting, J.obj()), "giao lần hai");
        rejected(409, () -> split(KET_LUAN), "đã giao thì không tách lại");
        assertEquals(before + 2, taskCount(creator));
        assertFalse(J.b(service.eventActions(host, row(host, "events", meeting)), "mayAssignAll"));
    }

    @Test
    void twoPeopleAtOnceOnlyTheFirstWins() throws Exception {
        split(KET_LUAN);
        long version = J.n(service.workspaceResult(host), "version");
        JsonObject first = J.obj("action", "assignConclusion", "args", List.of("event", meeting, J.obj("items", filled())), "commandId", "lan-1", "expectedVersion", version);
        JsonObject second = J.obj("action", "saveConclusion", "args", List.of("event", meeting, J.obj("text", "Khác")), "commandId", "hoa-1", "expectedVersion", version);
        service.command(host, first);
        assertEquals(409, assertThrows(ApiError.class, () -> service.command(creator, second)).status);
        int count = taskCount(creator);
        service.command(host, first);      // bấm hai lần cùng một form: trả lại kết quả cũ
        assertEquals(count, taskCount(creator));
    }

    @Test
    void hostNeedsAssignRightInEveryReceivingDepartment() throws Exception {
        split("Phòng Văn hóa - Xã hội sửa loa trước ngày 10/11/2026\nPhòng Kinh tế sửa mương trước ngày 10/11/2026");
        int before = taskCount(creator);
        ApiError error = assertThrows(ApiError.class, () -> command(service, host, "assignConclusion", "event", meeting, J.obj("items", filled())));
        assertEquals(403, error.status);
        assertTrue(error.getMessage().startsWith("Dòng 2: "), error.getMessage());
        assertEquals(before, taskCount(creator));
    }

    @Test
    void twoLeadUnitsMustBeResolvedByAPerson() throws Exception {
        split("Phòng Văn hóa - Xã hội và Ban Chỉ huy Quân sự xã chủ trì kiểm tra các vị trí xung yếu, xong trước mùa mưa bão.");
        JsonArray rows = filled();
        ApiError error = assertThrows(ApiError.class, () -> command(service, host, "assignConclusion", "event", meeting, J.obj("items", rows)));
        assertTrue(error.getMessage().contains("chưa chọn phòng"), error.getMessage());
        rows.get(0).getAsJsonObject().addProperty("dept", "vhxh");
        rows.get(0).getAsJsonObject().addProperty("owner", "u5");
        command(service, host, "assignConclusion", "event", meeting, J.obj("items", rows));
        assertEquals("assigned", J.s(conclusion(), "status"));
    }

    @Test
    void incomingDocumentUsesTheSameDraftTable() throws Exception {
        rejected(403, () -> command(service, login(service, "tam.ntt@namdan.example"), "saveConclusion", "doc", "g1", J.obj("text", "x")), "văn thư không có quyền giao");
        command(service, host, "saveConclusion", "doc", "g1", J.obj("text", KET_LUAN, "split", true));
        JsonArray rows = new JsonArray();
        for (JsonElement raw : J.a(J.o(row(host, "docs", "g1"), "conclusion"), "items")) {
            JsonObject item = raw.getAsJsonObject().deepCopy();
            item.addProperty("due", "2026-11-09");
            item.addProperty("product", "Báo cáo");
            for (String key : List.of("source", "ask", "taskId")) item.remove(key);
            rows.add(item);
        }
        command(service, host, "assignConclusion", "doc", "g1", J.obj("items", rows));
        JsonObject doc = row(host, "docs", "g1");
        assertEquals("Đã giao việc", J.s(doc, "status"));
        assertEquals(2, J.a(doc, "tasks").size());
        assertEquals("g1", J.s(row(host, "tasks", J.a(doc, "tasks").get(0).getAsString()), "doc"));
        assertFalse(J.b(service.documentActions(host, doc), "maySplit"));
    }

    @Test
    void routedLeadMaySplitAndAssignInOwnDepartment() throws Exception {
        command(service, host, "routeDocument", "g1", J.obj("lead", "u8"));
        JsonObject khang = login(service, "khang.vd@namdan.example");
        assertTrue(J.b(service.documentActions(khang, row(khang, "docs", "g1")), "mayAssignAll"));
        command(service, khang, "saveConclusion", "doc", "g1", J.obj("text", "Phòng Kinh tế nộp số liệu trước ngày 10/11/2026", "split", true));
        command(service, khang, "assignConclusion", "doc", "g1", J.obj("items", List.of(J.obj("on", true, "title", "Nộp số liệu",
            "dept", "kt", "owner", "u16", "due", "2026-11-09", "product", "Bảng số liệu"))));
        assertEquals("Đã giao việc", J.s(row(khang, "docs", "g1"), "status"));
    }

    @Test
    void singleTaskMayPointToAVisibleMeetingOnly() throws Exception {
        JsonObject form = J.obj("title", "Chuẩn bị tài liệu", "owner", "u5", "dept", "vhxh", "due", "2026-11-05", "event", meeting);
        assertEquals(meeting, J.s(command(service, host, "createTask", form).getAsJsonObject(), "event"));
        JsonObject ha = login(service, "ha.ptt@namdan.example");   // u4: có quyền giao nhưng không dự họp
        rejected(404, () -> command(service, ha, "createTask", form), "không xem được lịch");
    }
}
