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
        event("e2", "2026-11-25T09:30", "2026-11-25T11:00", "u3", "shared", "scheduled", Map.of("u3", "accepted", "u5", "pending")),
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
        assertEquals(List.of("e1", "e2", "e3"), blocks.stream().map(block -> block.get("id")).toList());
        // e5 là lịch cá nhân của chính u5: hiện ở "Lịch của tôi", không hiện ở "Lịch chung".
        assertEquals(0L, Agenda.view(EVENTS, TASKS, filter("xem", "ngay", "pham-vi", "chung", "ngay", "2026-12-03"), "u5", NOW).get("count"));
        assertEquals(1L, Agenda.view(EVENTS, TASKS, filter("xem", "ngay", "ngay", "2026-12-03"), "u5", NOW).get("count"));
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

    // ---- US-2.3: trường hợp biên của lịch công tác ----

    private static List<String> ids(List<Map<String, Object>> rows) {
        return rows.stream().map(row -> (String) row.get("id")).toList();
    }

    private static List<Map<String, Object>> blocksOn(Map<String, Object> view, int dayIndex) {
        return at(((List<?>) at(view, "grid", "days")).get(dayIndex), "blocks");
    }

    @Test
    void eventsThatOnlyTouchAtTheEdgeAreNotAConflict() {
        List<JsonObject> events = List.of(
            event("a", "2026-11-25T08:00", "2026-11-25T09:00", "u5", "shared", "scheduled", Map.of("u5", "accepted")),
            event("b", "2026-11-25T09:00", "2026-11-25T10:00", "u5", "shared", "scheduled", Map.of("u5", "accepted")),
            event("c", "2026-11-25T09:59", "2026-11-25T10:30", "u5", "shared", "scheduled", Map.of("u5", "accepted")));
        // a kết thúc đúng 09:00, b bắt đầu 09:00: sát mép, không trùng.
        assertTrue(((List<?>) Agenda.detail(events, "a", "u5").get("conflictWith")).isEmpty());
        // b và c chồng nhau đúng 1 phút (09:59–10:00): trùng.
        assertEquals(List.of("Lịch c"), Agenda.detail(events, "b", "u5").get("conflictWith"));
        assertEquals(List.of("Lịch b"), Agenda.detail(events, "c", "u5").get("conflictWith"));
        List<Map<String, Object>> blocks = blocksOn(Agenda.view(events, List.of(), filter("xem", "ngay"), "u5", NOW), 0);
        assertFalse(((String) blocks.get(0).get("cls")).contains("conflict"));
        assertTrue(((String) blocks.get(1).get("cls")).contains("conflict"));
        assertEquals("", blocks.get(0).get("clash"));
        assertEquals("Lịch c", blocks.get(1).get("clash"));   // ô lịch ghi rõ trùng với lịch nào
    }

    @Test
    void declinedAndCancelledEventsDoNotRaiseConflictWarnings() {
        List<JsonObject> events = List.of(
            event("a", "2026-11-25T08:00", "2026-11-25T10:00", "u5", "shared", "scheduled", Map.of("u5", "accepted")),
            event("b", "2026-11-25T09:00", "2026-11-25T11:00", "u2", "shared", "scheduled", Map.of("u2", "accepted", "u5", "declined")),
            event("c", "2026-11-25T09:00", "2026-11-25T11:00", "u5", "shared", "cancelled", Map.of("u5", "accepted")));
        assertTrue(((List<?>) Agenda.detail(events, "a", "u5").get("conflictWith")).isEmpty());
        // Với u2 (chưa từ chối b), b vẫn không trùng vì u2 không tham dự a.
        assertTrue(((List<?>) Agenda.detail(events, "b", "u2").get("conflictWith")).isEmpty());
    }

    @Test
    void multiDayEventIsShownOnEveryDayItCoversAndClippedToEachDay() {
        List<JsonObject> events = List.of(
            event("m", "2026-11-24T14:00", "2026-11-26T10:00", "u5", "shared", "scheduled", Map.of("u5", "accepted")),
            event("x", "2026-11-25T15:00", "2026-11-25T16:00", "u5", "shared", "scheduled", Map.of("u5", "accepted")));
        Map<String, Object> week = Agenda.view(events, List.of(), filter(), "u5", NOW);
        List<Map<String, Object>> tuesday = blocksOn(week, 1);
        List<Map<String, Object>> wednesday = blocksOn(week, 2);
        List<Map<String, Object>> thursday = blocksOn(week, 3);
        assertEquals(List.of("m"), ids(tuesday));
        assertEquals(57, tuesday.get(0).get("row"));        // 14:00
        assertEquals(40, tuesday.get(0).get("span"));       // tới hết ngày, không tràn sang hàng 97
        assertEquals(List.of("m", "x"), ids(wednesday));
        assertEquals(1, wednesday.get(0).get("row"));       // cả ngày 00:00–24:00
        assertEquals(Agenda.SLOTS, wednesday.get(0).get("span"));
        assertEquals(List.of("m"), ids(thursday));
        assertEquals(40, thursday.get(0).get("span"));      // 00:00–10:00
        assertTrue(blocksOn(week, 4).isEmpty());            // không lấn sang thứ Sáu
        assertEquals(1L, Agenda.view(events, List.of(), filter("xem", "ngay", "ngay", "2026-11-26"), "u5", NOW).get("count"));
        assertEquals(List.of("Lịch x"), Agenda.detail(events, "m", "u5").get("conflictWith"));

        List<Map<String, Object>> cells = at(Agenda.view(events, List.of(), filter("xem", "thang"), "u5", NOW), "month", "cells");
        assertEquals(List.of("m"), ids(at(cells.get(29), "items")));        // 24/11
        assertEquals(List.of("m", "x"), ids(at(cells.get(30), "items")));   // 25/11
        assertEquals(List.of("m"), ids(at(cells.get(31), "items")));        // 26/11
        List<Map<String, Object>> list = at(Agenda.view(events, List.of(), filter("xem", "ds"), "u5", NOW), "agenda");
        assertEquals(List.of("m"), ids(at(list.get(1), "items")));
        assertEquals(List.of("m"), ids(at(list.get(3), "items")));
    }

    @Test
    void personalEventIsVisibleOnlyToItsOwner() {
        JsonObject secret = event("p", "2026-11-25T09:00", "2026-11-25T10:00", "u3", "personal", "scheduled",
            Map.of("u3", "accepted", "u5", "pending"));
        secret.addProperty("createdBy", "u3");
        JsonObject createdForBoss = event("q", "2026-11-25T13:00", "2026-11-25T14:00", "u2", "personal", "scheduled",
            Map.of("u2", "accepted"));
        createdForBoss.addProperty("createdBy", "u7");
        List<JsonObject> events = List.of(EVENTS.get(0), secret, createdForBoss);

        // Đồng nghiệp u5 có tên trong danh sách mời nhưng vẫn không thấy lịch cá nhân của u3 ở bất kỳ đâu.
        for (String view : List.of("ngay", "tuan", "thang", "ds")) {
            for (String scope : List.of("toi", "chung")) {
                Map<String, Object> cal = Agenda.view(events, List.of(), filter("xem", view, "pham-vi", scope), "u5", NOW);
                assertFalse(cal.toString().contains("Lịch p"), view + "/" + scope + " lộ lịch riêng");
            }
        }
        Map<String, Object> mine = Agenda.view(events, List.of(), filter("chon", "p"), "u5", NOW);
        assertTrue(((List<?>) mine.get("pending")).isEmpty());
        assertTrue(((List<?>) mine.get("conflictsToday")).isEmpty());   // e1 không bị báo trùng với lịch u5 không thấy
        assertNull(mine.get("selected"));
        assertNull(Agenda.detail(events, "p", "u5"));
        assertTrue(Agenda.on(events, TODAY, "u5").stream().noneMatch(row -> "p".equals(row.get("id"))));
        assertFalse(Agenda.visible(secret, ""));

        // Chủ lịch (người chủ trì) và người tạo hộ vẫn thấy.
        assertTrue(ids(blocksOn(Agenda.view(events, List.of(), filter("xem", "ngay"), "u3", NOW), 0)).contains("p"));
        assertEquals(true, Agenda.detail(events, "p", "u3").get("organiser"));
        assertTrue(Agenda.visible(createdForBoss, "u2"));
        assertTrue(Agenda.visible(createdForBoss, "u7"));
        assertFalse(Agenda.visible(createdForBoss, "u5"));
    }

    @Test
    void overnightEventCrossingIntoNextWeekTouchesTheNextEventOnlyAtTheEdge() {
        // Lịch trực đêm n: 22:00 Chủ nhật 29/11 đến 01:00 thứ Hai 30/11. Lịch k bắt đầu đúng 01:00: sát mép, không trùng.
        List<JsonObject> events = List.of(
            event("n", "2026-11-29T22:00", "2026-11-30T01:00", "u5", "shared", "scheduled", Map.of("u5", "accepted")),
            event("s", "2026-11-28T20:00", "2026-11-30T00:00", "u5", "shared", "scheduled", Map.of("u5", "accepted")),
            event("k", "2026-11-30T01:00", "2026-11-30T02:00", "u5", "shared", "scheduled", Map.of("u5", "accepted")));
        // n và s chồng nhau 22:00–24:00 Chủ nhật: trùng. n và k chỉ chạm nhau lúc 01:00: không trùng.
        assertEquals(List.of("Lịch s"), Agenda.detail(events, "n", "u5").get("conflictWith"));
        assertTrue(((List<?>) Agenda.detail(events, "k", "u5").get("conflictWith")).isEmpty());

        // Tuần sau (bắt đầu thứ Hai 30/11): n chỉ còn phần 00:00–01:00 ở ngày đầu tuần; s kết thúc đúng 00:00 nên không hiện.
        Map<String, Object> nextWeek = Agenda.view(events, List.of(), filter("ngay", "2026-11-30"), "u5", NOW);
        List<Map<String, Object>> monday = blocksOn(nextWeek, 0);
        assertEquals(List.of("n", "k"), ids(monday));
        assertEquals(1, monday.get(0).get("row"));
        assertEquals(4, monday.get(0).get("span"));     // 00:00–01:00 = 4 ô 15 phút
        assertEquals(5, monday.get(1).get("row"));      // k bắt đầu 01:00, ngay dưới n, không xếp làn trùng
        assertFalse(((String) monday.get(1).get("cls")).contains("conflict"));
    }

    @Test
    void eventWithoutScopeFromOldDataIsTreatedAsShared() {
        // Dữ liệu cũ có thể chưa ghi scope: coi là lịch chung ở mọi nơi, giống quy tắc ẩn lịch riêng.
        List<JsonObject> events = List.of(
            event("o", "2026-11-25T08:00", "2026-11-25T09:00", "u2", "", "scheduled", Map.of("u2", "accepted", "u5", "accepted")));
        assertTrue(Agenda.visible(events.get(0), "u5"));
        Map<String, Object> shared = Agenda.view(events, List.of(), filter("xem", "ngay", "pham-vi", "chung"), "u5", NOW);
        assertEquals(List.of("o"), ids(blocksOn(shared, 0)));
        List<Map<String, Object>> list = at(Agenda.view(events, List.of(), filter("xem", "ds"), "u5", NOW), "agenda");
        List<Map<String, Object>> wednesday = at(list.get(2), "items");
        assertEquals("Lịch chung", wednesday.get(0).get("tag"));
    }

    @Test
    void detailGivesResponseRightsAndRsvpLabels() {
        Map<String, Object> invited = Agenda.detail(EVENTS, "e4", "u5");
        assertEquals(true, invited.get("canRespond"));
        assertEquals(false, invited.get("organiser"));
        assertEquals("pending", invited.get("myResponse"));
        Map<String, Object> host = Agenda.detail(EVENTS, "e4", "u2");
        assertEquals(false, host.get("canRespond"));      // chủ trì không tự phản hồi lịch của mình
        assertEquals(true, host.get("organiser"));
        assertEquals(false, Agenda.detail(EVENTS, "e3", "u5").get("canRespond"));   // lịch đã hủy
        assertNull(Agenda.detail(EVENTS, "", "u5"));
        assertEquals("Tham dự", Agenda.RSVP.get("accepted"));
        assertEquals("Chưa phản hồi", Agenda.RSVP.get("tentative"));   // dữ liệu cũ còn "tentative" sau khi bỏ nút Chờ
        assertEquals("Từ chối", Agenda.RSVP.get("declined"));
    }
}
