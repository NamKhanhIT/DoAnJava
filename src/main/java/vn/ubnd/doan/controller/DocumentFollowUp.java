package vn.ubnd.doan.controller;

import com.google.gson.JsonObject;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import vn.ubnd.doan.model.TaskBoard;
import vn.ubnd.doan.model.Views;
import vn.ubnd.doan.service.J;

/** Tổng hợp từ dữ liệu đã phân quyền, không thay đổi trạng thái của văn bản. */
public record DocumentFollowUp(List<Map<String, Object>> tasks, List<Map<String, Object>> events,
        int done, int late, int pending, String deadline, String tone, String hint,
        String nextId, String nextTitle, String brief) {
    static DocumentFollowUp build(JsonObject doc, List<JsonObject> visibleTasks, List<JsonObject> visibleEvents,
            String uid, LocalDateTime now, boolean canAssign) {
        var tasks = visibleTasks.stream()
            .filter(t -> J.contains(J.a(doc, "tasks"), J.s(t, "id")))
            .sorted(Comparator.comparingInt((JsonObject t) -> priority(t, uid, now))
                .thenComparing(t -> Views.parse(J.s(t, "due"), LocalTime.MAX), Comparator.nullsLast(Comparator.naturalOrder())))
            .toList();
        var events = visibleEvents.stream().filter(e -> J.contains(J.a(doc, "events"), J.s(e, "id")))
            .map(Views::map).toList();
        int done = (int) tasks.stream().filter(t -> "done".equals(J.s(t, "st"))).count();
        int late = (int) tasks.stream().filter(t -> TaskBoard.inScope(t, "late", uid, now)).count();
        int pending = (int) tasks.stream().filter(t -> TaskBoard.inScope(t, "review", uid, now)).count();
        LocalDateTime due = Views.parse(J.s(doc, "due"), LocalTime.MAX);
        String deadline = "Chưa có hạn xử lý";
        String tone = "normal";
        String date = "Chưa xác định";
        if (due != null) {
            date = due.format(DateTimeFormatter.ofPattern(J.s(doc, "due").length() == 10 ? "dd/MM/yyyy" : "dd/MM/yyyy HH:mm"));
            long days = ChronoUnit.DAYS.between(now.toLocalDate(), due.toLocalDate());
            if (due.isBefore(now)) {
                deadline = days == 0 ? "Đã qua giờ xử lý" : "Đã qua hạn " + -days + " ngày";
                tone = "late";
            } else {
                deadline = days == 0 ? "Đến hạn hôm nay" : days == 1 ? "Đến hạn ngày mai" : "Còn " + days + " ngày";
                if (!due.isAfter(now.plusHours(48))) tone = "soon";
            }
        }
        String hint;
        if (tasks.isEmpty()) {
            hint = canAssign ? "Kiểm tra nội dung và chọn người phụ trách nếu cần triển khai."
                : "Đọc yêu cầu và trao đổi với người phụ trách nếu cần làm rõ.";
        } else if (done == tasks.size()) {
            hint = "Các việc bạn thấy đều đã hoàn thành. Đối chiếu kết quả với yêu cầu của văn bản.";
        } else if (pending > 0) {
            hint = "Xem kết quả đang chờ bạn duyệt.";
        } else if (late > 0) {
            hint = "Kiểm tra nguyên nhân chậm tiến độ với người phụ trách.";
        } else {
            hint = "Theo dõi tiến độ công việc tiếp theo.";
        }
        var next = done < tasks.size() ? tasks.getFirst() : null;
        String title = next == null ? "" : J.s(next, "title");
        String brief = J.s(doc, "no") + " — " + J.s(doc, "title") + "\nHạn xử lý: " + date
            + "\nTrong phạm vi được xem: " + done + "/" + tasks.size() + " việc hoàn thành, "
            + late + " việc trễ hạn, " + events.size() + " lịch liên quan."
            + "\nĐề xuất: " + hint + (next == null ? "" : " " + title);
        return new DocumentFollowUp(tasks.stream().map(Views::map).toList(), events, done, late, pending,
            deadline, tone, hint, next == null ? "" : J.s(next, "id"), title, brief);
    }

    private static int priority(JsonObject task, String uid, LocalDateTime now) {
        if ("done".equals(J.s(task, "st"))) return 3;
        if (TaskBoard.inScope(task, "review", uid, now)) return 0;
        return TaskBoard.inScope(task, "late", uid, now) ? 1 : 2;
    }
}
