package vn.ubnd.doan.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.google.gson.*;
import java.nio.file.*;
import java.time.*;
import java.util.*;

/** Deterministic execution against the real persisted Java engine, without an HTTP tick bypass. */
public class UxClockTest {
    static final class MutableClock extends Clock {
        Instant current = Instant.parse("2026-10-29T01:30:00Z");
        public ZoneId getZone() { return ZoneOffset.UTC; }
        public Clock withZone(ZoneId ignored) { return this; }
        public Instant instant() { return current; }
        void advance(long seconds) { current = current.plusSeconds(seconds); }
    }
    @FunctionalInterface interface Checked { void run() throws Exception; }
    static void require(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
    static void rejected(int status, Checked run, String message) throws Exception {
        try { run.run(); } catch (ApiError err) { require(err.status == status, message + ": wrong status " + err.status); return; }
        throw new AssertionError(message);
    }
    static JsonObject login(WorkspaceService e, String email) throws Exception {
        JsonObject c = J.o(e.login(J.obj("email", email, "password", "DemoNamDan!2026", "remember", true)), "result");
        JsonObject v = e.verify(J.obj("challengeId", J.s(c, "challengeId"), "code", J.s(c, "demoOtp")));
        return e.authenticate("ubnd_session=" + J.s(v, "cookie"));
    }
    static JsonElement command(WorkspaceService e, JsonObject session, String action, Object... values) throws Exception {
        return e.command(session, J.obj("action", action, "args", J.GSON.toJsonTree(values), "commandId", UUID.randomUUID().toString(), "expectedVersion", J.n(e.workspaceResult(session), "version"))).get("result");
    }
    static String task(WorkspaceService e, JsonObject leader, String owner, String title, String due) throws Exception { return J.s(command(e, leader, "createTask", J.obj("title", title, "owner", owner, "dept", "vhxh", "due", due)).getAsJsonObject(), "id"); }
    static long reminders(WorkspaceService e, JsonObject session, String id) { return J.a(J.o(e.workspaceResult(session), "result"), "notifs").asList().stream().filter(raw -> J.s(raw.getAsJsonObject(), "type").equals("taskReminder") && J.s(J.o(raw.getAsJsonObject(), "target"), "id").equals(id)).count(); }
    @Test
    void preservesLegacyBehavior(@TempDir Path testPath) throws Exception {
        TimeZone.setDefault(TimeZone.getTimeZone("America/Los_Angeles"));
        MutableClock clock = new MutableClock(); Path data = Files.createDirectories(testPath.resolve( "reminder-clock-" + System.nanoTime()));
        JsonObject root, leader, owner; String id;
        try (WorkspaceService e = new WorkspaceService(data, Path.of("src/main/resources/demo/seed.json"), true, clock)) {
            root = login(e, "hoa.nv@namdan.example"); leader = login(e, "lan.ttm@namdan.example"); owner = login(e, "duc.hm@namdan.example");
            id = task(e, leader, "u5", "Nhắc theo khoảng thời gian", "2026-10-29T10:00");
            command(e, owner, "setTaskReminder", id, J.obj("enabled", true, "startAt", "2026-10-29T08:35", "intervalMinutes", 15));
            require(e.processReminders() == 0, "no reminder before chosen VN start");
            clock.advance(300); require(e.processReminders() == 1, "one at start"); require(e.processReminders() == 0, "same slot is deduplicated");
            clock.advance(1200); require(e.processReminders() == 1, "latest interval repeats");
            clock.advance(3600); require(e.processReminders() == 1, "missed intervals never backfill a flood"); require(reminders(e, owner, id) == 3, "three emitted notifications, not six");
            require(reminders(e, leader, id) == 0, "personal notification never reaches another user");
            command(e, leader, "updateTask", id, J.obj("due", "2026-10-29T10:45"), "Gia hạn được duyệt"); clock.advance(600);
            require(e.processReminders() == 1, "current extended deadline is reread");
            command(e, leader, "updateTask", id, J.obj("due", "2026-10-29T10:06"), "Rút hạn được duyệt"); clock.advance(120);
            require(e.processReminders() == 0, "stop after newly shortened deadline");
            String boundary = task(e, leader, "u5", "Bao gồm đúng thời điểm đến hạn", "2026-10-29T10:22");
            command(e, owner, "setTaskReminder", boundary, J.obj("enabled", true, "startAt", "2026-10-29T10:07", "intervalMinutes", 15)); require(e.processReminders() == 1, "boundary task starts");
            clock.advance(900); require(e.processReminders() == 1, "the exact deadline remains inside the reminder window"); clock.advance(1); require(e.processReminders() == 0, "one second after deadline is outside");
        }
        try (WorkspaceService e = new WorkspaceService(data, Path.of("src/main/resources/demo/seed.json"), true, clock)) {
            // A restart preserves cursors even when demo time returns to its documented process-start base.
            require(e.processReminders() == 0, "restart cannot repeat an interval already delivered");
            require(reminders(e, owner, id) == 4, "durable notification/cursor survives restart");
            String finished = task(e, leader, "u5", "Dừng khi hoàn thành", "2026-10-29T10:00");
            command(e, owner, "setTaskReminder", finished, J.obj("enabled", true, "startAt", "2026-10-29T08:30", "intervalMinutes", 15));
            require(e.processReminders() == 1, "new task reminder emits");
            command(e, owner, "submitResult", finished, J.obj("text", "Đã hoàn tất")); command(e, leader, "approve", finished, J.obj()); clock.advance(900);
            require(e.processReminders() == 0, "completion stops reminders");
            JsonObject viewer = login(e, "ha.ptt@namdan.example"); String scoped = task(e, leader, "u5", "Mất quyền xem thì dừng", "2026-10-29T11:00");
            command(e, viewer, "setTaskReminder", scoped, J.obj("enabled", true, "startAt", "2026-10-29T08:45", "intervalMinutes", 15)); require(e.processReminders() == 1, "visible delegated task can be reminded");
            command(e, root, "revokeGrant", "g3", "Kết thúc duyệt thay"); command(e, root, "revokeGrant", "g4", "Kết thúc giao việc"); clock.advance(900);
            require(e.processReminders() == 0, "lost task visibility stops reminders");
            JsonObject departing = login(e, "anh.dtn@namdan.example"); String suspended = task(e, leader, "u6", "Dừng khi tài khoản tạm ngưng", "2026-10-29T11:00");
            command(e, departing, "setTaskReminder", suspended, J.obj("enabled", true, "startAt", "2026-10-29T09:00", "intervalMinutes", 15)); require(e.processReminders() == 1, "active user receives own reminder");
            JsonObject choices = new JsonObject(); for (JsonElement raw : J.a(J.o(e.workspaceResult(root), "result"), "tasks")) { JsonObject t = raw.getAsJsonObject(); if (!Set.of("done", "draft").contains(J.s(t, "st")) && (J.s(t, "owner").equals("u6") || J.contains(J.a(t, "collab"), "u6"))) choices.addProperty(J.s(t, "id"), "u5"); }
            command(e, root, "confirmHandover", J.obj("uid", "u6", "choices", choices)); clock.advance(900);
            require(e.processReminders() == 0, "inactive user receives no more reminders");
        }
        Path invitationData = Files.createDirectories(testPath.resolve( "invitation-clock-" + System.nanoTime())); MutableClock expiryClock = new MutableClock(); String expiredToken, validToken;
        try (WorkspaceService e = new WorkspaceService(invitationData, Path.of("src/main/resources/demo/seed.json"), true, expiryClock)) {
            JsonObject creator = login(e, "lan.ttm@namdan.example");
            JsonObject invited = command(e, creator, "inviteUser", J.obj("name", "Người hết hạn", "email", "clock.expired@namdan.example", "dept", "vhxh")).getAsJsonObject();
            expiredToken = J.s(J.o(invited, "activation"), "token");
            expiryClock.advance(48 * 3600);
            rejected(400, () -> e.activate(J.obj("token", expiredToken, "password", "StrongPassword123")), "invitation expires at exactly 48 real UTC hours");
            creator = login(e, "lan.ttm@namdan.example");
            JsonObject currentCreator = creator; rejected(409, () -> command(e, currentCreator, "getInvitation", J.s(invited, "id")), "expired manual activation cannot be redelivered");
            validToken = J.s(J.o(command(e, creator, "inviteUser", J.obj("name", "Người kích hoạt", "email", "clock.active@namdan.example", "dept", "vhxh")).getAsJsonObject(), "activation"), "token");
        }
        // UTC 18:45 means 01:45 next day in VN, despite a Los Angeles host timezone.
        expiryClock.current = Instant.parse("2026-10-31T18:45:00Z");
        try (WorkspaceService e = new WorkspaceService(invitationData, Path.of("src/main/resources/demo/seed.json"), false, expiryClock)) { e.activate(J.obj("token", validToken, "password", "StrongPassword123")); }
        JsonObject persisted = J.GSON.fromJson(Files.readString(invitationData.resolve("state.json")), JsonObject.class); JsonArray logs = J.a(J.o(persisted, "workspace"), "logs");
        require(J.s(logs.get(logs.size() - 1).getAsJsonObject(), "at").equals("2026-11-01T01:45"), "actual business timestamps use VN timezone across date rollover");
        System.out.println("PASS: reminder start/repeat/dedupe/no-backfill/deadline edits/completion/visibility/inactivity/restart; 48h invitation expiry; actual VN timezone across date rollover.");
    }
}
