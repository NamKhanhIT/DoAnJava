package vn.ubnd.doan.model;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonObject;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import vn.ubnd.doan.service.J;

class DashboardTest {
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 15, 9, 0);

    @Test void delegatedWorkExcludesClosedDraftsAndOtherAssigners() {
        var tasks = List.of(
            J.obj("id","later","assigner","me","st","doing","due","2026-12-17"),
            J.obj("id","first","assigner","me","st","review","owner","other","due","2026-12-14"),
            J.obj("assigner","me","st","done"), J.obj("assigner","me","st","draft"),
            J.obj("assigner","other","st","todo"));
        var board = Dashboard.build(J.obj("tasks", tasks), "me", true, NOW);
        assertEquals(2, board.get("assignedCount"));
        var assigned = (List<?>) board.get("assigned");
        assertEquals("first", ((Map<?, ?>) assigned.getFirst()).get("id"));
        assertEquals(1L, ((Map<?, ?>) board.get("statusCounts")).get("done"));
        assertEquals("Bạn có 1 kết quả chờ duyệt.", board.get("summary"));
    }

    @Test void unreadTotalIsIndependentOfPreviewLimit() {
        var docs = java.util.stream.IntStream.range(0, 8).mapToObj(i -> J.obj("dir","in","id","d"+i)).toList();
        var board = Dashboard.build(J.obj("docs", docs), "me", true, NOW);
        assertEquals(8, board.get("unreadCount"));
        assertEquals(3, ((List<?>) board.get("unreadDocs")).size());
        assertEquals(0, board.get("assignedCount"));
    }

    private static final LocalDateTime TUESDAY = LocalDateTime.of(2026, 12, 22, 12, 0);

    private static JsonObject task(String id, String owner, String assigner, String st, String due) {
        return J.obj("id", id, "title", "Việc " + id, "owner", owner, "assigner", assigner, "st", st, "due", due,
            "created", "2026-12-15T08:00");
    }

    /** Hai việc chờ "me" duyệt (một đã trễ), một việc trễ, hai việc còn hạn, một việc xong; ba văn bản đến. */
    private static JsonObject workspace() {
        var overdue = task("duyet-tre", "u5", "me", "review", "2026-12-21T17:00");
        overdue.add("subs", J.GSON.toJsonTree(List.of(J.obj("n", 1, "at", "2026-12-20T09:00"), J.obj("n", 2, "at", "2026-12-21T16:20"))));
        var waiting = task("duyet", "u6", "me", "review", "2026-12-22T17:00");
        waiting.add("subs", J.GSON.toJsonTree(List.of(J.obj("n", 1, "at", "2026-12-22T08:05"))));
        return J.obj("tasks", List.of(overdue, waiting, task("tre", "u5", "u3", "doing", "2026-12-21T18:00"),
                task("mai", "me", "u3", "doing", "2026-12-23T17:00"), task("mai-2", "u6", "u3", "todo", "2026-12-23T09:00"),
                task("xong", "u5", "me", "done", "2026-12-18T17:00")),
            "docs", List.of(
                J.obj("id", "moi", "dir", "in", "status", "Chờ xử lý", "tasks", List.of(), "due", "2027-01-03"),
                J.obj("id", "gap", "dir", "in", "status", "Chờ xử lý", "tasks", List.of(), "due", "2026-12-30"),
                J.obj("id", "da-giao", "dir", "in", "status", "Đã giao việc", "tasks", List.of("x")),
                J.obj("id", "de-biet", "dir", "in", "status", "Để biết", "tasks", List.of()),
                J.obj("id", "di", "dir", "out", "status", "Chờ trình duyệt", "tasks", List.of())));
    }

    private static List<Object> values(Object rows, String key) {
        return ((List<?>) rows).stream().map(row -> (Object) ((Map<?, ?>) row).get(key)).toList();
    }

    @Test void toDoTablesNeverCountATaskTwiceAndMatchTheMenu() {
        var board = Dashboard.build(workspace(), "me", true, TUESDAY);
        assertEquals(List.of("duyet-tre", "duyet"), values(board.get("review"), "id"));
        assertEquals(List.of("tre"), values(board.get("lateTasks"), "id"));   // "duyet-tre" đã nằm ở bảng chờ duyệt
        assertEquals(List.of("gap", "moi"), values(board.get("unassignedDocs"), "id"));
        assertEquals(5L, board.get("todoCount"));
        assertEquals(5L, Dashboard.canXuLy(workspace(), "me", true, TUESDAY));
        assertEquals("17:00 hôm nay", ((Map<?, ?>) ((List<?>) board.get("review")).get(1)).get("dueText"));
    }

    @Test void peopleWhoCannotAssignOnlySeeTheirOwnWork() {
        var board = Dashboard.build(workspace(), "u5", false, TUESDAY);
        assertEquals("mine", board.get("scope"));
        assertEquals(2, board.get("openTotal"));
        assertEquals(List.of("duyet-tre", "tre"), values(board.get("lateTasks"), "id"));
        assertEquals(List.of(), board.get("unassignedDocs"));
        assertEquals(2L, Dashboard.canXuLy(workspace(), "u5", false, TUESDAY));
    }

    @Test void greetingNumbersAndDueColumns() {
        var board = Dashboard.build(workspace(), "me", true, TUESDAY);
        assertEquals(List.of(5, 2, 2), List.of(board.get("openTotal"), board.get("lateTotal"), board.get("reviewTotal")));
        assertEquals("Thứ Ba, ngày 22 tháng 12 năm 2026", board.get("todayLabel"));
        assertEquals("Chủ nhật, ngày 3 tháng 1 năm 2027", Dashboard.build(J.obj(), "me", true, LocalDateTime.of(2027, 1, 3, 8, 0)).get("todayLabel"));
        assertEquals(List.of("Đã trễ", "Hôm nay", "T4"), values(board.get("dueDays"), "label"));
        assertEquals(List.of("Đã trễ", "Hôm nay", "Thứ Tư 23"), values(board.get("dueDays"), "longLabel"));
        assertEquals(List.of("", "", "23/12"), values(board.get("dueDays"), "date"));
        assertEquals(List.of(2, 1, 2), values(board.get("dueDays"), "count"));
        assertEquals("", board.get("dueNote"));
        assertEquals(6, ((Map<?, ?>) board.get("status")).get("total"));
    }

    @Test void dueColumnsStopAtNineAndExplainTheRest() {
        var tasks = new java.util.ArrayList<JsonObject>();
        for (int day = 22; day <= 31; day++) tasks.add(task("t" + day, "u5", "me", "todo", "2026-12-" + day + "T17:00"));
        assertEquals("Còn 1 việc đến hạn 31/12/2026.", Dashboard.build(J.obj("tasks", tasks), "me", true, TUESDAY).get("dueNote"));
        tasks.add(task("sau", "u5", "me", "todo", "2027-01-05T17:00"));
        tasks.add(task("khong-han", "u5", "me", "todo", ""));
        var board = Dashboard.build(J.obj("tasks", tasks), "me", true, TUESDAY);
        assertEquals(9, ((List<?>) board.get("dueDays")).size());
        assertEquals("Còn 2 việc đến hạn từ 31/12/2026. 1 việc chưa có hạn.", board.get("dueNote"));
    }

    @Test void recentSubmissionsAreNewestFirst() {
        var rows = Dashboard.build(workspace(), "me", true, TUESDAY).get("recentSubs");
        assertEquals(List.of("duyet", "duyet-tre"), values(rows, "id"));
        assertEquals(List.of("08:05 hôm nay", "16:20 hôm qua"), values(rows, "when"));
        assertEquals(List.of(false, true), values(rows, "again"));
    }

    @Test void todayAgendaPlacesEventsByHourAndExplainsOverlap() {
        var events = List.of(event("e1", "10:30", "11:00", "accepted"), event("e2", "14:00", "15:30", "accepted"),
            event("e3", "15:00", "16:30", "accepted"), event("e4", "07:00", "20:00", "declined"));
        var agenda = (Map<?, ?>) Dashboard.build(J.obj("events", events), "me", true, TUESDAY).get("agenda");
        assertEquals(List.of("10:00", "11:00", "12:00", "13:00", "14:00", "15:00", "16:00", "17:00"), values(agenda.get("hours"), "label"));
        assertEquals(List.of(3, 17, 21), values(agenda.get("events"), "row"));   // mỗi hàng 15 phút, hàng 1 là 10:00
        assertEquals(List.of(2, 6, 6), values(agenda.get("events"), "span"));
        assertEquals(List.of("ln-1-1", "ln-2-1", "ln-2-2"), values(agenda.get("events"), "lane"));
        assertEquals(List.of(true, false, false), values(agenda.get("events"), "past"));
        assertEquals(List.of(false, true, true), values(agenda.get("events"), "conflict"));
        assertEquals(List.of("Hai lịch trùng nhau từ 15:00 đến 15:30."), values(agenda.get("clashes"), "text"));
        assertEquals(List.of("e3"), values(agenda.get("clashes"), "id"));
        assertEquals(List.of(), ((Map<?, ?>) Dashboard.build(J.obj(), "me", true, TUESDAY).get("agenda")).get("events"));
    }

    private static JsonObject event(String id, String from, String to, String answer) {
        return J.obj("id", id, "title", id, "host", "u2", "att", List.of("me"), "scope", "shared", "status", "scheduled",
            "resp", J.obj("me", answer), "start", "2026-12-22T" + from, "end", "2026-12-22T" + to);
    }
}
