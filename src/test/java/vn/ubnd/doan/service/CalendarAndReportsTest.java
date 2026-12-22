package vn.ubnd.doan.service;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import vn.ubnd.doan.model.Assistant;
import vn.ubnd.doan.model.Dashboard;
import vn.ubnd.doan.model.Reports;
import vn.ubnd.doan.model.Views;

/** Kiểm thử hồi quy lịch công tác, báo cáo KPI, Trợ lý và Tổng quan. */
final class CalendarAndReportsTest {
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
    void eventLinksDocPreservesScopeRecordsPreviousStartAndRejectsHostDecline(@TempDir Path dir) throws Exception {
        WorkspaceService svc = start(dir);
        JsonObject u1 = login(svc, "hoa.nv@namdan.example");
        String docId = J.s(J.a(ws(svc, u1), "docs").get(0).getAsJsonObject(), "id");

        JsonObject ev = cmd(svc, u1, "createEvent", J.obj(
            "title", "Họp triển khai liên kết văn bản",
            "host", "u1",
            "att", List.of("u5"),
            "start", "2026-10-29T14:00",
            "end", "2026-10-30T10:00",
            "place", "Phòng họp 1",
            "scope", "personal",
            "docs", List.of(docId))).getAsJsonObject("result");
        String evId = J.s(ev, "id");

        // Doc phải gắn eventId
        boolean docLinked = J.a(ws(svc, u1), "docs").asList().stream()
            .map(JsonElement::getAsJsonObject)
            .anyMatch(d -> J.s(d, "id").equals(docId) && J.contains(J.a(d, "events"), evId));
        assertTrue(docLinked, "Tạo lịch gắn văn bản phải thêm eventId vào doc.events.");

        // Sửa lịch không gửi scope -> giữ nguyên scope "personal" và lưu previousStart khi đổi giờ
        JsonObject patchRes = cmd(svc, u1, "updateEvent", evId, J.obj(
            "start", "2026-10-29T15:00",
            "end", "2026-10-30T11:00"), "Dời giờ 1 tiếng");
        assertTrue(J.b(patchRes, "result"));
        JsonObject patched = J.a(ws(svc, u1), "events").asList().stream()
            .map(JsonElement::getAsJsonObject)
            .filter(e -> J.s(e, "id").equals(evId))
            .findFirst().orElseThrow();
        assertEquals("personal", J.s(patched, "scope"));
        assertEquals("2026-10-29T14:00", J.s(patched, "origStart"));

        // Chủ trì không được từ chối cuộc họp của chính mình (400)
        ApiError hostDecline = assertThrows(ApiError.class, () ->
            cmd(svc, u1, "respond", evId, "declined"));
        assertEquals(400, hostDecline.status);

        // Lịch cá nhân: người được mời không xem, không phản hồi được cho đến khi chuyển sang lịch chung
        JsonObject u5 = login(svc, "duc.hm@namdan.example");
        assertEquals(404, assertThrows(ApiError.class, () -> cmd(svc, u5, "respond", evId, "accepted")).status);
        cmd(svc, u1, "updateEvent", evId, J.obj("scope", "shared"), "");

        // Chỉ còn Tham dự hoặc Từ chối có lý do
        assertEquals(400, assertThrows(ApiError.class, () -> cmd(svc, u5, "respond", evId, "maybe")).status);
        assertEquals(400, assertThrows(ApiError.class, () -> cmd(svc, u5, "respond", evId, "declined")).status);
        assertTrue(J.b(cmd(svc, u5, "respond", evId, "accepted"), "result"));
        JsonObject wsU5 = ws(svc, u5);

        // Multi-day event không bị lặp trên trang tuần của Assistant
        Map<String, Object> weekAns = Assistant.answer("tuan-nay", "", wsU5, "u5", LocalDateTime.of(2026, 10, 29, 9, 0));
        @SuppressWarnings("unchecked")
        List<Map<String, String>> weekItems = (List<Map<String, String>>) weekAns.get("items");
        long occurrences = weekItems.stream().filter(it -> String.valueOf(it.get("href")).contains(evId)).count();
        assertEquals(1, occurrences, "Lịch nhiều ngày trong tuần của Trợ lý chỉ được liệt kê 1 lần.");
    }

    @Test
    @SuppressWarnings("unchecked")
    void reportsZeroDataScoringAndDashboardUncappedUnreadDocsWorkCorrectly(@TempDir Path dir) throws Exception {
        JsonArray tasks = new JsonArray();
        tasks.add(J.obj("id", "t1", "st", "todo", "owner", "u_open", "due", "2026-11-05T17:00"));
        tasks.add(J.obj("id", "t2", "st", "done", "owner", "u_nots", "due", "2026-11-05T17:00"));
        List<Map<String, Object>> rows = Reports.rows(
            tasks,
            Map.of("u_open", "Cán bộ A", "u_nots", "Cán bộ B"),
            LocalDateTime.of(2026, 10, 29, 9, 0));
        Map<String, Object> rowA = rows.stream().filter(r -> "u_open".equals(r.get("id"))).findFirst().orElseThrow();
        assertEquals(0, ((Number) rowA.get("score")).intValue());
        assertEquals("Chưa có dữ liệu", rowA.get("rating"));

        Map<String, Object> rowB = rows.stream().filter(r -> "u_nots".equals(r.get("id"))).findFirst().orElseThrow();
        assertEquals(0L, ((Number) rowB.get("onTime")).longValue(), "done không có completedAt nhưng có due không được tính đúng hạn.");

        // Dashboard đếm đủ tổng văn bản chưa đọc (>8) trong unreadCount
        WorkspaceService svc = start(dir);
        JsonObject u1 = login(svc, "hoa.nv@namdan.example");
        JsonObject ws = ws(svc, u1);
        JsonObject firstDoc = Views.rows(J.a(ws, "docs")).stream()
            .filter(d -> J.s(d, "dir").equals("in")).findFirst().orElseThrow();
        for (int i = 0; i < 10; i++) {
            JsonObject copy = firstDoc.deepCopy();
            copy.addProperty("id", "d_unread_" + i);
            copy.add("seenBy", new JsonArray());
            J.a(ws, "docs").add(copy);
        }
        Map<String, Object> dash = Dashboard.build(ws, "u1", true, LocalDateTime.of(2026, 10, 29, 9, 0));
        long totalUnseen = Views.rows(J.a(ws, "docs")).stream()
            .filter(d -> J.s(d, "dir").equals("in") && !J.contains(J.a(d, "seenBy"), "u1"))
            .count();
        assertEquals(totalUnseen, ((Number) dash.get("unreadCount")).longValue());
        assertTrue(((List<?>) dash.get("unreadDocs")).size() <= 8);
    }
}
