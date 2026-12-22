package vn.ubnd.doan.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

// Nạp dữ liệu mẫu lần chạy đầu và bổ sung phần còn thiếu cho dữ liệu cũ
final class DuLieuBanDau {
    private final WorkspaceService s;

    private static final Set<String> SAMPLE_DATE_FIELDS = Set.of("at", "date", "start", "end", "due", "created",
        "received", "importedAt", "updatedAt", "completedAt", "issuedAt", "origStart", "decidedAt", "expiresAt", "from", "to", "replyDue", "firstReplyAt");
    // Đổi ngày trong dữ liệu mẫu theo hôm nay
    private static final java.util.regex.Pattern DATE_IN_TEXT = java.util.regex.Pattern.compile("\\{([dmnq]):(\\d{4}-\\d{2}-\\d{2})}");

    DuLieuBanDau(WorkspaceService service) { s = service; }

    // Thêm công tắc nhắc việc cho dữ liệu cũ
    static boolean addReminderSwitches(JsonObject prefs) {
        boolean added = false;
        for (String key : List.of("d3", "docDue")) {
            if (prefs.has("remind") && !J.o(prefs, "remind").has(key)) {
                J.o(prefs, "remind").addProperty(key, true);
                added = true;
            }
        }
        if (prefs.has("types") && !prefs.has("master")) {
            prefs.add("master", J.obj("types", true, "remind", true, "digest", true)); // công tắc chính của từng nhóm
            J.a(prefs, "types").add(J.obj("key", "support", "label", "Trả lời yêu cầu hỗ trợ, góp ý", "app", true, "push", false,
                "email", false, "zalo", false));
            added = true;
        }
        return added;
    }

    // Công tắc nhắc hạn chung của xã
    static boolean addOrgSwitches(JsonObject org) {
        boolean added = false;
        for (String key : List.of("remindOn", "remindDocs")) {
            if (!org.isEmpty() && !org.has(key)) {
                org.addProperty(key, true);
                added = true;
            }
        }
        return added;
    }

    // Thêm quyền mới cho lãnh đạo xã và quản trị viên gốc, chỉ chạy một lần
    boolean addNewPermissions() {
        if (J.n(s.state(), "permVersion") >= 2) return false;
        List<String> added = List.of("orgSettings", "handover", "dataAccess");
        for (JsonElement raw : s.list("grants")) {
            JsonObject g = raw.getAsJsonObject(), to = s.user(J.s(g, "to"));
            if (to == null || !Set.of("ct", "pct").contains(J.s(to, "role")) || !J.contains(J.a(g, "perms"), "regrant")) continue;
            JsonObject parent = s.find("grants", J.s(g, "parentId"));
            boolean fromRoot = J.s(g, "from").equals("platform");
            if (!fromRoot && (parent == null || !J.strings(J.a(parent, "perms")).containsAll(added))) continue;
            for (String p : added) {
                if (!J.contains(J.a(g, "perms"), p)) J.a(g, "perms").add(p);
                if (g.has("grantable") && !J.contains(J.a(g, "grantable"), p)) J.a(g, "grantable").add(p);
            }
        }
        if (s.user(WorkspaceService.ROOT_ADMIN) != null) {
            s.list("grants").add(J.obj("id", "qt_g0", "from", "platform", "to", WorkspaceService.ROOT_ADMIN, "title",
                "Quản trị viên gốc", "perms", WorkspaceService.ADMIN_PERMS,
                "dept", "*", "start", "2026-09-01", "end", null, "regrant", true, "revoked", null, "platformRoot", true, "tenantId", ""));
        }
        s.state().addProperty("permVersion", 2);
        return true;
    }

    // Dời ngày trong dữ liệu mẫu về gần hôm nay
    static void shiftSampleDates(JsonElement value, long days) {
        if (value.isJsonArray()) {
            for (JsonElement item : value.getAsJsonArray()) {
                shiftSampleDates(item, days);
            }
        } else if (value.isJsonObject()) {
            for (var field : value.getAsJsonObject().entrySet()) {
                JsonElement item = field.getValue();
                if (SAMPLE_DATE_FIELDS.contains(field.getKey()) && item.isJsonPrimitive()
                        && item.getAsJsonPrimitive().isString()) {
                    String raw = item.getAsString();
                    if (raw.matches("\\d{4}-\\d{2}-\\d{2}")) {
                        field.setValue(new JsonPrimitive(LocalDate.parse(raw).plusDays(days).toString()));
                    } else if (raw.matches("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}(?::\\d{2})?")) {
                        field.setValue(new JsonPrimitive(LocalDateTime.parse(raw).plusDays(days).toString()));
                    }
                } else if (item.isJsonPrimitive() && item.getAsJsonPrimitive().isString()) {
                    field.setValue(new JsonPrimitive(DATE_IN_TEXT.matcher(item.getAsString())
                        .replaceAll(found -> dateText(found.group(1), LocalDate.parse(found.group(2)).plusDays(days)))));
                } else {
                    shiftSampleDates(item, days);
                }
            }
        }
    }

