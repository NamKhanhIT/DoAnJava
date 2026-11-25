package vn.ubnd.doan.model;

import com.google.gson.JsonObject;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.IsoFields;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import vn.ubnd.doan.service.J;

/** Lịch công tác theo ngày và theo tuần (Thứ Hai đến Chủ nhật). */
public final class Agenda {
    private static final String[] WEEKDAYS = {"Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy", "Chủ nhật"};
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM");

    private Agenda() {}

    /** Sự kiện diễn ra trong ngày, sắp theo giờ bắt đầu. Kèm phản hồi của người xem. */
    public static List<Map<String, Object>> on(List<JsonObject> events, LocalDate day, String uid) {
        LocalDateTime from = day.atStartOfDay();
        LocalDateTime to = day.plusDays(1).atStartOfDay();
        return events.stream()
            .filter(event -> overlaps(event, from, to))
            .sorted(Comparator.comparing(event -> J.s(event, "start")))
            .map(event -> decorate(event, uid))
            .toList();
    }

    /** Lưới một tuần chứa ngày {@code anchor}. */
    public static Map<String, Object> week(List<JsonObject> events, LocalDate anchor, LocalDate today, String uid) {
        LocalDate monday = anchor.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        List<Map<String, Object>> days = new ArrayList<>();
        int total = 0;
        for (int i = 0; i < 7; i++) {
            LocalDate day = monday.plusDays(i);
            List<Map<String, Object>> items = on(events, day, uid);
            total += items.size();
            Map<String, Object> cell = new LinkedHashMap<>();
            cell.put("date", day.toString());
            cell.put("weekday", WEEKDAYS[i]);
            cell.put("label", DAY.format(day));
            cell.put("today", day.equals(today));
            cell.put("weekend", i >= 5);
            cell.put("events", items);
            days.add(cell);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("days", days);
        result.put("total", total);
        result.put("number", monday.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR));
        result.put("title", "Tuần " + monday.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR) + " · "
            + DAY.format(monday) + " – " + DAY.format(monday.plusDays(6)) + "/" + monday.plusDays(6).getYear());
        result.put("prev", monday.minusWeeks(1).toString());
        result.put("next", monday.plusWeeks(1).toString());
        result.put("current", !today.isBefore(monday) && today.isBefore(monday.plusDays(7)));
        return result;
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

    private static boolean overlaps(JsonObject event, LocalDateTime from, LocalDateTime to) {
        LocalDateTime start = Views.parse(J.s(event, "start"), LocalTime.MIN);
        LocalDateTime end = Views.parse(J.s(event, "end"), LocalTime.MIN);
        if (start == null) return false;
        if (end == null || end.isBefore(start)) end = start;
        return start.isBefore(to) && (!start.isBefore(from) || end.isAfter(from));
    }

    private static Map<String, Object> decorate(JsonObject event, String uid) {
        Map<String, Object> row = Views.map(event);
        row.put("time", Views.hm(J.s(event, "start")) + "–" + Views.hm(J.s(event, "end")));
        row.put("mine", J.o(event, "resp").has(uid) ? J.s(J.o(event, "resp"), uid) : "");
        return row;
    }
}
