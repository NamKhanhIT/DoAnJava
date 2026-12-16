package vn.ubnd.doan.controller;

import static org.junit.jupiter.api.Assertions.*;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import vn.ubnd.doan.service.J;

class DocumentFollowUpTest {
    private final LocalDateTime now = LocalDateTime.of(2026, 12, 15, 12, 0);

    @Test void restrictsSummaryAndPrioritizesMyReview() {
        var doc = J.obj("tasks", List.of("1","2","3","hidden"), "events", List.of("e","private"), "due","2026-12-15");
        var result = DocumentFollowUp.build(doc, List.of(
            J.obj("id","1","st","doing","due","2026-12-10"),
            J.obj("id","2","st","review","owner","other","approver","me"),
            J.obj("id","3","st","done","due","2026-12-01"),
            J.obj("id","4","title","Unrelated")), List.of(J.obj("id","e")), "me", now, true);
        assertEquals(3, result.tasks().size());
        assertEquals(1, result.events().size());
        assertEquals(1, result.done());
        assertEquals(1, result.late());
        assertEquals(1, result.pending());
        assertEquals("2", result.nextId());
        assertEquals("Đến hạn hôm nay", result.deadline());
        assertFalse(result.brief().contains("Unrelated"));
    }

    @Test void emptyAndCompletedHaveNoNextTask() {
        var empty = DocumentFollowUp.build(J.obj("due","2026-12-27"), List.of(), List.of(), "me", now, false);
        assertEquals("Còn 12 ngày", empty.deadline());
        assertTrue(empty.nextId().isEmpty());
        var done = DocumentFollowUp.build(J.obj("tasks",List.of("a")), List.of(J.obj("id","a","st","done")),
            List.of(), "me", now, true);
        assertTrue(done.nextId().isEmpty());
        assertEquals(1, done.done());
        assertEquals("Chưa có hạn xử lý", done.deadline());
    }
}
