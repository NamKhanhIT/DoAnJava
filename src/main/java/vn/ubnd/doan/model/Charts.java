package vn.ubnd.doan.model;

import com.google.gson.JsonObject;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;
import vn.ubnd.doan.service.J;

/**
 * Tính sẵn toạ độ cho biểu đồ SVG ở trang Báo cáo và Tổng quan.
 * Trang không tự tính được vì CSP cấm style nội dòng và script trong trang.
 */
public final class Charts {
    private static final DateTimeFormatter DM = DateTimeFormatter.ofPattern("dd/MM");
    /** Khe hở giữa hai cung của biểu đồ tròn, trên vòng tròn dài 100. */
    private static final double GAP = 0.8;
    private static final int MAX_POINTS = 10;

    private Charts() {}

    /** Biểu đồ tròn theo trạng thái. Thẻ circle cần pathLength="100"; cung đầu bắt đầu từ đỉnh vòng tròn. */
    public static Map<String, Object> donut(List<JsonObject> tasks) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (String status : TaskBoard.COLUMNS) counts.put(status, 0);
        for (JsonObject task : tasks) counts.computeIfPresent(J.s(task, "st"), (key, n) -> n + 1);
        int total = counts.values().stream().mapToInt(Integer::intValue).sum();
        List<Map<String, Object>> parts = new ArrayList<>();
        int before = 0;
        for (var entry : counts.entrySet()) {
            int count = entry.getValue();
            double length = total == 0 ? 0 : 100.0 * count / total;
            if (count > 0 && count < total) length = Math.max(0.2, length - GAP);
            double start = total == 0 ? 0 : 100.0 * before / total;
            parts.add(Map.of("key", entry.getKey(), "count", count,
                "dash", round(length) + " " + round(100 - length), "offset", round(25 - start)));
            before += count;
        }
        return Map.of("total", total, "parts", parts);
    }

    /**
     * Số việc đã giao và đã xong cộng dồn theo tuần, từ việc đầu tiên trong kỳ đến hôm nay hoặc hết kỳ.
     * Kỳ dài thì cách vài tuần lấy một điểm, tối đa {@value #MAX_POINTS} điểm.
     */
    public static Map<String, Object> trend(List<JsonObject> tasks, KyBaoCao ky, LocalDate today) {
        int width = 640, height = 250, left = 40, right = 540, top = 14, bottom = 214;
        LocalDate last = ky.den() == null || ky.den().isAfter(today) ? today : ky.den();
        LocalDate first = tasks.stream().map(task -> Views.day(J.s(task, "created"))).filter(Objects::nonNull)
            .min(Comparator.naturalOrder()).orElse(last);
        if (ky.tu() != null && first.isBefore(ky.tu())) first = ky.tu();
        if (first.isAfter(last)) first = last;

        long weeks = ChronoUnit.WEEKS.between(monday(first), monday(last));
        long step = weeks / MAX_POINTS + 1;
        List<LocalDate> mondays = new ArrayList<>();
        for (LocalDate day = monday(last); !day.isBefore(monday(first)); day = day.minusWeeks(step)) mondays.addFirst(day);

        List<Map<String, Object>> points = new ArrayList<>();
        for (LocalDate monday : mondays) {
            LocalDate end = monday.plusDays(6).isAfter(last) ? last : monday.plusDays(6);
            Map<String, Object> point = new LinkedHashMap<>();
            point.put("label", DM.format(monday));
            point.put("assigned", count(tasks, "created", null, end));
            point.put("done", count(tasks, "completedAt", null, end));
            points.add(point);
        }
        int max = 1;
        for (var point : points) max = Math.max(max, Math.max((int) point.get("assigned"), (int) point.get("done")));
        int unit = (max + 3) / 4;   // bốn khoảng chia trên trục đứng
        double scale = (bottom - top) / (unit * 4.0);

        StringBuilder assignedLine = new StringBuilder();
        StringBuilder doneLine = new StringBuilder();
        String doneBack = "";
        for (int i = 0; i < points.size(); i++) {
            var point = points.get(i);
            double x = points.size() == 1 ? right : left + (double) (right - left) * i / (points.size() - 1);
            double assignedY = bottom - (int) point.get("assigned") * scale;
            double doneY = bottom - (int) point.get("done") * scale;
            point.put("x", round(x));
            point.put("assignedY", round(assignedY));
            point.put("doneY", round(doneY));
            assignedLine.append(i == 0 ? "" : " ").append(round(x)).append(',').append(round(assignedY));
            doneLine.append(i == 0 ? "" : " ").append(round(x)).append(',').append(round(doneY));
            doneBack = " " + round(x) + "," + round(doneY) + doneBack;
        }
        List<Map<String, Object>> ticks = new ArrayList<>();
        for (int i = 4; i >= 0; i--) ticks.add(Map.of("value", i * unit, "y", round(bottom - i * unit * scale)));

        var end = points.getLast();
        double assignedY = (double) end.get("assignedY");
        double doneY = (double) end.get("doneY");
        double push = Math.max(0, (18 - (doneY - assignedY)) / 2);   // hai nhãn cuối không đè lên nhau
        Map<String, Object> trend = new LinkedHashMap<>();
        trend.put("width", width);
        trend.put("height", height);
        trend.put("left", left);
        trend.put("right", right);
        trend.put("labelY", bottom + 24);
        trend.put("points", points);
        trend.put("ticks", ticks);
        trend.put("assignedLine", assignedLine.toString());
        trend.put("doneLine", doneLine.toString());
        trend.put("area", assignedLine + doneBack);
        trend.put("assigned", end.get("assigned"));
        trend.put("done", end.get("done"));
        trend.put("open", (int) end.get("assigned") - (int) end.get("done"));
        trend.put("assignedLabelY", round(assignedY - push));
        trend.put("doneLabelY", round(doneY + push));
        trend.put("openY", round((assignedY + doneY) / 2));
        return trend;
    }

    /** Số việc giao mới và hoàn thành trong từng tuần, 7 tuần gần nhất. */
    public static Map<String, Object> weekly(List<JsonObject> tasks, LocalDate today) {
        int width = 574, height = 220, base = 190, tallest = 160, slot = 82, bar = 22;
        List<JsonObject> given = tasks.stream().filter(task -> !J.s(task, "st").equals("draft")).toList();
        List<Map<String, Object>> columns = new ArrayList<>();
        int max = 1;
        for (int i = 0; i < 7; i++) {
            LocalDate monday = monday(today).minusWeeks(6 - i);
            int assigned = count(given, "created", monday, monday.plusDays(6));
            int done = count(given, "completedAt", monday, monday.plusDays(6));
            max = Math.max(max, Math.max(assigned, done));
            Map<String, Object> column = new LinkedHashMap<>();
            column.put("label", DM.format(monday));
            column.put("assigned", assigned);
            column.put("done", done);
            column.put("x", slot * i + slot / 2);
            column.put("assignedX", slot * i + slot / 2 - bar - 1);
            column.put("doneX", slot * i + slot / 2 + 1);
            columns.add(column);
        }
        for (var column : columns) {
            for (String key : List.of("assigned", "done")) {
                double tall = (double) tallest * (int) column.get(key) / max;
                column.put(key + "H", round(tall));
                column.put(key + "Y", round(base - tall));
            }
        }
        return Map.of("width", width, "height", height, "base", base, "bar", bar, "labelY", base + 20, "columns", columns);
    }

    /**
     * Mỗi việc một ô vuông, xếp theo trạng thái. {@code st} là trạng thái thật;
     * {@code tone} là màu cần tô: "late" khi việc chưa xong mà đã trễ, còn lại giống {@code st}.
     */
    static List<Map<String, Object>> squares(List<Map<String, Object>> tasks, Predicate<Map<String, Object>> openLate) {
        return tasks.stream()
            .sorted(Comparator.comparingInt((Map<String, Object> task) -> TaskBoard.COLUMNS.indexOf(task.get("st"))))
            .map(task -> {
                Map<String, Object> square = new LinkedHashMap<>();
                for (String key : List.of("id", "title", "st")) square.put(key, task.get(key));
                square.put("tone", openLate.test(task) ? "late" : task.get("st"));
                return square;
            }).toList();
    }

    /** Đếm việc có ngày {@code key} trong khoảng; {@code from} bằng null là không giới hạn đầu. */
    private static int count(List<JsonObject> tasks, String key, LocalDate from, LocalDate to) {
        KyBaoCao range = new KyBaoCao("", from, to, "");
        return (int) tasks.stream().filter(task -> range.chua(Views.day(J.s(task, key)))).count();
    }

    private static LocalDate monday(LocalDate day) {
        return day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    private static double round(double value) {
        return Math.round(value * 10) / 10.0;
    }
}
