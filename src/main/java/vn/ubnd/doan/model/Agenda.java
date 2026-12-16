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
import java.time.format.DateTimeParseException;
import java.time.temporal.IsoFields;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import vn.ubnd.doan.service.J;

/**
 * Lịch công tác: bốn kiểu xem (ngày, tuần, tháng, danh sách), lịch của tôi hoặc lịch chung,
 * hạn công việc trên lịch, lời mời chờ phản hồi và cảnh báo trùng giờ.
 * Chỉ dựng dữ liệu hiển thị từ những gì service đã lọc theo quyền; không tự quyết định quyền ghi.
 */
public final class Agenda {
    /** Lưới giờ chia 96 hàng, mỗi hàng 15 phút. */
    public static final int SLOTS = 96;
    private static final int MAX_LANES = 4;
    private static final String[] WEEKDAYS = {"Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy", "Chủ nhật"};
    private static final String[] SHORT = {"T2", "T3", "T4", "T5", "T6", "T7", "CN"};
    private static final DateTimeFormatter DM = DateTimeFormatter.ofPattern("dd/MM");
    private static final DateTimeFormatter DMY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Map<String, String> VIEWS = ordered("ngay", "Ngày", "tuan", "Tuần", "thang", "Tháng", "ds", "Danh sách");
    private static final Map<String, String> SCOPES = ordered("toi", "Lịch của tôi", "chung", "Lịch chung");
    /**
     * Nhãn phản hồi tham dự: chỉ còn Tham dự hoặc Từ chối. Giá trị cũ "tentative"/"maybe" (nút Chờ đã gỡ)
     * được coi như chưa phản hồi, nên lời mời đó hiện lại trong "Lời mời chờ phản hồi".
     */
    public static final Map<String, String> RSVP = ordered("accepted", "Tham dự", "declined", "Từ chối",
        "pending", "Chưa phản hồi", "tentative", "Chưa phản hồi", "maybe", "Chưa phản hồi");

    private Agenda() {}

    /**
     * Bộ lọc đọc từ tham số truy vấn; giá trị lạ đưa về mặc định.
     * xem=ngay|tuan|thang|ds, ngay=yyyy-MM-dd (nhận cả tham số cũ tuan), pham-vi=toi|chung,
     * su-kien=0 ẩn sự kiện, han=0 ẩn hạn công việc, chon=mã sự kiện đang mở bên cạnh.
     */
    public record Filter(String view, LocalDate date, String scope, boolean events, boolean deadlines, String selected) {
        public static Filter from(Function<String, String> param, LocalDate today) {
            String view = VIEWS.containsKey(param.apply("xem")) ? param.apply("xem") : "tuan";
            String rawDate = param.apply("ngay");
            if (rawDate == null || rawDate.isBlank()) rawDate = param.apply("tuan");
            String scope = SCOPES.containsKey(param.apply("pham-vi")) ? param.apply("pham-vi") : "toi";
            String selected = param.apply("chon") == null ? "" : param.apply("chon").trim();
            return new Filter(view, anchor(rawDate, today), scope, !"0".equals(param.apply("su-kien")),
                !"0".equals(param.apply("han")), selected.length() > 80 ? "" : selected);
        }

        /** Địa chỉ của chính trạng thái này (giữ sự kiện đang mở). */
        public String href() { return link(view, date, selected); }

        Filter with(String newView, LocalDate newDate) { return new Filter(newView, newDate, scope, events, deadlines, ""); }

        String link(String newView, LocalDate newDate, String pick) {
            StringBuilder url = new StringBuilder("/lich?xem=").append(newView).append("&ngay=").append(newDate);
            if (!scope.equals("toi")) url.append("&pham-vi=").append(scope);
            if (!events) url.append("&su-kien=0");
            if (!deadlines) url.append("&han=0");
            if (!pick.isBlank()) url.append("&chon=").append(URLEncoder.encode(pick, StandardCharsets.UTF_8));
            return url.toString();
        }

        String toggled(boolean newEvents, boolean newDeadlines) {
            return new Filter(view, date, scope, newEvents, newDeadlines, selected).href();
        }

        String scoped(String newScope) { return new Filter(view, date, newScope, events, deadlines, "").href(); }
    }

