package vn.ubnd.doan.model;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class AssistantTest {
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 14, 9, 0);

    @Test
    void homNayIncludesDueTodayAndLateTasksPlusTodayEvents() {
        JsonObject ws = sampleWorkspace();
        Map<String, Object> res = Assistant.answer("hom-nay", null, ws, "u1", NOW);
        assertNotNull(res);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> items = (List<Map<String, Object>>) res.get("items");
        assertEquals(3, items.size());
        assertTrue(items.stream().anyMatch(i -> String.valueOf(i.get("meta")).contains("CV-01")));
        assertTrue(items.stream().anyMatch(i -> String.valueOf(i.get("meta")).contains("CV-02")));
        assertTrue(items.stream().anyMatch(i -> "event".equals(i.get("kind"))));
    }

    @Test
    void treHanExcludesDraftsAndCitesTaskCode() {
        JsonObject ws = sampleWorkspace();
        Map<String, Object> res = Assistant.answer("tre-han", null, ws, "u1", NOW);
        assertNotNull(res);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> items = (List<Map<String, Object>>) res.get("items");
        assertEquals(1, items.size());
        assertTrue(String.valueOf(items.get(0).get("meta")).contains("CV-02"));
        assertTrue(String.valueOf(items.get(0).get("href")).startsWith("/cong-viec/chi-tiet?id="));
    }

    @Test
    void choDuyetReturnsReviewScopeTasksForReviewer() {
        JsonObject ws = sampleWorkspace();
        Map<String, Object> res = Assistant.answer("cho-duyet", null, ws, "lead1", NOW);
        assertNotNull(res);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> items = (List<Map<String, Object>>) res.get("items");
        assertEquals(1, items.size());
        assertEquals("Nộp báo cáo quý", items.get(0).get("label"));
    }

    @Test
    void vanBanReturnsOnlyUnreadIncomingDocuments() {
        JsonObject ws = sampleWorkspace();
        Map<String, Object> res = Assistant.answer("van-ban", null, ws, "u1", NOW);
        assertNotNull(res);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> items = (List<Map<String, Object>>) res.get("items");
        assertEquals(1, items.size());
        assertTrue(String.valueOf(items.get(0).get("label")).contains("12/UBND"));
        assertTrue(String.valueOf(items.get(0).get("href")).startsWith("/van-ban/chi-tiet?id="));
    }

    @Test
    void tuanNayIncludesWeekEventsAndExcludesCancelled() {
        JsonObject ws = sampleWorkspace();
        Map<String, Object> res = Assistant.answer("tuan-nay", null, ws, "u1", NOW);
        assertNotNull(res);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> items = (List<Map<String, Object>>) res.get("items");
        assertEquals(1, items.size());
        assertTrue(String.valueOf(items.get(0).get("label")).contains("Họp giao ban"));
    }

    @Test
    void freeTextQueryRequiresAtLeastTwoCharsAndMatchesAcrossEntities() {
        JsonObject ws = sampleWorkspace();
        assertNull(Assistant.answer("", "a", ws, "u1", NOW));

        Map<String, Object> res = Assistant.answer("", "báo cáo", ws, "u1", NOW);
        assertNotNull(res);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> items = (List<Map<String, Object>>) res.get("items");
        assertFalse(items.isEmpty());
    }

    private static JsonObject sampleWorkspace() {
        JsonObject ws = new JsonObject();
        JsonArray tasks = new JsonArray();
        tasks.add(task("t1", "CV-01", "Tổng hợp báo cáo", "u1", "lead1", "doing", "2026-12-14T17:00"));
        tasks.add(task("t2", "CV-02", "Rà soát hồ sơ", "u1", "lead1", "doing", "2026-12-13T17:00"));
        tasks.add(task("t3", "CV-03", "Nháp chưa giao", "u1", "lead1", "draft", "2026-12-10T17:00"));
        tasks.add(task("t4", "CV-04", "Nộp báo cáo quý", "u2", "lead1", "review", "2026-12-16T17:00"));
        ws.add("tasks", tasks);

        JsonArray docs = new JsonArray();
        JsonObject d1 = new JsonObject();
        d1.addProperty("id", "d1");
        d1.addProperty("dir", "in");
        d1.addProperty("no", "12/UBND");
        d1.addProperty("title", "Công văn hướng dẫn");
        d1.addProperty("issuer", "UBND Huyện");
        d1.add("seenBy", new JsonArray());
        docs.add(d1);

        JsonObject d2 = new JsonObject();
        d2.addProperty("id", "d2");
        d2.addProperty("dir", "in");
        d2.addProperty("no", "13/UBND");
        d2.addProperty("title", "Đã đọc");
        d2.addProperty("issuer", "UBND Huyện");
        JsonArray seen = new JsonArray();
        seen.add("u1");
        d2.add("seenBy", seen);
        docs.add(d2);
        ws.add("docs", docs);

        JsonArray events = new JsonArray();
        events.add(event("e1", "Họp giao ban", "2026-12-14T14:00", "2026-12-14T15:00", "u1", "confirmed"));
        events.add(event("e2", "Lịch đã hủy", "2026-12-14T16:00", "2026-12-14T17:00", "u1", "cancelled"));
        ws.add("events", events);
        return ws;
    }

    private static JsonObject task(String id, String code, String title, String owner, String reviewer, String st, String due) {
        JsonObject t = new JsonObject();
        t.addProperty("id", id);
        t.addProperty("code", code);
        t.addProperty("title", title);
        t.addProperty("owner", owner);
        t.addProperty("reviewer", reviewer);
        t.addProperty("st", st);
        t.addProperty("due", due);
        t.add("collab", new JsonArray());
        return t;
    }

    private static JsonObject event(String id, String title, String start, String end, String uid, String status) {
        JsonObject e = new JsonObject();
        e.addProperty("id", id);
        e.addProperty("title", title);
        e.addProperty("start", start);
        e.addProperty("end", end);
        e.addProperty("place", "Phòng họp 1");
        e.addProperty("status", status);
        JsonArray attendees = new JsonArray();
        attendees.add(uid);
        e.add("attendees", attendees);
        return e;
    }
}
