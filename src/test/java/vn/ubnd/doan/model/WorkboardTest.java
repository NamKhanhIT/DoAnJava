package vn.ubnd.doan.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import vn.ubnd.doan.service.J;

/** Kiểm thử các model hiển thị mới qua đúng giao diện mà Servlet dùng. */
class WorkboardTest {
    private static final LocalDateTime NOW = LocalDateTime.parse("2026-11-25T09:00");

    private static JsonObject task(String id, String st, String owner, String due, String pr) {
        return J.obj("id", id, "code", "CV-" + id, "title", "Việc " + id, "st", st, "owner", owner,
            "assigner", "u2", "due", due, "pr", pr, "created", "2026-11-0" + id.length() + "T08:00",
            "cl", List.of(J.obj("id", "c1", "done", true), J.obj("id", "c2", "done", false)), "subs", new JsonArray());
    }

    @Test
    void dueStateSeparatesLateSoonAndUnresolved() {
        assertEquals("late", TaskBoard.dueState(task("a", "doing", "u5", "2026-11-24T17:00", "med"), NOW));
        assertEquals("soon", TaskBoard.dueState(task("a", "todo", "u5", "2026-11-26T17:00", "med"), NOW));
        assertEquals("ok", TaskBoard.dueState(task("a", "todo", "u5", "2026-12-20T17:00", "med"), NOW));
        assertEquals("none", TaskBoard.dueState(task("a", "draft", "u5", "", "med"), NOW));
        assertEquals("closed", TaskBoard.dueState(task("a", "done", "u5", "2026-11-01T17:00", "med"), NOW));
        Map<String, Object> row = TaskBoard.decorate(task("a", "doing", "u5", "2026-11-24T09:00", "med"), NOW);
        assertEquals("Trễ 24 giờ", row.get("dueLabel"));
        assertEquals(50, row.get("pct"));
    }

    @Test
    void filterScopesSortsAndBuildsBoardColumns() {
        List<JsonObject> tasks = List.of(
            task("1", "doing", "u5", "2026-11-30T17:00", "low"),
            task("2", "review", "u5", "2026-11-26T17:00", "urgent"),
            task("3", "todo", "u6", "2026-11-24T17:00", "high"),
            task("4", "done", "u5", "2026-11-20T17:00", "med"));
        TaskBoard.Filter mine = TaskBoard.Filter.from(Map.of("pham-vi", "mine")::get);
        assertEquals(List.of("2", "1", "4"), ids(TaskBoard.list(tasks, "u5", mine, NOW)));
        TaskBoard.Filter byPriority = TaskBoard.Filter.from(Map.of("sap-xep", "priority", "pham-vi", "bogus")::get);
        assertEquals("all", byPriority.scope());
        assertEquals(List.of("2", "3", "4", "1"), ids(TaskBoard.list(tasks, "u5", byPriority, NOW)));
        Map<String, Long> counts = TaskBoard.scopeCounts(tasks, "u2", NOW);
        assertEquals(1L, counts.get("review"));
        assertEquals(1L, counts.get("late"));
        var columns = TaskBoard.columns(TaskBoard.list(tasks, "u5", byPriority, NOW));
        assertEquals(List.of("todo", "doing", "review", "done"), List.copyOf(columns.keySet()));
        assertEquals(1, columns.get("review").size());
    }

