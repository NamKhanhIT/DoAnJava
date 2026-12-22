package vn.ubnd.doan.model;

import com.google.gson.JsonObject;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import vn.ubnd.doan.service.J;

/**
 * Dữ liệu cho trang Tổng quan và trang Việc cần xử lý.
 * Đầu vào là workspace đã lọc theo quyền của người đăng nhập.
 *
 * <p>Người có quyền giao việc theo dõi mọi việc mình được xem; người khác chỉ thấy số liệu việc của mình.
 */
public final class Dashboard {
    private static final List<String> OPEN = List.of("todo", "doing", "review");
    private static final int MAX_DUE_COLUMNS = 9;

    /** Ba bảng của trang Việc cần xử lý. Mỗi việc chỉ nằm ở một bảng. */
    private record ToDo(List<JsonObject> review, List<JsonObject> late, List<JsonObject> docs) {
        long count() { return review.size() + late.size() + docs.size(); }
    }

    private Dashboard() {}

    /** Tổng số dòng trên trang Việc cần xử lý; menu dùng hàm này nên luôn khớp với trang. */
    public static long canXuLy(JsonObject workspace, String uid, boolean canAssign, LocalDateTime now) {
        return toDo(workspace, uid, canAssign, now).count();
    }

    private static ToDo toDo(JsonObject workspace, String uid, boolean canAssign, LocalDateTime now) {
        List<JsonObject> review = Views.rows(J.a(workspace, "tasks")).stream()
            .filter(task -> TaskBoard.inScope(task, "review", uid, now))
            .sorted(Comparator.comparing(Dashboard::due)).toList();
        // Việc trễ đang chờ mình duyệt đã có ở bảng trên nên bỏ ra.
        List<JsonObject> late = scoped(workspace, uid, canAssign, now).stream()
            .filter(task -> isLate(task, now) && !TaskBoard.inScope(task, "review", uid, now))
            .sorted(Comparator.comparing(Dashboard::due)).toList();
        List<JsonObject> docs = !canAssign ? List.of() : Views.rows(J.a(workspace, "docs")).stream()
            .filter(doc -> J.s(doc, "dir").equals("in") && J.s(doc, "status").equals("Chờ xử lý") && J.a(doc, "tasks").isEmpty())
            .sorted(Comparator.comparing(Dashboard::due)).toList();
        return new ToDo(review, late, docs);
    }

    /** Việc đã giao mà người này theo dõi, không gồm bản nháp. */
    private static List<JsonObject> scoped(JsonObject workspace, String uid, boolean canAssign, LocalDateTime now) {
        return Views.rows(J.a(workspace, "tasks")).stream()
            .filter(task -> !J.s(task, "st").equals("draft"))
            .filter(task -> canAssign || TaskBoard.inScope(task, "mine", uid, now)).toList();
    }

    private static boolean isLate(JsonObject task, LocalDateTime now) {
        return TaskBoard.dueState(task, now).equals("late");
    }

