package vn.ubnd.doan.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import vn.ubnd.doan.service.J;

/** Lịch công tác: bốn kiểu xem, phạm vi, trùng giờ, lời mời chờ phản hồi — qua đúng giao diện Servlet dùng. */
class AgendaTest {
    private static final LocalDate TODAY = LocalDate.parse("2026-11-25");
    private static final LocalDateTime NOW = LocalDateTime.parse("2026-11-25T09:00");

    private static JsonObject event(String id, String start, String end, String host, String scope, String status,
            Map<String, String> resp) {
        JsonObject responses = new JsonObject();
        resp.forEach(responses::addProperty);
        return J.obj("id", id, "title", "Lịch " + id, "start", start, "end", end, "host", host,
            "att", List.copyOf(resp.keySet()), "scope", scope, "status", status, "place", "Hội trường", "resp", responses);
    }

    private static final List<JsonObject> EVENTS = List.of(
        event("e1", "2026-11-25T08:00", "2026-11-25T10:00", "u2", "shared", "scheduled", Map.of("u2", "accepted", "u5", "accepted")),
        event("e2", "2026-11-25T09:30", "2026-11-25T11:00", "u3", "personal", "scheduled", Map.of("u3", "accepted", "u5", "pending")),
        event("e3", "2026-11-25T14:00", "2026-11-25T15:00", "u5", "shared", "cancelled", Map.of("u5", "accepted")),
        event("e4", "2026-11-30T08:00", "2026-11-30T09:00", "u2", "shared", "scheduled", Map.of("u2", "accepted", "u5", "pending")),
        event("e5", "2026-12-03T13:30", "2026-12-03T16:00", "u5", "personal", "scheduled", Map.of("u5", "accepted")));

    private static final List<JsonObject> TASKS = List.of(
        J.obj("id", "t1", "title", "Báo cáo tuần", "st", "doing", "owner", "u5", "assigner", "u2", "due", "2026-11-26T17:00", "collab", List.of()),
        J.obj("id", "t2", "title", "Việc người khác", "st", "todo", "owner", "u6", "assigner", "u3", "due", "2026-11-26T17:00", "collab", List.of()),
        J.obj("id", "t3", "title", "Đã xong", "st", "done", "owner", "u5", "assigner", "u2", "due", "2026-11-26T17:00", "collab", List.of()));

    private static Agenda.Filter filter(String... pairs) {
        Map<String, String> params = new HashMap<>();
        for (int i = 0; i < pairs.length; i += 2) params.put(pairs[i], pairs[i + 1]);
        return Agenda.Filter.from(params::get, TODAY);
    }

    @SuppressWarnings("unchecked")
    private static <T> T at(Object map, String... path) {
        Object value = map;
        for (String key : path) value = ((Map<String, Object>) value).get(key);
        return (T) value;
    }

    @Test
    void filterFallsBackToWeekTodayAndMineAndKeepsOldWeekParameter() {
        Agenda.Filter fallback = filter("xem", "lạ", "ngay", "không-phải-ngày", "pham-vi", "bogus");
        assertEquals("tuan", fallback.view());
        assertEquals(TODAY, fallback.date());
        assertEquals("toi", fallback.scope());
        assertTrue(fallback.events() && fallback.deadlines());
        assertEquals(LocalDate.parse("2026-12-01"), filter("tuan", "2026-12-01").date());
        Agenda.Filter hidden = filter("xem", "thang", "su-kien", "0", "han", "0", "pham-vi", "chung");
        assertFalse(hidden.events());
        assertFalse(hidden.deadlines());
        assertEquals("/lich?xem=thang&ngay=2026-11-25&pham-vi=chung&su-kien=0&han=0", hidden.href());
    }

