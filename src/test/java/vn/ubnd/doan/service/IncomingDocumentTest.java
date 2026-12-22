package vn.ubnd.doan.service;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static vn.ubnd.doan.service.UxClockTest.command;
import static vn.ubnd.doan.service.UxClockTest.login;
import static vn.ubnd.doan.service.UxClockTest.rejected;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Base64;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Văn thư ghi sổ văn bản đến, tải tệp gốc; hệ thống nhắc văn bản chưa giao; lịch gắn nhiều văn bản. */
class IncomingDocumentTest {
    @TempDir Path data;
    private final UxClockTest.MutableClock clock = new UxClockTest.MutableClock();   // 08:30 ngày 29/10/2026
    private WorkspaceService service;
    private JsonObject clerk, lan;

    @BeforeEach
    void open() throws Exception {
        service = new WorkspaceService(data, Path.of("src/main/resources/demo/seed.json"), true, clock);
        clerk = login(service, "tam.ntt@namdan.example");
        lan = login(service, "lan.ttm@namdan.example");
    }

    @AfterEach
    void close() throws Exception { service.close(); }

    private JsonObject register(String variant, String no, String due) throws Exception {
        return command(service, clerk, "registerIncoming", J.obj("variant", variant, "no", no, "title", "Báo cáo hộ nghèo",
            "issuer", "Sở Nội vụ", "issued", "2026-10-28", "due", due, "summary", variant.isBlank() ? "Nộp trước hạn" : "")).getAsJsonObject();
    }

    private JsonObject row(JsonObject session, String list, String id) {
        for (JsonElement raw : J.a(J.o(service.workspaceResult(session), "workspace"), list)) {
            if (J.s(raw.getAsJsonObject(), "id").equals(id)) return raw.getAsJsonObject();
        }
        return new JsonObject();
    }

    private long reminders(JsonObject session, String id) {
        return J.a(J.o(service.workspaceResult(session), "workspace"), "notifs").asList().stream().map(JsonElement::getAsJsonObject)
            .filter(n -> J.s(n, "type").equals("due") && J.s(J.o(n, "target"), "id").equals(id)).count();
    }

    @Test
    void clerkTypesTheSummaryAndNothingComesFromASample() throws Exception {
        JsonObject doc = register("", "12/SNV", "2026-11-20");
        assertEquals("Nộp trước hạn", J.s(doc, "summary"));
        assertFalse(doc.has("suggestion"));
        assertTrue(J.a(doc, "files").isEmpty(), "chưa tải tệp thì không hiện tệp giả");
        rejected(400, () -> register("khong-co", "13/SNV", ""), "mẫu không tồn tại");
    }

    @Test
    void sampleStillWorksForTheSmokeScript() throws Exception {
        JsonObject doc = register("dated", "14/SNV", "2026-11-20T17:00");
        assertFalse(J.s(doc, "summary").isBlank());
        assertEquals("dated", J.s(J.o(doc, "suggestion"), "sample"));
    }

    @Test
    void originalFileIsStoredWithTheDocument() throws Exception {
        String id = J.s(register("", "15/SNV", ""), "id");
        byte[] content = "Nội dung công văn".getBytes(StandardCharsets.UTF_8);
        JsonObject upload = J.obj("contextType", "document", "contextId", id, "name", "cong-van.txt",
            "contentBase64", Base64.getEncoder().encodeToString(content));
        service.attachFile(clerk, upload);
        JsonObject file = J.a(row(lan, "docs", id), "files").get(0).getAsJsonObject();
        assertEquals("cong-van.txt", J.s(file, "name"));
        assertArrayEquals(content, service.download(lan, J.s(file, "id")).bytes());
        assertTrue(J.b(service.documentActions(clerk, row(clerk, "docs", id)), "mayUpload"));
        rejected(403, () -> service.attachFile(login(service, "ha.ptt@namdan.example"), upload), "chỉ văn thư được tải tệp gốc");
    }