    private static String dateText(String kind, LocalDate date) {
        return switch (kind) {
            case "d" -> String.format("%02d-%02d-%d", date.getDayOfMonth(), date.getMonthValue(), date.getYear());
            case "m" -> String.format("%02d/%d", date.getMonthValue(), date.getYear());
            case "n" -> dateText("m", date.plusMonths(1));
            default -> List.of("I", "II", "III", "IV").get((date.getMonthValue() - 1) / 3) + "/" + date.getYear();
        };
    }

    // Chép các tệp Word đi kèm dữ liệu có sẵn vào kho tệp
    private void storeSampleFiles(String type, JsonObject holder, String by, String at) throws IOException {
        JsonArray stored = new JsonArray();
        Map<String, JsonObject> byName = new HashMap<>();
        for (JsonElement raw : J.a(holder, "files")) {
            JsonObject file = raw.getAsJsonObject();
            String name = J.s(file, "name");
            byte[] bytes;
            try (InputStream in = WorkspaceService.class.getResourceAsStream("/demo/files/" + J.s(file, "sample"))) {
                if (in == null) throw new IOException("Thiếu tệp đi kèm dữ liệu: " + J.s(file, "sample"));
                bytes = in.readAllBytes();
            }
            String id = "f_" + UUID.randomUUID();
            Path folder = Files.createDirectories(s.directory.resolve("files"));
            Files.write(folder.resolve(id + ".blob"), bytes);
            JsonObject record = J.obj("id", id, "name", name, "size", Math.max(1, bytes.length / 1024) + " KB", "bytes",
                bytes.length,
                "kind", "doc", "mime", s.tepTin.mime(bytes, name), "contextType", type, "contextId", J.s(holder, "id"),
                "tenantId", "namdan", "by", by, "at", at);
            J.a(s.state(), "fileRecords").add(record);
            stored.add(s.tepTin.publicFile(record));
            byName.put(name, s.tepTin.publicFile(record));
        }
        holder.add("files", stored);
        for (JsonElement raw : J.a(holder, "subs")) {          // lần nộp dùng chung tệp với công việc
            JsonObject submission = raw.getAsJsonObject();
            JsonArray files = new JsonArray();
            for (JsonElement file : J.a(submission, "files")) files.add(byName.get(J.s(file.getAsJsonObject(), "name")));
            submission.add("files", files);
        }
    }

