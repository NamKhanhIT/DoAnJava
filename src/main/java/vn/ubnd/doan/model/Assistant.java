package vn.ubnd.doan.model;

import com.google.gson.JsonObject;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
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
 *
 * <p>Câu hỏi gợi ý chia theo 4 nhóm (Công việc, Văn bản, Lịch công tác, Cán bộ); mỗi nhóm là một thẻ
 * trên trang /tro-ly. Ô hỏi tự do tìm theo từ khóa và lọc được theo nhóm (tham số {@code nhom}).
 *
 * <p>Mỗi mục trả lời có hai lớp: {@code label/meta/href/kind} (dòng gọn) và các trường hiển thị cho
 * "sổ hỏi đáp" (assets/tro-ly.js): {@code type, title, sub, when, flag, tone, action, facts}, kèm
 * {@code remind} cho việc quá hạn do chính người hỏi giao. Câu trả lời có {@code sources} (đã tra
 * những sổ nào), {@code basis} (căn cứ, có đường dẫn) và {@code stamp} (dấu đối chiếu).
 */
public final class Assistant {
    /** Nhóm lọc trên trang: khóa tham số nhom và nhãn chip. */
    public static final Map<String, String> GROUPS = ordered(
        "viec", "Công việc",
        "van-ban", "Văn bản",
        "lich", "Lịch công tác",
        "can-bo", "Cán bộ");

    /** Câu hỏi gợi ý: khóa tham số hoi và câu hỏi hiển thị. */
    public static final Map<String, String> QUESTIONS = ordered(
        "tre-han", "Kiểm tra các đầu việc quá hạn cần đôn đốc và xử lý gấp",
        "hom-nay", "Tổng hợp việc đến hạn và lịch công tác hôm nay của tôi",
        "van-ban", "Danh sách văn bản đến tôi chưa đọc",
        "cho-duyet", "Kết quả công việc, văn bản đi đang chờ tôi phê duyệt",
        "tiep-dan", "Lịch tiếp công dân tuần này của lãnh đạo",
        "tuan-nay", "Lịch họp, lịch công tác tuần này của UBND xã",
        "nhieu-viec", "Cán bộ nào đang được giao nhiều việc nhất?",
        "can-bo-tre", "Cán bộ nào đang có việc trễ hạn cần nhắc?");

    /** Thẻ gợi ý trên trang: nhóm, tiêu đề, biểu tượng (id trong icons.jspf) và các câu hỏi. */
    public static final List<Map<String, Object>> CARDS = List.of(
        card("viec", "Công việc & Tiến độ", "i-tasks", "tre-han", "hom-nay"),
        card("van-ban", "Kho văn bản & Phê duyệt", "i-doc", "van-ban", "cho-duyet"),
        card("lich", "Lịch trình & Tiếp dân", "i-cal", "tiep-dan", "tuan-nay"),
        card("can-bo", "Cán bộ & Phân công", "i-users", "nhieu-viec", "can-bo-tre"));

    /** Nhóm của từng câu hỏi gợi ý, để trang tô sáng đúng thẻ và chip. */
    private static final Map<String, String> GROUP_OF = groupOf();

    /** Trạng thái công việc không còn tính là đang mở. */
    private static final Set<String> CLOSED = Set.of("done", "draft");

    private static final Map<String, String> TASK_STATUS = ordered(
        "draft", "Nháp", "todo", "Chưa bắt đầu", "doing", "Đang thực hiện", "review", "Chờ duyệt", "done", "Hoàn thành");

    private static final DateTimeFormatter DAY_MONTH = DateTimeFormatter.ofPattern("dd/MM");
    private static final String[] WEEKDAYS = {"Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy", "Chủ nhật"};

    private static final int MAX_ITEMS = 20;

    private Assistant() {}

    /** Nhóm lọc hợp lệ, hoặc chuỗi rỗng (Tất cả) khi tham số trống hay sai. */
    public static String group(String raw) {
        return raw != null && GROUPS.containsKey(raw) ? raw : "";
    }

    /** Nhóm của một câu hỏi gợi ý; chuỗi rỗng khi không phải câu gợi ý. */
    public static String groupOf(String key) {
        return key == null ? "" : GROUP_OF.getOrDefault(key, "");
    }