    /** Toàn bộ dữ liệu một màn lịch công tác cho người xem {@code uid} tại thời điểm {@code now}. */
    public static Map<String, Object> view(List<JsonObject> allEvents, List<JsonObject> tasks, Filter f, String uid, LocalDateTime now) {
        LocalDate today = now.toLocalDate();
        List<JsonObject> events = visibleTo(allEvents, uid);
        List<JsonObject> scoped = events.stream()
            .filter(event -> f.scope().equals("toi") || !personal(event))
            .sorted(Comparator.comparing(event -> J.s(event, "start"))).toList();
        List<JsonObject> shown = f.events() ? scoped : List.of();
        List<JsonObject> due = !f.deadlines() ? List.of() : tasks.stream()
            .filter(task -> !J.s(task, "st").equals("done") && !J.s(task, "st").equals("draft") && !J.s(task, "due").isBlank())
            .filter(task -> f.scope().equals("chung") || uid.equals(J.s(task, "owner")) || uid.equals(J.s(task, "assigner"))
                || J.contains(J.a(task, "collab"), uid))
            .sorted(Comparator.comparing(task -> J.s(task, "due"))).toList();
        Map<String, List<String>> conflicts = conflicts(events, uid);

        LocalDate monday = f.date().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate first = f.date().withDayOfMonth(1);
        LocalDate from;
        LocalDate to;
        LocalDate prev;
        LocalDate next;
        String title;
        switch (f.view()) {
            case "ngay" -> {
                from = f.date(); to = f.date().plusDays(1); prev = f.date().minusDays(1); next = f.date().plusDays(1);
                title = WEEKDAYS[f.date().getDayOfWeek().getValue() - 1] + ", " + DMY.format(f.date());
            }
            case "thang" -> {
                from = first; to = first.plusMonths(1); prev = first.minusMonths(1); next = first.plusMonths(1);
                title = "Tháng " + first.getMonthValue() + "/" + first.getYear();
            }
            default -> {
                from = monday; to = monday.plusDays(7); prev = monday.minusWeeks(1); next = monday.plusWeeks(1);
                title = "Tuần " + monday.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR) + " · " + DM.format(monday) + " – "
                    + DM.format(monday.plusDays(6)) + "/" + monday.plusDays(6).getYear();
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("view", f.view());
        result.put("title", title);
        result.put("date", f.date().toString());
        result.put("count", shown.stream().filter(event -> overlaps(event, from.atStartOfDay(), to.atStartOfDay())).count());
        result.put("back", f.href());
        result.put("close", f.with(f.view(), f.date()).href());
        result.put("nav", Map.of("prev", f.with(f.view(), prev).href(), "next", f.with(f.view(), next).href(),
            "today", f.with(f.view(), today).href(), "current", !today.isBefore(from) && today.isBefore(to)));
        List<Map<String, Object>> views = new ArrayList<>();
        VIEWS.forEach((key, label) -> views.add(Map.of("key", key, "label", label, "on", key.equals(f.view()),
            "href", f.with(key, f.date()).href())));
        result.put("views", views);
        List<Map<String, Object>> scopes = new ArrayList<>();
        SCOPES.forEach((key, label) -> scopes.add(Map.of("key", key, "label", label, "on", key.equals(f.scope()), "href", f.scoped(key))));
        result.put("scopes", scopes);
        result.put("toggles", Map.of(
            "events", Map.of("on", f.events(), "href", f.toggled(!f.events(), f.deadlines())),
            "deadlines", Map.of("on", f.deadlines(), "href", f.toggled(f.events(), !f.deadlines()))));

        switch (f.view()) {
            case "ngay" -> result.put("grid", grid(List.of(f.date()), shown, due, conflicts, f, uid, now));
            case "thang" -> result.put("month", month(first, shown, due, conflicts, f, uid, today));
            case "ds" -> result.put("agenda", list(monday, shown, due, conflicts, f, today, uid));
            default -> {
                List<LocalDate> week = new ArrayList<>();
                for (int i = 0; i < 7; i++) week.add(monday.plusDays(i));
                result.put("grid", grid(week, shown, due, conflicts, f, uid, now));
            }
        }
        result.put("mini", mini(first, scoped, f, today));
        result.put("pending", pending(events, uid, now, f));
        result.put("conflictsToday", events.stream()
            .filter(event -> conflicts.containsKey(J.s(event, "id")) && overlaps(event, today.atStartOfDay(), today.plusDays(1).atStartOfDay()))
            .sorted(Comparator.comparing(event -> J.s(event, "start")))
            .map(event -> Views.hm(J.s(event, "start")) + "–" + Views.hm(J.s(event, "end")) + " " + J.s(event, "title")).toList());
        result.put("selected", selected(events, f.selected(), conflicts, uid));
        return result;
    }

    /** Sự kiện diễn ra trong ngày, sắp theo giờ bắt đầu. Kèm phản hồi của người xem (dùng ở Tổng quan). */
    public static List<Map<String, Object>> on(List<JsonObject> events, LocalDate day, String uid) {
        return visibleTo(events, uid).stream()
            .filter(event -> overlaps(event, day.atStartOfDay(), day.plusDays(1).atStartOfDay()))
            .sorted(Comparator.comparing(event -> J.s(event, "start")))
            .map(event -> {
                Map<String, Object> row = Views.map(event);
                row.put("time", timeRange(J.s(event, "start"), J.s(event, "end")));
        row.put("multiDay", !start(event).toLocalDate().equals(end(event).toLocalDate()));
                row.put("mine", J.o(event, "resp").has(uid) ? J.s(J.o(event, "resp"), uid) : "");
                return row;
            }).toList();
    }

    /**
     * Dữ liệu trang chi tiết một sự kiện cho người xem {@code uid}: thông tin sự kiện, danh sách lịch trùng giờ,
     * phản hồi của người xem và quyền phản hồi/sửa. Trả {@code null} khi không có sự kiện hoặc đó là lịch riêng
     * tư của người khác (Servlet trả 404 để không lộ là sự kiện có tồn tại).
     */
    public static Map<String, Object> detail(List<JsonObject> allEvents, String id, String uid) {
        List<JsonObject> events = visibleTo(allEvents, uid);
        return selected(events, id == null ? "" : id.trim(), conflicts(events, uid), uid);
    }

    /**
     * Lịch riêng tư (scope = personal) chỉ chủ lịch xem được: người chủ trì hoặc người tạo.
     * Lịch chung (shared) giữ nguyên quyền xem mà service đã lọc (chủ trì, người tạo, người được mời).
     */
    public static boolean visible(JsonObject event, String uid) {
        if (!personal(event)) return true;
        return uid != null && !uid.isBlank() && (uid.equals(J.s(event, "host")) || uid.equals(J.s(event, "createdBy")));
    }

    /** Lịch cá nhân khi scope = personal; mọi giá trị khác (kể cả để trống ở dữ liệu cũ) coi là lịch chung. */
    private static boolean personal(JsonObject event) {
        return J.s(event, "scope").equals("personal");
    }

    private static List<JsonObject> visibleTo(List<JsonObject> events, String uid) {
        return events.stream().filter(event -> visible(event, uid)).toList();
    }

    /** Đọc tham số ngày; sai định dạng thì lấy ngày hôm nay. */
    public static LocalDate anchor(String raw, LocalDate today) {
        if (raw == null || raw.isBlank()) return today;
        try {
            return LocalDate.parse(raw);
        } catch (DateTimeParseException invalid) {
            return today;
        }
    }

    private static Map<String, Object> grid(List<LocalDate> days, List<JsonObject> events, List<JsonObject> due,
            Map<String, List<String>> conflicts, Filter f, String uid, LocalDateTime now) {
        List<Map<String, Object>> columns = new ArrayList<>();
        for (LocalDate day : days) {
            Map<String, Object> column = header(day, now.toLocalDate());
            column.put("href", f.with("ngay", day).href());
            column.put("blocks", blocks(day, events, conflicts, f, uid));
            column.put("deadlines", deadlines(day, due));
            columns.add(column);
        }
        List<Map<String, Object>> hours = new ArrayList<>();
        for (int hour = 0; hour < 24; hour++) hours.add(Map.of("label", String.format("%02d:00", hour), "row", hour * 4 + 1));
        boolean showsToday = days.contains(now.toLocalDate());
        return Map.of("days", columns, "cols", days.size(), "hours", hours,
            "nowRow", showsToday ? now.getHour() * 4 + now.getMinute() / 15 + 1 : 0);
    }

    private static List<Map<String, Object>> blocks(LocalDate day, List<JsonObject> events,
            Map<String, List<String>> conflicts, Filter f, String uid) {
        LocalDateTime dayStart = day.atStartOfDay();
        LocalDateTime dayEnd = day.plusDays(1).atStartOfDay();
        List<Map<String, Object>> blocks = new ArrayList<>();
        for (JsonObject event : events) {
            if (!overlaps(event, dayStart, dayEnd)) continue;
            LocalDateTime start = max(start(event), dayStart);
            LocalDateTime end = min(end(event), dayEnd);
            int row = (int) Duration.between(dayStart, start).toMinutes() / 15 + 1;
            int span = Math.max(2, (int) Math.ceil(Duration.between(start, end).toMinutes() / 15.0));
            span = Math.min(span, SLOTS - row + 1);
            Map<String, Object> block = item(event, conflicts, f, uid);
            block.put("row", row);
            block.put("span", span);
            block.put("startMin", (int) Duration.between(dayStart, start).toMinutes());
            block.put("endMin", (int) Duration.between(dayStart, end).toMinutes());
            blocks.add(block);
        }
        // Chia làn cho các sự kiện chồng giờ: mỗi cụm chồng nhau chia đều bề ngang (tối đa 4 làn).
        List<Map<String, Object>> cluster = new ArrayList<>();
        List<Integer> laneEnds = new ArrayList<>();
        int clusterEnd = 0;
        for (Map<String, Object> block : blocks) {
            int start = (int) block.remove("startMin");
            int end = Math.max((int) block.remove("endMin"), start + 30);
            if (!cluster.isEmpty() && start >= clusterEnd) {
                assignLanes(cluster, laneEnds.size());
                cluster.clear();
                laneEnds.clear();
            }
            int lane = 0;
            while (lane < laneEnds.size() && laneEnds.get(lane) > start) lane++;
            if (lane == laneEnds.size()) laneEnds.add(end); else laneEnds.set(lane, end);
            block.put("lane", lane);
            clusterEnd = cluster.isEmpty() ? end : Math.max(clusterEnd, end);
            cluster.add(block);
        }
        assignLanes(cluster, laneEnds.size());
        return blocks;
    }

    private static void assignLanes(List<Map<String, Object>> cluster, int count) {
        int lanes = Math.min(MAX_LANES, Math.max(1, count));
        for (Map<String, Object> block : cluster) {
            block.put("lane", "ln-" + lanes + "-" + Math.min(lanes, (int) block.get("lane") + 1));
        }
    }

    private static Map<String, Object> month(LocalDate first, List<JsonObject> events, List<JsonObject> due,
            Map<String, List<String>> conflicts, Filter f, String uid, LocalDate today) {
        LocalDate start = first.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        List<Map<String, Object>> cells = new ArrayList<>();
        for (int i = 0; i < 42; i++) {
            LocalDate day = start.plusDays(i);
            List<Map<String, Object>> items = new ArrayList<>();
            for (JsonObject event : events) {
                if (!overlaps(event, day.atStartOfDay(), day.plusDays(1).atStartOfDay())) continue;
                items.add(item(event, conflicts, f, uid));
            }
            items.addAll(deadlines(day, due));
            Map<String, Object> cell = new LinkedHashMap<>();
            cell.put("date", day.toString());
            cell.put("n", day.getDayOfMonth());
            cell.put("out", day.getMonthValue() != first.getMonthValue());
            cell.put("today", day.equals(today));
            cell.put("sel", day.equals(f.date()));
            cell.put("label", WEEKDAYS[i % 7] + ", " + DMY.format(day) + ", " + items.size() + " mục");
            cell.put("items", items.subList(0, Math.min(3, items.size())));
            cell.put("more", Math.max(0, items.size() - 3));
            cell.put("href", f.with("ngay", day).href());
            cells.add(cell);
        }
        return Map.of("dows", List.of(SHORT), "cells", cells);
    }

    private static List<Map<String, Object>> list(LocalDate monday, List<JsonObject> events, List<JsonObject> due,
            Map<String, List<String>> conflicts, Filter f, LocalDate today, String uid) {
        List<Map<String, Object>> days = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            LocalDate day = monday.plusDays(i);
            List<Map<String, Object>> items = new ArrayList<>();
            for (JsonObject event : events) {
                if (!overlaps(event, day.atStartOfDay(), day.plusDays(1).atStartOfDay())) continue;
                Map<String, Object> row = item(event, conflicts, f, uid);
                row.put("tag", J.s(event, "status").equals("cancelled") ? "Đã hủy"
                    : personal(event) ? "Cá nhân" : "Lịch chung");
                items.add(row);
            }
            items.addAll(deadlines(day, due));
            items.sort(Comparator.comparing(row -> String.valueOf(row.get("sort"))));
            Map<String, Object> group = header(day, today);
            group.put("items", items);
            group.put("none", items.isEmpty());
            group.put("href", f.with("ngay", day).href());
            days.add(group);
        }
        return days;
    }

