package vn.ubnd.doan.service;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import vn.ubnd.doan.model.NgayLamViec;
import vn.ubnd.doan.model.Views;

// Bản tin buổi sáng và tổng kết cuối tuần
final class Digest {
    static final LocalTime WEEKLY_AT = LocalTime.of(16, 30);
    static final int LATE_MINUTES = 30; // máy chủ bật lại muộn hơn thì bỏ, không gửi bù

    private final WorkspaceService s;

    Digest(WorkspaceService service) { s = service; }

    // Trả về số bản tin đã gửi
    int run() throws IOException {
        LocalDateTime now = s.businessNow();
        Map<String, String> marks = new TreeMap<>();
        List<JsonObject> notes = new ArrayList<>();
        for (JsonElement raw : s.list("users")) {
            JsonObject u = raw.getAsJsonObject();
            if (!s.active(u) || s.admin(u) || s.communePaused(u)) continue;
            String uid = J.s(u, "id");
            JsonObject prefs = s.thongBao.prefsOf(uid), digest = J.o(prefs, "digest");
            if (!ThongBao.groupOn(prefs, "digest")) continue;
            if (J.b(digest, "daily") && workingDay(u, now.toLocalDate()) && isTime(uid + ":ngay", time(J.s(digest, "at")), now)) {
                marks.put(uid + ":ngay", now.toLocalDate().toString());
                add(notes, u, "Bản tin sáng", morning(u, now));
            }
            if (J.b(digest, "weekly") && now.getDayOfWeek() == DayOfWeek.FRIDAY && isTime(uid + ":tuan", WEEKLY_AT, now)) {
                marks.put(uid + ":tuan", now.toLocalDate().toString());
                add(notes, u, "Tổng kết tuần", week(u, now));
            }
        }
        if (marks.isEmpty()) return 0;
        JsonObject backup = s.state().deepCopy();
        try {
            marks.forEach((key, day) -> J.o(s.state(), "digestSent").addProperty(key, day));
            notes.forEach(n -> s.list("notifs").add(n));
            s.save();
        } catch (IOException failure) { s.restore(backup); throw failure; }
        return notes.size();
    }

    private boolean isTime(String key, LocalTime at, LocalDateTime now) {
        LocalDateTime start = now.toLocalDate().atTime(at);
        return !now.isBefore(start) && now.isBefore(start.plusMinutes(LATE_MINUTES))
            && !J.s(J.o(s.state(), "digestSent"), key).equals(now.toLocalDate().toString());
    }

    private static LocalTime time(String value) {
        try {
            return LocalTime.parse(value);
        } catch (RuntimeException invalid) {
            return LocalTime.of(7, 30);
        }
    }

    private boolean workingDay(JsonObject u, LocalDate day) {
        return NgayLamViec.laNgayLam(day, NgayLamViec.ngayNghi(J.o(J.o(s.state(), "orgSettings"), s.tenant(u))));
    }

    private void add(List<JsonObject> notes, JsonObject u, String title, List<String> lines) {
        if (lines.isEmpty()) return; // không có gì để báo thì không gửi
        notes.add(J.obj("id", "n_" + UUID.randomUUID(), "to", J.s(u, "id"), "type", "digest", "title",
            title + ": " + lines.get(0),
            "body", String.join(". ", lines.subList(1, lines.size())), "at", s.now(), "read", false, "tenantId", s.tenant(u),
            "target", J.obj("kind", "mine", "id", "")));
    }

    private List<String> morning(JsonObject u, LocalDateTime now) {
        int today = 0, late = 0, review = 0, meetings = 0;
        for (JsonObject t : tasks(u)) {
            String status = J.s(t, "st");
            if (status.equals("review") && s.congViec.approver(u, t)) review++;
            if (!J.s(t, "owner").equals(J.s(u, "id")) || !Set.of("todo", "doing").contains(status)) continue;
            LocalDateTime due = Views.parse(J.s(t, "due"), LocalTime.of(23, 59));
            if (due == null) continue;
            if (due.isBefore(now)) late++;
            else if (due.toLocalDate().equals(now.toLocalDate())) today++;
        }
        for (JsonElement raw : s.list("events")) {
            JsonObject e = raw.getAsJsonObject();
            if (s.lichHop.canSeeEvent(u, e) && !J.s(e, "status").equals("cancelled")
                && now.toLocalDate().equals(Views.day(J.s(e, "start"))))
                meetings++;
        }
        return lines(late, " việc trễ hạn", today, " việc đến hạn hôm nay", review, " việc chờ bạn duyệt", meetings,
            " lịch trong ngày");
    }

    private List<String> week(JsonObject u, LocalDateTime now) {
        LocalDate monday = now.toLocalDate().with(DayOfWeek.MONDAY);
        int done = 0, open = 0, late = 0;
        for (JsonObject t : tasks(u)) {
            // việc mình làm và việc mình giao
            if (!J.s(t, "owner").equals(J.s(u, "id")) && !J.s(t, "assigner").equals(J.s(u, "id"))) continue;
            LocalDate finished = Views.day(J.s(t, "completedAt"));
            if (J.s(t, "st").equals("done")) {
                if (finished != null && !finished.isBefore(monday)) done++;
                continue;
            }
            open++;
            LocalDateTime due = Views.parse(J.s(t, "due"), LocalTime.of(23, 59));
            if (due != null && due.isBefore(now)) late++;
        }
        return lines(done, " việc xong trong tuần", open, " việc còn mở", late, " việc trễ hạn");
    }

    private List<JsonObject> tasks(JsonObject u) {
        List<JsonObject> rows = new ArrayList<>();
        for (JsonElement raw : s.list("tasks")) {
            JsonObject t = raw.getAsJsonObject();
            if (!J.s(t, "st").equals("draft") && s.congViec.canSeeTask(u, t)) rows.add(t);
        }
        return rows;
    }

    // Chỉ giữ những số khác 0
    private static List<String> lines(Object... pairs) {
        List<String> result = new ArrayList<>();
        for (int i = 0; i < pairs.length; i += 2) if ((int) pairs[i] > 0) result.add(pairs[i] + (String) pairs[i + 1]);
        return result;
    }
}