    @Test
    void weekGridPlacesEventsOnQuarterHourRowsAndSplitsOverlapsIntoLanes() {
        Map<String, Object> view = Agenda.view(EVENTS, TASKS, filter(), "u5", NOW);
        assertEquals("Tuần 48 · 23/11 – 29/11/2026", view.get("title"));
        List<Map<String, Object>> days = at(view, "grid", "days");
        assertEquals(7, days.size());
        Map<String, Object> wednesday = days.get(2);
        assertEquals(true, wednesday.get("today"));
        List<Map<String, Object>> blocks = at(wednesday, "blocks");
        assertEquals(List.of("e1", "e2", "e3"), blocks.stream().map(block -> block.get("id")).toList());
        assertEquals(33, blocks.get(0).get("row"));   // 08:00 = hàng 33 (mỗi hàng 15 phút)
        assertEquals(8, blocks.get(0).get("span"));   // 2 giờ
        assertEquals("ln-2-1", blocks.get(0).get("lane"));
        assertEquals("ln-2-2", blocks.get(1).get("lane"));
        assertEquals("ln-1-1", blocks.get(2).get("lane"));
        assertTrue(((String) blocks.get(0).get("cls")).contains("conflict"));
        assertTrue(((String) blocks.get(1).get("cls")).contains("pending"));
        assertTrue(((String) blocks.get(2).get("cls")).contains("cancelled"));
        assertEquals(Integer.valueOf(37), at(view, "grid", "nowRow"));
        List<Map<String, Object>> thursday = at(days.get(3), "deadlines");
        assertEquals(List.of("t1"), thursday.stream().map(item -> item.get("id")).toList());
        assertEquals(3L, view.get("count"));
    }

    @Test
    void sharedScopeShowsOnlySharedEventsAndEveryoneElsesDeadlines() {
        Map<String, Object> view = Agenda.view(EVENTS, TASKS, filter("pham-vi", "chung"), "u5", NOW);
        List<Map<String, Object>> blocks = at(((List<?>) at(view, "grid", "days")).get(2), "blocks");
        assertEquals(List.of("e1", "e3"), blocks.stream().map(block -> block.get("id")).toList());
        List<Map<String, Object>> deadlines = at(((List<?>) at(view, "grid", "days")).get(3), "deadlines");
        assertEquals(2, deadlines.size());
    }

    @Test
    void dayMonthAndListViewsNavigateByTheirOwnPeriod() {
        Map<String, Object> day = Agenda.view(EVENTS, TASKS, filter("xem", "ngay"), "u5", NOW);
        assertEquals("Thứ Tư, 25/11/2026", day.get("title"));
        assertEquals(1, ((List<?>) at(day, "grid", "days")).size());
        assertEquals("/lich?xem=ngay&ngay=2026-11-26", at(day, "nav", "next"));

        Map<String, Object> month = Agenda.view(EVENTS, TASKS, filter("xem", "thang"), "u5", NOW);
        assertEquals("Tháng 11/2026", month.get("title"));
        List<Map<String, Object>> cells = at(month, "month", "cells");
        assertEquals(42, cells.size());
        assertEquals("2026-10-26", cells.get(0).get("date"));
        assertEquals(true, cells.get(0).get("out"));
        Map<String, Object> wednesday = cells.get(30);
        assertEquals("2026-11-25", wednesday.get("date"));
        assertEquals(3, ((List<?>) wednesday.get("items")).size());
        assertEquals(0, wednesday.get("more"));
        assertEquals("/lich?xem=thang&ngay=2026-12-01", at(month, "nav", "next"));

        Map<String, Object> list = Agenda.view(EVENTS, TASKS, filter("xem", "ds", "su-kien", "0"), "u5", NOW);
        List<Map<String, Object>> agenda = at(list, "agenda");
        assertEquals(7, agenda.size());
        assertEquals(List.of("t1"), ((List<Map<String, Object>>) agenda.get(3).get("items")).stream().map(item -> item.get("id")).toList());
        assertEquals(true, agenda.get(2).get("none"));
    }

    @Test
    void pendingInvitesConflictsMiniCalendarAndSelection() {
        Map<String, Object> view = Agenda.view(EVENTS, TASKS, filter("chon", "e2"), "u5", NOW);
        List<Map<String, Object>> pending = at(view, "pending");
        assertEquals(List.of("e2", "e4"), pending.stream().map(item -> item.get("id")).toList());
        List<String> conflicts = at(view, "conflictsToday");
        assertEquals(2, conflicts.size());
        Map<String, Object> selected = at(view, "selected");
        assertEquals("e2", selected.get("id"));
        assertEquals(true, selected.get("canRespond"));
        assertEquals(List.of("Lịch e1"), selected.get("conflictWith"));
        assertEquals("pending", selected.get("myResponse"));
        List<Map<String, Object>> mini = at(view, "mini", "cells");
        assertEquals(42, mini.size());
        assertEquals(true, mini.get(30).get("has"));
        assertNull(Agenda.view(EVENTS, TASKS, filter("chon", "không-có"), "u5", NOW).get("selected"));
    }
}