    private static Map<String, Object> mini(LocalDate first, List<JsonObject> events, Filter f, LocalDate today) {
        LocalDate start = first.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        List<Map<String, Object>> cells = new ArrayList<>();
        for (int i = 0; i < 42; i++) {
            LocalDate day = start.plusDays(i);
            boolean has = events.stream().anyMatch(event -> !J.s(event, "status").equals("cancelled")
                && overlaps(event, day.atStartOfDay(), day.plusDays(1).atStartOfDay()));
            cells.add(Map.of("n", day.getDayOfMonth(), "out", day.getMonthValue() != first.getMonthValue(),
                "today", day.equals(today), "sel", day.equals(f.date()), "has", has,
                "label", WEEKDAYS[i % 7] + ", " + DMY.format(day) + (has ? ", có lịch" : ""),
                "href", f.with(f.view(), day).href()));
        }
        return Map.of("title", "Tháng " + first.getMonthValue() + "/" + first.getYear(), "dows", List.of(SHORT), "cells", cells,
            "prev", f.with(f.view(), first.minusMonths(1)).href(), "next", f.with(f.view(), first.plusMonths(1)).href());
    }

    private static List<Map<String, Object>> pending(List<JsonObject> events, String uid, LocalDateTime now, Filter f) {
        return events.stream()
            .filter(event -> awaiting(event, uid) && end(event).isAfter(now))
            .sorted(Comparator.comparing(event -> J.s(event, "start")))
            .map(event -> {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("id", J.s(event, "id"));
                row.put("title", J.s(event, "title"));
                row.put("start", J.s(event, "start"));
                row.put("place", J.s(event, "place"));
                row.put("href", f.link(f.view(), start(event).toLocalDate(), J.s(event, "id")));
                return row;
            }).toList();
    }

