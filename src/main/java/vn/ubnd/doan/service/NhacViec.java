package vn.ubnd.doan.service;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

// Nhắc việc theo lịch riêng và nhắc hạn tự động
final class NhacViec {
    private final WorkspaceService s;
    private static final Map<String, String> TASK_ALERTS = Map.of("overdue", "Công việc đã quá hạn: ",
        "h3", "Sắp đến hạn trong 3 giờ: ", "h24", "Sắp đến hạn trong 24 giờ: ", "d3", "Sắp đến hạn trong 3 ngày: ");
    private static final Map<String, String> DOC_ALERTS = Map.of("overdue", "Văn bản quá hạn mà chưa giao việc: ",
        "h3", "Văn bản còn dưới 3 giờ, chưa giao việc: ", "h24", "Văn bản còn dưới 24 giờ, chưa giao việc: ", "d3", "Văn bản còn dưới 3 ngày, chưa giao việc: ");

    NhacViec(WorkspaceService service) { s = service; }

    // Đặt giờ nhắc riêng cho một việc
    JsonElement setTaskReminder(JsonObject u, String taskId, JsonObject input) {
        JsonObject task = s.congViec.task(u, taskId);
        J.allow(input, "enabled", "startAt", "intervalMinutes");
        J.check(!J.s(task, "st").equals("draft") && !J.s(task, "st").equals("done"),
            409, "WORKFLOW_CONFLICT", "Chỉ đặt nhắc việc cho công việc đang thực hiện hoặc chờ duyệt.");
        J.check(input.has("enabled") && input.get("enabled").isJsonPrimitive() && input.getAsJsonPrimitive("enabled").isBoolean(),
            400, "VALIDATION", "Cần chọn bật hoặc tắt nhắc việc.");
        JsonObject rule;
        if (!J.b(input, "enabled")) rule = J.obj("enabled", false);
        else {
            String start = J.required(input, "startAt");
            LocalDateTime startTime = J.localMinute(start);
            J.check(!J.s(task, "due").isBlank() && startTime.isBefore(J.date(J.s(task, "due"), true)),
                400, "VALIDATION", "Giờ bắt đầu nhắc phải trước hạn công việc.");
            J.check(input.has("intervalMinutes") && input.get("intervalMinutes").isJsonPrimitive()
                && input.getAsJsonPrimitive("intervalMinutes").isNumber()
                && input.get("intervalMinutes").getAsString().matches("[0-9]+"),
                400, "VALIDATION", "Tần suất nhắc phải là số phút nguyên.");
            long interval = J.n(input, "intervalMinutes");
            J.check(interval >= 15 && interval <= 10080, 400, "VALIDATION", "Tần suất nhắc từ 15 đến 10080 phút.");
            rule = J.obj("enabled", true, "startAt", start, "intervalMinutes", interval);
        }
        JsonObject reminders = J.o(s.caiDat.personalPrefs(u), "taskReminders");
        JsonElement previous = reminders.get(taskId);
        if (previous == null || !previous.equals(rule)) J.o(J.o(s.state(), "reminderCursors"), J.s(u, "id")).remove(taskId);
        reminders.add(taskId, rule);
        return rule;
    }

