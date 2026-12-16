package vn.ubnd.doan.model;

import com.google.gson.JsonObject;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import vn.ubnd.doan.service.J;

/**
 * Dữ liệu cho trang Tổng quan: việc cần làm trước, việc chờ duyệt, lịch hôm nay và văn bản đến chưa đọc.
 * Đầu vào là workspace đã lọc theo quyền của người đăng nhập.
 */
public final class Dashboard {
    private Dashboard() {}

    public static Map<String, Object> build(JsonObject workspace, String uid, LocalDateTime now) {
        List<JsonObject> tasks = Views.rows(J.a(workspace, "tasks"));
        Map<String, Object> result = new LinkedHashMap<>();

        List<JsonObject> mine = tasks.stream()
            .filter(task -> TaskBoard.inScope(task, "mine", uid, now))
            .filter(task -> List.of("todo", "doing").contains(J.s(task, "st")))
            .sorted(Comparator.comparing(Dashboard::due))
            .toList();
        long late = mine.stream().filter(task -> TaskBoard.dueState(task, now).equals("late")).count();
        long soon = mine.stream().filter(task -> TaskBoard.dueState(task, now).equals("soon")).count();
        List<Map<String, Object>> review = tasks.stream()
            .filter(task -> TaskBoard.inScope(task, "review", uid, now))
            .sorted(Comparator.comparing(Dashboard::due))
            .map(task -> TaskBoard.decorate(task, now)).toList();
        List<Map<String, Object>> submitted = tasks.stream()
            .filter(task -> J.s(task, "owner").equals(uid) && J.s(task, "st").equals("review"))
            .map(task -> TaskBoard.decorate(task, now)).toList();
        List<Map<String, Object>> returned = tasks.stream()
            .filter(task -> J.s(task, "owner").equals(uid) && J.o(task, "returned").size() > 0
                && List.of("todo", "doing").contains(J.s(task, "st")))
            .map(task -> TaskBoard.decorate(task, now)).toList();

        var assigned = tasks.stream()
            .filter(t -> TaskBoard.inScope(t, "assigned", uid, now))
            .filter(t -> List.of("todo", "doing", "review").contains(J.s(t, "st")))
            .sorted(Comparator.comparing(Dashboard::due)).toList();
        result.put("assignedCount", assigned.size());
        result.put("assigned", assigned.stream().limit(8).map(t -> TaskBoard.decorate(t, now)).toList());
        var counts = tasks.stream().collect(java.util.stream.Collectors.groupingBy(
            t -> J.s(t, "st"), java.util.stream.Collectors.counting()));
        result.put("statusCounts", counts);
        result.put("greeting", greeting(now));
        result.put("myOpen", mine.stream().limit(6).map(task -> TaskBoard.decorate(task, now)).toList());
        result.put("myOpenCount", mine.size());
        result.put("lateCount", late);
        result.put("soonCount", soon);
        result.put("focus", mine.isEmpty() ? null : TaskBoard.decorate(mine.get(0), now));
        result.put("review", review);
        result.put("submitted", submitted);
        result.put("returned", returned);
        // Lịch đã hủy hoặc mình đã từ chối không còn tính là lịch hôm nay.
        result.put("today", Agenda.on(Views.rows(J.a(workspace, "events")), now.toLocalDate(), uid).stream()
            .filter(ev -> !"cancelled".equals(ev.get("status")) && !"declined".equals(ev.get("mine")))
            .toList());
        var unread = Views.rows(J.a(workspace, "docs")).stream()
            .filter(doc -> J.s(doc, "dir").equals("in") && !J.contains(J.a(doc, "seenBy"), uid))
            .sorted(Comparator.comparing((JsonObject doc) -> J.s(doc, "received")).reversed())
            .toList();
        result.put("unreadCount", unread.size());
        result.put("unreadDocs", unread.stream().limit(3).map(Views::map).toList());
        result.put("summary", summary(mine.size(), late, soon, review.size()));
        return result;
    }

    static String greeting(LocalDateTime now) {
        int hour = now.getHour();
        if (hour < 11) return "Chào buổi sáng";
        if (hour < 14) return "Chào buổi trưa";
        if (hour < 18) return "Chào buổi chiều";
        return "Chào buổi tối";
    }

    static String summary(long open, long late, long soon, long review) {
        if (open == 0 && review == 0) return "Bạn không còn việc mở nào. Có thể xem văn bản mới hoặc lịch công tác.";
        if (open == 0) return "Bạn có " + review + " kết quả chờ duyệt.";
        StringBuilder text = new StringBuilder("Bạn có ").append(open).append(" việc đang mở");
        if (late > 0) text.append(", ").append(late).append(" việc đã trễ hạn");
        if (soon > 0) text.append(", ").append(soon).append(" việc đến hạn trong 48 giờ");
        if (review > 0) text.append(" và ").append(review).append(" kết quả chờ bạn duyệt");
        return text.append('.').toString();
    }

    private static LocalDateTime due(JsonObject task) {
        LocalDateTime due = Views.parse(J.s(task, "due"), LocalTime.MAX);
        return due == null ? LocalDateTime.MAX : due;
    }
}
