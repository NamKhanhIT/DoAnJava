package vn.ubnd.doan.model;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipInputStream;
import org.junit.jupiter.api.Test;
import vn.ubnd.doan.service.J;

/** Báo cáo theo kỳ: lọc việc, tách xong đúng hạn và xong trễ, dữ liệu cho các biểu đồ. */
class ReportPeriodTest {
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 22, 12, 0);   // thứ Ba
    private static final LocalDate TODAY = NOW.toLocalDate();
    private static final KyBaoCao QUY = KyBaoCao.doc("quy", "", "", TODAY);

    private static JsonObject task(String id, String owner, String dept, String st, String pr, String created, String due, String completedAt) {
        return J.obj("id", id, "title", "Việc " + id, "owner", owner, "dept", dept, "st", st, "pr", pr,
            "created", created, "due", due, "completedAt", completedAt);
    }

    private static JsonArray sample() {
        JsonArray tasks = new JsonArray();
        tasks.add(task("dung", "u5", "vhxh", "done", "high", "2026-12-01T08:00", "2026-12-10T17:00", "2026-12-09T08:00"));
        tasks.add(task("tre", "u5", "vhxh", "done", "med", "2026-12-08T08:00", "2026-12-15T17:00", "2026-12-16T08:00"));
        tasks.add(task("mo-tre", "u5", "vhxh", "doing", "med", "2026-12-08T08:00", "2026-12-21T17:00", ""));
        tasks.add(task("moi", "u8", "", "todo", "med", "2026-12-21T08:00", "2026-12-30T17:00", ""));
        tasks.add(task("cu", "u8", "kt", "done", "low", "2026-08-01T08:00", "2026-08-10T17:00", "2026-08-09T08:00"));
        tasks.add(task("nhap", "u8", "kt", "draft", "low", "2026-12-01T08:00", "2026-12-10T17:00", ""));
        return tasks;
    }

    private static final JsonArray USERS = J.GSON.toJsonTree(List.of(
        J.obj("id", "u5", "dept", "vhxh"), J.obj("id", "u8", "dept", "kt"))).getAsJsonArray();

    private static List<String> ids(JsonArray tasks) {
        return Views.rows(tasks).stream().map(task -> J.s(task, "id")).toList();
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> list(Map<String, Object> map, String key) {
        return (List<Map<String, Object>>) map.get(key);
    }

    @Test void filtersByPeriodDepartmentAndPersonAndDropsDrafts() {
        assertEquals(List.of("dung", "tre", "mo-tre", "moi"), ids(Reports.filter(sample(), USERS, QUY, "", "")));
        // Việc "moi" chưa ghi phòng thì lấy phòng của người phụ trách.
        assertEquals(List.of("moi"), ids(Reports.filter(sample(), USERS, QUY, "kt", "")));
        assertEquals(List.of("dung", "tre", "mo-tre"), ids(Reports.filter(sample(), USERS, QUY, "", "u5")));
        assertEquals(5, Reports.filter(sample(), USERS, KyBaoCao.doc("tat-ca", "", "", TODAY), "", "").size());
    }

    @Test void separatesDoneOnTimeDoneLateAndStillOpenLate() throws Exception {
        var rows = Reports.rows(Reports.filter(sample(), USERS, QUY, "", ""), Map.of("u5", "Đức", "u8", "Khang"), NOW);
        var duc = rows.stream().filter(row -> row.get("id").equals("u5")).findFirst().orElseThrow();
        assertEquals(List.of(1, 1, 1, 2), List.of(duc.get("onTime"), duc.get("doneLate"), duc.get("openLate"), duc.get("late")));
        var total = Reports.total(rows);
        assertEquals(List.of(1, 1), List.of(total.get("doneLate"), total.get("openLate")));
        assertEquals(Map.of("done", 2, "total", 4, "judged", 3, "onTime", 1, "onTimePct", 33, "late", 2, "doneLate", 1,
            "openLate", 1, "submitted", 0, "returned", 0), Reports.summary(total));

        String sheet = "";
        try (var zip = new ZipInputStream(new ByteArrayInputStream(Reports.xlsx(rows, List.of(), total)), StandardCharsets.UTF_8)) {
            for (var e = zip.getNextEntry(); e != null; e = zip.getNextEntry()) {
                if (e.getName().equals("xl/worksheets/sheet1.xml")) sheet = new String(zip.readAllBytes(), StandardCharsets.UTF_8);
            }
        }
        for (String column : List.of("Xong đúng hạn", "Xong trễ", "Còn mở, đã trễ")) assertTrue(sheet.contains(">" + column + "<"), column);
    }

    @Test void squaresFollowStatusOrderAndMarkOpenLateTasks() {
        var duc = Reports.rows(Reports.filter(sample(), USERS, QUY, "", "u5"), Map.of(), NOW).getFirst();
        assertEquals(List.of("late", "done", "done"), list(duc, "squares").stream().map(square -> square.get("tone")).toList());
        assertEquals("doing", list(duc, "squares").getFirst().get("st"));

        var priorities = Reports.priorities(Reports.filter(sample(), USERS, QUY, "", ""), NOW);
        assertEquals(List.of("high", "med"), priorities.stream().map(row -> row.get("key")).toList());   // mức không có việc thì bỏ
        assertEquals(3, priorities.get(1).get("count"));
        assertEquals(List.of("todo", "doing", "done"), list(priorities.get(1), "squares").stream().map(square -> square.get("st")).toList());
    }

    @Test void gradesAlsoCountPeopleWithoutAScore() {
        var rows = Reports.rows(Reports.filter(sample(), USERS, QUY, "", ""), Map.of(), NOW);
        assertEquals(1L, Reports.grades(rows).get("ungraded"));   // u8 chưa có việc nào chốt hạn
    }

    @Test void sendersKeepTopFiveAndGroupTheRest() {
        List<JsonObject> docs = new ArrayList<>();
        String[] names = {"A", "A", "A", "A", "B", "B", "C", "C", "D", "D", "E", "E", "F", ""};
        for (String name : names) docs.add(J.obj("issuer", name));
        var senders = Reports.senders(docs);
        assertEquals(14, senders.get("total"));
        var rows = list(senders, "rows");
        assertEquals(List.of("A", "B", "C", "D", "E", "Cơ quan khác"), rows.stream().map(row -> row.get("name")).toList());
        assertEquals(List.of(4, 2, 2, 2, 2, 2), rows.stream().map(row -> row.get("count")).toList());
        assertEquals(100, rows.getFirst().get("pct"));
        assertEquals(50, rows.getLast().get("pct"));
        assertEquals(true, rows.getLast().get("other"));
        assertEquals(List.of(), Reports.senders(List.of()).get("rows"));
    }

    @Test void trendIsCumulativeByWeekUntilToday() {
        var trend = Charts.trend(Views.rows(Reports.filter(sample(), USERS, QUY, "", "")), QUY, TODAY);
        var points = list(trend, "points");
        assertEquals(List.of("30/11", "07/12", "14/12", "21/12"), points.stream().map(point -> point.get("label")).toList());
        assertEquals(List.of(1, 3, 3, 4), points.stream().map(point -> point.get("assigned")).toList());
        assertEquals(List.of(0, 1, 2, 2), points.stream().map(point -> point.get("done")).toList());
        assertEquals(2, trend.get("open"));
        assertEquals(4, String.valueOf(trend.get("assignedLine")).split(" ").length);
        assertEquals(List.of(4, 3, 2, 1, 0), list(trend, "ticks").stream().map(tick -> tick.get("value")).toList());
        // Việc cao nhất chạm vạch trên cùng.
        assertEquals(list(trend, "ticks").getFirst().get("y"), points.getLast().get("assignedY"));
    }

    @Test void trendOfALongPeriodSkipsWeeksAndEmptyPeriodStillDraws() {
        var tasks = List.of(J.obj("st", "todo", "created", "2026-01-05T08:00"));
        var points = list(Charts.trend(tasks, KyBaoCao.doc("nam", "", "", TODAY), TODAY), "points");
        assertTrue(points.size() <= 10 && points.size() > 5, "" + points.size());
        assertEquals("21/12", points.getLast().get("label"));

        var future = KyBaoCao.doc("tuy-chon", "2027-03-01", "", TODAY);
        assertEquals(1, list(Charts.trend(List.of(), future, TODAY), "points").size());
    }

    @Test void donutPartsFillTheWholeCircle() {
        var donut = Charts.donut(List.of(J.obj("st", "todo"), J.obj("st", "doing"), J.obj("st", "doing"), J.obj("st", "done"), J.obj("st", "draft")));
        assertEquals(4, donut.get("total"));
        var parts = list(donut, "parts");
        assertEquals(List.of("todo", "doing", "review", "done"), parts.stream().map(part -> part.get("key")).toList());
        assertEquals(List.of(1, 2, 0, 1), parts.stream().map(part -> part.get("count")).toList());
        // Mỗi cung chừa 0.8 làm khe; vòng tròn dài 100, bắt đầu từ đỉnh (offset 25).
        assertEquals("24.2 75.8", parts.get(0).get("dash"));
        assertEquals(25.0, parts.get(0).get("offset"));
        assertEquals("49.2 50.8", parts.get(1).get("dash"));
        assertEquals(0.0, parts.get(1).get("offset"));
        assertEquals(-50.0, parts.get(3).get("offset"));
        // Chỉ có một trạng thái thì là vòng kín.
        assertEquals("100.0 0.0", list(Charts.donut(List.of(J.obj("st", "done"))), "parts").get(3).get("dash"));
        assertEquals(0, Charts.donut(List.of()).get("total"));
    }

    @Test void weeklyColumnsCountNewAndDoneTasks() {
        var weekly = Charts.weekly(Views.rows(sample()), TODAY);
        var columns = list(weekly, "columns");
        assertEquals(List.of("09/11", "16/11", "23/11", "30/11", "07/12", "14/12", "21/12"),
            columns.stream().map(column -> column.get("label")).toList());
        assertEquals(List.of(0, 0, 0, 1, 2, 0, 1), columns.stream().map(column -> column.get("assigned")).toList());   // không tính bản nháp
        assertEquals(List.of(0, 0, 0, 0, 1, 1, 0), columns.stream().map(column -> column.get("done")).toList());
        assertEquals(0.0, columns.getFirst().get("assignedH"));
    }
}
