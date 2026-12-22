package vn.ubnd.doan.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import vn.ubnd.doan.service.J;

/**
 * Báo cáo công việc và điểm KPI tham khảo theo người phụ trách và theo phòng ban.
 *
 * <p>Quy tắc đúng/trễ hạn giữ nguyên bản cũ: việc chờ duyệt so mốc lần nộp gần nhất, việc hoàn thành so mốc
 * duyệt cuối, việc đang mở so thời điểm hiện tại.
 *
 * <p>Điểm KPI (0–100) = 50% tỷ lệ đúng hạn + 30% tỷ lệ hoàn thành + 20% chất lượng (lần nộp không bị trả).
 * Ba phần này ứng với tiến độ, số lượng, chất lượng sản phẩm trong phần "kết quả thực hiện nhiệm vụ" của
 * Nghị định 335/2025/NĐ-CP (áp dụng từ 01/01/2026). Phần "tiêu chí chung" (phẩm chất, kỷ luật, thái độ phục vụ)
 * do lãnh đạo nhận xét nên hệ thống không tự chấm. Xếp loại tham khảo theo bốn mức của nghị định:
 * từ 90 xuất sắc, từ 70 tốt, từ 50 hoàn thành, dưới 50 không hoàn thành. Xếp loại chính thức do người có
 * thẩm quyền quyết định.
 */
public final class Reports {
    private Reports() {}

    /** Trọng số KPI (phần trăm), cộng lại đúng 100. */
    public static final int WEIGHT_ON_TIME = 50;
    public static final int WEIGHT_COMPLETION = 30;
    public static final int WEIGHT_QUALITY = 20;

    /** Bốn mức xếp loại, từ cao xuống thấp (khóa dùng cho màu trên giao diện). */
    public static final Map<String, String> GRADES = new LinkedHashMap<>();
    static {
        GRADES.put("a", "Hoàn thành xuất sắc nhiệm vụ");
        GRADES.put("b", "Hoàn thành tốt nhiệm vụ");
        GRADES.put("c", "Hoàn thành nhiệm vụ");
        GRADES.put("d", "Không hoàn thành nhiệm vụ");
    }