    // Tạo dữ liệu cho lần chạy đầu tiên
    void initialize(JsonObject seed) throws Exception {
        s.restore(J.obj("schema", 1, "version", 1, "workspace", seed, "credentials", new JsonObject(),
            "sessions", new JsonObject(), "challenges", new JsonObject(), "commands", new JsonObject(),
            "userPrefs", new JsonObject(), "orgSettings", new JsonObject(), "fileRecords", new JsonArray()));
        seed = s.workspace();
        for (String key : List.of("users", "depts", "docs", "tasks", "events", "grants", "notifs", "imports", "aiLog", "support",
            "logs", "leaders")) {
            for (JsonElement raw : J.a(seed, key)) raw.getAsJsonObject().addProperty("tenantId", "namdan");
        }
        seed.add("sessions", new JsonArray());
        s.list("users").add(J.obj("id", "ad1", "name", "Trịnh Quốc Bảo", "title", "Cán bộ vận hành", "dept", "platform",
            "role", "admin", "email", "hanhchinhso@pmcv.com", "status", "active", "tenantId", null, "skills", new JsonArray(),
            "cf", new JsonObject(), "color", 6));
        s.list("users").add(J.obj("id", "mh_u1", "name", "Nguyễn Văn Hòa (xã Minh Họa)", "title", "Chủ tịch xã Minh Họa",
            "dept", "mh_ld", "role", "ct", "email", "hoa.nv@minhhoa.example", "status", "active", "tenantId", "minhhoa",
            "commune", "minhhoa", "skills", new JsonArray(), "cf", new JsonObject(), "color", 0));
        s.list("depts").add(J.obj("id", "mh_ld", "name", "Lãnh đạo xã Minh Họa", "head", "mh_u1", "tenantId", "minhhoa"));
        s.list("grants").add(J.obj("id", "mh_g0", "from", "platform", "to", "mh_u1", "title", "Chủ tài khoản Minh Họa",
            "perms", WorkspaceService.PERMS, "dept", "*", "start", "2026-09-01", "end", null, "regrant", true, "revoked", null,
            "tenantId", "minhhoa"));
        s.list("communes").add(J.obj("id", "minhhoa", "name", "UBND xã Minh Họa", "short", "Minh Họa",
            "display", "UBND xã Minh Họa", "status", "active", "province", "Đơn vị minh họa", "accounts", 1, "leaders", 1));
        for (JsonElement raw : s.list("support")) raw.getAsJsonObject().addProperty("requestedBy", "ad1");
        for (JsonElement raw : s.list("docs")) {
            JsonObject d = raw.getAsJsonObject();
            if (J.s(d, "dir").equals("out")) d.addProperty("simulated", true);
            storeSampleFiles("document", d, d.has("author") ? J.s(d, "author") : "u7", J.s(d, "updatedAt"));
        }
        for (JsonElement raw : s.list("tasks"))
            storeSampleFiles("task", raw.getAsJsonObject(), J.s(raw.getAsJsonObject(), "assigner"),
                J.s(raw.getAsJsonObject(), "created"));
        for (JsonElement raw : s.list("events"))
            storeSampleFiles("event", raw.getAsJsonObject(), J.s(raw.getAsJsonObject(), "host"), s.now());
        for (JsonElement raw : s.list("imports")) {
            raw.getAsJsonObject().addProperty("simulated", true);
            raw.getAsJsonObject().addProperty("stored", false);
        }
        if (!s.shared) {
            s.dangNhap.setPassword("u1", "DemoNamDan!2026");                  // băm một lần, dùng chung cho các tài khoản có sẵn
            JsonObject common = J.o(J.o(s.state(), "credentials"), "u1");
            for (JsonElement raw : s.list("users"))
                J.o(s.state(), "credentials").add(J.s(raw.getAsJsonObject(), "id"), common.deepCopy());
        }
        J.o(s.state(), "orgSettings").add("namdan", seed.get("org").deepCopy());
        J.o(s.state(), "orgSettings").add("minhhoa", seed.get("org").deepCopy());
        for (JsonElement raw : J.a(J.o(J.o(s.state(), "orgSettings"), "minhhoa"), "books"))
            raw.getAsJsonObject().addProperty("next", 1);
    }

    // Cập nhật mật khẩu các tài khoản dùng chung của nhóm
    boolean synchronizeAccounts(Map<String, String> desired) throws GeneralSecurityException {
        Set<String> passwords = new HashSet<>();
        for (var entry : desired.entrySet()) {
            JsonObject target = s.user(entry.getKey());
            J.check(target != null && (s.active(target) || J.s(target, "status").equals("suspended"))
                    && (!s.admin(target) || entry.getKey().equals("ad1")), 500,
                "ACCOUNT_CONFIG", "Cấu hình tài khoản chứa người dùng không hợp lệ.");
            String password = entry.getValue();
            J.check(password.length() >= 12 && password.length() <= 256 && password.equals(password.trim())
                    && !password.equals("DemoNamDan!2026") && passwords.add(password), 500,
                "ACCOUNT_CONFIG", "Mỗi tài khoản cần mật khẩu riêng từ 12 đến 256 ký tự.");
        }
        JsonObject credentials = J.o(s.state(), "credentials");
        boolean firstSync = !s.state().has("teamManaged");
        Set<String> previouslyManaged = firstSync
            ? new HashSet<>(credentials.keySet())
            : new HashSet<>(J.strings(J.a(s.state(), "teamManaged")));
        Set<String> changed = new HashSet<>();
        for (String prevId : previouslyManaged) {
            if (!desired.containsKey(prevId) && credentials.has(prevId)) {
                credentials.remove(prevId);
                changed.add(prevId);
            }
        }
        for (var entry : desired.entrySet()) {
            JsonObject credential = J.o(credentials, entry.getKey());
            String salt = J.s(credential, "salt");
            if (salt.isBlank() || !J.constant(J.s(credential, "hash"), DangNhap.passwordHash(entry.getValue(), salt))) {
                s.dangNhap.setPassword(entry.getKey(), entry.getValue());
                changed.add(entry.getKey());
            }
        }
        JsonArray nextManaged = new JsonArray();
        desired.keySet().forEach(nextManaged::add);
        boolean listUpdated = firstSync || !J.a(s.state(), "teamManaged").equals(nextManaged);
        s.state().add("teamManaged", nextManaged);
        for (JsonElement session : J.o(s.state(), "sessions").asMap().values()) {
            if (changed.contains(J.s(session.getAsJsonObject(), "uid"))) {
                session.getAsJsonObject().addProperty("revoked", true);
            }
        }
        return !changed.isEmpty() || listUpdated;
    }
}