    private static Map<String, Object> selected(List<JsonObject> events, String id, Map<String, List<String>> conflicts, String uid) {
        if (id.isBlank()) return null;
        JsonObject event = events.stream().filter(candidate -> J.s(candidate, "id").equals(id)).findFirst().orElse(null);
        if (event == null) return null;
        Map<String, Object> row = Views.map(event);
        boolean cancelled = J.s(event, "status").equals("cancelled");
        row.put("time", timeRange(J.s(event, "start"), J.s(event, "end")));
        row.put("multiDay", !start(event).toLocalDate().equals(end(event).toLocalDate()));
        row.put("conflictWith", cancelled ? List.of() : conflicts.getOrDefault(id, List.of()));
        row.put("myResponse", J.o(event, "resp").has(uid) ? J.s(J.o(event, "resp"), uid) : "");
        row.put("canRespond", !cancelled && J.contains(J.a(event, "att"), uid) && !uid.equals(J.s(event, "host")));
        row.put("organiser", uid.equals(J.s(event, "host")) || uid.equals(J.s(event, "createdBy")));
        return row;
    }

    /**
     * Mã sự kiện → tên các sự kiện trùng giờ với nó, chỉ xét lịch người xem tham dự và chưa từ chối.
     * Hai khoảng [a.start, a.end) và [b.start, b.end) trùng khi a.start &lt; b.end và b.start &lt; a.end,
     * nên lịch kết thúc 09:00 và lịch bắt đầu 09:00 (sát mép) không bị tính là trùng.
     */
    private static Map<String, List<String>> conflicts(List<JsonObject> events, String uid) {
        List<JsonObject> mine = events.stream().filter(event -> !J.s(event, "status").equals("cancelled")
            && (uid.equals(J.s(event, "host")) || J.contains(J.a(event, "att"), uid))
            && !"declined".equals(J.s(J.o(event, "resp"), uid))).toList();
        Map<String, List<String>> result = new HashMap<>();
        for (JsonObject a : mine) {
            for (JsonObject b : mine) {
                if (a == b || !start(a).isBefore(end(b)) || !start(b).isBefore(end(a))) continue;
                result.computeIfAbsent(J.s(a, "id"), key -> new ArrayList<>()).add(J.s(b, "title"));
            }
        }
        return result;
    }

