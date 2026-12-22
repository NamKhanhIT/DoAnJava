package vn.ubnd.doan.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import vn.ubnd.doan.service.J;

/**
 * Chuyển dữ liệu JSON của workspace thành giá trị cho JSP và định dạng ngày giờ Việt Nam.
 * Các hàm tĩnh public cũng được đăng ký làm hàm EL trong {@code WEB-INF/ui.tld}.
 */
public final class Views {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private Views() {}

    /** Chuyển JsonElement thành Map/List/chuỗi/số để EL đọc được. */
    public static Object of(JsonElement value) {
        if (value == null || value.isJsonNull()) return null;
        if (value.isJsonObject()) {
            Map<String, Object> result = new LinkedHashMap<>();
            for (var entry : value.getAsJsonObject().entrySet()) result.put(entry.getKey(), of(entry.getValue()));
            return result;
        }
        if (value.isJsonArray()) {
            List<Object> result = new ArrayList<>();
            for (JsonElement element : value.getAsJsonArray()) result.add(of(element));
            return result;
        }
        var primitive = value.getAsJsonPrimitive();
        if (primitive.isBoolean()) return primitive.getAsBoolean();
        if (primitive.isNumber()) return primitive.getAsNumber();
        return primitive.getAsString();
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Object> map(JsonObject value) {
        return (Map<String, Object>) of(value);
    }

    public static List<JsonObject> rows(JsonArray array) {
        List<JsonObject> list = new ArrayList<>();
        if (array == null) return list;
        for (JsonElement item : array) if (item.isJsonObject()) list.add(item.getAsJsonObject());
        return list;
    }

    /** Đọc "2026-10-30", "2026-10-30T17:00" hoặc có giây. Trả null nếu trống hoặc sai định dạng. */
    public static LocalDateTime parse(String value, LocalTime dateOnlyTime) {
        if (value == null || value.isBlank()) return null;
        try {
            return value.length() == 10 ? LocalDate.parse(value).atTime(dateOnlyTime) : LocalDateTime.parse(value);
        } catch (DateTimeParseException invalid) {
            return null;
        }
    }

    /** Phần ngày của một giá trị ngày giờ; null nếu trống hoặc sai định dạng. */
    public static LocalDate day(String value) {
        LocalDateTime time = parse(value, LocalTime.MIN);
        return time == null ? null : time.toLocalDate();
    }

    /** Hàm EL ui:dt — ngày giờ đầy đủ dd/MM/yyyy HH:mm, hoặc chỉ ngày nếu giá trị là ngày. */
    public static String dt(Object raw) {
        String value = raw == null ? "" : raw.toString();
        if (value.length() == 10) return d(value);
        LocalDateTime time = parse(value, LocalTime.MIN);
        return time == null ? value : DATE_TIME.format(time);
    }

    /** Hàm EL ui:d — chỉ ngày dd/MM/yyyy. */
    public static String d(Object raw) {
        String value = raw == null ? "" : raw.toString();
        LocalDateTime time = parse(value, LocalTime.MIN);
        return time == null ? value : DATE.format(time);
    }

    /** Hàm EL ui:hm — giờ phút. */
    public static String hm(Object raw) {
        LocalDateTime time = parse(raw == null ? "" : raw.toString(), LocalTime.MIN);
        return time == null ? "" : TIME.format(time);
    }

    /** Hàm EL ui:initials — chữ cái đầu của họ và tên ("Hoàng Minh Đức" → "HĐ"). */
    public static String initials(Object raw) {
        String name = raw == null ? "" : raw.toString().trim();
        if (name.isEmpty()) return "?";
        String[] parts = name.split("\\s+");
        String last = parts[parts.length - 1];
        if (parts.length == 1) return last.substring(0, 1).toUpperCase();
        return (parts[0].substring(0, 1) + last.substring(0, 1)).toUpperCase();
    }

    /** Hàm EL ui:given — tên gọi (từ cuối của họ tên) để chào: "Hoàng Minh Đức" → "Đức". */
    public static String given(Object raw) {
        String name = raw == null ? "" : raw.toString().trim();
        int space = name.lastIndexOf(' ');
        return space < 0 ? name : name.substring(space + 1);
    }

    /** Hàm EL ui:pct — phần trăm an toàn để dùng trong thuộc tính width của SVG. */
    public static int pct(Object raw) {
        try {
            int value = (int) Math.round(Double.parseDouble(String.valueOf(raw)));
            return Math.max(0, Math.min(100, value));
        } catch (NumberFormatException invalid) {
            return 0;
        }
    }

    /** Hàm EL ui:token — sinh mã commandId riêng cho từng biểu mẫu trên cùng một trang. */
    public static String token() {
        return J.token();
    }

    /** Mô tả tương đối của hạn so với hiện tại: "Trễ 2 ngày", "Còn 5 giờ", "Hôm nay 17:00". */
    public static String relative(LocalDateTime due, LocalDateTime now) {
        if (due == null) return "Chưa có hạn";
        Duration gap = Duration.between(now, due);
        boolean late = gap.isNegative();
        long minutes = Math.abs(gap.toMinutes());
        String amount;
        if (minutes < 60) amount = Math.max(minutes, 1) + " phút";
        else if (minutes < 48 * 60) amount = (minutes / 60) + " giờ";
        else amount = (minutes / (60 * 24)) + " ngày";
        return late ? "Trễ " + amount : "Còn " + amount;
    }

    /** Tên đơn vị hiện trên menu: xã của người đăng nhập (dữ liệu đã lọc chỉ còn xã đó), hoặc khu quản trị. */
    public static Map<String, String> tenant(JsonObject workspace, JsonObject account) {
        if (J.s(account, "role").equals("admin")) return Map.of("name", "Phần mềm Quản lý công vụ", "province", "Quản trị các xã");
        List<JsonObject> communes = rows(J.a(workspace, "communes"));
        if (communes.isEmpty()) return Map.of("name", "Phần mềm Quản lý công vụ", "province", "");
        JsonObject commune = communes.get(0);
        String name = J.s(commune, "display").isBlank() ? J.s(commune, "name") : J.s(commune, "display");
        return Map.of("name", name, "province", J.s(commune, "province"));
    }
}
