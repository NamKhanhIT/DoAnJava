package vn.ubnd.doan.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import vn.ubnd.doan.service.J;

/**
 * Báo cáo công việc và điểm KPI tham khảo theo người phụ trách.
 *
 * <p>Quy tắc đúng/trễ hạn giữ nguyên bản cũ: việc chờ duyệt so mốc lần nộp gần nhất, việc hoàn thành so mốc
 * duyệt cuối, việc đang mở so thời điểm hiện tại.
 *
 * <p>Điểm KPI (0–100) = 50% tỷ lệ đúng hạn + 30% chất lượng (lần nộp không bị trả) + 20% tỷ lệ hoàn thành.
 * Xếp loại tham khảo theo bốn mức đánh giá cán bộ: ≥90 xuất sắc, ≥75 tốt, ≥50 hoàn thành, còn lại chưa hoàn thành.
 * Đây là công thức của bản demo; bản chính thức cần chốt chính sách KPI với người phụ trách nghiệp vụ.
 */
public final class Reports {
    private Reports() {}

    public static List<Map<String, Object>> rows(JsonArray tasks, Map<String, String> people, LocalDateTime now) {
        Map<String, Counts> owners = new LinkedHashMap<>();
        for (JsonElement element : tasks) {
            JsonObject task = element.getAsJsonObject();
            if (J.s(task, "st").equals("draft")) continue;
            owners.computeIfAbsent(J.s(task, "owner"), key -> new Counts()).record(task, now);
        }
        List<Map<String, Object>> result = new ArrayList<>();
        owners.forEach((owner, counts) -> result.add(counts.asRow(owner, people.getOrDefault(owner, "Chưa phân công"))));
        result.sort(Comparator.comparing((Map<String, Object> row) -> (Integer) row.get("score")).reversed());
        return result;
    }

    /** Dòng tổng cộng của toàn bộ phạm vi đang xem. */
    public static Map<String, Object> total(List<Map<String, Object>> rows) {
        Counts sum = new Counts();
        for (Map<String, Object> row : rows) {
            sum.total += (Integer) row.get("total");
            sum.open += (Integer) row.get("open");
            sum.review += (Integer) row.get("review");
            sum.approved += (Integer) row.get("approved");
            sum.onTime += (Integer) row.get("onTime");
            sum.late += (Integer) row.get("late");
            sum.returned += (Integer) row.get("returned");
            sum.submitted += (Integer) row.get("submitted");
        }
        return sum.asRow("", "Toàn bộ phạm vi");
    }

    public static int score(int total, int approved, int onTime, int late, int submitted, int returned) {
        if (total == 0 || (approved == 0 && onTime == 0 && late == 0 && submitted == 0)) return 0;
        double timeliness = onTime + late == 0 ? 1 : (double) onTime / (onTime + late);
        double quality = submitted == 0 ? 1 : Math.max(0, 1 - (double) returned / submitted);
        double completion = (double) approved / total;
        return (int) Math.round(100 * (0.5 * timeliness + 0.3 * quality + 0.2 * completion));
    }

    public static String rating(int score) {
        if (score >= 90) return "Hoàn thành xuất sắc";
        if (score >= 75) return "Hoàn thành tốt";
        if (score >= 50) return "Hoàn thành";
        return "Chưa hoàn thành";
    }

    /** Bảng CSV (UTF-8, phân tách dấu phẩy) để mở bằng Excel. */
    public static String csv(List<Map<String, Object>> rows, Map<String, Object> total) {
        StringBuilder out = new StringBuilder("Người phụ trách,Được giao,Đang mở,Chờ duyệt,Đã duyệt,Đúng hạn,Trễ hạn,"
            + "Số lần nộp,Số lần bị trả,Điểm KPI,Xếp loại tham khảo\r\n");
        List<Map<String, Object>> all = new ArrayList<>(rows);
        all.add(total);
        for (Map<String, Object> row : all) {
            out.append(cell(row.get("person")));
            for (String key : List.of("total", "open", "review", "approved", "onTime", "late", "submitted", "returned", "score")) {
                out.append(',').append(row.get(key));
            }
            out.append(',').append(cell(row.get("rating"))).append("\r\n");
        }
        return out.toString();
    }

    private static String cell(Object value) {
        String text = value == null ? "" : value.toString();
        if (!text.isEmpty() && "=+-@".indexOf(text.charAt(0)) >= 0) text = "'" + text;
        return "\"" + text.replace("\"", "\"\"") + "\"";
    }

    private static final class Counts {
        private int total;
        private int open;
        private int review;
        private int approved;
        private int onTime;
        private int late;
        private int returned;
        private int submitted;

        void record(JsonObject task, LocalDateTime now) {
            total++;
            String status = J.s(task, "st");
            JsonArray submissions = J.a(task, "subs");
            submitted += submissions.size();
            for (JsonElement submission : submissions) {
                if (J.s(J.o(submission.getAsJsonObject(), "review"), "result").equals("returned")) returned++;
            }
            LocalDateTime reference = now;
            switch (status) {
                case "todo", "doing" -> open++;
                case "review" -> {
                    review++;
                    reference = submissions.isEmpty() ? null : Views.parse(J.s(submissions.get(
                        submissions.size() - 1).getAsJsonObject(), "at"), LocalTime.MIN);
                }
                case "done" -> {
                    approved++;
                    reference = Views.parse(J.s(task, "completedAt"), LocalTime.MIN);
                }
                default -> { }
            }
            LocalDateTime due = Views.parse(J.s(task, "due"), LocalTime.MAX);
            if (reference != null && due != null && reference.isAfter(due)) {
                late++;
            } else if (status.equals("done") && (due == null || reference != null)) {
                onTime++;
            }
        }

        Map<String, Object> asRow(String id, String person) {
            Map<String, Object> row = new LinkedHashMap<>();
            boolean noData = total == 0 || (approved == 0 && onTime == 0 && late == 0 && submitted == 0);
            int score = score(total, approved, onTime, late, submitted, returned);
            row.put("id", id);
            row.put("person", person);
            row.put("total", total);
            row.put("open", open);
            row.put("review", review);
            row.put("approved", approved);
            row.put("onTime", onTime);
            row.put("late", late);
            row.put("submitted", submitted);
            row.put("returned", returned);
            row.put("score", score);
            row.put("rating", noData ? "Chưa đủ dữ liệu" : rating(score));
            row.put("onTimePct", onTime + late == 0 ? 0 : Math.round(onTime * 100f / (onTime + late)));
            row.put("donePct", total == 0 ? 0 : Math.round(approved * 100f / total));
            return row;
        }
    }
}
