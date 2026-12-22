package vn.ubnd.doan.controller;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonArray;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import vn.ubnd.doan.service.J;

/** Dữ liệu trang giao việc: hạn gợi ý và khối lượng việc của từng cán bộ. */
class TaskFormTest {
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 22, 12, 0);   // thứ Ba

    private static List<Object> values(List<Map<String, Object>> rows, String key) {
        return rows.stream().map(row -> row.get(key)).toList();
    }

    @Test void suggestsDueDatesAtFivePm() {
        var choices = TaskServlet.dueChoices(NOW, "2027-01-03", Set.of());
        assertEquals(List.of("Hôm nay", "Ngày mai", "3 ngày làm việc", "5 ngày làm việc", "Theo văn bản, 03/01"), values(choices, "label"));
        assertEquals(List.of("2026-12-22T17:00", "2026-12-23T17:00", "2026-12-25T17:00", "2026-12-29T17:00", "2027-01-03T17:00"),
            values(choices, "value"));
        // 03/01/2027 là Chủ nhật.
        assertEquals(List.of(false, false, false, false, true), values(choices, "off"));
    }

    @Test void skipsHolidaysAndPastDueDates() {
        var choices = TaskServlet.dueChoices(NOW.withHour(18), "2026-12-20", Set.of(LocalDate.of(2026, 12, 24)));
        // Sau 17 giờ thì "Hôm nay" đã qua; hạn của văn bản cũng đã qua.
        assertEquals(List.of("Ngày mai", "3 ngày làm việc", "5 ngày làm việc"), values(choices, "label"));
        assertEquals("2026-12-28T17:00", choices.get(1).get("value"));
        assertEquals(4, TaskServlet.dueChoices(NOW, "", Set.of()).size());
    }

    @Test void staffLoadListsActivePeopleOfAssignableDepartments() {
        var load = TaskServlet.staffLoad(List.of(J.obj("id", "vhxh", "name", "Văn hóa", "head", "u3")),
            List.of(J.obj("id", "u5", "dept", "vhxh", "name", "Đức", "title", "Chuyên viên", "status", "active"),
                J.obj("id", "u3", "dept", "vhxh", "name", "Huy", "title", "Trưởng phòng", "status", "active"),
                J.obj("id", "u6", "dept", "vhxh", "name", "Ngọc Anh", "status", "suspended"),
                J.obj("id", "u8", "dept", "kt", "name", "Khang", "status", "active")),
            List.of(J.obj("owner", "u5", "st", "doing", "due", "2026-12-21T17:00"), J.obj("owner", "u5", "st", "review", "due", "2026-12-30T17:00"),
                J.obj("owner", "u5", "st", "done"), J.obj("owner", "u5", "st", "draft")), NOW);
        assertEquals(1, load.size());
        assertEquals("vhxh", load.getFirst().get("id"));
        assertEquals(List.of(
            Map.of("id", "u3", "name", "Huy", "title", "Trưởng phòng", "dept", "vhxh", "open", 0, "late", 0),
            Map.of("id", "u5", "name", "Đức", "title", "Chuyên viên", "dept", "vhxh", "open", 2, "late", 1)), load.getFirst().get("members"));
    }

    @Test void approvalPageOpensTheRequestedTaskOrTheFirst() {
        List<Map<String, Object>> rows = List.of(Map.of("id", "a"), Map.of("id", "b"));
        assertEquals("b", TaskServlet.selected(rows, "b").get("id"));
        assertEquals("a", TaskServlet.selected(rows, "").get("id"));
        assertEquals("a", TaskServlet.selected(rows, "da-duyet").get("id"));   // vừa duyệt xong thì sang việc kế tiếp
        assertNull(TaskServlet.selected(List.of(), "a"));
    }

    @Test void showsSourceMeetingOnlyWhenItIsInTheViewersWorkspace() {
        var events = new JsonArray();
        events.add(J.obj("id", "e16", "title", "Họp giao ban"));
        var workspace = J.obj("events", events);   // workspace đã bỏ các lịch người xem không được phép xem
        assertEquals("Họp giao ban", TaskServlet.source(workspace, "events", "e16").get("title"));
        assertNull(TaskServlet.source(workspace, "events", "e8"));
        assertNull(TaskServlet.source(workspace, "events", ""));
    }
}
