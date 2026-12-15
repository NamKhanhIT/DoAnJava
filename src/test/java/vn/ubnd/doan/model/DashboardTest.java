package vn.ubnd.doan.model;

import static org.junit.jupiter.api.Assertions.*;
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
        var board = Dashboard.build(J.obj("tasks", tasks), "me", NOW);
        assertEquals(2, board.get("assignedCount"));
        var assigned = (List<?>) board.get("assigned");
        assertEquals("first", ((Map<?, ?>) assigned.getFirst()).get("id"));
        assertEquals(1L, ((Map<?, ?>) board.get("statusCounts")).get("done"));
        assertEquals("Bạn có 1 kết quả chờ duyệt.", board.get("summary"));
    }

    @Test void unreadTotalIsIndependentOfPreviewLimit() {
        var docs = java.util.stream.IntStream.range(0, 8).mapToObj(i -> J.obj("dir","in","id","d"+i)).toList();
        var board = Dashboard.build(J.obj("docs", docs), "me", NOW);
        assertEquals(8, board.get("unreadCount"));
        assertEquals(3, ((List<?>) board.get("unreadDocs")).size());
        assertEquals(0, board.get("assignedCount"));
    }
}