    public static Map<String, Object> build(JsonObject workspace, String uid, boolean canAssign, LocalDateTime now) {
        List<JsonObject> tasks = Views.rows(J.a(workspace, "tasks"));
        Map<String, Object> result = new LinkedHashMap<>();

        List<JsonObject> mine = tasks.stream()
            .filter(task -> TaskBoard.inScope(task, "mine", uid, now))
            .filter(task -> List.of("todo", "doing").contains(J.s(task, "st")))
            .sorted(Comparator.comparing(Dashboard::due))
            .toList();
        long late = mine.stream().filter(task -> TaskBoard.dueState(task, now).equals("late")).count();
        long soon = mine.stream().filter(task -> TaskBoard.dueState(task, now).equals("soon")).count();
        ToDo toDo = toDo(workspace, uid, canAssign, now);
        List<Map<String, Object>> review = toDo.review().stream().map(task -> withDueText(task, now)).toList();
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
        List<JsonObject> scoped = scoped(workspace, uid, canAssign, now);
        List<JsonObject> open = scoped.stream().filter(task -> OPEN.contains(J.s(task, "st"))).toList();
        result.put("todayLabel", todayLabel(now.toLocalDate()));
        result.put("scope", canAssign ? "all" : "mine");
        result.put("openTotal", open.size());
        result.put("lateTotal", (int) open.stream().filter(task -> isLate(task, now)).count());
        result.put("reviewTotal", review.size());
        result.put("todoCount", toDo.count());
        result.put("lateTasks", toDo.late().stream().map(task -> withDueText(task, now)).toList());
        result.put("unassignedDocs", toDo.docs().stream().map(Views::map).toList());
        dueColumns(result, open, now);
        result.put("status", Charts.donut(scoped));
        result.put("weekly", Charts.weekly(scoped, now.toLocalDate()));
        result.put("recentSubs", recentSubmissions(tasks, uid, canAssign, now));
        result.put("agenda", agenda(Views.rows(J.a(workspace, "events")), uid, now));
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

    /** "Thứ Ba, ngày 22 tháng 12 năm 2026". */
    static String todayLabel(LocalDate day) {
        return Agenda.WEEKDAYS[day.getDayOfWeek().getValue() - 1] + ", ngày " + day.getDayOfMonth()
            + " tháng " + day.getMonthValue() + " năm " + day.getYear();
    }

    /** Mốc giờ dễ đọc: "17:00 hôm nay", "11:00 ngày mai", "16:20 hôm qua" hoặc "17:00, 24/12". */
    static String when(LocalDateTime time, LocalDateTime now) {
        if (time == null) return "Chưa có hạn";
        String clock = Views.hm(time);
        long days = time.toLocalDate().toEpochDay() - now.toLocalDate().toEpochDay();
        if (days == 0) return clock + " hôm nay";
        if (days == 1) return clock + " ngày mai";
        if (days == -1) return clock + " hôm qua";
        return clock + ", " + DateTimeFormatter.ofPattern(time.getYear() == now.getYear() ? "dd/MM" : "dd/MM/yyyy").format(time);
    }

    private static Map<String, Object> withDueText(JsonObject task, LocalDateTime now) {
        Map<String, Object> row = TaskBoard.decorate(task, now);
        row.put("dueText", when(Views.parse(J.s(task, "due"), LocalTime.of(17, 0)), now));
        return row;
    }

    /**
     * Hạn của việc đang mở: cột đã trễ, cột hôm nay, rồi từng ngày có việc. Mỗi việc là một ô vuông.
     * Quá {@value #MAX_DUE_COLUMNS} cột thì phần còn lại ghi thành câu trong {@code dueNote}.
     */
    private static void dueColumns(Map<String, Object> result, List<JsonObject> open, LocalDateTime now) {
        LocalDate today = now.toLocalDate();
        // Khóa là ngày đến hạn; việc trễ gom vào hôm qua để đứng đầu.
        TreeMap<LocalDate, List<Map<String, Object>>> days = new TreeMap<>();
        int undated = 0;
        for (JsonObject task : open) {
            LocalDate day = isLate(task, now) ? today.minusDays(1) : Views.day(J.s(task, "due"));
            if (day == null) undated++;
            else days.computeIfAbsent(day, key -> new ArrayList<>()).add(TaskBoard.decorate(task, now));
        }
        List<Map<String, Object>> columns = new ArrayList<>();
        LocalDate firstRest = null;
        LocalDate lastRest = null;
        int rest = 0;
        for (var entry : days.entrySet()) {
            LocalDate day = entry.getKey();
            if (columns.size() == MAX_DUE_COLUMNS) {
                if (firstRest == null) firstRest = day;
                lastRest = day;
                rest += entry.getValue().size();
                continue;
            }
            int weekday = day.getDayOfWeek().getValue() - 1;
            boolean late = day.isBefore(today);
            String near = late ? "Đã trễ" : day.equals(today) ? "Hôm nay" : "";
            Map<String, Object> column = new LinkedHashMap<>();
            column.put("key", late ? "late" : day.equals(today) ? "today" : "day");
            column.put("label", near.isEmpty() ? Agenda.SHORT[weekday] : near);
            column.put("longLabel", near.isEmpty() ? Agenda.WEEKDAYS[weekday] + " " + day.getDayOfMonth()
                + (day.getMonth() == today.getMonth() ? "" : "/" + day.getMonthValue()) : near);
            column.put("date", near.isEmpty() ? DateTimeFormatter.ofPattern("dd/MM").format(day) : "");
            column.put("count", entry.getValue().size());
            column.put("squares", Charts.squares(entry.getValue(), task -> "late".equals(task.get("dueState"))));
            columns.add(column);
        }
        String note = rest == 0 ? "" : "Còn " + rest + " việc đến hạn " + (firstRest.equals(lastRest) ? "" : "từ ") + Views.d(firstRest) + ".";
        if (undated > 0) note = (note + " " + undated + " việc chưa có hạn.").trim();
        result.put("dueDays", columns);
        result.put("dueNote", note);
    }

    /** Bốn kết quả vừa nộp gần nhất đang chờ duyệt. */
    private static List<Map<String, Object>> recentSubmissions(List<JsonObject> tasks, String uid, boolean canAssign, LocalDateTime now) {
        return tasks.stream()
            .filter(task -> J.s(task, "st").equals("review") && !J.a(task, "subs").isEmpty())
            .filter(task -> canAssign || TaskBoard.inScope(task, "mine", uid, now) || TaskBoard.inScope(task, "review", uid, now))
            .sorted(Comparator.comparing(Dashboard::submittedAt).reversed())
            .limit(4)
            .map(task -> {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("id", J.s(task, "id"));
                row.put("title", J.s(task, "title"));
                row.put("owner", J.s(task, "owner"));
                row.put("at", submittedAt(task));
                row.put("when", when(Views.parse(submittedAt(task), LocalTime.MIN), now));
                row.put("again", J.a(task, "subs").size() > 1);
                return row;
            }).toList();
    }

    private static String submittedAt(JsonObject task) {
        return J.s(Views.rows(J.a(task, "subs")).getLast(), "at");
    }

    /**
     * Lịch hôm nay trên lưới giờ. {@code row}, {@code span} tính theo ô 15 phút, hàng 1 là giờ đầu tiên trong
     * {@code hours}; {@code lane} là làn khi lịch chồng giờ (dùng chung lớp gs-, gl-, ln- với trang Lịch).
     */
    @SuppressWarnings("unchecked")
    private static Map<String, Object> agenda(List<JsonObject> all, String uid, LocalDateTime now) {
        List<JsonObject> events = all.stream().filter(event -> !J.s(event, "status").equals("cancelled")
            && !J.s(J.o(event, "resp"), uid).equals("declined")).toList();
        var filter = new Agenda.Filter("ngay", now.toLocalDate(), "toi", true, false, "");
        var grid = (Map<String, Object>) Agenda.view(events, List.of(), filter, uid, now).get("grid");
        var blocks = (List<Map<String, Object>>) ((List<Map<String, Object>>) grid.get("days")).getFirst().get("blocks");

        int from = 24;
        int to = 0;
        for (var block : blocks) {
            int first = (int) block.get("row") - 1;
            from = Math.min(from, first / 4);
            to = Math.max(to, (first + (int) block.get("span") + 3) / 4);
        }
        int nowSlot = now.getHour() * 4 + now.getMinute() / 15;
        List<Map<String, Object>> rows = new ArrayList<>();
        List<JsonObject> clashing = new ArrayList<>();
        for (var block : blocks) {
            int first = (int) block.get("row") - 1;
            boolean conflict = !block.get("clash").equals("");
            JsonObject event = events.stream().filter(e -> J.s(e, "id").equals(block.get("id"))).findFirst().orElseThrow();
            if (conflict) clashing.add(event);
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", block.get("id"));
            row.put("title", block.get("title"));
            row.put("place", block.get("place"));
            row.put("start", Views.hm(J.s(event, "start")));
            row.put("time", block.get("time"));
            row.put("row", first - from * 4 + 1);
            row.put("span", block.get("span"));
            row.put("lane", block.get("lane"));
            row.put("conflict", conflict);
            row.put("past", first + (int) block.get("span") <= nowSlot);
            rows.add(row);
        }
        List<Map<String, Object>> hours = new ArrayList<>();
        for (int hour = from; hour <= to; hour++) {
            hours.add(Map.of("label", String.format("%02d:00", hour), "row", (hour - from) * 4 + 1));
        }
        return Map.of("hours", hours, "events", rows, "clashes", clashes(clashing, now));
    }

    /** Từng cặp lịch trùng giờ chưa qua; {@code id} là lịch bắt đầu sau, để mở và đổi giờ. */
    private static List<Map<String, Object>> clashes(List<JsonObject> events, LocalDateTime now) {
        List<Map<String, Object>> result = new ArrayList<>();
        for (int i = 0; i < events.size(); i++) {
            for (int j = i + 1; j < events.size(); j++) {
                JsonObject a = events.get(i);
                JsonObject b = events.get(j);   // danh sách xếp theo giờ bắt đầu nên b bắt đầu sau a
                String end = J.s(a, "end").compareTo(J.s(b, "end")) < 0 ? J.s(a, "end") : J.s(b, "end");
                if (J.s(b, "start").compareTo(end) >= 0 || end.compareTo(now.toString()) <= 0) continue;
                result.add(Map.of("id", J.s(b, "id"),
                    "text", "Hai lịch trùng nhau từ " + Views.hm(J.s(b, "start")) + " đến " + Views.hm(end) + "."));
            }
        }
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