    /**
     * Lấy các việc cần báo cáo: thuộc kỳ (xem {@link KyBaoCao#coViec}), đúng phòng, đúng người phụ trách.
     * Phòng hoặc người để trống là lấy tất cả. Bản nháp chưa giao nên không tính.
     */
    public static JsonArray filter(JsonArray tasks, JsonArray users, KyBaoCao period, String dept, String owner) {
        Map<String, String> userDept = userDepts(users);
        JsonArray result = new JsonArray();
        for (JsonObject task : Views.rows(tasks)) {
            if (J.s(task, "st").equals("draft") || !period.coViec(task)) continue;
            if (!dept.isBlank() && !dept.equals(deptOf(task, userDept))) continue;
            if (!owner.isBlank() && !owner.equals(J.s(task, "owner"))) continue;
            result.add(task);
        }
        return result;
    }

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
        Map<String, String> userDept = userDepts(users);
        Map<String, Counts> groups = new LinkedHashMap<>();
        for (JsonElement element : tasks) {
            JsonObject task = element.getAsJsonObject();
            if (J.s(task, "st").equals("draft")) continue;
            groups.computeIfAbsent(deptOf(task, userDept), key -> new Counts()).record(task, now);
        }
        List<Map<String, Object>> result = new ArrayList<>();
        groups.forEach((dept, counts) -> result.add(counts.asRow(dept, deptNames.getOrDefault(dept, "Chưa xác định phòng ban"))));
        result.sort(Comparator.comparing((Map<String, Object> row) -> (Integer) row.get("score")).reversed());
        return result;
    }

    private static Map<String, String> userDepts(JsonArray users) {
        Map<String, String> result = new LinkedHashMap<>();
        for (JsonObject user : Views.rows(users)) result.put(J.s(user, "id"), J.s(user, "dept"));
        return result;
    }

    private static String deptOf(JsonObject task, Map<String, String> userDept) {
        String dept = J.s(task, "dept");
        return dept.isBlank() ? userDept.getOrDefault(J.s(task, "owner"), "") : dept;
    }

    /** Dòng tổng cộng của toàn bộ phạm vi đang xem (cả cơ quan nếu người xem là lãnh đạo). */
    public static Map<String, Object> total(List<Map<String, Object>> rows) {
        Counts sum = new Counts();
        for (Map<String, Object> row : rows) {
            sum.total += (Integer) row.get("total");
            sum.open += (Integer) row.get("open");
            sum.review += (Integer) row.get("review");
            sum.approved += (Integer) row.get("approved");
            sum.onTime += (Integer) row.get("onTime");
            sum.late += (Integer) row.get("late");
            sum.doneLate += (Integer) row.get("doneLate");
            sum.returned += (Integer) row.get("returned");
            sum.submitted += (Integer) row.get("submitted");
            sum.owners.add(String.valueOf(row.get("id")));
        }
        return sum.asRow("", "Toàn bộ phạm vi");
    }

    /** Các con số trong câu tóm tắt đầu trang báo cáo. {@code judged}: số việc đã đến lúc xét hạn. */
    public static Map<String, Object> summary(Map<String, Object> total) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("done", total.get("approved"));
        result.put("judged", (Integer) total.get("onTime") + (Integer) total.get("late"));
        for (String key : List.of("total", "onTime", "onTimePct", "late", "doneLate", "openLate", "submitted", "returned")) {
            result.put(key, total.get(key));
        }
        return result;
    }

    /** Số việc theo mức ưu tiên từ cao xuống thấp, mỗi việc một ô vuông. Mức không có việc thì bỏ qua. */
    public static List<Map<String, Object>> priorities(JsonArray tasks, LocalDateTime now) {
        List<Map<String, Object>> result = new ArrayList<>();
        for (String priority : List.of("urgent", "high", "med", "low")) {
            List<Map<String, Object>> checks = Views.rows(tasks).stream()
                .filter(task -> J.s(task, "pr").equals(priority)).map(task -> check(task, now)).toList();
            if (!checks.isEmpty()) {
                result.add(Map.of("key", priority, "count", checks.size(), "squares", Charts.squares(checks, Reports::openLate)));
            }
        }
        return result;
    }

    /** Văn bản đến theo nơi gửi: 5 nơi gửi nhiều nhất, còn lại gộp vào "Cơ quan khác". {@code pct} so với dòng dài nhất. */
    public static Map<String, Object> senders(List<JsonObject> docs) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        int other = 0;
        for (JsonObject doc : docs) {
            if (J.s(doc, "issuer").isBlank()) other++;
            else counts.merge(J.s(doc, "issuer"), 1, Integer::sum);
        }
        List<Map.Entry<String, Integer>> sorted = new ArrayList<>(counts.entrySet());
        sorted.sort(Map.Entry.<String, Integer>comparingByValue().reversed());
        for (int i = 5; i < sorted.size(); i++) other += sorted.get(i).getValue();
        int max = Math.max(other, sorted.isEmpty() ? 0 : sorted.getFirst().getValue());
        List<Map<String, Object>> rows = new ArrayList<>();
        for (var entry : sorted.subList(0, Math.min(5, sorted.size()))) {
            rows.add(Map.of("name", entry.getKey(), "count", entry.getValue(), "pct", 100 * entry.getValue() / max, "other", false));
        }
        if (other > 0) rows.add(Map.of("name", "Cơ quan khác", "count", other, "pct", 100 * other / max, "other", true));
        return Map.of("total", docs.size(), "rows", rows);
    }

    /**
     * Số cán bộ ở từng mức xếp loại, và có vượt hạn mức hay không: số "xuất sắc" không quá 20% số "tốt"
     * trong cùng cơ quan (Nghị định 335/2025/NĐ-CP). Cán bộ chưa có việc không được tính.
     */
    public static Map<String, Object> grades(List<Map<String, Object>> rows) {
        Map<String, Integer> count = new LinkedHashMap<>();
        GRADES.keySet().forEach(key -> count.put(key, 0));
        for (Map<String, Object> row : rows) count.computeIfPresent((String) row.get("grade"), (key, n) -> n + 1);
        List<Map<String, Object>> levels = new ArrayList<>();
        GRADES.forEach((key, label) -> levels.add(Map.of("key", key, "label", label, "count", count.get(key))));
        int excellentCap = count.get("b") / 5;   // 20% số "tốt", làm tròn xuống
        long ungraded = rows.stream().filter(row -> "".equals(row.get("grade"))).count();
        return Map.of("levels", levels, "ungraded", ungraded, "excellentCap", excellentCap, "overCap", count.get("a") > excellentCap);
    }

    public static int score(int total, int approved, int onTime, int late, int submitted, int returned) {
        if (total == 0) return 0;
        double timeliness = onTime + late == 0 ? 1 : (double) onTime / (onTime + late);
        double quality = submitted == 0 ? 1 : Math.max(0, 1 - (double) returned / submitted);
        double completion = (double) approved / total;
        return (int) Math.round(WEIGHT_ON_TIME * timeliness + WEIGHT_COMPLETION * completion + WEIGHT_QUALITY * quality);
    }

    /**
     * Một việc được tính vào điểm thế nào, để người xem kiểm lại điểm: mốc so hạn (việc chờ duyệt lấy lần nộp gần
     * nhất, việc đã duyệt lấy lúc duyệt, việc đang làm lấy thời điểm hiện tại), kết quả tiến độ ({@code timing}:
     * ok đúng hạn, late trễ, wait chưa tính) và số lần nộp, số lần bị trả.
     */
    static Map<String, Object> check(JsonObject task, LocalDateTime now) {
        String status = J.s(task, "st");
        JsonArray submissions = J.a(task, "subs");
        int returnedCount = 0;
        for (JsonElement submission : submissions) {
            if (J.s(J.o(submission.getAsJsonObject(), "review"), "result").equals("returned")) returnedCount++;
        }
        String mark = "Hiện tại";
        String markAt = "";
        LocalDateTime reference = now;
        if (status.equals("review")) {
            mark = "Nộp";
            markAt = submissions.isEmpty() ? "" : J.s(submissions.get(submissions.size() - 1).getAsJsonObject(), "at");
            reference = Views.parse(markAt, LocalTime.MIN);
        } else if (status.equals("done")) {
            mark = "Duyệt";
            markAt = J.s(task, "completedAt");
            reference = Views.parse(markAt, LocalTime.MIN);
        }
        LocalDateTime due = Views.parse(J.s(task, "due"), LocalTime.MAX);
        boolean late = reference != null && due != null && reference.isAfter(due);
        // Việc đã duyệt có hạn mà thiếu giờ duyệt thì không đủ căn cứ để tính đúng hạn.
        boolean onTime = status.equals("done") && (due == null || reference != null);
        String timing = late ? "late" : onTime ? "ok" : "wait";
        String timingLabel = switch (timing) {
            case "late" -> (status.equals("todo") || status.equals("doing") ? "Đang quá hạn " : "Trễ ") + overdue(due, reference);
            case "ok" -> "Đúng hạn";
            default -> status.equals("review") ? "Chờ duyệt mới tính" : status.equals("done") ? "Thiếu giờ duyệt" : "Chưa đến hạn";
        };
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", J.s(task, "id"));
        row.put("code", J.s(task, "code"));
        row.put("owner", J.s(task, "owner"));
        row.put("title", J.s(task, "title"));
        row.put("st", status);
        row.put("due", J.s(task, "due"));
        row.put("mark", mark);
        row.put("markAt", markAt);
        row.put("timing", timing);
        row.put("timingLabel", timingLabel);
        row.put("done", status.equals("done"));
        row.put("submitted", submissions.size());
        row.put("returned", returnedCount);
        return row;
    }

    /** Việc chưa xong mà đã trễ. */
    private static boolean openLate(Map<String, Object> check) {
        return check.get("timing").equals("late") && !(Boolean) check.get("done");
    }

    /** Khoảng trễ dễ đọc: "5 giờ" dưới một ngày, còn lại tính theo ngày. */
    private static String overdue(LocalDateTime due, LocalDateTime reference) {
        long hours = Math.max(1, Duration.between(due, reference).toHours());
        return hours < 24 ? hours + " giờ" : hours / 24 + " ngày";
    }

    /** Khóa mức xếp loại: a từ 90, b từ 70, c từ 50, d dưới 50. */
    public static String grade(int score) {
        if (score >= 90) return "a";
        if (score >= 70) return "b";
        if (score >= 50) return "c";
        return "d";
    }

    public static String rating(int score) {
        return GRADES.get(grade(score));
    }

    // ---- Xuất Excel (.xlsx) ----

    /** Cột của tệp Excel: tiêu đề và khóa trong dòng báo cáo. */
    private static final String[][] COLUMNS = {
        {"Tên", "person"}, {"Điểm KPI", "score"}, {"Xếp loại tham khảo", "rating"}, {"Số cán bộ", "people"},
        {"Được giao", "total"}, {"Đã duyệt", "approved"}, {"Tỷ lệ hoàn thành (%)", "donePct"},
        {"Xong đúng hạn", "onTime"}, {"Xong trễ", "doneLate"}, {"Còn mở, đã trễ", "openLate"}, {"Tổng trễ hạn", "late"},
        {"Tỷ lệ đúng hạn (%)", "onTimePct"},
        {"Số lần nộp", "submitted"}, {"Số lần bị trả", "returned"}, {"Chất lượng (%)", "qualityPct"},
        {"Đang mở", "open"}, {"Chờ duyệt", "review"}};

    /**
     * Tệp Excel thật (Office Open XML) gồm hai trang "Cán bộ" và "Phòng ban", mỗi trang có dòng tổng in đậm.
     * Viết tay bằng java.util.zip để không thêm thư viện: một tệp .xlsx là tệp zip chứa vài tệp XML.
     * Chữ ghi dạng chuỗi (inlineStr) nên Excel không bao giờ hiểu thành công thức.
     */
    public static byte[] xlsx(List<Map<String, Object>> rows, List<Map<String, Object>> departments, Map<String, Object> total) {
        String ns = "xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\"";
        String rel = "http://schemas.openxmlformats.org/officeDocument/2006/relationships";
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes, StandardCharsets.UTF_8)) {
            put(zip, "[Content_Types].xml", "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
                + "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>"
                + "<Default Extension=\"xml\" ContentType=\"application/xml\"/>"
                + "<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>"
                + "<Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>"
                + "<Override PartName=\"/xl/worksheets/sheet2.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>"
                + "<Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/></Types>");
            put(zip, "_rels/.rels", "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                + "<Relationship Id=\"rId1\" Type=\"" + rel + "/officeDocument\" Target=\"xl/workbook.xml\"/></Relationships>");
            put(zip, "xl/workbook.xml", "<workbook " + ns + " xmlns:r=\"" + rel + "\"><sheets>"
                + "<sheet name=\"Cán bộ\" sheetId=\"1\" r:id=\"rId1\"/><sheet name=\"Phòng ban\" sheetId=\"2\" r:id=\"rId2\"/></sheets></workbook>");
            put(zip, "xl/_rels/workbook.xml.rels", "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                + "<Relationship Id=\"rId1\" Type=\"" + rel + "/worksheet\" Target=\"worksheets/sheet1.xml\"/>"
                + "<Relationship Id=\"rId2\" Type=\"" + rel + "/worksheet\" Target=\"worksheets/sheet2.xml\"/>"
                + "<Relationship Id=\"rId3\" Type=\"" + rel + "/styles\" Target=\"styles.xml\"/></Relationships>");
            // Kiểu 0: thường; 1: tiêu đề đậm nền xanh nhạt; 2: dòng tổng in đậm.
            put(zip, "xl/styles.xml", "<styleSheet " + ns + ">"
                + "<fonts count=\"2\"><font><sz val=\"11\"/><name val=\"Calibri\"/></font><font><b/><sz val=\"11\"/><name val=\"Calibri\"/></font></fonts>"
                + "<fills count=\"3\"><fill><patternFill patternType=\"none\"/></fill><fill><patternFill patternType=\"gray125\"/></fill>"
                + "<fill><patternFill patternType=\"solid\"><fgColor rgb=\"FFDDE5F6\"/></patternFill></fill></fills>"
                + "<borders count=\"1\"><border><left/><right/><top/><bottom/><diagonal/></border></borders>"
                + "<cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs>"
                + "<cellXfs count=\"3\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\"/>"
                + "<xf numFmtId=\"0\" fontId=\"1\" fillId=\"2\" borderId=\"0\" xfId=\"0\" applyFont=\"1\" applyFill=\"1\"/>"
                + "<xf numFmtId=\"0\" fontId=\"1\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyFont=\"1\"/></cellXfs></styleSheet>");
            put(zip, "xl/worksheets/sheet1.xml", sheet(ns, rows, total));
            put(zip, "xl/worksheets/sheet2.xml", sheet(ns, departments, total));
        } catch (IOException err) {
            throw new UncheckedIOException(err);
        }
        return bytes.toByteArray();
    }

    private static void put(ZipOutputStream zip, String name, String xml) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n" + xml).getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }

    /** Một trang tính: dòng tiêu đề cố định khi cuộn, các dòng dữ liệu, dòng tổng. */
    private static String sheet(String ns, List<Map<String, Object>> rows, Map<String, Object> total) {
        StringBuilder out = new StringBuilder("<worksheet ").append(ns).append("><sheetViews><sheetView workbookViewId=\"0\">"
            + "<pane ySplit=\"1\" topLeftCell=\"A2\" activePane=\"bottomLeft\" state=\"frozen\"/></sheetView></sheetViews>"
            + "<cols><col min=\"1\" max=\"1\" width=\"34\" customWidth=\"1\"/><col min=\"2\" max=\"2\" width=\"11\" customWidth=\"1\"/>"
            + "<col min=\"3\" max=\"3\" width=\"30\" customWidth=\"1\"/><col min=\"4\" max=\"" + COLUMNS.length
            + "\" width=\"14\" customWidth=\"1\"/></cols><sheetData>");
        out.append("<row r=\"1\">");
        for (int c = 0; c < COLUMNS.length; c++) cell(out, c, 1, COLUMNS[c][0], 1);
        out.append("</row>");
        int r = 2;
        for (Map<String, Object> row : rows) xlsxRow(out, r++, row, 0);
        xlsxRow(out, r, total, 2);
        return out.append("</sheetData></worksheet>").toString();
    }

    private static void xlsxRow(StringBuilder out, int r, Map<String, Object> row, int style) {
        out.append("<row r=\"").append(r).append("\">");
        for (int c = 0; c < COLUMNS.length; c++) cell(out, c, r, row.get(COLUMNS[c][1]), style);
        out.append("</row>");
    }

    /** Một ô: số ghi thẳng, chữ ghi dạng inlineStr đã thoát ký tự XML. Dùng được đến cột Z (26 cột). */
    private static void cell(StringBuilder out, int c, int r, Object value, int style) {
        out.append("<c r=\"").append((char) ('A' + c)).append(r).append('"');
        if (style > 0) out.append(" s=\"").append(style).append('"');
        if (value instanceof Number) out.append("><v>").append(value).append("</v></c>");
        else out.append(" t=\"inlineStr\"><is><t xml:space=\"preserve\">").append(xml(value)).append("</t></is></c>");
    }

    /** Thoát ký tự đặc biệt của XML và bỏ ký tự điều khiển XML không cho phép. */
    static String xml(Object value) {
        String text = value == null ? "" : value.toString();
        StringBuilder out = new StringBuilder(text.length());
        for (char ch : text.toCharArray()) {
            switch (ch) {
                case '&' -> out.append("&amp;");
                case '<' -> out.append("&lt;");
                case '>' -> out.append("&gt;");
                case '"' -> out.append("&quot;");
                default -> { if (ch >= 0x20 || ch == '\t' || ch == '\n' || ch == '\r') out.append(ch); }
            }
        }
        return out.toString();
    }

    private static final class Counts {
        private int total;
        private int open;
        private int review;
        private int approved;
        private int onTime;
        private int late;
        private int doneLate;   // phần của late: việc đã xong nhưng xong sau hạn
        private int returned;
        private int submitted;
        private final Set<String> owners = new HashSet<>();

        private final List<Map<String, Object>> tasks = new ArrayList<>();

        void record(JsonObject task, LocalDateTime now) {
            Map<String, Object> check = check(task, now);
            tasks.add(check);
            total++;
            owners.add(J.s(task, "owner"));
            submitted += (Integer) check.get("submitted");
            returned += (Integer) check.get("returned");
            switch (J.s(task, "st")) {
                case "todo", "doing" -> open++;
                case "review" -> review++;
                case "done" -> approved++;
                default -> { }
            }
            if (check.get("timing").equals("late")) {
                late++;
                if ((Boolean) check.get("done")) doneLate++;
            } else if (check.get("timing").equals("ok")) onTime++;
        }

        Map<String, Object> asRow(String id, String person) {
            Map<String, Object> row = new LinkedHashMap<>();
            // Chưa có việc nào chốt hạn thì chưa đủ căn cứ: điểm 0 và chưa xếp loại.
            boolean rated = onTime + late > 0;
            int score = rated ? score(total, approved, onTime, late, submitted, returned) : 0;
            row.put("id", id);
            row.put("person", person);
            row.put("people", owners.size());
            row.put("total", total);
            row.put("open", open);
            row.put("review", review);
            row.put("approved", approved);
            row.put("onTime", onTime);
            row.put("late", late);
            row.put("doneLate", doneLate);
            row.put("openLate", late - doneLate);
            row.put("submitted", submitted);
            row.put("returned", returned);
            row.put("score", score);
            row.put("grade", rated ? grade(score) : "");
            row.put("rating", rated ? rating(score) : "Chưa có dữ liệu");
            row.put("onTimePct", !rated ? 0 : Math.round(onTime * 100f / (onTime + late)));
            row.put("donePct", total == 0 ? 0 : Math.round(approved * 100f / total));
            row.put("qualityPct", submitted == 0 ? 100 : Math.round((submitted - returned) * 100f / submitted));
            tasks.sort(Comparator.comparing((Map<String, Object> task) -> String.valueOf(task.get("due"))));
            row.put("tasks", tasks);
            row.put("squares", Charts.squares(tasks, Reports::openLate));
            return row;
        }
    }
}