    /**
     * Nhãn số liệu ngắn cạnh từng câu gợi ý ("3 quá hạn", "5 chưa đọc"), tính trên dữ liệu thật của người xem.
     */
    public static Map<String, String> counts(JsonObject workspace, String uid, LocalDateTime now) {
        Map<String, String> counts = new LinkedHashMap<>();
        for (String key : QUESTIONS.keySet()) {
            Map<String, Object> answer = answer(key, null, workspace, uid, now);
            int total = (Integer) answer.get("total");
            counts.put(key, switch (key) {
                case "tre-han" -> total + " quá hạn";
                case "hom-nay" -> total + " mục";
                case "van-ban" -> total + " chưa đọc";
                case "cho-duyet" -> total + " chờ duyệt";
                case "tiep-dan" -> total + " buổi";
                case "tuan-nay" -> total + " lịch";
                case "nhieu-viec" -> {
                    List<?> items = (List<?>) answer.get("items");
                    yield items.isEmpty() ? "0 việc" : ((Map<?, ?>) items.get(0)).get("open") + " việc";
                }
                default -> total + " cán bộ";
            });
        }
        return counts;
    }

    /** Như {@link #answer(String, String, String, JsonObject, String, LocalDateTime)}, không lọc nhóm. */
    public static Map<String, Object> answer(String key, String query, JsonObject workspace, String uid, LocalDateTime now) {
        return answer(key, query, "", workspace, uid, now);
    }