    @Test
    void kpiScoreRewardsTimelinessAndPenalisesReturns() {
        assertEquals(100, Reports.score(2, 2, 2, 0, 2, 0));
        assertEquals(0, Reports.score(0, 0, 0, 0, 0, 0));
        // 1 đúng hạn / 1 trễ, 1 lần trả / 2 lần nộp, 1/2 hoàn thành → 0.5*0.5 + 0.3*0.5 + 0.2*0.5 = 50
        assertEquals(50, Reports.score(2, 1, 1, 1, 2, 1));
        assertEquals("Hoàn thành xuất sắc", Reports.rating(95));
        assertEquals("Chưa hoàn thành", Reports.rating(40));

        JsonObject late = task("1", "done", "u5", "2026-11-20T17:00", "med");
        late.addProperty("completedAt", "2026-11-21T09:00");
        late.add("subs", J.GSON.toJsonTree(List.of(
            J.obj("at", "2026-11-19T10:00", "review", J.obj("result", "returned")),
            J.obj("at", "2026-11-21T08:00", "review", J.obj("result", "approved")))));
        JsonArray tasks = new JsonArray();
        tasks.add(late);
        var rows = Reports.rows(tasks, Map.of("u5", "Hoàng Minh Đức"), NOW);
        assertEquals(1, rows.get(0).get("late"));
        assertEquals(1, rows.get(0).get("returned"));
        assertEquals(35, rows.get(0).get("score"));
        String csv = Reports.csv(rows, Reports.total(rows));
        assertTrue(csv.startsWith("Người phụ trách,"));
        assertTrue(csv.contains("\"Hoàng Minh Đức\",1,0,0,1,0,1,2,1,35,\"Chưa hoàn thành\""));
        String guarded = Reports.csv(List.of(), Map.of("person", "=cmd()"));
        assertTrue(guarded.contains("\"'=cmd()\""));
        assertFalse(guarded.contains("\"=cmd"));
    }

    @Test
    void agendaWeekStartsMondayAndPlacesEventsOnTheirDay() {
        List<JsonObject> events = List.of(
            J.obj("id", "e1", "title", "Họp", "start", "2026-11-25T14:00", "end", "2026-11-25T15:30", "resp", J.obj("u1", "accepted")),
            J.obj("id", "e2", "title", "Tiếp dân", "start", "2026-11-30T08:00", "end", "2026-11-30T11:00", "resp", new JsonObject()));
        Map<String, Object> week = Agenda.week(events, LocalDate.parse("2026-11-27"), LocalDate.parse("2026-11-25"), "u1");
        List<?> days = (List<?>) week.get("days");
        assertEquals("2026-11-23", ((Map<?, ?>) days.get(0)).get("date"));
        assertEquals(1, ((List<?>) ((Map<?, ?>) days.get(2)).get("events")).size());
        assertEquals(true, ((Map<?, ?>) days.get(2)).get("today"));
        assertEquals(1, week.get("total"));
        assertEquals("2026-11-30", week.get("next"));
        Map<?, ?> first = (Map<?, ?>) ((List<?>) ((Map<?, ?>) days.get(2)).get("events")).get(0);
        assertEquals("14:00–15:30", first.get("time"));
        assertEquals("accepted", first.get("mine"));
        assertEquals(LocalDate.parse("2026-11-25"), Agenda.anchor("không-phải-ngày", LocalDate.parse("2026-11-25")));
    }

    @Test
    void dashboardSummarisesOpenLateAndReviewWork() {
        JsonObject workspace = new JsonObject();
        JsonArray tasks = new JsonArray();
        tasks.add(task("1", "doing", "u5", "2026-11-24T17:00", "high"));
        tasks.add(task("2", "todo", "u5", "2026-11-26T08:00", "med"));
        tasks.add(task("3", "review", "u6", "2026-11-28T17:00", "med"));
        workspace.add("tasks", tasks);
        workspace.add("events", new JsonArray());
        workspace.add("docs", new JsonArray());
        Map<String, Object> mine = Dashboard.build(workspace, "u5", NOW);
        assertEquals(2, mine.get("myOpenCount"));
        assertEquals(1L, mine.get("lateCount"));
        assertEquals("1", ((Map<?, ?>) mine.get("focus")).get("id"));
        assertEquals("Bạn có 2 việc đang mở, 1 việc đã trễ hạn, 1 việc đến hạn trong 48 giờ.", mine.get("summary"));
        Map<String, Object> lead = Dashboard.build(workspace, "u2", NOW);
        assertEquals(1, ((List<?>) lead.get("review")).size());
        assertEquals("Chào buổi sáng", lead.get("greeting"));
    }

    @Test
    void viewHelpersFormatVietnameseDatesAndInitials() {
        assertEquals("30/10/2026 17:00", Views.dt("2026-10-30T17:00"));
        assertEquals("30/10/2026", Views.dt("2026-10-30"));
        assertEquals("HĐ", Views.initials("Hoàng Minh Đức"));
        assertEquals("", Views.dt(null));
    }

    private static List<String> ids(List<Map<String, Object>> rows) {
        return rows.stream().map(row -> String.valueOf(row.get("id"))).toList();
    }
}
