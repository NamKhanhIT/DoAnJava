package vn.ubnd.doan.model;

import com.google.gson.JsonObject;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import vn.ubnd.doan.service.J;

/**
 * Trợ lý hỏi nhanh: trả lời các câu hỏi thường gặp bằng chính dữ liệu người dùng được xem.
 * Không gọi dịch vụ AI nào; mọi câu trả lời là truy vấn tại chỗ trên dữ liệu đã lọc quyền.
 */
public final class Assistant {
    public static final Map<String, String> QUESTIONS = ordered(
        "hom-nay", "Hôm nay tôi cần làm gì?",
        "tre-han", "Việc nào đang trễ hạn?",
        "cho-duyet", "Kết quả nào đang chờ tôi duyệt?",
        "van-ban", "Văn bản đến nào tôi chưa đọc?",
        "tuan-nay", "Tuần này có lịch gì?");

    private Assistant() {}

    /** Câu trả lời cho câu hỏi gợi ý {@code key} hoặc câu hỏi tự do {@code query}; null khi chưa hỏi. */
    public static Map<String, Object> answer(String key, String query, JsonObject workspace, String uid, LocalDateTime now) {
        List<JsonObject> tasks = Views.rows(J.a(workspace, "tasks"));
        List<JsonObject> events = Views.rows(J.a(workspace, "events"));
        List<JsonObject> docs = Views.rows(J.a(workspace, "docs"));
        List<Map<String, Object>> items = new ArrayList<>();
        String question;
        String summary;
        switch (key == null ? "" : key) {
            case "hom-nay" -> {
                question = QUESTIONS.get(key);
                for (JsonObject task : tasks) {
                    boolean mine = uid.equals(J.s(task, "owner")) || J.contains(J.a(task, "collab"), uid);
                    String state = TaskBoard.dueState(task, now);
                    String st = J.s(task, "st");
                    boolean dueToday = J.s(task, "due").startsWith(now.toLocalDate().toString());
                    if (mine && !Set.of("draft", "done", "review").contains(st) && (state.equals("late") || dueToday)) items.add(task(task, now));
                }
                for (Map<String, Object> event : Agenda.on(events, now.toLocalDate(), uid)) {
                    if ("cancelled".equals(event.get("status")) || "declined".equals(event.get("mine"))) continue;
                    items.add(item(event.get("time") + " · " + event.get("title"), String.valueOf(event.get("place")),
                        "/lich?xem=ngay&ngay=" + now.toLocalDate() + "&chon=" + enc(String.valueOf(event.get("id"))), "event"));
                }
                summary = items.isEmpty() ? "Hôm nay bạn không có việc đến hạn hay lịch nào."
                    : "Hôm nay bạn có " + items.size() + " mục cần chú ý: việc trễ hoặc đến hạn trong ngày và lịch công tác.";
            }
            case "tre-han" -> {
                question = QUESTIONS.get(key);
                tasks.stream()
                    .filter(task -> TaskBoard.dueState(task, now).equals("late") && !J.s(task, "st").equals("draft"))
                    .sorted(Comparator.comparing(task -> J.s(task, "due").isBlank() ? "9999" : J.s(task, "due")))
                    .forEach(task -> items.add(task(task, now)));
                summary = items.isEmpty() ? "Không có việc trễ hạn trong phạm vi bạn được xem." : items.size() + " việc đã quá hạn, sắp theo hạn sớm nhất.";
            }
            case "cho-duyet" -> {
                question = QUESTIONS.get(key);
                for (JsonObject task : tasks) if (TaskBoard.inScope(task, "review", uid, now)) items.add(task(task, now));
                summary = items.isEmpty() ? "Chưa có kết quả nào chờ bạn duyệt." : items.size() + " kết quả đang chờ bạn duyệt hoặc trả lại.";
            }
            case "van-ban" -> {
                question = QUESTIONS.get(key);
                for (JsonObject doc : docs) {
                    if (!J.s(doc, "dir").equals("in") || J.contains(J.a(doc, "seenBy"), uid)) continue;
                    items.add(item(J.s(doc, "no") + " · " + J.s(doc, "title"), J.s(doc, "issuer"),
                        "/van-ban/chi-tiet?id=" + enc(J.s(doc, "id")), "doc"));
                }
                summary = items.isEmpty() ? "Bạn đã đọc hết văn bản đến." : items.size() + " văn bản đến bạn chưa mở.";
            }
            case "tuan-nay" -> {
                question = QUESTIONS.get(key);
                LocalDate monday = now.toLocalDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
                Set<String> seenEvents = new LinkedHashSet<>();
                for (int i = 0; i < 7; i++) {
                    LocalDate day = monday.plusDays(i);
                    for (Map<String, Object> event : Agenda.on(events, day, uid)) {
                        String eid = String.valueOf(event.get("id"));
                        if ("cancelled".equals(event.get("status")) || "declined".equals(event.get("mine")) || !seenEvents.add(eid)) continue;
                        items.add(item(Views.d(day.toString()) + " " + event.get("time") + " · " + event.get("title"),
                            String.valueOf(event.get("place")), "/lich?xem=tuan&ngay=" + day + "&chon=" + enc(eid), "event"));
                    }
                }
                summary = items.isEmpty() ? "Tuần này chưa có lịch công tác." : "Tuần này có " + items.size() + " lịch công tác.";
            }
            default -> {
                String needle = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
                if (needle.length() < 2) return null;
                question = query.trim();
                for (JsonObject task : tasks) if ((J.s(task, "title") + " " + J.s(task, "code") + " " + J.s(task, "desc")).toLowerCase(Locale.ROOT).contains(needle)) items.add(task(task, now));
                for (JsonObject doc : docs) if ((J.s(doc, "no") + " " + J.s(doc, "title") + " " + J.s(doc, "issuer") + " " + J.s(doc, "summary")).toLowerCase(Locale.ROOT).contains(needle))
                    items.add(item(J.s(doc, "no") + " · " + J.s(doc, "title"), J.s(doc, "issuer"), "/van-ban/chi-tiet?id=" + enc(J.s(doc, "id")), "doc"));
                for (JsonObject event : events) if (Agenda.visible(event, uid) && (J.s(event, "title") + " " + J.s(event, "place") + " " + J.s(event, "desc")).toLowerCase(Locale.ROOT).contains(needle))
                    items.add(item(Views.dt(J.s(event, "start")) + " · " + J.s(event, "title"), J.s(event, "place"), "/lich?xem=ngay&ngay="
                        + J.s(event, "start").substring(0, Math.min(10, J.s(event, "start").length())) + "&chon=" + enc(J.s(event, "id")), "event"));
                summary = items.isEmpty() ? "Không tìm thấy việc, văn bản hay lịch nào khớp với câu hỏi."
                    : items.size() > 20
                        ? "Tìm thấy " + items.size() + " mục khớp với câu hỏi (hiển thị 20 mục đầu) trong phạm vi bạn được xem."
                        : "Tìm thấy " + items.size() + " mục khớp với câu hỏi trong phạm vi bạn được xem.";
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("question", question);
        result.put("summary", summary);
        result.put("items", items.size() > 20 ? items.subList(0, 20) : items);
        return result;
    }

    private static Map<String, Object> task(JsonObject task, LocalDateTime now) {
        Map<String, Object> decorated = TaskBoard.decorate(task, now);
        return item(J.s(task, "title"), decorated.get("dueLabel") + ", " + J.s(task, "code"),
            "/cong-viec/chi-tiet?id=" + enc(J.s(task, "id")), "task-" + decorated.get("dueState"));
    }

    private static Map<String, Object> item(String label, String meta, String href, String kind) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("label", label);
        row.put("meta", meta);
        row.put("href", href);
        row.put("kind", kind);
        return row;
    }

    private static String enc(String value) { return URLEncoder.encode(value, StandardCharsets.UTF_8); }

    private static Map<String, String> ordered(String... pairs) {
        Map<String, String> map = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) map.put(pairs[i], pairs[i + 1]);
        return map;
    }
}