    @Test
    void unassignedDocumentIsRemindedOncePerMilestone() throws Exception {
        String id = J.s(register("", "16/SNV", "2026-11-01T08:00"), "id");
        service.processAutomaticAlerts();
        service.processAutomaticAlerts();
        assertEquals(1, reminders(lan, id), "mốc 3 ngày, người có quyền giao của phòng");
        assertEquals(0, reminders(clerk, id));
        clock.advance(2 * 86400);
        service.processAutomaticAlerts();
        lan = login(service, "lan.ttm@namdan.example");
        assertEquals(2, reminders(lan, id), "mốc 24 giờ");
    }

    @Test
    void leadIsRemindedInsteadAndTasksOrClosingStopIt() throws Exception {
        String routed = J.s(register("", "17/SNV", "2026-11-01T08:00"), "id");
        String assigned = J.s(register("", "18/SNV", "2026-11-01T08:00"), "id");
        String closed = J.s(register("", "19/SNV", "2026-11-01T08:00"), "id");
        command(service, clerk, "routeDocument", routed, J.obj("lead", "u5"));
        command(service, lan, "createTask", J.obj("title", "Việc", "owner", "u5", "dept", "vhxh", "due", "2026-11-20", "doc", assigned));
        command(service, clerk, "closeDocument", closed, J.obj("result", "Lưu"));
        service.processAutomaticAlerts();
        assertEquals(1, reminders(login(service, "duc.hm@namdan.example"), routed));
        for (String id : List.of(routed, assigned, closed)) assertEquals(0, reminders(lan, id));
    }

    @Test
    void threeDayReminderForTasksCanBeSwitchedOff() throws Exception {
        JsonObject duc = login(service, "duc.hm@namdan.example");
        String first = UxClockTest.task(service, lan, "u5", "Còn hai ngày", "2026-10-31T17:00");
        service.processAutomaticAlerts();
        assertEquals(1, reminders(duc, first));
        command(service, duc, "setPref", "remind", "d3", false);
        String second = UxClockTest.task(service, lan, "u5", "Việc khác", "2026-10-31T17:00");
        service.processAutomaticAlerts();
        assertEquals(0, reminders(duc, second));
    }

    @Test
    void oldDataWithoutTheNewSwitchesCountsAsOn() throws Exception {
        command(service, lan, "setPref", "remind", "h24", false);
        service.close();
        Path file = data.resolve("state.json");
        JsonObject state = J.GSON.fromJson(java.nio.file.Files.readString(file), JsonObject.class);
        J.o(J.o(J.o(state, "userPrefs"), "u2"), "remind").remove("d3");
        J.o(J.o(J.o(state, "userPrefs"), "u2"), "remind").remove("docDue");
        java.nio.file.Files.writeString(file, J.GSON.toJson(state));
        service = new WorkspaceService(data, Path.of("src/main/resources/demo/seed.json"), true, clock);
        lan = login(service, "lan.ttm@namdan.example");
        JsonObject remind = J.o(J.o(J.o(service.workspaceResult(lan), "workspace"), "prefs"), "remind");
        assertTrue(J.b(remind, "d3") && J.b(remind, "docDue"));
        assertFalse(J.b(remind, "h24"), "lựa chọn cũ giữ nguyên");
    }

    @Test
    void editingAMeetingKeepsAllLinkedDocuments() throws Exception {
        String id = J.s(command(service, lan, "createEvent", J.obj("title", "Họp", "host", "u2", "att", List.of("u2", "u5"),
            "start", "2026-10-30T08:00", "end", "2026-10-30T09:00", "docs", List.of("g1", "g2"))).getAsJsonObject(), "id");
        command(service, lan, "updateEvent", id, J.obj("title", "Họp đổi tên"), "");
        assertEquals(2, J.a(row(lan, "events", id), "docs").size());
        command(service, lan, "updateEvent", id, J.obj("docs", List.of("g1", "g2", "g3")), "");
        assertEquals(3, J.a(row(lan, "events", id), "docs").size());
    }
}
