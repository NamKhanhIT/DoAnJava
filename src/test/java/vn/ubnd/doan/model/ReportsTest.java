package vn.ubnd.doan.model;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.junit.jupiter.api.Test;
import vn.ubnd.doan.service.J;

/** Báo cáo KPI: công thức 50/30/20, xếp loại theo NĐ 335/2025, không chia cho 0, tổng hợp phòng ban, tệp Excel đúng cấu trúc. */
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
        assertEquals("Hoàn thành tốt nhiệm vụ", Reports.rating(77));
    }

    @Test
    @SuppressWarnings("unchecked")
    void eachTaskShowsHowItWasCountedAndTheListMatchesTheTotals() {
        // Duyệt trước hạn: đúng hạn. Duyệt sau hạn 2 ngày: trễ. Đang làm quá hạn 5 ngày. Chờ duyệt chưa trễ: chưa tính.
        JsonArray tasks = array(
            task("t1", "u5", null, "done", "2026-11-10T17:00", "2026-11-09T08:00", "approved"),
            task("t2", "u5", null, "done", "2026-11-10T17:00", "2026-11-12T17:00", "returned", "approved"),
            task("t3", "u5", null, "doing", "2026-11-20T09:00", ""),
            task("t4", "u5", null, "review", "2026-11-30T17:00", "", "approved"));
        Map<String, Object> row = Reports.rows(tasks, Map.of("u5", "Đức"), NOW).get(0);
        List<Map<String, Object>> list = (List<Map<String, Object>>) row.get("tasks");
        assertEquals(4, list.size());
        Map<String, Map<String, Object>> byId = new java.util.HashMap<>();
        list.forEach(item -> byId.put((String) item.get("id"), item));
        assertEquals("Đúng hạn", byId.get("t1").get("timingLabel"));
        assertEquals("Duyệt", byId.get("t1").get("mark"));
        assertEquals("Trễ 2 ngày", byId.get("t2").get("timingLabel"));
        assertEquals(1, byId.get("t2").get("returned"));
        assertEquals("Đang quá hạn 5 ngày", byId.get("t3").get("timingLabel"));
        assertEquals("Hiện tại", byId.get("t3").get("mark"));
        assertEquals("wait", byId.get("t4").get("timing"));
        assertEquals("Nộp", byId.get("t4").get("mark"));
        // Bảng chi tiết khớp số đếm: 1 đúng hạn, 2 trễ, 2 đã duyệt.
        assertEquals(1, row.get("onTime"));
        assertEquals(2, row.get("late"));
        assertEquals(list.stream().filter(item -> (Boolean) item.get("done")).count(), (long) (Integer) row.get("approved"));
    }

    @Test
    void ratingThresholdsFollowDecree335() {
        // Nghị định 335/2025/NĐ-CP: từ 90 xuất sắc, từ 70 tốt, từ 50 hoàn thành, dưới 50 không hoàn thành.
        assertEquals("Hoàn thành xuất sắc nhiệm vụ", Reports.rating(90));
        assertEquals("Hoàn thành tốt nhiệm vụ", Reports.rating(89));
        assertEquals("Hoàn thành tốt nhiệm vụ", Reports.rating(70));
        assertEquals("Hoàn thành nhiệm vụ", Reports.rating(69));
        assertEquals("Hoàn thành nhiệm vụ", Reports.rating(50));
        assertEquals("Không hoàn thành nhiệm vụ", Reports.rating(49));
        assertEquals("b", Reports.grade(70));
    }

    @Test
    void gradeDistributionCountsPeopleAndFlagsTheExcellentQuota() {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (String grade : List.of("a", "a", "b", "b", "b", "b", "b", "c", "")) rows.add(Map.of("grade", grade));
        Map<String, Object> result = Reports.grades(rows);
        List<?> levels = (List<?>) result.get("levels");
        assertEquals(List.of(2, 5, 1, 0), levels.stream().map(level -> ((Map<?, ?>) level).get("count")).toList());
        // 5 người tốt -> tối đa 1 người xuất sắc (20%); đang có 2 nên vượt hạn mức.
        assertEquals(1, result.get("excellentCap"));
        assertEquals(true, result.get("overCap"));
        assertEquals(false, Reports.grades(rows.subList(1, rows.size())).get("overCap"));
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
        // Chưa có việc chốt hạn: không được xếp "Hoàn thành tốt" khi chưa xong việc nào.
        assertEquals(0, row.get("score"));
        assertEquals("", row.get("grade"));
        assertEquals("Chưa có dữ liệu", row.get("rating"));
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

    // ---- Xuất Excel (.xlsx) ----

    /** Đọc một tệp bên trong tệp .xlsx (tệp zip). */
    private static String entry(byte[] xlsx, String name) throws IOException {
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(xlsx), StandardCharsets.UTF_8)) {
            for (ZipEntry e = zip.getNextEntry(); e != null; e = zip.getNextEntry()) {
                if (e.getName().equals(name)) return new String(zip.readAllBytes(), StandardCharsets.UTF_8);
            }
        }
        return null;
    }

    @Test
    void excelFileIsAZipWithTwoSheetsAndVietnameseHeaders() throws IOException {
        byte[] bytes = Reports.xlsx(List.of(), List.of(), Reports.total(List.of()));
        assertEquals("PK", new String(bytes, 0, 2, StandardCharsets.US_ASCII));   // tệp zip
        for (String name : List.of("[Content_Types].xml", "_rels/.rels", "xl/workbook.xml", "xl/_rels/workbook.xml.rels", "xl/styles.xml")) {
            assertNotNull(entry(bytes, name), "Thiếu " + name);
        }
        String workbook = entry(bytes, "xl/workbook.xml");
        assertTrue(workbook.contains("name=\"Cán bộ\"") && workbook.contains("name=\"Phòng ban\""));
        String sheet = entry(bytes, "xl/worksheets/sheet1.xml");
        assertTrue(sheet.contains("<t xml:space=\"preserve\">Điểm KPI</t>"));
        assertTrue(sheet.contains("<t xml:space=\"preserve\">Toàn bộ phạm vi</t>"));   // chỉ có tiêu đề và dòng tổng
    }

    @Test
    void xmlEscapesSpecialCharactersAndDropsControlCharacters() {
        assertEquals("Phòng &quot;Kinh tế &amp; Hạ tầng&quot; &lt;1&gt;", Reports.xml("Phòng \"Kinh tế & Hạ tầng\" <1>"));
        assertEquals("ab", Reports.xml("a\u0001b"));
        assertEquals("", Reports.xml(null));
    }

    @Test
    void excelRowsKeepNamesNumbersAndTotalsInTheRightCells() throws IOException {
        JsonArray tasks = array(
            task("t1", "u5", "x", "done", "2026-11-20T17:00", "2026-11-19T10:00", "approved"),
            task("t2", "u6", "x", "todo", "2026-12-20T17:00", ""));
        Map<String, String> people = Map.of("u5", "Lê Văn \"Tí\", tổ trưởng", "u6", "=Hà <B>");
        JsonArray depts = array(J.obj("id", "x", "name", "Phòng Kinh tế & Hạ tầng"));
        List<Map<String, Object>> rows = Reports.rows(tasks, people, NOW);
        List<Map<String, Object>> departments = Reports.departments(tasks, depts, new JsonArray(), NOW);
        byte[] bytes = Reports.xlsx(rows, departments, Reports.total(rows));

        String staff = entry(bytes, "xl/worksheets/sheet1.xml");
        assertTrue(staff.contains("<c r=\"A2\" t=\"inlineStr\"><is><t xml:space=\"preserve\">Lê Văn &quot;Tí&quot;, tổ trưởng</t></is></c><c r=\"B2\"><v>100</v></c>"));
        // Chữ bắt đầu bằng "=" vẫn là chuỗi (inlineStr), Excel không chạy như công thức.
        assertTrue(staff.contains("<c r=\"A3\" t=\"inlineStr\"><is><t xml:space=\"preserve\">=Hà &lt;B&gt;</t></is></c>"));
        assertTrue(staff.contains("<row r=\"4\"><c r=\"A4\" s=\"2\" t=\"inlineStr\"><is><t xml:space=\"preserve\">Toàn bộ phạm vi</t>"));
        String dept = entry(bytes, "xl/worksheets/sheet2.xml");
        assertTrue(dept.contains("Phòng Kinh tế &amp; Hạ tầng"));
        assertTrue(dept.contains("<c r=\"D2\"><v>2</v></c>"));   // 2 cán bộ trong phòng
    }
}