    private static String timeRange(String startRaw, String endRaw) {
        LocalDateTime s = Views.parse(startRaw, LocalTime.MIN);
        LocalDateTime e = Views.parse(endRaw, LocalTime.MIN);
        if (s != null && e != null && !s.toLocalDate().equals(e.toLocalDate())) {
            return Views.dt(startRaw) + " – " + Views.dt(endRaw);
        }
        return Views.hm(startRaw) + "–" + Views.hm(endRaw);
    }

    private static Map<String, Object> item(JsonObject event, Map<String, List<String>> conflicts, Filter f, String uid) {
        String id = J.s(event, "id");
        StringBuilder cls = new StringBuilder("evt");
        if (J.s(event, "status").equals("cancelled")) cls.append(" cancelled");
        else if (conflicts.containsKey(id)) cls.append(" conflict");
        if (!uid.isBlank() && awaiting(event, uid)) cls.append(" pending");
        if (id.equals(f.selected())) cls.append(" sel");
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", id);
        row.put("kind", "event");
        row.put("title", J.s(event, "title"));
        row.put("time", timeRange(J.s(event, "start"), J.s(event, "end")));
        row.put("multiDay", !start(event).toLocalDate().equals(end(event).toLocalDate()));
        row.put("place", J.s(event, "place"));
        row.put("status", J.s(event, "status"));
        row.put("cls", cls.toString());
        row.put("sort", J.s(event, "start"));
        row.put("href", f.link(f.view(), f.date(), id));
        // Tên các lịch trùng giờ, để ô lịch ghi rõ "Trùng giờ với ..." thay vì chỉ có viền đỏ.
        row.put("clash", cls.indexOf(" conflict") < 0 ? "" : String.join("; ", conflicts.get(id)));
        return row;
    }

