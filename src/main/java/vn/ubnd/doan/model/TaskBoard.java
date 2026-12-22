package vn.ubnd.doan.model;

import com.google.gson.JsonObject;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import vn.ubnd.doan.service.J;

// Lọc, sắp xếp và phân nhóm công việc đã qua bộ lọc quyền của service
public final class TaskBoard {
    public static final List<String> COLUMNS = List.of("todo", "doing", "review", "done");
    private static final Map<String, Integer> PRIORITY_RANK = Map.of("urgent", 0, "high", 1, "med", 2, "low", 3);
    private static final Duration SOON = Duration.ofHours(48);

    private TaskBoard() {}

    // Bộ lọc danh sách đọc từ tham số truy vấn
    public record Filter(String scope, String status, String priority, String query, String sort, String view) {
        public static Filter from(Function<String, String> param) {
            String scope = oneOf(param.apply("pham-vi"), "all", "mine", "assigned", "review", "late");
            String status = oneOf(param.apply("st"), "", "draft", "todo", "doing", "review", "done");
            String priority = oneOf(param.apply("uu-tien"), "", "urgent", "high", "med", "low");
            String sort = oneOf(param.apply("sap-xep"), "due", "priority", "new");
            String view = oneOf(param.apply("xem"), "list", "board");
            String query = param.apply("q") == null ? "" : param.apply("q").trim().toLowerCase(Locale.ROOT);
            return new Filter(scope, status, priority, query, sort, view);
        }
    }

    // Trạng thái hạn của công việc
    public static String dueState(JsonObject task, LocalDateTime now) {
        String status = J.s(task, "st");
        LocalDateTime due = Views.parse(J.s(task, "due"), LocalTime.MAX);
        if (status.equals("done")) return "closed";
        if (due == null) return "none";
        if (due.isBefore(now)) return "late";
        if (Duration.between(now, due).compareTo(SOON) <= 0) return "soon";
        return "ok";
    }

    // Đang bị nhắc khẩn: hết khi người phụ trách nộp kết quả
    public static boolean urged(JsonObject task) {
        return !J.o(task, "urged").isEmpty() && (J.s(task, "st").equals("todo") || J.s(task, "st").equals("doing"));
    }

    // Việc bị nhắc khẩn luôn đứng đầu danh sách
    static Comparator<JsonObject> urgedFirst() { return Comparator.comparing((JsonObject task) -> !urged(task)); }

    // Thêm hạn và tiến độ để hiển thị
    public static Map<String, Object> decorate(JsonObject task, LocalDateTime now) {
        Map<String, Object> row = Views.map(task);
        String state = dueState(task, now);
        row.put("dueState", state);
        row.put("urgent", urged(task));
        LocalDateTime due = Views.parse(J.s(task, "due"), LocalTime.MAX);
        row.put("dueLabel", switch (state) {
            case "closed" -> "Đã hoàn thành";
            case "none" -> "Cần xác nhận hạn";
            default -> Views.relative(due, now);
        });
        int total = 0;
        int done = 0;
        for (JsonObject item : Views.rows(J.a(task, "cl"))) {
            total++;
            if (J.b(item, "done")) done++;
        }
        row.put("clTotal", total);
        row.put("clDone", done);
        int progress = J.s(task, "st").equals("done") ? 100 : total == 0 ? (int) J.n(task, "progress")
            : Math.round(done * 100f / total);
        row.put("pct", progress);
        List<JsonObject> submissions = Views.rows(J.a(task, "subs"));
        row.put("subCount", submissions.size());
        row.put("submission", submissions.isEmpty() ? null : Views.map(submissions.getLast()));
        return row;
    }

    public static boolean inScope(JsonObject task, String scope, String uid, LocalDateTime now) {
        String status = J.s(task, "st");
        return switch (scope) {
            case "mine" -> J.s(task, "owner").equals(uid) || J.contains(J.a(task, "collab"), uid);
            case "assigned" -> J.s(task, "assigner").equals(uid);
            case "review" -> status.equals("review") && (task.has("canApprove")
                ? J.b(task, "canApprove")
                : !J.s(task, "owner").equals(uid) && (J.s(task, "assigner").equals(uid) || J.s(task, "approver").equals(uid)));
            case "late" -> dueState(task, now).equals("late");
            default -> true;
        };
    }

    // Số lượng theo phạm vi để hiển thị trên tab
    public static Map<String, Long> scopeCounts(List<JsonObject> tasks, String uid, LocalDateTime now) {
        Map<String, Long> counts = new LinkedHashMap<>();
        for (String scope : List.of("all", "mine", "assigned", "review", "late")) {
            counts.put(scope, tasks.stream().filter(task -> inScope(task, scope, uid, now)).count());
        }
        return counts;
    }

    public static List<Map<String, Object>> list(List<JsonObject> tasks, String uid, Filter filter, LocalDateTime now) {
        Comparator<JsonObject> order = switch (filter.sort()) {
            case "priority" -> Comparator.comparingInt((JsonObject task) -> PRIORITY_RANK.getOrDefault(J.s(task, "pr"), 9))
                .thenComparing(TaskBoard::dueKey);
            case "new" -> Comparator.comparing((JsonObject task) -> J.s(task, "created")).reversed();
            default -> Comparator.comparing(TaskBoard::closedLast).thenComparing(TaskBoard::dueKey);
        };
        return tasks.stream()
            .filter(task -> inScope(task, filter.scope(), uid, now))
            .filter(task -> filter.status().isBlank() || filter.status().equals(J.s(task, "st")))
            .filter(task -> filter.priority().isBlank() || filter.priority().equals(J.s(task, "pr")))
            .filter(task -> filter.query().isBlank() || haystack(task).contains(filter.query()))
            .sorted(urgedFirst().thenComparing(order))
            .map(task -> decorate(task, now))
            .toList();
    }

    // Chia danh sách đã lọc thành cột Kanban theo trạng thái
    public static Map<String, List<Map<String, Object>>> columns(List<Map<String, Object>> rows) {
        Map<String, List<Map<String, Object>>> columns = new LinkedHashMap<>();
        if (rows.stream().anyMatch(row -> "draft".equals(row.get("st")))) columns.put("draft", new ArrayList<>());
        for (String status : COLUMNS) columns.put(status, new ArrayList<>());
        for (Map<String, Object> row : rows) {
            List<Map<String, Object>> column = columns.get(String.valueOf(row.get("st")));
            if (column != null) column.add(row);
        }
        return columns;
    }

    private static String haystack(JsonObject task) {
        return (J.s(task, "title") + " " + J.s(task, "code") + " " + J.s(task, "desc")).toLowerCase(Locale.ROOT);
    }

    private static boolean closedLast(JsonObject task) {
        return J.s(task, "st").equals("done");
    }

    private static LocalDateTime dueKey(JsonObject task) {
        LocalDateTime due = Views.parse(J.s(task, "due"), LocalTime.MAX);
        return due == null ? LocalDateTime.MAX : due;
    }

    private static String oneOf(String value, String fallback, String... allowed) {
        if (value == null) return fallback;
        if (value.equals(fallback)) return value;
        for (String option : allowed) if (option.equals(value)) return value;
        return fallback;
    }
}