    // Được gọi mỗi 30 giây để gửi nhắc việc
    int processReminders() throws IOException {
        LocalDateTime current = s.businessNow();
        int emitted = 0;
        List<JsonObject> pendingNotifs = new ArrayList<>();
        List<Runnable> cursorUpdates = new ArrayList<>();
        for (var entry : J.o(s.state(), "userPrefs").entrySet()) {
            JsonObject u = s.user(entry.getKey());
            if (!s.active(u) || s.admin(u) || s.communePaused(u) || !s.thongBao.wantsInApp(entry.getKey(), "due")
                || s.thongBao.inQuietHours(u))
                continue;
            JsonObject reminders = J.o(entry.getValue().getAsJsonObject(), "taskReminders");
            for (var ruleEntry : reminders.entrySet()) {
                try {
                    JsonObject rule = ruleEntry.getValue().getAsJsonObject();
                    if (!J.b(rule, "enabled")) continue;
                    JsonObject task = s.find("tasks", ruleEntry.getKey());
                    if (task == null || !s.congViec.canSeeTask(u, task) || Set.of("done", "draft").contains(J.s(task, "st"))
                        || J.s(task, "due").isBlank())
                        continue;
                    LocalDateTime start = J.localMinute(J.s(rule, "startAt")), due = J.date(J.s(task, "due"), true);
                    long interval = J.n(rule, "intervalMinutes");
                    if (current.isBefore(start) || current.isAfter(due) || interval < 15 || interval > 10080) continue;
                    long slot = Duration.between(start, current).toMinutes() / interval;
                    JsonObject cursors = J.o(J.o(s.state(), "reminderCursors"), J.s(u, "id"));
                    if (cursors.has(ruleEntry.getKey()) && J.n(J.o(cursors, ruleEntry.getKey()), "lastSlot") >= slot) continue;
                    cursorUpdates.add(() -> {
                        if (!J.o(s.state(), "reminderCursors").has(J.s(u, "id")))
                            J.o(s.state(), "reminderCursors").add(J.s(u, "id"), cursors);
                        cursors.add(ruleEntry.getKey(), J.obj("lastSlot", slot));
                    });
                    pendingNotifs.add(J.obj("id", "n_" + UUID.randomUUID(), "to", J.s(u, "id"), "type", "taskReminder",
                        "title", "Nhắc công việc: " + J.s(task, "title"),
                        "body", "Hạn công việc: " + vn.ubnd.doan.model.Views.dt(J.s(task, "due")) + ". Thông báo trong ứng dụng.",
                        "at", current.withSecond(0).withNano(0).toString(), "read", false, "tenantId", s.tenant(u),
                        "target", J.obj("kind", "task", "id", J.s(task, "id"))));
                    emitted++;
                } catch (RuntimeException ignored) { /* một bản ghi lỗi định dạng không làm dừng nhắc việc của người khác */ }
            }
        }
        if (emitted > 0) {
            JsonObject backup = s.state().deepCopy();
            try {
                cursorUpdates.forEach(Runnable::run);
                pendingNotifs.forEach(n -> s.list("notifs").add(n));
                s.save();
            } catch (IOException err) { s.restore(backup); throw err; }
        }
        return emitted;
    }

    // Mốc nhắc theo số phút còn lại đến hạn; trống nếu còn hơn 3 ngày
    private static String alertStep(long minutesLeft) {
        if (minutesLeft < 0) return "overdue";
        if (minutesLeft <= 180) return "h3";
        if (minutesLeft <= 1440) return "h24";
        return minutesLeft <= 4320 ? "d3" : "";
    }

    // Người này có đang nhận nhắc hạn trong ứng dụng không
    private boolean receivesAlerts(String uid) {
        JsonObject u = s.user(uid);
        return s.active(u) && !s.communePaused(u) && s.thongBao.wantsInApp(uid, "due") && !s.thongBao.inQuietHours(u);
    }

    // Công tắc nhắc việc (nhóm "remind") của một người
    private boolean remindOn(String uid, String key) {
        JsonObject prefs = s.thongBao.prefsOf(uid);
        return ThongBao.groupOn(prefs, "remind") && J.b(J.o(prefs, "remind"), key);
    }

    private JsonObject dueNote(String to, String title, JsonObject item, String kind) {
        return J.obj("id", "n_" + UUID.randomUUID(), "to", to, "type", "due", "title", title + J.s(item, "title"),
            "body", "Hạn xử lý: " + vn.ubnd.doan.model.Views.dt(J.s(item, "due")), "at", s.businessNow().withSecond(0).withNano(0)
                .toString(),
            "read", false, "tenantId", J.s(item, "tenantId"), "target", J.obj("kind", kind, "id", J.s(item, "id")));
    }

