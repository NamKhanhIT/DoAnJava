package vn.ubnd.doan.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;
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
 * <p>Điểm KPI (0–100) = 50% tỷ lệ đúng hạn + 30% tỷ lệ hoàn thành + 20% chất lượng (lần nộp không bị trả).
 * Mỗi tỷ lệ nằm trong khoảng 0..1; không có việc nào thì điểm là 0 (không chia cho 0).
 * Bảng được tổng hợp hai cách: theo người phụ trách ({@link #rows}) và theo phòng ban ({@link #departments}).
 * Xếp loại tham khảo theo bốn mức đánh giá cán bộ: ≥90 xuất sắc, ≥75 tốt, ≥50 hoàn thành, còn lại chưa hoàn thành.
 * Đây là công thức của bản demo; bản chính thức cần chốt chính sách KPI với người phụ trách nghiệp vụ.
 */
public final class Reports {
    private Reports() {}

    /** Trọng số KPI (phần trăm), cộng lại đúng 100. */
    public static final int WEIGHT_ON_TIME = 50;
    public static final int WEIGHT_COMPLETION = 30;
    public static final int WEIGHT_QUALITY = 20;

    /** Dấu BOM UTF-8 đặt đầu tệp CSV để Excel nhận đúng bảng mã và hiện đúng tiếng Việt. */
    public static final String BOM = "\uFEFF";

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

    /**
     * Tổng hợp theo phòng ban. Phòng của một việc lấy theo trường {@code dept} của việc; việc cũ chưa ghi phòng
     * thì lấy theo phòng của người phụ trách. Điểm KPI của phòng tính trên tổng số liệu của phòng,
     * không lấy trung bình điểm từng người (người ít việc không kéo lệch điểm cả phòng).
     */
    public static List<Map<String, Object>> departments(JsonArray tasks, JsonArray depts, JsonArray users, LocalDateTime now) {
        Map<String, String> deptNames = new LinkedHashMap<>();
        for (JsonElement dept : depts) deptNames.put(J.s(dept.getAsJsonObject(), "id"), J.s(dept.getAsJsonObject(), "name"));
        Map<String, String> userDept = new LinkedHashMap<>();
        for (JsonElement user : users) userDept.put(J.s(user.getAsJsonObject(), "id"), J.s(user.getAsJsonObject(), "dept"));
        Map<String, Counts> groups = new LinkedHashMap<>();
        for (JsonElement element : tasks) {
            JsonObject task = element.getAsJsonObject();
            if (J.s(task, "st").equals("draft")) continue;
            String dept = J.s(task, "dept");
            if (dept.isBlank()) dept = userDept.getOrDefault(J.s(task, "owner"), "");
            groups.computeIfAbsent(dept, key -> new Counts()).record(task, now);
        }
        List<Map<String, Object>> result = new ArrayList<>();
        groups.forEach((dept, counts) -> result.add(counts.asRow(dept, deptNames.getOrDefault(dept, "Chưa xác định phòng ban"))));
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
        if (total == 0) return 0;
        double timeliness = onTime + late == 0 ? 1 : (double) onTime / (onTime + late);
        double quality = submitted == 0 ? 1 : Math.max(0, 1 - (double) returned / submitted);
        double completion = (double) approved / total;
        return (int) Math.round(WEIGHT_ON_TIME * timeliness + WEIGHT_COMPLETION * completion + WEIGHT_QUALITY * quality);
    }

    public static String rating(int score) {
        if (score >= 90) return "Hoàn thành xuất sắc";
        if (score >= 75) return "Hoàn thành tốt";
        if (score >= 50) return "Hoàn thành";
        return "Chưa hoàn thành";
    }

    /**
     * Bảng CSV (UTF-8, phân tách dấu phẩy, xuống dòng CRLF) để mở bằng Excel. Cột đầu cho biết dòng thuộc nhóm nào:
     * từng cán bộ, từng phòng ban, rồi dòng tổng. Mọi ô chữ đều bọc ngoặc kép nên tên có dấu phẩy không làm vỡ cột.
     * Chuỗi này chưa có BOM; dùng {@link #csvBytes} để có đúng nội dung tệp tải về.
     */
    public static String csv(List<Map<String, Object>> rows, List<Map<String, Object>> departments, Map<String, Object> total) {
        StringBuilder out = new StringBuilder("Nhóm,Tên,Được giao,Đang mở,Chờ duyệt,Đã duyệt,Đúng hạn,Trễ hạn,"
            + "Số lần nộp,Số lần bị trả,Điểm KPI,Xếp loại tham khảo\r\n");
        for (Map<String, Object> row : rows) line(out, "Cán bộ", row);
        for (Map<String, Object> row : departments) line(out, "Phòng ban", row);
        line(out, "Tổng", total);
        return out.toString();
    }

    /** Bản CSV cũ chỉ có bảng theo người phụ trách (giữ để tương thích với mã và test đã có). */
    public static String csv(List<Map<String, Object>> rows, Map<String, Object> total) {
        StringBuilder out = new StringBuilder("Người phụ trách,Được giao,Đang mở,Chờ duyệt,Đã duyệt,Đúng hạn,Trễ hạn,"
            + "Số lần nộp,Số lần bị trả,Điểm KPI,Xếp loại tham khảo\r\n");
        for (Map<String, Object> row : rows) line(out, null, row);
        line(out, null, total);
        return out.toString();
    }

    /** Nội dung tệp CSV tải về: BOM + bảng CSV, mã hóa UTF-8. */
    public static byte[] csvBytes(List<Map<String, Object>> rows, List<Map<String, Object>> departments, Map<String, Object> total) {
        return (BOM + csv(rows, departments, total)).getBytes(StandardCharsets.UTF_8);
    }

    private static void line(StringBuilder out, String group, Map<String, Object> row) {
        if (group != null) out.append(cell(group)).append(',');
        out.append(cell(row.get("person")));
        for (String key : List.of("total", "open", "review", "approved", "onTime", "late", "submitted", "returned", "score")) {
            out.append(',').append(row.get(key));
        }
        out.append(',').append(cell(row.get("rating"))).append("\r\n");
    }

    /**
     * Một ô chữ trong CSV theo RFC 4180: bọc trong ngoặc kép, ngoặc kép bên trong nhân đôi ({@code "} thành {@code ""}).
     * Ô bắt đầu bằng = + - @ được thêm dấu ' phía trước để Excel không hiểu nhầm thành công thức.
     */
    static String cell(Object value) {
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
            } else if (status.equals("done")) {
                onTime++;
            }
        }

        Map<String, Object> asRow(String id, String person) {
            Map<String, Object> row = new LinkedHashMap<>();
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
            row.put("rating", total == 0 ? "Chưa có dữ liệu" : rating(score));
            row.put("onTimePct", onTime + late == 0 ? 0 : Math.round(onTime * 100f / (onTime + late)));
            row.put("donePct", total == 0 ? 0 : Math.round(approved * 100f / total));
            return row;
        }
    }
}
