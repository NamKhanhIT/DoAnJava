package vn.ubnd.doan.model;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import vn.ubnd.doan.service.J;

/** Báo cáo KPI: công thức 50/30/20, không chia cho 0, tổng hợp phòng ban, CSV có BOM và thoát ký tự đúng. */
class ReportsTest {
    private static final LocalDateTime NOW = LocalDateTime.parse("2026-11-25T09:00");

    private static JsonObject task(String id, String owner, String dept, String st, String due, String completedAt, String... reviews) {
        JsonArray subs = new JsonArray();
        for (String result : reviews) subs.add(J.obj("at", "2026-11-20T10:00", "review", J.obj("result", result)));
        JsonObject task = J.obj("id", id, "owner", owner, "st", st, "due", due, "completedAt", completedAt);
        task.add("subs", subs);
        if (dept != null) task.addProperty("dept", dept);
        return task;
    }

    private static JsonArray array(JsonObject... items) {
        JsonArray array = new JsonArray();
        for (JsonObject item : items) array.add(item);
        return array;
    }

    /** Tách một dòng CSV theo RFC 4180 (dấu phẩy trong ngoặc kép không tách cột, "" là một dấu ngoặc kép). */
    private static List<String> parseLine(String line) {
        List<String> cells = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (quoted) {
                if (c == '"' && i + 1 < line.length() && line.charAt(i + 1) == '"') { cur.append('"'); i++; }
                else if (c == '"') quoted = false;
                else cur.append(c);
            } else if (c == '"') quoted = true;
            else if (c == ',') { cells.add(cur.toString()); cur.setLength(0); }
            else cur.append(c);
        }
        cells.add(cur.toString());
        return cells;
    }

    // ---- Công thức KPI ----

    @Test
    void weightsAreFiftyThirtyTwentyAndAddUpToHundred() {
        assertEquals(100, Reports.WEIGHT_ON_TIME + Reports.WEIGHT_COMPLETION + Reports.WEIGHT_QUALITY);
        assertEquals(50, Reports.WEIGHT_ON_TIME);
        assertEquals(30, Reports.WEIGHT_COMPLETION);
        assertEquals(20, Reports.WEIGHT_QUALITY);
    }

    @Test
    void eachPartOfTheFormulaCarriesItsOwnWeight() {
        // Mọi thứ hoàn hảo: 100.
        assertEquals(100, Reports.score(4, 4, 4, 0, 4, 0));
        // Chỉ hỏng phần đúng hạn (tất cả trễ): mất đúng 50 điểm.
        assertEquals(50, Reports.score(4, 4, 0, 4, 4, 0));
        // Chỉ hỏng phần hoàn thành (chưa duyệt việc nào, chưa chốt hạn việc nào): mất đúng 30 điểm.
        assertEquals(70, Reports.score(4, 0, 0, 0, 4, 0));
        // Chỉ hỏng phần chất lượng (mọi lần nộp đều bị trả): mất đúng 20 điểm.
        assertEquals(80, Reports.score(4, 4, 4, 0, 4, 4));
    }

    @Test
    void mixedCaseIsRoundedToNearestWholePoint() {
        // Đúng hạn 3/4 = 0,75; hoàn thành 4/5 = 0,8; chất lượng 1 - 1/4 = 0,75.
        // 50*0,75 + 30*0,8 + 20*0,75 = 37,5 + 24 + 15 = 76,5 -> 77.
        assertEquals(77, Reports.score(5, 4, 3, 1, 4, 1));
        assertEquals("Hoàn thành tốt", Reports.rating(77));
    }

    @Test
    void ratingThresholds() {
        assertEquals("Hoàn thành xuất sắc", Reports.rating(90));
        assertEquals("Hoàn thành tốt", Reports.rating(89));
        assertEquals("Hoàn thành tốt", Reports.rating(75));
        assertEquals("Hoàn thành", Reports.rating(50));
        assertEquals("Chưa hoàn thành", Reports.rating(49));
    }

    // ---- Không chia cho 0 ----

    @Test
    void zeroTasksGivesZeroScoreWithoutDividingByZero() {
        assertDoesNotThrow(() -> Reports.score(0, 0, 0, 0, 0, 0));
        assertEquals(0, Reports.score(0, 0, 0, 0, 0, 0));

        List<Map<String, Object>> rows = Reports.rows(new JsonArray(), Map.of(), NOW);
        assertTrue(rows.isEmpty());
        Map<String, Object> total = Reports.total(rows);
        assertEquals(0, total.get("total"));
        assertEquals(0, total.get("score"));
        assertEquals("Chưa có dữ liệu", total.get("rating"));
        assertEquals(0, total.get("onTimePct"));
        assertEquals(0, total.get("donePct"));
        assertTrue(Reports.departments(new JsonArray(), new JsonArray(), new JsonArray(), NOW).isEmpty());
    }

    @Test
    void openTasksWithNothingSubmittedDoNotDivideByZeroEither() {
        // Có việc nhưng chưa nộp lần nào, chưa chốt hạn việc nào: tử số/mẫu số của chất lượng và đúng hạn đều 0.
        assertEquals(70, Reports.score(2, 0, 0, 0, 0, 0));
        JsonArray tasks = array(task("t1", "u5", "vhxh", "doing", "2026-12-31T17:00", ""));
        Map<String, Object> row = Reports.rows(tasks, Map.of("u5", "Đức"), NOW).get(0);
        assertEquals(1, row.get("open"));
        assertEquals(0, row.get("onTimePct"));
        assertEquals(0, row.get("donePct"));
    }

    @Test
    void draftsAreNotCounted() {
        JsonArray tasks = array(task("d", "u5", "vhxh", "draft", "2026-11-01T17:00", ""));
        assertTrue(Reports.rows(tasks, Map.of(), NOW).isEmpty());
        assertTrue(Reports.departments(tasks, new JsonArray(), new JsonArray(), NOW).isEmpty());
    }

    // ---- Tổng hợp theo cán bộ và phòng ban ----

    @Test
    void rowsAndDepartmentsAggregateTheSameTasks() {
        JsonArray tasks = array(
            task("t1", "u5", "vhxh", "done", "2026-11-20T17:00", "2026-11-19T10:00", "approved"),
            task("t2", "u5", "vhxh", "done", "2026-11-20T17:00", "2026-11-21T10:00", "returned", "approved"),
            task("t3", "u6", "vhxh", "doing", "2026-11-30T17:00", ""),
            // Việc cũ không ghi phòng: lấy theo phòng của người phụ trách u8.
            task("t4", "u8", null, "done", "2026-11-20T17:00", "2026-11-20T08:00", "approved"));
        JsonArray depts = array(J.obj("id", "vhxh", "name", "Phòng Văn hóa – Xã hội"), J.obj("id", "kt", "name", "Phòng Kinh tế"));
        JsonArray users = array(J.obj("id", "u5", "dept", "vhxh"), J.obj("id", "u6", "dept", "vhxh"), J.obj("id", "u8", "dept", "kt"));

        List<Map<String, Object>> people = Reports.rows(tasks, Map.of("u5", "Đức", "u6", "Hà", "u8", "Tâm"), NOW);
        Map<String, Object> duc = people.stream().filter(r -> r.get("id").equals("u5")).findFirst().orElseThrow();
        assertEquals(2, duc.get("approved"));
        assertEquals(1, duc.get("onTime"));
        assertEquals(1, duc.get("late"));
        assertEquals(1, duc.get("returned"));
        assertEquals(3, duc.get("submitted"));

        List<Map<String, Object>> departments = Reports.departments(tasks, depts, users, NOW);
        assertEquals(2, departments.size());
        // Phòng Kinh tế: 1 việc, đúng hạn, không bị trả -> 100, xếp đầu.
        assertEquals("Phòng Kinh tế", departments.get(0).get("person"));
        assertEquals(100, departments.get(0).get("score"));
        Map<String, Object> vhxh = departments.get(1);
        assertEquals("Phòng Văn hóa – Xã hội", vhxh.get("person"));
        assertEquals(3, vhxh.get("total"));
        assertEquals(1, vhxh.get("open"));
        // Điểm phòng tính trên tổng số liệu của phòng: đúng hạn 1/2, hoàn thành 2/3, chất lượng 1 - 1/3.
        // 50*0,5 + 30*0,6667 + 20*0,6667 = 25 + 20 + 13,33 = 58,33 -> 58.
        assertEquals(58, vhxh.get("score"));
        assertEquals(Reports.score(3, 2, 1, 1, 3, 1), vhxh.get("score"));

        // Tổng theo cán bộ và tổng theo phòng phải khớp nhau.
        int byPeople = people.stream().mapToInt(r -> (Integer) r.get("total")).sum();
        int byDept = departments.stream().mapToInt(r -> (Integer) r.get("total")).sum();
        assertEquals(byPeople, byDept);
    }

    @Test
    void unknownDepartmentIsGroupedUnderAClearLabel() {
        JsonArray tasks = array(task("t1", "u99", null, "todo", "2026-12-01T17:00", ""));
        List<Map<String, Object>> departments = Reports.departments(tasks, new JsonArray(), new JsonArray(), NOW);
        assertEquals("Chưa xác định phòng ban", departments.get(0).get("person"));
    }

    // ---- CSV: BOM ----

    @Test
    void csvFileStartsWithUtf8BomAndUsesCrlf() {
        byte[] bytes = Reports.csvBytes(List.of(), List.of(), Reports.total(List.of()));
        assertArrayEquals(new byte[] {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF}, Arrays.copyOf(bytes, 3));
        String text = new String(bytes, StandardCharsets.UTF_8);
        assertEquals('﻿', text.charAt(0));
        // Chỉ có đúng một BOM, ngay sau là dòng tiêu đề tiếng Việt còn nguyên dấu.
        assertTrue(text.substring(1).startsWith("Nhóm,Tên,Được giao,"));
        assertEquals(-1, text.indexOf('﻿', 1));
        assertTrue(text.endsWith("\r\n"));
        // Chuỗi csv() (không BOM) dùng để hiển thị/kiểm tra; BOM chỉ thêm khi ghi tệp.
        assertEquals(text.substring(1), Reports.csv(List.of(), List.of(), Reports.total(List.of())));
    }

    // ---- CSV: dấu phẩy và ngoặc kép ----

    @Test
    void cellEscapesCommasQuotesAndFormulas() {
        assertEquals("\"Nguyễn Văn A\"", Reports.cell("Nguyễn Văn A"));
        assertEquals("\"Phòng Kinh tế, Hạ tầng\"", Reports.cell("Phòng Kinh tế, Hạ tầng"));
        assertEquals("\"Tổ \"\"Một cửa\"\"\"", Reports.cell("Tổ \"Một cửa\""));
        assertEquals("\"dòng 1\ndòng 2\"", Reports.cell("dòng 1\ndòng 2"));
        assertEquals("\"\"", Reports.cell(null));
        // Chống chèn công thức Excel (CSV injection).
        assertEquals("\"'=1+1\"", Reports.cell("=1+1"));
        assertEquals("\"'@SUM(A1)\"", Reports.cell("@SUM(A1)"));
    }

    @Test
    void namesWithCommasAndQuotesDoNotBreakColumns() {
        JsonArray tasks = array(
            task("t1", "u5", "x", "done", "2026-11-20T17:00", "2026-11-19T10:00", "approved"),
            task("t2", "u6", "x", "todo", "2026-12-20T17:00", ""));
        Map<String, String> people = Map.of("u5", "Lê Văn \"Tí\", tổ trưởng", "u6", "Hà, Thị B");
        JsonArray depts = array(J.obj("id", "x", "name", "Phòng \"Kinh tế, Hạ tầng\""));
        JsonArray users = new JsonArray();
        List<Map<String, Object>> rows = Reports.rows(tasks, people, NOW);
        List<Map<String, Object>> departments = Reports.departments(tasks, depts, users, NOW);
        String csv = Reports.csv(rows, departments, Reports.total(rows));

        String[] lines = csv.split("\r\n");
        assertEquals(1 + 2 + 1 + 1, lines.length);   // tiêu đề + 2 cán bộ + 1 phòng + tổng
        int columns = parseLine(lines[0]).size();
        assertEquals(12, columns);
        for (String line : lines) assertEquals(columns, parseLine(line).size(), "Vỡ cột ở dòng: " + line);

        List<String> first = parseLine(lines[1]);
        assertEquals("Cán bộ", first.get(0));
        assertEquals("Lê Văn \"Tí\", tổ trưởng", first.get(1));
        assertEquals("100", first.get(10));
        assertEquals("Hà, Thị B", parseLine(lines[2]).get(1));
        List<String> dept = parseLine(lines[3]);
        assertEquals("Phòng ban", dept.get(0));
        assertEquals("Phòng \"Kinh tế, Hạ tầng\"", dept.get(1));
        List<String> total = parseLine(lines[4]);
        assertEquals("Tổng", total.get(0));
        assertEquals("Toàn bộ phạm vi", total.get(1));
        assertEquals("2", total.get(2));
    }
}