    private static List<Map<String, Object>> deadlines(LocalDate day, List<JsonObject> due) {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (JsonObject task : due) {
            LocalDateTime at = Views.parse(J.s(task, "due"), LocalTime.of(17, 0));
            if (at == null || !at.toLocalDate().equals(day)) continue;
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", J.s(task, "id"));
            row.put("kind", "task");
            row.put("title", J.s(task, "title"));
            row.put("time", "Hạn " + Views.hm(J.s(task, "due")));
            row.put("place", "Hạn công việc");
            row.put("tag", "Công việc");
            row.put("cls", "evt task");
            row.put("sort", at.toString());
            row.put("href", "/cong-viec/chi-tiet?id=" + URLEncoder.encode(J.s(task, "id"), StandardCharsets.UTF_8));
            rows.add(row);
        }
        return rows;
    }

    private static Map<String, Object> header(LocalDate day, LocalDate today) {
        int index = day.getDayOfWeek().getValue() - 1;
        Map<String, Object> header = new LinkedHashMap<>();
        header.put("date", day.toString());
        header.put("weekday", WEEKDAYS[index]);
        header.put("abbr", SHORT[index]);
        header.put("label", DM.format(day));
        header.put("today", day.equals(today));
        header.put("weekend", index >= 5);
        return header;
    }

    private static boolean awaiting(JsonObject event, String uid) {
        return !J.s(event, "status").equals("cancelled") && J.contains(J.a(event, "att"), uid)
            && !uid.equals(J.s(event, "host"))
            && !Set.of("accepted", "declined").contains(J.s(J.o(event, "resp"), uid));
    }

    private static LocalDateTime start(JsonObject event) {
        LocalDateTime start = Views.parse(J.s(event, "start"), LocalTime.MIN);
        return start == null ? LocalDateTime.MIN : start;
    }

    private static LocalDateTime end(JsonObject event) {
        LocalDateTime end = Views.parse(J.s(event, "end"), LocalTime.MIN);
        LocalDateTime start = start(event);
        return end == null || end.isBefore(start) ? start : end;
    }

    private static boolean overlaps(JsonObject event, LocalDateTime from, LocalDateTime to) {
        if (Views.parse(J.s(event, "start"), LocalTime.MIN) == null) return false;
        LocalDateTime start = start(event);
        LocalDateTime end = end(event);
        return start.isBefore(to) && (!start.isBefore(from) || end.isAfter(from));
    }

    private static LocalDateTime max(LocalDateTime a, LocalDateTime b) { return a.isAfter(b) ? a : b; }

    private static LocalDateTime min(LocalDateTime a, LocalDateTime b) { return a.isBefore(b) ? a : b; }

    private static Map<String, String> ordered(String... pairs) {
        Map<String, String> map = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) map.put(pairs[i], pairs[i + 1]);
        return map;
    }
}