    /**
     * Câu trả lời cho câu hỏi gợi ý {@code key} hoặc câu hỏi tự do {@code query}; null khi chưa hỏi.
     * {@code group} chỉ áp dụng cho câu hỏi tự do: giới hạn kết quả trong một nhóm.
     */
    public static Map<String, Object> answer(String key, String query, String group, JsonObject workspace, String uid, LocalDateTime now) {
        Data data = new Data(workspace, uid, now);
        List<Map<String, Object>> items = new ArrayList<>();
        List<List<String>> sources = new ArrayList<>();
        List<Map<String, String>> basis = new ArrayList<>();
        String safeKey = key != null && QUESTIONS.containsKey(key) ? key : "";
        String question = QUESTIONS.get(safeKey);
        String summary;
        String aside = "";
        switch (safeKey) {
            case "hom-nay" -> {
                String today = now.toLocalDate().toString();
                long mine = 0;
                for (JsonObject task : byDue(data.tasks)) {
                    boolean own = uid.equals(J.s(task, "owner")) || J.contains(J.a(task, "collab"), uid);
                    if (!own || CLOSED.contains(J.s(task, "st"))) continue;
                    mine++;
                    String state = TaskBoard.dueState(task, now);
                    // Việc đã nộp đang chờ người khác duyệt thì người làm không còn phải xử lý hôm nay.
                    if (!J.s(task, "st").equals("review") && (state.equals("late") || J.s(task, "due").startsWith(today))) items.add(data.task(task));
                }
                int taskCount = items.size();
                List<Map<String, Object>> agenda = Agenda.on(data.events, now.toLocalDate(), uid);
                int eventCount = 0;
                for (Map<String, Object> event : agenda) {
                    if ("cancelled".equals(event.get("status")) || "declined".equals(event.get("mine"))) continue;
                    JsonObject raw = data.event(String.valueOf(event.get("id")));
                    if (raw != null) { items.add(data.eventItem(raw)); eventCount++; }
                }
                sources.add(List.of("Sổ giao việc", mine + " việc bạn đang giữ"));
                sources.add(List.of("Lịch công tác", eventCount + " mục hôm nay"));
                basis.add(ref("Việc của tôi", "/cong-viec?pham-vi=mine"));
                basis.add(ref("Lịch công tác hôm nay", "/lich?xem=ngay"));
                summary = items.isEmpty() ? "Hôm nay bạn không có việc đến hạn hay lịch nào."
                    : "Hôm nay bạn có " + taskCount + " việc cần xử lý (trễ hoặc đến hạn trong ngày) và " + eventCount + " mục trong lịch công tác.";
            }
            case "tre-han" -> {
                long open = 0;
                for (JsonObject task : byDue(data.tasks)) {
                    if (CLOSED.contains(J.s(task, "st"))) continue;
                    open++;
                    if (TaskBoard.dueState(task, now).equals("late")) items.add(data.task(task));
                }
                sources.add(List.of("Sổ giao việc", open + " việc đang mở"));
                basis.add(ref("Sổ giao việc, mục quá hạn", "/cong-viec?pham-vi=late"));
                if (items.isEmpty()) summary = "Không có việc trễ hạn trong phạm vi bạn được xem.";
                else {
                    Map<String, Object> first = items.get(0);
                    summary = items.size() + " việc đã quá hạn, xếp theo hạn sớm nhất. Trễ lâu nhất là " + quote(first.get("title"))
                        + ", " + String.valueOf(first.get("flag")).toLowerCase(Locale.ROOT) + ".";
                    long mineToRemind = items.stream().filter(i -> i.containsKey("remind")).count();
                    if (mineToRemind > 0) aside = mineToRemind + " việc trong số này do bạn giao: bấm Đôn đốc để gửi ý kiến nhắc người xử lý ngay trong phiếu việc.";
                }
            }
            case "cho-duyet" -> {
                int tasksWaiting = 0;
                for (JsonObject task : byDue(data.tasks)) {
                    if (!TaskBoard.inScope(task, "review", uid, now)) continue;
                    items.add(data.approvalTask(task));
                    tasksWaiting++;
                }
                int docsWaiting = 0;
                for (JsonObject doc : data.docs) {
                    if (!J.s(doc, "dir").equals("out") || !J.s(doc, "status").equals("Chờ trình duyệt") || !J.s(doc, "approver").equals(uid)) continue;
                    items.add(data.approvalDoc(doc));
                    docsWaiting++;
                }
                sources.add(List.of("Sổ trình duyệt", tasksWaiting + " kết quả công việc chờ bạn"));
                sources.add(List.of("Văn bản đi", docsWaiting + " dự thảo chờ trình duyệt"));
                basis.add(ref("Chờ tôi duyệt", "/cho-duyet"));
                basis.add(ref("Văn bản đi", "/van-ban?huong=out"));
                summary = items.isEmpty() ? "Chưa có kết quả công việc hay văn bản đi nào chờ bạn duyệt."
                    : items.size() + " mục đang chờ bạn duyệt hoặc trả lại: " + tasksWaiting + " kết quả công việc và " + docsWaiting + " văn bản đi.";
            }
            case "van-ban" -> {
                long incoming = 0;
                long urgent = 0;
                for (JsonObject doc : data.docs) {
                    if (!J.s(doc, "dir").equals("in")) continue;
                    incoming++;
                    if (J.contains(J.a(doc, "seenBy"), uid)) continue;
                    items.add(data.doc(doc));
                    if (isUrgent(doc)) urgent++;
                }
                items.sort(Comparator.comparing((Map<String, Object> i) -> "urgent".equals(i.get("tone")) ? 0 : 1));
                sources.add(List.of("Sổ văn bản đến", incoming + " văn bản đến"));
                basis.add(ref("Sổ văn bản đến", "/van-ban?huong=in"));
                summary = items.isEmpty() ? "Bạn đã đọc hết văn bản đến."
                    : items.size() + " văn bản đến bạn chưa mở." + (urgent > 0 ? " Có " + urgent + " văn bản khẩn, nên đọc trước." : "");
            }
            case "tuan-nay", "tiep-dan" -> {
                boolean citizens = safeKey.equals("tiep-dan");
                LocalDate monday = now.toLocalDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
                int all = 0;
                Set<String> seenEvents = new LinkedHashSet<>();   // lịch kéo dài nhiều ngày chỉ tính một lần
                for (int i = 0; i < 7; i++) {
                    LocalDate day = monday.plusDays(i);
                    for (Map<String, Object> event : Agenda.on(data.events, day, uid)) {
                        if ("cancelled".equals(event.get("status")) || "declined".equals(event.get("mine"))
                            || !seenEvents.add(String.valueOf(event.get("id")))) continue;
                        all++;
                        if (citizens && !isCitizenReception(event)) continue;
                        JsonObject raw = data.event(String.valueOf(event.get("id")));
                        if (raw == null) continue;
                        Map<String, Object> row = data.eventItem(raw);
                        String place = String.valueOf(event.get("place"));
                        String host = data.name(String.valueOf(event.get("host")));
                        // Dòng gọn giữ định dạng cũ: ngày giờ · tiêu đề, kèm người chủ trì cho lịch tiếp dân.
                        row.put("label", Views.d(day.toString()) + " " + event.get("time") + " · " + event.get("title"));
                        row.put("meta", citizens && !host.isEmpty() ? place + " · Chủ trì: " + host : place);
                        row.put("href", "/lich?xem=tuan&ngay=" + day + "&chon=" + enc(String.valueOf(event.get("id"))));
                        items.add(row);
                    }
                }
                String week = DAY_MONTH.format(monday) + " đến " + DAY_MONTH.format(monday.plusDays(6)) + "/" + monday.plusDays(6).getYear();
                sources.add(List.of("Lịch công tác tuần " + week, all + " mục trong tuần"));
                basis.add(ref("Lịch công tác tuần này", "/lich?xem=tuan"));
                if (citizens) summary = items.isEmpty() ? "Tuần này chưa có lịch tiếp công dân nào trên lịch công tác."
                    : "Tuần này có " + items.size() + " buổi tiếp công dân. " + nextUp(items, now);
                else summary = items.isEmpty() ? "Tuần này chưa có lịch công tác."
                    : "Tuần này có " + items.size() + " lịch công tác. " + nextUp(items, now);
            }
            case "nhieu-viec", "can-bo-tre" -> {
                boolean lateOnly = safeKey.equals("can-bo-tre");
                List<Map<String, Object>> rows = new ArrayList<>();
                long openAll = 0;
                long lateAll = 0;
                for (JsonObject user : data.users) {
                    if (!J.s(user, "status").equals("active") || J.s(user, "role").equals("admin")) continue;
                    long open = 0;
                    long late = 0;
                    for (JsonObject task : data.tasks) {
                        if (!J.s(task, "owner").equals(J.s(user, "id")) || CLOSED.contains(J.s(task, "st"))) continue;
                        open++;
                        if (TaskBoard.dueState(task, now).equals("late")) late++;
                    }
                    openAll += open;
                    lateAll += late;
                    if (lateOnly ? late == 0 : open == 0) continue;
                    rows.add(data.staff(user, open, late));
                }
                Comparator<Map<String, Object>> byOpen = Comparator.comparingLong(r -> (Long) r.get("open"));
                Comparator<Map<String, Object>> byLate = Comparator.comparingLong(r -> (Long) r.get("late"));
                rows.sort(lateOnly ? byLate.reversed().thenComparing(byOpen.reversed()) : byOpen.reversed().thenComparing(byLate.reversed()));
                items.addAll(rows);
                sources.add(List.of("Sổ giao việc", openAll + " việc đang mở" + (lateOnly ? ", " + lateAll + " việc trễ hạn" : "")));
                sources.add(List.of("Danh bạ cán bộ", rows.size() + " cán bộ"));
                basis.add(ref("Sổ giao việc", "/cong-viec?pham-vi=all"));
                basis.add(ref("Danh bạ cán bộ", "/can-bo"));
                if (lateOnly) summary = items.isEmpty() ? "Không cán bộ nào có việc trễ hạn trong phạm vi bạn được xem."
                    : items.size() + " cán bộ đang có việc trễ hạn, người trễ nhiều nhất lên đầu: " + items.get(0).get("title")
                        + " trễ " + items.get(0).get("late") + " việc.";
                else summary = items.isEmpty() ? "Chưa cán bộ nào có việc đang mở trong phạm vi bạn được xem."
                    : items.get(0).get("title") + " đang giữ nhiều việc nhất, " + items.get(0).get("open") + " việc đang mở"
                        + ((Long) items.get(0).get("late") > 0 ? ", trong đó " + items.get(0).get("late") + " việc trễ hạn." : ".");
                aside = "Số liệu tính trên các việc chưa hoàn thành trong phạm vi bạn được xem, theo người chủ trì.";
            }
            default -> {
                String needle = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
                if (needle.length() < 2) return null;
                question = query.trim();
                String only = group(group);
                if (only.isEmpty() || only.equals("viec")) {
                    int before = items.size();
                    for (JsonObject task : data.tasks) if (matches(needle, J.s(task, "code"), J.s(task, "title"), J.s(task, "desc"))) items.add(data.task(task));
                    sources.add(List.of("Sổ giao việc", hits(items.size() - before, "việc")));
                    basis.add(ref("Sổ giao việc", "/cong-viec?pham-vi=all&q=" + enc(question)));
                }
                if (only.isEmpty() || only.equals("van-ban")) {
                    int before = items.size();
                    for (JsonObject doc : data.docs) if (matches(needle, J.s(doc, "no"), J.s(doc, "title"), J.s(doc, "issuer"), J.s(doc, "summary"))) items.add(data.doc(doc));
                    sources.add(List.of("Kho văn bản", hits(items.size() - before, "văn bản")));
                    basis.add(ref("Kho văn bản", "/van-ban?q=" + enc(question)));
                }
                if (only.isEmpty() || only.equals("lich")) {
                    int before = items.size();
                    for (JsonObject event : data.events) if (Agenda.visible(event, uid) && matches(needle, J.s(event, "title"), J.s(event, "place"), J.s(event, "desc")))
                        items.add(data.eventItem(event));
                    sources.add(List.of("Lịch công tác", hits(items.size() - before, "lịch")));
                    basis.add(ref("Lịch công tác", "/lich"));
                }
                if (only.isEmpty() || only.equals("can-bo")) {
                    int before = items.size();
                    for (JsonObject user : data.users) {
                        if (J.s(user, "role").equals("admin")) continue;
                        if (matches(needle, J.s(user, "name"), J.s(user, "title"), String.join(" ", strings(user, "skills"))))
                            items.add(data.person(user));
                    }
                    sources.add(List.of("Danh bạ cán bộ", hits(items.size() - before, "cán bộ")));
                    basis.add(ref("Danh bạ cán bộ", "/can-bo"));
                }
                String where = only.isEmpty() ? "" : " trong nhóm " + GROUPS.get(only).toLowerCase(Locale.ROOT);
                summary = items.isEmpty() ? "Không tìm thấy kết quả nào khớp với câu hỏi" + where + "."
                    : "Tìm thấy " + items.size() + " mục khớp với câu hỏi" + where
                        + (items.size() > MAX_ITEMS ? " (hiển thị " + MAX_ITEMS + " mục đầu)" : "") + " trong phạm vi bạn được xem.";
                if (items.isEmpty()) {
                    aside = "Thử hỏi theo tên việc, số hiệu văn bản, tên cán bộ hoặc địa điểm họp. Có thể chọn một câu hỏi gợi ý ở trang mở đầu.";
                    basis.clear();
                }
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("key", safeKey);
        result.put("question", question);
        result.put("summary", summary);
        result.put("aside", aside);
        result.put("total", items.size());
        result.put("items", items.size() > MAX_ITEMS ? List.copyOf(items.subList(0, MAX_ITEMS)) : items);
        result.put("group", safeKey.isEmpty() ? group(group) : groupOf(safeKey));
        result.put("sources", sources);
        result.put("basis", basis);
        // Dấu đối chiếu: câu gợi ý luôn tra đủ sổ; câu tự do chỉ đóng dấu khi có kết quả.
        if (!safeKey.isEmpty() || !items.isEmpty()) {
            result.put("stamp", Map.of("kind", "ok", "note", sources.size() + " nguồn"));
        }
        return result;
    }

    /** Lịch tiếp công dân: tiêu đề hoặc mô tả có "tiếp dân" hay "tiếp công dân". */
    static boolean isCitizenReception(Map<String, Object> event) {
        String text = (event.get("title") + " " + event.getOrDefault("desc", "")).toLowerCase(Locale.ROOT);
        return text.contains("tiếp dân") || text.contains("tiếp công dân");
    }

    /** "Mục sắp tới là ..." cho lịch trong tuần; rỗng khi mọi mục đã qua. */
    private static String nextUp(List<Map<String, Object>> events, LocalDateTime now) {
        for (Map<String, Object> event : events) {
            if (!"muted".equals(event.get("tone"))) return "Mục sắp tới: " + event.get("title") + ", " + event.get("sub") + ".";
        }
        return "Các mục trong tuần đều đã diễn ra.";
    }

    private static boolean isUrgent(JsonObject doc) {
        String urgency = J.s(doc, "urgency");
        return !urgency.isBlank() && !urgency.equals("Thường");
    }

    private static String hits(int count, String noun) {
        return count == 0 ? "không có " + noun + " khớp" : count + " " + noun + " khớp";
    }

    private static String quote(Object text) { return "“" + text + "”"; }

    private static boolean matches(String needle, String... fields) {
        return String.join(" ", fields).toLowerCase(Locale.ROOT).contains(needle);
    }

    /** Công việc xếp theo hạn sớm nhất; việc chưa có hạn xuống cuối. */
    private static List<JsonObject> byDue(List<JsonObject> tasks) {
        List<JsonObject> sorted = new ArrayList<>(tasks);
        sorted.sort(Comparator.comparing((JsonObject task) -> J.s(task, "due").isEmpty() ? "9999" : J.s(task, "due")));
        return sorted;
    }

    private static List<String> strings(JsonObject row, String field) {
        List<String> values = new ArrayList<>();
        for (var value : J.a(row, field)) if (value.isJsonPrimitive()) values.add(value.getAsString());
        return values;
    }

    private static String weekday(LocalDate day) { return WEEKDAYS[day.getDayOfWeek().getValue() - 1]; }

    private static Map<String, String> ref(String label, String href) { return Map.of("label", label, "href", href); }

    private static Map<String, Object> item(String label, String meta, String href, String kind) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("label", label);
        row.put("meta", meta);
        row.put("href", href);
        row.put("kind", kind);
        return row;
    }

    /** Trường hiển thị của sổ hỏi đáp. {@code tone}: late, urgent, today, done, muted hoặc rỗng. */
    private static void view(Map<String, Object> row, String id, String type, String title, String sub, String when,
            String flag, String tone, String open, List<List<String>> facts) {
        row.put("id", id);
        row.put("type", type);
        row.put("title", title);
        row.put("sub", sub);
        row.put("when", when);
        row.put("flag", flag);
        row.put("tone", tone);
        row.put("action", open);
        row.put("facts", facts);
    }

    private static List<String> fact(String key, String value) { return List.of(key, value == null ? "" : value); }

    /** Dữ liệu đã lọc quyền của một lần hỏi, kèm cách dựng từng loại mục. */
    private static final class Data {
        final List<JsonObject> tasks;
        final List<JsonObject> events;
        final List<JsonObject> docs;
        final List<JsonObject> users;
        final Map<String, JsonObject> usersById = new LinkedHashMap<>();
        final String uid;
        final LocalDateTime now;

        Data(JsonObject workspace, String uid, LocalDateTime now) {
            tasks = Views.rows(J.a(workspace, "tasks"));
            events = Views.rows(J.a(workspace, "events"));
            docs = Views.rows(J.a(workspace, "docs"));
            users = Views.rows(J.a(workspace, "users"));
            for (JsonObject user : users) usersById.put(J.s(user, "id"), user);
            this.uid = uid;
            this.now = now;
        }

        String name(String id) { JsonObject u = usersById.get(id); return u == null ? "" : J.s(u, "name"); }

        String nameTitle(String id) {
            JsonObject u = usersById.get(id);
            if (u == null) return "";
            return J.s(u, "title").isBlank() ? J.s(u, "name") : J.s(u, "name") + ", " + J.s(u, "title");
        }

        JsonObject event(String id) {
            for (JsonObject event : events) if (J.s(event, "id").equals(id)) return event;
            return null;
        }

        Map<String, Object> task(JsonObject task) {
            Map<String, Object> decorated = TaskBoard.decorate(task, now);
            String state = String.valueOf(decorated.get("dueState"));
            Map<String, Object> row = item(J.s(task, "title"), decorated.get("dueLabel") + ", " + J.s(task, "code"),
                "/cong-viec/chi-tiet?id=" + enc(J.s(task, "id")), "task-" + state);
            LocalDateTime due = Views.parse(J.s(task, "due"), LocalTime.MAX);
            String flag = "";
            String tone = "";
            switch (state) {
                case "late" -> {
                    long days = Math.max(1, Duration.between(due, now).toDays());
                    flag = Duration.between(due, now).toHours() < 24 ? "Quá hạn" : "Quá hạn " + days + " ngày";
                    tone = "late";
                }
                case "soon" -> {
                    flag = due.toLocalDate().equals(now.toLocalDate()) ? "Đến hạn hôm nay" : "Sắp đến hạn";
                    tone = "today";
                }
                case "closed" -> { flag = "Đã hoàn thành"; tone = "done"; }
                case "none" -> { flag = "Chưa có hạn"; tone = "muted"; }
                default -> { }
            }
            String owner = nameTitle(J.s(task, "owner"));
            String when = due == null ? "" : "Hạn " + DAY_MONTH.format(due);
            int pct = ((Number) decorated.get("pct")).intValue();
            List<List<String>> facts = new ArrayList<>();
            facts.add(fact("Mã việc", J.s(task, "code")));
            if (!J.s(task, "assigner").isBlank()) facts.add(fact("Người giao", name(J.s(task, "assigner"))));
            facts.add(fact("Người xử lý", owner.isBlank() ? "Chưa phân công" : owner));
            facts.add(fact("Hạn", due == null ? "Chưa có hạn" : Views.dt(J.s(task, "due"))));
            facts.add(fact("Trạng thái", TASK_STATUS.getOrDefault(J.s(task, "st"), J.s(task, "st"))));
            view(row, "task:" + J.s(task, "id"), "Việc", J.s(task, "title"), owner.isBlank() ? J.s(task, "code") : owner,
                when, flag, tone, "Mở", facts);
            row.put("progress", pct);
            if (!J.s(task, "desc").isBlank()) row.put("note", J.s(task, "desc"));
            // Đôn đốc: chỉ cho việc quá hạn do chính người hỏi giao; gửi thành ý kiến trong phiếu việc.
            if (state.equals("late") && uid.equals(J.s(task, "assigner")) && !uid.equals(J.s(task, "owner"))) {
                String ownerName = name(J.s(task, "owner"));
                row.put("remind", Map.of(
                    "taskId", J.s(task, "id"),
                    "to", ownerName,
                    "text", "Đề nghị đồng chí " + ownerName + " hoàn thành và cập nhật kết quả việc “" + J.s(task, "title")
                        + "” (" + flag.toLowerCase(Locale.ROOT) + "). Nếu còn vướng mắc, báo cáo ngay để lãnh đạo chỉ đạo."));
            }
            return row;
        }

        Map<String, Object> approvalTask(JsonObject task) {
            Map<String, Object> row = task(task);
            row.remove("remind");
            String by = nameTitle(J.s(task, "owner"));
            row.put("type", "Chờ duyệt");
            row.put("sub", "Trình bởi " + (by.isBlank() ? "người xử lý" : by));
            row.put("when", "Kết quả công việc");
            row.put("action", "Xem");
            return row;
        }

        Map<String, Object> approvalDoc(JsonObject doc) {
            Map<String, Object> row = item(J.s(doc, "type") + " · " + J.s(doc, "title"), "Văn bản đi chờ trình duyệt",
                "/van-ban/chi-tiet?id=" + enc(J.s(doc, "id")), "doc");
            view(row, "doc:" + J.s(doc, "id"), "Chờ duyệt", stripVv(J.s(doc, "title")),
                J.s(doc, "type") + (J.s(doc, "createdBy").isBlank() ? "" : ", soạn bởi " + name(J.s(doc, "createdBy"))),
                "Văn bản đi", "", "", "Xem", docFacts(doc));
            return row;
        }

        Map<String, Object> doc(JsonObject doc) {
            boolean in = J.s(doc, "dir").equals("in");
            Map<String, Object> row = item(J.s(doc, "no") + " · " + J.s(doc, "title"), docMeta(doc),
                "/van-ban/chi-tiet?id=" + enc(J.s(doc, "id")), "doc");
            String flag;
            String tone;
            if (in && !J.contains(J.a(doc, "seenBy"), uid)) {
                flag = isUrgent(doc) ? J.s(doc, "urgency") : "Chưa đọc";
                tone = isUrgent(doc) ? "urgent" : "muted";
            } else {
                flag = in ? "Đã đọc" : J.s(doc, "status");
                tone = "muted";
            }
            String received = J.s(doc, "received");
            String when = in && !received.isBlank() ? "Đến " + shortDate(received) : "Ngày " + shortDate(J.s(doc, "date"));
            String from = in ? J.s(doc, "issuer") : "Văn bản đi" + (J.s(doc, "to").isBlank() ? "" : ", gửi " + J.s(doc, "to"));
            view(row, "doc:" + J.s(doc, "id"), "Văn bản", stripVv(J.s(doc, "title")),
                (J.s(doc, "no").isBlank() ? "" : J.s(doc, "no") + ", ") + from, when, flag, tone, "Đọc", docFacts(doc));
            if (!J.s(doc, "summary").isBlank()) row.put("note", J.s(doc, "summary"));
            return row;
        }

        List<List<String>> docFacts(JsonObject doc) {
            List<List<String>> facts = new ArrayList<>();
            if (!J.s(doc, "no").isBlank()) facts.add(fact("Số, ký hiệu", J.s(doc, "no")));
            facts.add(fact("Loại", J.s(doc, "type")));
            if (J.s(doc, "dir").equals("in")) facts.add(fact("Cơ quan ban hành", J.s(doc, "issuer")));
            if (!J.s(doc, "date").isBlank()) facts.add(fact("Ngày văn bản", Views.d(J.s(doc, "date"))));
            if (!J.s(doc, "received").isBlank()) facts.add(fact("Ngày đến", Views.dt(J.s(doc, "received"))));
            if (!J.s(doc, "urgency").isBlank()) facts.add(fact("Độ khẩn", J.s(doc, "urgency")));
            if (!J.s(doc, "due").isBlank()) facts.add(fact("Hạn xử lý", Views.d(J.s(doc, "due"))));
            facts.add(fact("Trạng thái", J.s(doc, "status")));
            return facts;
        }

        Map<String, Object> eventItem(JsonObject event) {
            LocalDateTime start = Views.parse(J.s(event, "start"), LocalTime.MIN);
            LocalDateTime end = Views.parse(J.s(event, "end"), LocalTime.MAX);
            String day = start == null ? "" : start.toLocalDate().toString();
            Map<String, Object> row = item(Views.dt(J.s(event, "start")) + " · " + J.s(event, "title"), J.s(event, "place"),
                "/lich?xem=ngay&ngay=" + day + "&chon=" + enc(J.s(event, "id")), "event");
            String time = Views.hm(J.s(event, "start")) + "–" + Views.hm(J.s(event, "end"));
            String sub = start == null ? "" : weekday(start.toLocalDate()) + " " + DAY_MONTH.format(start) + ", " + time;
            String flag = "";
            String tone = "";
            if ("cancelled".equals(J.s(event, "status"))) { flag = "Đã hủy"; tone = "muted"; }
            else if (end != null && end.isBefore(now)) { flag = "Đã qua"; tone = "muted"; }
            else if (start != null && start.toLocalDate().equals(now.toLocalDate())) { flag = "Hôm nay"; tone = "today"; }
            List<String> attendees = new ArrayList<>();
            for (var a : J.a(event, "att")) if (a.isJsonPrimitive() && !name(a.getAsString()).isBlank()) attendees.add(name(a.getAsString()));
            List<List<String>> facts = new ArrayList<>();
            facts.add(fact("Thời gian", start == null ? "" : weekday(start.toLocalDate()) + ", " + Views.d(day) + ", " + time));
            String host = nameTitle(J.s(event, "host"));
            if (!host.isBlank()) facts.add(fact("Chủ trì", host));
            facts.add(fact("Địa điểm", J.s(event, "place")));
            if (!attendees.isEmpty()) facts.add(fact("Thành phần", String.join(", ", attendees)));
            view(row, "event:" + J.s(event, "id"), "Lịch", J.s(event, "title"), sub, J.s(event, "place"), flag, tone, "Mở", facts);
            if (!J.s(event, "desc").isBlank()) row.put("note", J.s(event, "desc"));
            row.put("day", start == null ? "" : start.getDayOfMonth());
            return row;
        }

        Map<String, Object> staff(JsonObject user, long open, long late) {
            Map<String, Object> row = item(J.s(user, "name") + " · " + J.s(user, "title"),
                open + " việc đang mở" + (late > 0 ? ", " + late + " việc trễ hạn" : ""),
                "/can-bo", late > 0 ? "staff-late" : "staff");
            row.put("open", open);
            row.put("late", late);
            List<List<String>> facts = List.of(fact("Đang giữ", open + " việc"), fact("Trễ hạn", late > 0 ? late + " việc" : "Không có"));
            view(row, "person:" + J.s(user, "id"), "Cán bộ", J.s(user, "name"), J.s(user, "title"), "Đang giữ " + open + " việc",
                late > 0 ? late + " việc trễ hạn" : "Không trễ hạn", late > 0 ? "late" : "done", "Xem việc", facts);
            List<Map<String, String>> held = new ArrayList<>();
            for (JsonObject task : byDue(tasks)) {
                if (!J.s(task, "owner").equals(J.s(user, "id")) || CLOSED.contains(J.s(task, "st"))) continue;
                Map<String, Object> t = task(task);
                held.add(Map.of("title", J.s(task, "title"), "href", String.valueOf(t.get("href")),
                    "flag", String.valueOf(t.get("flag")), "tone", String.valueOf(t.get("tone"))));
                if (held.size() == 6) break;
            }
            row.put("tasks", held);
            return row;
        }

        Map<String, Object> person(JsonObject user) {
            Map<String, Object> row = item(J.s(user, "name") + " · " + J.s(user, "title"),
                People.STATUS.getOrDefault(J.s(user, "status"), ""), "/can-bo", "staff");
            long open = 0;
            long late = 0;
            for (JsonObject task : tasks) {
                if (!J.s(task, "owner").equals(J.s(user, "id")) || CLOSED.contains(J.s(task, "st"))) continue;
                open++;
                if (TaskBoard.dueState(task, now).equals("late")) late++;
            }
            Map<String, Object> staff = staff(user, open, late);
            staff.put("label", row.get("label"));
            staff.put("meta", row.get("meta"));
            staff.put("kind", "staff");
            return staff;
        }
    }

    private static String stripVv(String title) {
        String text = title.startsWith("V/v ") ? title.substring(4) : title;
        return text.isEmpty() ? text : text.substring(0, 1).toUpperCase(Locale.ROOT) + text.substring(1);
    }

    private static String shortDate(String raw) {
        LocalDateTime time = Views.parse(raw, LocalTime.MIN);
        return time == null ? raw : DAY_MONTH.format(time);
    }

    /** Dòng phụ của văn bản: văn bản đến ghi cơ quan gửi, văn bản đi ghi trạng thái và nơi nhận. */
    private static String docMeta(JsonObject doc) {
        if (J.s(doc, "dir").equals("in")) return J.s(doc, "issuer");
        String to = J.s(doc, "to");
        return "Văn bản đi · " + J.s(doc, "status") + (to.isBlank() ? "" : " · Gửi: " + to);
    }

    private static Map<String, Object> card(String group, String title, String icon, String... keys) {
        List<Map<String, String>> questions = new ArrayList<>();
        for (String key : keys) questions.add(Map.of("key", key, "label", QUESTIONS.get(key)));
        Map<String, Object> card = new LinkedHashMap<>();
        card.put("group", group);
        card.put("title", title);
        card.put("icon", icon);
        card.put("questions", List.copyOf(questions));
        return card;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, String> groupOf() {
        Map<String, String> map = new LinkedHashMap<>();
        for (Map<String, Object> card : CARDS) {
            for (Map<String, String> q : (List<Map<String, String>>) card.get("questions")) map.put(q.get("key"), (String) card.get("group"));
        }
        return map;
    }

    private static String enc(String value) { return URLEncoder.encode(value, StandardCharsets.UTF_8); }

    private static Map<String, String> ordered(String... pairs) {
        Map<String, String> map = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) map.put(pairs[i], pairs[i + 1]);
        return map;
    }
}