    // Người cần nhắc khi văn bản chưa giao việc
    private List<String> documentWatchers(JsonObject d) {
        for (JsonElement raw : J.a(d, "routes")) {
            JsonObject route = raw.getAsJsonObject();
            if (J.s(route, "role").equals("lead") && s.active(s.user(J.s(route, "to")))) return List.of(J.s(route, "to"));
        }
        List<String> watchers = new ArrayList<>();
        for (JsonElement raw : s.list("users"))
            if (s.has(raw.getAsJsonObject(), "assign", s.vanBan.docDept(d))
                && s.tenant(raw.getAsJsonObject()).equals(J.s(d, "tenantId")))
                watchers.add(J.s(raw.getAsJsonObject(), "id"));
        return watchers;
    }

    // Tự nhắc việc sắp đến hạn và quá hạn
    int processAutomaticAlerts() throws IOException {
        LocalDateTime current = s.businessNow();
        JsonObject alertCursors = J.o(s.state(), "alertCursors");
        if (!s.state().has("alertCursors")) s.state().add("alertCursors", alertCursors);
        List<JsonObject> pendingNotifs = new ArrayList<>();
        List<String> cursorKeys = new ArrayList<>();
        for (JsonElement raw : s.list("tasks")) {
            JsonObject t = raw.getAsJsonObject();
            if (Set.of("done", "draft").contains(J.s(t, "st")) || J.s(t, "due").isBlank()) continue;
            LocalDateTime due;
            try {
                due = J.date(J.s(t, "due"), true);
            } catch (RuntimeException invalid) {
                continue;
            }
            String step = alertStep(Duration.between(current, due).toMinutes());
            String owner = J.s(t, "owner"), assigner = J.s(t, "assigner"), mark = J.s(t, "id") + ":";
            String key = owner + ":" + mark + step + ":" + J.s(t, "due");
            if (!step.isEmpty() && !alertCursors.has(key) && remindOn(owner, step) && receivesAlerts(owner)) {
                cursorKeys.add(key);
                pendingNotifs.add(dueNote(owner, TASK_ALERTS.get(step), t, "task"));
            }
            key = "esc:" + assigner + ":" + mark + J.s(t, "due");
            if (step.equals("overdue") && !alertCursors.has(key) && !assigner.equals(owner) && receivesAlerts(assigner)
                    && s.caiDat.orgReminds(J.s(t, "tenantId"), "escalateLate")) {
                cursorKeys.add(key);
                pendingNotifs.add(dueNote(assigner, "Báo quá hạn: ", t, "task"));
            }
        }
        for (JsonElement raw : s.list("docs")) {
            JsonObject d = raw.getAsJsonObject();
            boolean finished = s.vanBan.closed(d) || Set.of("Đã xử lý xong", "Để biết").contains(J.s(d, "status"));
            if (!J.s(d, "dir").equals("in") || finished || J.s(d, "due").isBlank()
                || !s.caiDat.orgReminds(J.s(d, "tenantId"), "remindDocs"))
                continue;
            LocalDateTime due;
            try {
                due = J.date(J.s(d, "due"), true);
            } catch (RuntimeException invalid) {
                continue;
            }
            String step = alertStep(Duration.between(current, due).toMinutes());
            if (step.isEmpty() || !s.vanBan.assignedTasks(d).isEmpty()) continue;
            for (String uid : documentWatchers(d)) {
                String key = "doc:" + uid + ":" + J.s(d, "id") + ":" + step + ":" + J.s(d, "due");
                if (alertCursors.has(key) || !remindOn(uid, "docDue") || !receivesAlerts(uid)) continue;
                cursorKeys.add(key);
                pendingNotifs.add(dueNote(uid, DOC_ALERTS.get(step), d, "document"));
            }
        }
        if (!pendingNotifs.isEmpty()) {
            JsonObject backup = s.state().deepCopy();
            try {
                cursorKeys.forEach(k -> alertCursors.addProperty(k, current.toString()));
                pendingNotifs.forEach(n -> s.list("notifs").add(n));
                s.save();
            } catch (IOException err) { s.restore(backup); throw err; }
        }
        return pendingNotifs.size();
    }
}
