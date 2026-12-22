package vn.ubnd.doan.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Dữ liệu có sẵn: tệp Word mở được đúng quyền, ngày trong câu chữ dời theo hôm nay, không có từ ngữ bị cấm. */
class SampleDataTest {
    private static final Pattern BANNED = Pattern.compile("(?iu:mô phỏng|thử nghiệm|kiểm thử|thí điểm|phần mềm|công nghệ"
        + "|hệ thống|trực tuyến|số hóa|chuyển đổi số|iOffice)|\\bOTP\\b|\\bAI\\b");

    @TempDir
    Path data;
    private WorkspaceService service;

    @BeforeEach
    void start() throws Exception {
        service = WorkspaceService.browserDemo(data, Path.of("src/main/resources/demo/seed.json"),
            Clock.fixed(Instant.parse("2026-12-30T02:00:00Z"), ZoneOffset.UTC), Map.of());
    }

    @AfterEach
    void stop() throws Exception {
        service.close();
    }

    private JsonObject session(String email) throws Exception {
        JsonObject code = J.o(service.login(J.obj("email", email, "password", "DemoNamDan!2026")), "result");
        JsonObject login = service.verify(J.obj("challengeId", J.s(code, "challengeId"), "code", J.s(code, "demoOtp")));
        return service.authenticateToken(J.s(login, "cookie"));
    }

    private JsonObject row(JsonObject session, String list, String id) {
        for (JsonElement raw : J.a(J.o(service.workspaceResult(session), "workspace"), list)) {
            if (J.s(raw.getAsJsonObject(), "id").equals(id)) return raw.getAsJsonObject();
        }
        return new JsonObject();
    }

    @Test
    void wordFilesOpenOnlyForPeopleInScope() throws Exception {
        JsonObject duc = session("duc.hm@namdan.example");
        JsonObject task = row(duc, "tasks", "t7");
        JsonObject file = J.a(task, "files").get(0).getAsJsonObject();
        WorkspaceService.Download download = service.download(duc, J.s(file, "id"));
        assertTrue(J.s(file, "name").endsWith(".docx"));
        assertEquals('P', download.bytes()[0]);
        assertEquals('K', download.bytes()[1]);
        JsonObject submitted = J.a(J.a(task, "subs").get(0).getAsJsonObject(), "files").get(0).getAsJsonObject();
        assertEquals(J.s(file, "id"), J.s(submitted, "id"));

        JsonObject other = session("hoai.tt@namdan.example");
        assertThrows(ApiError.class, () -> service.download(other, J.s(file, "id")));
    }

    @Test
    void everyFileOfTheChairmanIsStored() throws Exception {
        JsonObject hoa = session("hoa.nv@namdan.example");
        JsonObject workspace = J.o(service.workspaceResult(hoa), "workspace");
        for (String list : new String[] {"docs", "tasks"}) {
            for (JsonElement raw : J.a(workspace, list)) {
                for (JsonElement file : J.a(raw.getAsJsonObject(), "files")) {
                    assertTrue(service.download(hoa, J.s(file.getAsJsonObject(), "id")).bytes().length > 1000);
                }
            }
        }
    }

    @Test
    void datesInsideTextFollowToday() throws Exception {
        JsonObject lan = session("lan.ttm@namdan.example");
        assertTrue(J.s(row(lan, "docs", "d1"), "summary").contains("11-01-2027"));   // 10-11-2026 dời 62 ngày
        assertTrue(J.s(row(lan, "docs", "d3"), "title").contains("quý IV/2026"));
        assertTrue(J.s(row(lan, "docs", "d5"), "title").contains("01/2027"));
    }

    @Test
    void textHasNoLeftoverMarkersOrBannedWords() throws Exception {
        String shown = service.workspaceResult(session("hoa.nv@namdan.example")).toString();
        assertFalse(Pattern.compile("\\{[dmnq]:").matcher(shown).find());
        Matcher banned = BANNED.matcher(shown.replace("\"ioffice\":", ""));
        assertFalse(banned.find(), () -> "Còn từ: " + banned.group());
    }

    @Test
    void sampleMeetingHasADraftConclusionReadyToAssign() throws Exception {
        JsonObject hoa = session("hoa.nv@namdan.example");
        JsonObject before = J.o(row(hoa, "events", "e16"), "conclusion");
        assertEquals("draft", J.s(before, "status"));
        assertTrue(J.b(service.eventActions(hoa, row(hoa, "events", "e16")), "mayAssignAll"));
        // Các dòng soạn sẵn phải giống hệt kết quả khi bấm "Tách nhiệm vụ".
        UxClockTest.command(service, hoa, "saveConclusion", "event", "e16", J.obj("split", true));
        assertEquals(J.a(before, "items"), J.a(J.o(row(hoa, "events", "e16"), "conclusion"), "items"));
    }
}
