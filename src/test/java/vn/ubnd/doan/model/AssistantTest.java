package vn.ubnd.doan.model;

import static org.junit.jupiter.api.Assertions.*;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import vn.ubnd.doan.service.J;

/** Trợ lý hỏi nhanh: mỗi câu hỏi gợi ý trả đúng dữ liệu, ô hỏi tự do lọc theo nhóm. */
class AssistantTest {
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 15, 9, 0);   // thứ Ba

    private static List<?> items(Map<String, Object> answer) { return (List<?>) answer.get("items"); }
    private static Object field(Map<String, Object> answer, int i, String key) { return ((Map<?, ?>) items(answer).get(i)).get(key); }

    @Test void everySuggestedQuestionBelongsToOneCardAndGroup() {
        assertEquals(4, Assistant.CARDS.size());
        for (String key : Assistant.QUESTIONS.keySet()) assertTrue(Assistant.GROUPS.containsKey(Assistant.groupOf(key)), key);
        assertEquals("lich", Assistant.groupOf("tiep-dan"));
        assertEquals("", Assistant.group("khong-co"));
        assertEquals("can-bo", Assistant.group("can-bo"));
    }

    @Test void lateTasksSkipClosedAndDraftsAndAreSortedByDue() {
        var ws = J.obj("tasks", List.of(
            J.obj("id","b","title","B","st","doing","due","2026-12-10"),
            J.obj("id","a","title","A","st","todo","due","2026-12-01"),
            J.obj("id","x","title","X","st","done","due","2026-12-01"),
            J.obj("id","y","title","Y","st","draft","due","2026-12-01"),
            J.obj("id","z","title","Z","st","doing","due","2026-12-30")));
        var answer = Assistant.answer("tre-han", null, ws, "me", NOW);
        assertEquals(2, items(answer).size());
        assertEquals("A", field(answer, 0, "label"));
        assertEquals("viec", answer.get("group"));
    }

    @Test void approvalsIncludeTaskResultsAndOutgoingDocsForMe() {
        var ws = J.obj(
            "users", List.of(J.obj("id","u5","name","Đức")),
            "tasks", List.of(J.obj("id","t1","title","Kết quả","st","review","owner","u5","assigner","me","due","2026-12-20"),
                J.obj("id","t2","title","Không phải tôi","st","review","owner","u5","assigner","other")),
            "docs", List.of(J.obj("id","d1","dir","out","status","Chờ trình duyệt","approver","me","author","u5","type","Tờ trình","title","Xin kinh phí"),
                J.obj("id","d2","dir","out","status","Chờ trình duyệt","approver","other","title","Của người khác"),
                J.obj("id","d3","dir","out","status","Dự thảo","approver","me","title","Chưa trình")));
        var answer = Assistant.answer("cho-duyet", null, ws, "me", NOW);
        assertEquals(2, items(answer).size());
        assertEquals("Tờ trình · Xin kinh phí", field(answer, 1, "label"));
        // Người soạn văn bản đi lưu ở trường author.
        assertEquals("Tờ trình, soạn bởi Đức", field(answer, 1, "sub"));
    }

    @Test void citizenReceptionOnlyListsThisWeeksReceptionEvents() {
        var ws = J.obj("users", List.of(J.obj("id","u1","name","Nguyễn Văn Hòa")), "events", List.of(
            J.obj("id","e1","title","Tiếp công dân định kỳ","host","u1","start","2026-12-17T08:00","end","2026-12-17T11:00","place","Phòng tiếp dân","scope","shared","status","scheduled"),
            J.obj("id","e2","title","Họp giao ban","host","u1","start","2026-12-16T08:00","end","2026-12-16T09:00","place","Phòng họp","scope","shared","status","scheduled"),
            J.obj("id","e3","title","Tiếp dân tuần sau","host","u1","start","2026-12-22T08:00","end","2026-12-22T11:00","place","P","scope","shared","status","scheduled"),
            J.obj("id","e4","title","Tiếp dân bị hủy","host","u1","start","2026-12-18T08:00","end","2026-12-18T11:00","place","P","scope","shared","status","cancelled")));
        var reception = Assistant.answer("tiep-dan", null, ws, "me", NOW);
        assertEquals(1, items(reception).size());
        assertTrue(((String) field(reception, 0, "meta")).contains("Nguyễn Văn Hòa"));
        assertEquals(2, items(Assistant.answer("tuan-nay", null, ws, "me", NOW)).size());
    }

    @Test void staffWorkloadCountsOpenTasksPerOwner() {
        var ws = J.obj(
            "users", List.of(J.obj("id","u1","name","Hòa","title","Chủ tịch","status","active","role","ct"),
                J.obj("id","u5","name","Đức","title","Chuyên viên","status","active","role","cv"),
                J.obj("id","ad","name","Quản trị","status","active","role","admin")),
            "tasks", List.of(J.obj("owner","u5","st","doing","due","2026-12-01"), J.obj("owner","u5","st","todo","due","2026-12-30"),
                J.obj("owner","u1","st","doing","due","2026-12-30"), J.obj("owner","u1","st","done","due","2026-12-01"),
                J.obj("owner","ad","st","doing")));
        var workload = Assistant.answer("nhieu-viec", null, ws, "me", NOW);
        assertEquals(2, items(workload).size());
        assertEquals("Đức · Chuyên viên", field(workload, 0, "label"));
        assertEquals("2 việc đang mở, 1 việc trễ hạn", field(workload, 0, "meta"));
        var late = Assistant.answer("can-bo-tre", null, ws, "me", NOW);
        assertEquals(1, items(late).size());
        assertEquals("staff-late", field(late, 0, "kind"));
    }

    @Test void freeTextSearchRespectsGroupAndHidesOthersPersonalEvents() {
        var ws = J.obj(
            "tasks", List.of(J.obj("id","t","title","Chuẩn bị tiếp dân","st","doing")),
            "docs", List.of(J.obj("id","d","dir","out","no","01","title","Kế hoạch tiếp dân","issuer","{ORG}","status","Đã ban hành","to","Các thôn")),
            "users", List.of(J.obj("id","u3","name","Lê Quang Huy","title","Trưởng phòng","skills",List.of("tiếp dân"),"status","active")),
            "events", List.of(J.obj("id","e","title","Tiếp dân riêng","host","other","att",List.of("other"),"scope","personal","start","2026-12-16T08:00","end","2026-12-16T09:00")));
        assertEquals(3, items(Assistant.answer(null, "tiếp dân", ws, "me", NOW)).size());
        var onlyDocs = Assistant.answer(null, "TIẾP DÂN", "van-ban", ws, "me", NOW);
        assertEquals(1, items(onlyDocs).size());
        assertTrue(((String) onlyDocs.get("summary")).contains("nhóm văn bản"));
        assertEquals("Văn bản đi · Đã ban hành · Gửi: Các thôn", field(onlyDocs, 0, "meta"));
        assertEquals(1, items(Assistant.answer(null, "huy", "can-bo", ws, "me", NOW)).size());
        assertNull(Assistant.answer(null, " a ", ws, "me", NOW));
        assertNull(Assistant.answer("khong-co", "", ws, "me", NOW));
    }

    @Test void longAnswersAreCappedButReportTheTotal() {
        var docs = java.util.stream.IntStream.range(0, 25).mapToObj(i -> J.obj("dir","in","id","d"+i,"title","VB "+i)).toList();
        var answer = Assistant.answer("van-ban", null, J.obj("docs", docs), "me", NOW);
        assertEquals(20, items(answer).size());
        assertEquals(25, answer.get("total"));
    }

    @Test void ledgerFieldsSourcesStampAndRemindOnlyForTasksIAssigned() {
        var ws = J.obj(
            "users", List.of(J.obj("id","u5","name","Đức","title","Chuyên viên","status","active","role","cv")),
            "tasks", List.of(J.obj("id","a","title","A","st","doing","due","2026-12-11","owner","u5","assigner","me"),
                J.obj("id","b","title","B","st","doing","due","2026-12-12","owner","u5","assigner","other")));
        var answer = Assistant.answer("tre-han", null, ws, "me", NOW);
        assertEquals("Việc", field(answer, 0, "type"));
        assertEquals("late", field(answer, 0, "tone"));
        assertEquals("Quá hạn 3 ngày", field(answer, 0, "flag"));
        assertEquals("Đức, Chuyên viên", field(answer, 0, "sub"));
        assertNotNull(field(answer, 0, "remind"));
        assertNull(field(answer, 1, "remind"));
        assertEquals(1, ((List<?>) answer.get("sources")).size());
        assertEquals("ok", ((Map<?, ?>) answer.get("stamp")).get("kind"));
        assertNull(Assistant.answer(null, "không có gì", ws, "me", NOW).get("stamp"));
        assertEquals("2 quá hạn", Assistant.counts(ws, "me", NOW).get("tre-han"));
    }
}
