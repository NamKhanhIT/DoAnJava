package vn.ubnd.doan.service;

import vn.ubnd.doan.dal.JsonFileStore;
import vn.ubnd.doan.dal.StateStore;
import vn.ubnd.doan.model.TheThuc;
import vn.ubnd.doan.model.IncomingSample;
import com.google.gson.*;
import java.io.*;
import java.nio.*;
import java.nio.channels.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.*;
import java.time.*;
import java.util.*;
import javax.crypto.SecretKeyFactory;
import javax.crypto.Mac;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

// Toàn bộ quy tắc nghiệp vụ của phần mềm
public final class WorkspaceService implements AutoCloseable {
    final boolean demo;
    final Clock clock;
    final Path directory;
    private final StateStore store;
    private final boolean realBusinessClock;
    private final boolean shared;
    private JsonObject state;
    private final Instant boot;
    private final Map<String, long[]> failedLoginWindows = new HashMap<>();
    // Quyền cấp trong một xã
    static final List<String> PERMS = List.of("view", "edit", "assign", "changeDue", "changeAssignee", "approve", "export", "regrant", "docImport",
        "orgSettings", "handover", "dataAccess");
    // Quyền chỉ cấp cho quản trị viên
    static final List<String> ADMIN_PERMS = List.of("qtDonVi", "qtTaiKhoan", "qtHoTro", "qtGopY", "qtCapQuyen", "qtNhatKy");
    static final String ROOT_ADMIN = "ad1";
    private static final Set<String> INVITE_ACTIONS = Set.of("inviteUser", "inviteLeader", "inviteAdmin", "getInvitation", "reinviteUser");
    private final Tickets tickets = new Tickets(this);
    private final EmailCheck emailCheck = new EmailCheck(this);
    private final Digest digest = new Digest(this);
    private final AdminDesk adminDesk = new AdminDesk(this);
    private WebPush push = new WebPush(this);
    private MailSender mail = new MailSender("", "", "", "");

    WorkspaceService(Path directory, Path seedPath, boolean demo, Clock clock) throws Exception {
        this(new JsonFileStore(directory), () -> Files.readString(seedPath, StandardCharsets.UTF_8), demo, clock, false, Map.of());
    }

    public static WorkspaceService browserDemo(Path directory, Path seedPath, Clock clock,
            Map<String, String> teamPasswords) throws Exception {
        return new WorkspaceService(new JsonFileStore(directory), () -> Files.readString(seedPath, StandardCharsets.UTF_8),
            true, clock, true, teamPasswords);
    }

    public static WorkspaceService browserDemo(Path directory, String bundledSeed, Clock clock,
            Map<String, String> teamPasswords) throws Exception {
        return withStore(new JsonFileStore(directory), bundledSeed, clock, teamPasswords);
    }

    // Dùng được với tệp JSON hoặc PostgreSQL
    public static WorkspaceService withStore(StateStore store, String bundledSeed, Clock clock,
            Map<String, String> teamPasswords) throws Exception {
        return new WorkspaceService(store, () -> bundledSeed, true, clock, true, teamPasswords);
    }

    @FunctionalInterface
    private interface SeedReader {
        String read() throws IOException;
    }

    private WorkspaceService(StateStore store, SeedReader seedReader, boolean demo, Clock clock,
            boolean realBusinessClock, Map<String, String> teamPasswords) throws Exception {
        this.demo = demo;
        this.clock = clock;
        this.boot = clock.instant();
        this.realBusinessClock = realBusinessClock;
        shared = !teamPasswords.isEmpty();
        this.store = store;
        this.directory = store.directory();
        try {
            String snapshot = store.load();
            if (snapshot == null) {
                JsonObject seed = J.GSON.fromJson(seedReader.read(), JsonObject.class);
                long days = realBusinessClock ? java.time.temporal.ChronoUnit.DAYS.between(
                    LocalDate.of(2026, 10, 29), currentBusinessTime().toLocalDate()) : 0;
                shiftSampleDates(seed, days);
                initialize(seed);
                if (realBusinessClock) {
                    state.addProperty("profile", shared ? "shared" : "local");
                }
            } else {
                state = J.GSON.fromJson(snapshot, JsonObject.class);
            }
            J.check(state != null && state.has("workspace") && state.has("version"), 500, "STORE_INVALID", "Kho dữ liệu không hợp lệ.");
            if (realBusinessClock) {
                J.check(J.s(state, "profile").equals(shared ? "shared" : "local"), 500,
                    "STORE_PROFILE", "Hãy dùng thư mục dữ liệu riêng cho chế độ đang chạy.");
            }
            boolean migrated = snapshot == null;
            if (shared && synchronizeAccounts(teamPasswords)) {
                migrated = true;
            }
            for (String key : List.of("invitations", "reminderCursors", "alertCursors", "emailChecks", "otpEmails", "digestSent")) if (!state.has(key)) { state.add(key, new JsonObject()); migrated = true; }
            if (!workspace().has("tickets")) { workspace().add("tickets", new JsonArray()); migrated = true; }
            if (addNewPermissions()) migrated = true;
            for (JsonElement org : J.o(state, "orgSettings").asMap().values()) if (addOrgSwitches(org.getAsJsonObject())) migrated = true;
            if (addOrgSwitches(J.o(workspace(), "org"))) migrated = true;
            for (JsonElement raw : list("events")) {
                JsonObject event = raw.getAsJsonObject();
                if (!event.has("files")) { event.add("files", new JsonArray()); migrated = true; }
                if (!event.has("readBy")) { event.add("readBy", new JsonArray()); migrated = true; }
                if (!event.has("requireRead")) { event.addProperty("requireRead", false); migrated = true; }
            }
            if (addReminderSwitches(J.o(workspace(), "prefs"))) migrated = true;
            for (JsonElement prefs : J.o(state, "userPrefs").asMap().values()) if (addReminderSwitches(prefs.getAsJsonObject())) migrated = true;
            if (migrated) save();
            push.start();
        } catch (Exception err) {
            try { store.close(); } catch (Exception closeErr) { err.addSuppressed(closeErr); }
            throw err;
        }
    }

    // Thêm công tắc nhắc việc cho dữ liệu cũ
    private static boolean addReminderSwitches(JsonObject prefs) {
        boolean added = false;
        for (String key : List.of("d3", "docDue")) {
            if (prefs.has("remind") && !J.o(prefs, "remind").has(key)) { J.o(prefs, "remind").addProperty(key, true); added = true; }
        }
        if (prefs.has("types") && !prefs.has("master")) {
            prefs.add("master", J.obj("types", true, "remind", true, "digest", true)); // công tắc chính của từng nhóm
            J.a(prefs, "types").add(J.obj("key", "support", "label", "Trả lời yêu cầu hỗ trợ, góp ý", "app", true, "push", false, "email", false, "zalo", false));
            added = true;
        }
        return added;
    }

    // Công tắc nhắc hạn chung của xã
    private static boolean addOrgSwitches(JsonObject org) {
        boolean added = false;
        for (String key : List.of("remindOn", "remindDocs")) {
            if (!org.isEmpty() && !org.has(key)) { org.addProperty(key, true); added = true; }
        }
        return added;
    }

    // Thêm quyền mới cho lãnh đạo xã và quản trị viên gốc, chỉ chạy một lần
    private boolean addNewPermissions() {
        if (J.n(state, "permVersion") >= 2) return false;
        List<String> added = List.of("orgSettings", "handover", "dataAccess");
        for (JsonElement raw : list("grants")) {
            JsonObject g = raw.getAsJsonObject(), to = user(J.s(g, "to"));
            if (to == null || !Set.of("ct", "pct").contains(J.s(to, "role")) || !J.contains(J.a(g, "perms"), "regrant")) continue;
            JsonObject parent = find("grants", J.s(g, "parentId"));
            boolean fromRoot = J.s(g, "from").equals("platform");
            if (!fromRoot && (parent == null || !strings(J.a(parent, "perms")).containsAll(added))) continue;
            for (String p : added) {
                if (!J.contains(J.a(g, "perms"), p)) J.a(g, "perms").add(p);
                if (g.has("grantable") && !J.contains(J.a(g, "grantable"), p)) J.a(g, "grantable").add(p);
            }
        }
        if (user(ROOT_ADMIN) != null) {
            list("grants").add(J.obj("id", "qt_g0", "from", "platform", "to", ROOT_ADMIN, "title", "Quản trị viên gốc", "perms", ADMIN_PERMS,
                "dept", "*", "start", "2026-09-01", "end", null, "regrant", true, "revoked", null, "platformRoot", true, "tenantId", ""));
        }
        state.addProperty("permVersion", 2);
        return true;
    }

    private static final Set<String> SAMPLE_DATE_FIELDS = Set.of("at", "date", "start", "end", "due", "created",
        "received", "importedAt", "updatedAt", "completedAt", "issuedAt", "origStart", "decidedAt", "expiresAt", "from", "to", "replyDue", "firstReplyAt");
    // Đổi ngày trong dữ liệu mẫu theo hôm nay
    private static final java.util.regex.Pattern DATE_IN_TEXT = java.util.regex.Pattern.compile("\\{([dmnq]):(\\d{4}-\\d{2}-\\d{2})}");

    private static void shiftSampleDates(JsonElement value, long days) {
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
            Path folder = Files.createDirectories(directory.resolve("files"));
            Files.write(folder.resolve(id + ".blob"), bytes);
            JsonObject record = J.obj("id", id, "name", name, "size", Math.max(1, bytes.length / 1024) + " KB", "bytes", bytes.length,
                "kind", "doc", "mime", mime(bytes, name), "contextType", type, "contextId", J.s(holder, "id"),
                "tenantId", "namdan", "by", by, "at", at);
            J.a(state, "fileRecords").add(record);
            stored.add(publicFile(record));
            byName.put(name, publicFile(record));
        }
        holder.add("files", stored);
        for (JsonElement raw : J.a(holder, "subs")) {          // lần nộp dùng chung tệp với công việc
            JsonObject submission = raw.getAsJsonObject();
            JsonArray files = new JsonArray();
            for (JsonElement file : J.a(submission, "files")) files.add(byName.get(J.s(file.getAsJsonObject(), "name")));
            submission.add("files", files);
        }
    }

    private void initialize(JsonObject seed) throws Exception {
        state = J.obj("schema", 1, "version", 1, "workspace", seed, "credentials", new JsonObject(), "sessions", new JsonObject(), "challenges", new JsonObject(), "commands", new JsonObject(), "userPrefs", new JsonObject(), "orgSettings", new JsonObject(), "fileRecords", new JsonArray());
        seed = workspace();
        for (String key : List.of("users", "depts", "docs", "tasks", "events", "grants", "notifs", "imports", "aiLog", "support", "logs", "leaders")) {
            for (JsonElement raw : J.a(seed, key)) raw.getAsJsonObject().addProperty("tenantId", "namdan");
        }
        seed.add("sessions", new JsonArray());
        list("users").add(J.obj("id", "ad1", "name", "Trịnh Quốc Bảo", "title", "Cán bộ vận hành", "dept", "platform", "role", "admin", "email", "hanhchinhso@pmcv.com", "status", "active", "tenantId", null, "skills", new JsonArray(), "cf", new JsonObject(), "color", 6));
        list("users").add(J.obj("id", "mh_u1", "name", "Nguyễn Văn Hòa (xã Minh Họa)", "title", "Chủ tịch xã Minh Họa", "dept", "mh_ld", "role", "ct", "email", "hoa.nv@minhhoa.example", "status", "active", "tenantId", "minhhoa", "commune", "minhhoa", "skills", new JsonArray(), "cf", new JsonObject(), "color", 0));
        list("depts").add(J.obj("id", "mh_ld", "name", "Lãnh đạo xã Minh Họa", "head", "mh_u1", "tenantId", "minhhoa"));
        list("grants").add(J.obj("id", "mh_g0", "from", "platform", "to", "mh_u1", "title", "Chủ tài khoản Minh Họa", "perms", PERMS, "dept", "*", "start", "2026-09-01", "end", null, "regrant", true, "revoked", null, "tenantId", "minhhoa"));
        list("communes").add(J.obj("id", "minhhoa", "name", "UBND xã Minh Họa", "short", "Minh Họa", "display", "UBND xã Minh Họa", "status", "active", "province", "Đơn vị minh họa", "accounts", 1, "leaders", 1));
        for (JsonElement raw : list("support")) raw.getAsJsonObject().addProperty("requestedBy", "ad1");
        for (JsonElement raw : list("docs")) {
            JsonObject d = raw.getAsJsonObject();
            if (J.s(d, "dir").equals("out")) d.addProperty("simulated", true);
            storeSampleFiles("document", d, d.has("author") ? J.s(d, "author") : "u7", J.s(d, "updatedAt"));
        }
        for (JsonElement raw : list("tasks")) storeSampleFiles("task", raw.getAsJsonObject(), J.s(raw.getAsJsonObject(), "assigner"), J.s(raw.getAsJsonObject(), "created"));
        for (JsonElement raw : list("events")) storeSampleFiles("event", raw.getAsJsonObject(), J.s(raw.getAsJsonObject(), "host"), now());
        for (JsonElement raw : list("imports")) { raw.getAsJsonObject().addProperty("simulated", true); raw.getAsJsonObject().addProperty("stored", false); }
        if (!shared) {
            setPassword("u1", "DemoNamDan!2026");                  // băm một lần, dùng chung cho các tài khoản có sẵn
            JsonObject common = J.o(J.o(state, "credentials"), "u1");
            for (JsonElement raw : list("users")) J.o(state, "credentials").add(J.s(raw.getAsJsonObject(), "id"), common.deepCopy());
        }
        J.o(state, "orgSettings").add("namdan", seed.get("org").deepCopy());
        J.o(state, "orgSettings").add("minhhoa", seed.get("org").deepCopy());
        for (JsonElement raw : J.a(J.o(J.o(state, "orgSettings"), "minhhoa"), "books")) raw.getAsJsonObject().addProperty("next", 1);
    }
    private void setPassword(String uid, String password) throws GeneralSecurityException {
        String salt = J.token();
        J.o(state, "credentials").add(uid, J.obj("salt", salt, "hash", passwordHash(password, salt), "iterations", 210000));
    }

    private boolean synchronizeAccounts(Map<String, String> desired) throws GeneralSecurityException {
        Set<String> passwords = new HashSet<>();
        for (var entry : desired.entrySet()) {
            JsonObject target = user(entry.getKey());
            J.check(target != null && (active(target) || J.s(target, "status").equals("suspended"))
                    && (!admin(target) || entry.getKey().equals("ad1")), 500,
                "ACCOUNT_CONFIG", "Cấu hình tài khoản chứa người dùng không hợp lệ.");
            String password = entry.getValue();
            J.check(password.length() >= 12 && password.length() <= 256 && password.equals(password.trim())
                    && !password.equals("DemoNamDan!2026") && passwords.add(password), 500,
                "ACCOUNT_CONFIG", "Mỗi tài khoản cần mật khẩu riêng từ 12 đến 256 ký tự.");
        }
        JsonObject credentials = J.o(state, "credentials");
        boolean firstSync = !state.has("teamManaged");
        Set<String> previouslyManaged = firstSync
            ? new HashSet<>(credentials.keySet())
            : new HashSet<>(strings(J.a(state, "teamManaged")));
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
            if (salt.isBlank() || !J.constant(J.s(credential, "hash"), passwordHash(entry.getValue(), salt))) {
                setPassword(entry.getKey(), entry.getValue());
                changed.add(entry.getKey());
            }
        }
        JsonArray nextManaged = new JsonArray();
        desired.keySet().forEach(nextManaged::add);
        boolean listUpdated = firstSync || !J.a(state, "teamManaged").equals(nextManaged);
        state.add("teamManaged", nextManaged);
        for (JsonElement session : J.o(state, "sessions").asMap().values()) {
            if (changed.contains(J.s(session.getAsJsonObject(), "uid"))) {
                session.getAsJsonObject().addProperty("revoked", true);
            }
        }
        return !changed.isEmpty() || listUpdated;
    }

    static String passwordHash(String password, String salt) throws GeneralSecurityException {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), Base64.getUrlDecoder().decode(salt), 210000, 256);
        try { return Base64.getEncoder().encodeToString(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded()); }
        finally { spec.clearPassword(); }
    }
    private void pruneState() {
        long nowEpoch = epoch();
        JsonObject challenges = J.o(state, "challenges");
        List<String> deadChallenges = new ArrayList<>();
        for (var entry : challenges.entrySet()) {
            JsonObject c = entry.getValue().getAsJsonObject();
            if (J.b(c, "used") && J.n(c, "expires") < nowEpoch - 3600 || J.n(c, "expires") < nowEpoch - 300) {
                deadChallenges.add(entry.getKey());
            }
        }
        deadChallenges.forEach(challenges::remove);

        Set<String> liveInviteCreators = new HashSet<>();
        JsonObject invitations = J.o(state, "invitations");
        List<String> deadInvites = new ArrayList<>();
        for (var entry : invitations.entrySet()) {
            JsonObject inv = entry.getValue().getAsJsonObject();
            if (J.n(inv, "expires") < nowEpoch - 30L * 86400) deadInvites.add(entry.getKey());
            else if (!J.b(inv, "used") && J.n(inv, "expires") > nowEpoch) liveInviteCreators.add(J.s(inv, "creatorSessionId"));
        }
        deadInvites.forEach(invitations::remove);

        JsonObject sessions = J.o(state, "sessions");
        List<String> deadSessions = new ArrayList<>();
        for (var entry : sessions.entrySet()) {
            JsonObject s = entry.getValue().getAsJsonObject();
            if (!liveInviteCreators.contains(J.s(s, "id")) && J.n(s, "expires") < nowEpoch - 7L * 86400) {
                deadSessions.add(entry.getKey());
            }
        }
        deadSessions.forEach(sessions::remove);

        JsonObject commands = J.o(state, "commands");
        if (commands.size() > 2500) {
            int drop = commands.size() - 2000;
            List<String> oldKeys = new ArrayList<>(drop);
            for (String k : commands.keySet()) {
                oldKeys.add(k);
                if (oldKeys.size() >= drop) break;
            }
            oldKeys.forEach(commands::remove);
        }
    }
    void save() throws IOException {
        pruneState();
        store.save(J.GSON.toJson(state));
        push.afterSave();
    }
    JsonObject state() { return state; }
    void restore(JsonObject backup) { state = backup; }
    JsonObject workspace() { return J.o(state, "workspace"); }
    JsonArray list(String name) { return J.a(workspace(), name); }
    JsonObject find(String name, String id) { for (JsonElement raw : list(name)) if (J.s(raw.getAsJsonObject(), "id").equals(id)) return raw.getAsJsonObject(); return null; }
    JsonObject user(String id) { return find("users", id); }
    private long version() { return J.n(state, "version"); }
    long epoch() { return clock.instant().getEpochSecond(); }
    LocalDateTime businessNow() { return demo && !realBusinessClock ? LocalDateTime.parse("2026-10-29T08:30").plusSeconds(Duration.between(boot, clock.instant()).getSeconds()) : LocalDateTime.ofInstant(clock.instant(), ZoneId.of("Asia/Ho_Chi_Minh")); }
    public LocalDateTime currentBusinessTime() { return businessNow(); }
    public boolean isShared() { return shared; }
    String now() { return businessNow().withNano(0).toString(); }
    private static LocalDateTime localMinute(String value) {
        J.check(value.matches("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}"), 400, "VALIDATION", "Ngày giờ Việt Nam phải có định dạng YYYY-MM-DDTHH:mm."); return date(value, false);
    }
    JsonObject me(JsonObject session) { return user(J.s(session, "uid")); }
    String tenant(JsonObject user) { return J.s(user, "tenantId"); }
    boolean active(JsonObject u) { return u != null && J.s(u, "status").equals("active"); }
    boolean admin(JsonObject u) { return J.s(u, "role").equals("admin"); }
    boolean communePaused(JsonObject u) {
        if (u == null || admin(u) || tenant(u).isBlank()) return false;
        JsonObject c = find("communes", communeId(tenant(u)));
        return c != null && J.s(c, "status").equals("paused");
    }
    private JsonObject findByEmail(String email) {
        for (JsonElement raw : list("users")) {
            JsonObject candidate = raw.getAsJsonObject();
            if (J.s(candidate, "email").equalsIgnoreCase(email) && !J.s(candidate, "status").equals("cancelled")) return candidate;
        }
        return null;
    }
    // Giới hạn số lần thử đăng nhập
    void reserveLogin(String email) {
        long nowEpoch = epoch();
        failedLoginWindows.entrySet().removeIf(e -> e.getValue()[0] <= nowEpoch);
        long[] own = failedLoginWindows.getOrDefault(email, new long[]{nowEpoch + 60, 0});
        long[] all = failedLoginWindows.getOrDefault("", new long[]{nowEpoch + 60, 0});
        J.check(own[1] < (shared ? 50 : 20) && (!shared || all[1] < 200), 429, "RATE_LIMITED", "Đã đăng nhập sai quá nhiều lần. Vui lòng đợi một phút.");
        own[1]++;
        all[1]++;
        failedLoginWindows.put(email, own);
        failedLoginWindows.put("", all);
    }
    // Mật khẩu đúng thì trả lại chỗ đã giữ, chỉ lần sai mới bị tính
    void releaseLogin(String email) {
        failedLoginWindows.remove(email);
        long[] all = failedLoginWindows.get("");
        if (all != null && all[1] > 0) all[1]--;
    }
    void audit(JsonObject u, String action, String object, String tenantId) { list("logs").add(J.obj("at", now(), "actor", J.s(u, "name"), "uid", J.s(u, "id"), "tenantId", tenantId, "area", admin(u) ? "Khu quản trị" : "Khu nghiệp vụ", "action", action, "object", object)); }
    public JsonObject login(JsonObject input) throws Exception {
        J.allow(input, "email", "password", "remember", "device");
        String email = J.required(input, "email").toLowerCase(Locale.ROOT), password = J.required(input, "password");
        String salt;
        String expectedHash;
        synchronized (this) {
            reserveLogin(email);
            JsonObject u = findByEmail(email);
            JsonObject credential = u == null ? new JsonObject() : J.o(J.o(state, "credentials"), J.s(u, "id"));
            salt = J.s(credential, "salt");
            expectedHash = J.s(credential, "hash");
        }
        boolean matches;
        String sendTo, code;
        JsonObject answer;
        if (!salt.isEmpty()) matches = J.constant(expectedHash, passwordHash(password, salt));
        else { passwordHash(password, Base64.getUrlEncoder().withoutPadding().encodeToString(new byte[32])); matches = false; }
        synchronized (this) {
            JsonObject u = findByEmail(email);
            J.check(active(u) && matches, 401, "INVALID_CREDENTIALS", "Email, mật khẩu hoặc trạng thái tài khoản không hợp lệ.");
            releaseLogin(email);
            J.check(!communePaused(u), 403, "COMMUNE_PAUSED", "Đơn vị đang tạm dừng dịch vụ.");
            sendTo = mail.ready() ? emailCheck.verified(J.s(u, "id")) : "";
            if (shared && sendTo.isBlank()) {
                return createSession(u, J.b(input, "remember"), "Đăng nhập bằng tài khoản được cấp", J.s(input, "device"));
            }
            J.check(demo || !sendTo.isBlank(), 501, "INTEGRATION_NOT_CONFIGURED", "Chưa cấu hình gửi mã xác minh qua email, nên chưa đăng nhập được.");
            JsonObject attempts = J.o(state, "challenges"); int recent = 0;
            for (JsonElement raw : attempts.asMap().values()) { JsonObject c = raw.getAsJsonObject(); if (J.s(c, "uid").equals(J.s(u, "id")) && J.n(c, "created") > epoch() - 300) recent++; }
            J.check(recent < (sendTo.isBlank() ? 20 : 5), 429, "RATE_LIMITED", "Đã yêu cầu mã xác minh quá nhiều lần. Vui lòng đợi ít phút.");
            String id = J.token();
            code = EmailCheck.newCode();
            JsonObject backup = state.deepCopy();
            try {
                attempts.add(id, J.obj("uid", J.s(u, "id"), "hash", J.sha(id + ":" + code), "created", epoch(), "expires", epoch() + 300, "attempts", 0, "remember", J.b(input, "remember"), "used", false));
                save();
            } catch (Exception err) { state = backup; throw err; }
            answer = J.obj("challengeId", id, "maskedEmail", EmailCheck.mask(sendTo.isBlank() ? email : sendTo), "expiresInSeconds", 300);
        }
        if (sendTo.isBlank()) answer.addProperty("demoOtp", code);
        else emailCheck.deliver(sendTo, "Mã đăng nhập", code, 5); // gửi ngoài khóa để không chặn người khác
        return J.ok(answer);
    }
    public synchronized JsonObject verify(JsonObject input) throws Exception {
        J.allow(input, "challengeId", "code", "device"); String id = J.required(input, "challengeId"), code = J.required(input, "code");
        JsonObject c = J.o(J.o(state, "challenges"), id);
        JsonObject u = user(J.s(c, "uid"));
        J.check(c.has("uid") && !J.b(c, "used") && J.n(c, "attempts") < 5 && J.n(c, "expires") > epoch() && active(u), 401, "INVALID_OTP", "Mã xác minh không hợp lệ, đã hết hạn hoặc đã dùng.");
        J.check(!communePaused(u), 403, "COMMUNE_PAUSED", "Đơn vị đang tạm dừng dịch vụ.");
        JsonObject backup = state.deepCopy();
        try {
            c.addProperty("attempts", J.n(c, "attempts") + 1);
            if (!J.constant(J.s(c, "hash"), J.sha(id + ":" + code))) { save(); throw new ApiError(401, "INVALID_OTP", "Mã xác minh không hợp lệ, đã hết hạn hoặc đã dùng."); }
            c.addProperty("used", true);
            return createSession(u, J.b(c, "remember"), "Đăng nhập và nhập mã xác minh", J.s(input, "device"));
        } catch (IOException err) { state = backup; throw err; }
    }

    private JsonObject createSession(JsonObject user, boolean remember, String action, String device) throws IOException {
        JsonObject backup = state.deepCopy();
        try {
            String token = J.token(), sessionId = "ss_" + J.token(), csrf = J.token();
            long duration = remember ? 14L * 86400 : 12L * 3600;
            JsonObject session = J.obj("id", sessionId, "uid", J.s(user, "id"), "csrf", csrf,
                "created", epoch(), "expires", epoch() + duration, "revoked", false, "device", device);
            J.o(state, "sessions").add(J.sha(token), session);
            user.addProperty("last", now());
            audit(user, action, sessionId, tenant(user));
            save();
            JsonObject result = sessionResult(session); result.addProperty("cookie", token); result.addProperty("maxAge", duration); return result;
        } catch (IOException err) { state = backup; throw err; }
    }
    // Liên kết kích hoạt dùng được 24 giờ kể từ lúc gửi
    static final long INVITATION_SECONDS = 24 * 3600;

    // Trạng thái của liên kết kích hoạt
    public synchronized boolean hasLiveChallenge(String id) {
        if (id == null || id.isBlank()) {
            return false;
        }
        JsonObject c = J.o(J.o(state, "challenges"), id);
        return c.has("uid") && !J.b(c, "used") && J.n(c, "attempts") < 5 && J.n(c, "expires") > epoch();
    }

    public synchronized JsonObject invitationStatus(String token) {
        JsonObject invitation = token == null || token.isBlank() ? new JsonObject() : J.o(J.o(state, "invitations"), J.sha(token));
        JsonObject target = invitation.has("uid") ? user(J.s(invitation, "uid")) : null;
        if (target == null) return J.obj("state", "invalid");
        if (J.b(invitation, "used") || !J.s(target, "status").equals("invited")) return J.obj("state", "used");
        long expires = J.n(invitation, "expires");
        long sent = invitation.has("created") ? J.n(invitation, "created") : expires - INVITATION_SECONDS;
        if (expires > epoch()) return J.obj("state", "valid");
        return J.obj("state", "expired", "email", J.s(target, "email"), "sentEpoch", sent, "expiresEpoch", expires);
    }

    public JsonObject activate(JsonObject input) throws Exception {
        J.allow(input, "token", "password"); String token = J.required(input, "token"), password = J.required(input, "password");
        J.check(password.length() >= 10 && password.length() <= 256 && password.chars().anyMatch(Character::isUpperCase) && password.chars().anyMatch(Character::isLowerCase) && password.chars().anyMatch(Character::isDigit), 400, "VALIDATION", "Mật khẩu cần ít nhất 10 ký tự, có chữ hoa, chữ thường và chữ số.");
        synchronized (this) {
            JsonObject invitation = J.o(J.o(state, "invitations"), J.sha(token)); JsonObject target = user(J.s(invitation, "uid"));
            boolean pending = invitation.has("uid") && !J.b(invitation, "used") && target != null && J.s(target, "status").equals("invited");
            J.check(!pending || J.n(invitation, "expires") > epoch(), 410, "ACTIVATION_EXPIRED", "Liên kết kích hoạt đã quá 24 giờ.");
            J.check(pending, 400, "INVALID_ACTIVATION", "Liên kết kích hoạt không hợp lệ, đã dùng hoặc đã hết hạn.");
            J.check(!communePaused(target), 403, "COMMUNE_PAUSED", "Đơn vị đang tạm dừng dịch vụ.");
        }
        String salt = J.token();
        String hash = passwordHash(password, salt);
        synchronized (this) {
            JsonObject invitation = J.o(J.o(state, "invitations"), J.sha(token)); JsonObject target = user(J.s(invitation, "uid"));
            boolean pending = invitation.has("uid") && !J.b(invitation, "used") && target != null && J.s(target, "status").equals("invited");
            J.check(!pending || J.n(invitation, "expires") > epoch(), 410, "ACTIVATION_EXPIRED", "Liên kết kích hoạt đã quá 24 giờ.");
            J.check(pending, 400, "INVALID_ACTIVATION", "Liên kết kích hoạt không hợp lệ, đã dùng hoặc đã hết hạn.");
            J.check(!communePaused(target), 403, "COMMUNE_PAUSED", "Đơn vị đang tạm dừng dịch vụ.");
            JsonObject backup = state.deepCopy();
            try {
                J.o(state, "credentials").add(J.s(target, "id"), J.obj("salt", salt, "hash", hash, "iterations", 210000));
                target.addProperty("status", "active"); invitation.addProperty("used", true); invitation.addProperty("usedAt", epoch());
                for (JsonElement raw : list("leaders")) {
                    JsonObject l = raw.getAsJsonObject();
                    if (tenant(target).equals(J.s(l, "tenantId")) && J.s(target, "email").equalsIgnoreCase(J.s(l, "email"))) {
                        l.addProperty("status", "Đang dùng");
                    }
                }
                state.addProperty("version", version() + 1); audit(target, "Kích hoạt tài khoản từ liên kết thủ công", J.s(target, "id"), tenant(target)); save();
                return J.obj("ok", true, "result", J.obj("email", J.s(target, "email")), "version", version());
            } catch (Exception err) { state = backup; throw err; }
        }
    }
    synchronized JsonObject authenticate(String cookie) {
        String token = ""; if (cookie != null) for (String piece : cookie.split(";")) { String[] parts = piece.trim().split("=", 2); if (parts.length == 2 && parts[0].equals("ubnd_session")) token = parts[1]; }
        return authenticateToken(token);
    }

    public synchronized JsonObject authenticateToken(String token) {
        J.check(token != null && !token.isBlank() && token.length() <= 128,
            401, "UNAUTHENTICATED", "Vui lòng đăng nhập lại.");
        JsonObject session = J.o(J.o(state, "sessions"), J.sha(token));
        JsonObject user = me(session);
        J.check(session.has("uid") && !J.b(session, "revoked") && J.n(session, "expires") > epoch()
            && active(user) && !communePaused(user), 401, "UNAUTHENTICATED", "Vui lòng đăng nhập lại.");
        return session.deepCopy();
    }
    JsonObject ensureSession(JsonObject session) {
        JsonObject stored = null; for (JsonElement raw : J.o(state, "sessions").asMap().values()) if (J.s(raw.getAsJsonObject(), "id").equals(J.s(session, "id"))) { stored = raw.getAsJsonObject(); break; }
        JsonObject user = stored == null ? null : me(stored);
        J.check(stored != null && !J.b(stored, "revoked") && J.n(stored, "expires") > epoch() && active(user) && !communePaused(user), 401, "UNAUTHENTICATED", "Vui lòng đăng nhập lại.");
        return stored;
    }
    public synchronized JsonObject sessionResult(JsonObject session) { ensureSession(session); return J.ok(J.obj("user", me(session), "csrfToken", J.s(session, "csrf"))); }
    public synchronized void logout(JsonObject session) throws IOException {
        JsonObject stored = ensureSession(session);
        JsonObject backup = state.deepCopy();
        try {
            stored.addProperty("revoked", true);
            save();
        } catch (IOException err) { state = backup; throw err; }
    }
    public synchronized JsonObject workspaceResult(JsonObject session) { ensureSession(session); JsonObject w = filtered(session); return J.obj("ok", true, "result", w, "workspace", w, "version", version()); }

    public synchronized boolean may(JsonObject session, String permission, String department) {
        ensureSession(session);
        return has(me(session), permission, department);
    }

    // Mọi quyền đang có hiệu lực của người đăng nhập, ở bất kỳ phòng nào
    public synchronized Set<String> permissions(JsonObject session) {
        ensureSession(session);
        JsonObject u = me(session);
        Set<String> result = new HashSet<>();
        for (String p : admin(u) ? ADMIN_PERMS : PERMS) if (has(u, p, null)) result.add(p);
        return result;
    }

    // Những quyền người đăng nhập được cấp lại cho người khác
    public synchronized Set<String> grantablePerms(JsonObject session) {
        ensureSession(session);
        JsonObject u = me(session);
        Set<String> result = new HashSet<>();
        for (JsonElement raw : list("grants")) {
            JsonObject g = raw.getAsJsonObject();
            if (!J.s(g, "to").equals(J.s(u, "id")) || !J.b(g, "regrant") || !live(g)) continue;
            List<String> perms = strings(J.a(g, "perms"));
            if (g.has("grantable")) perms.retainAll(strings(J.a(g, "grantable")));
            result.addAll(perms);
        }
        return result;
    }

    // Dùng dịch vụ gửi thư đã cấu hình
    public void useMail(MailSender sender) { mail = sender; }
    MailSender mail() { return mail; }
    void usePush(WebPush sender) { push = sender; push.start(); }
    // Khóa công khai để trình duyệt đăng ký nhận thông báo đẩy
    public synchronized String pushKey() throws Exception { return push.publicKey(); }
    public synchronized void setPush(JsonObject session, String endpoint, boolean on) throws Exception {
        String uid = J.s(me(ensureSession(session)), "id");
        if (on) push.turnOn(uid, endpoint); else push.turnOff(endpoint);
    }
    public boolean mailReady() { return mail.ready(); }
    public JsonObject sendEmailCode(JsonObject session, String email, String password) throws Exception { return emailCheck.send(session, email, password); }
    public JsonObject confirmEmailCode(JsonObject session, String code) throws Exception { return emailCheck.confirm(session, code); }
    public void removeOtpEmail(JsonObject session, String password) throws Exception { emailCheck.remove(session, password); }
    public synchronized int processDigests() throws IOException { return digest.run(); }
    public synchronized JsonObject adminDesk(JsonObject session) { ensureSession(session); return adminDesk.read(me(session)); }

    public synchronized JsonObject documentActions(JsonObject session, JsonObject doc) {
        ensureSession(session);
        JsonObject u = me(session);
        String uid = J.s(u, "id");
        String dept = docDept(doc);
        String approverId = J.s(doc, "approver");
        boolean author = uid.equals(J.s(doc, "author"));
        boolean mayReview = !author && !approverId.isBlank()
            && (approverId.equals(uid) || delegates(u, approverId, "approve", dept))
            && has(u, "approve", dept);
        boolean mayIssue = mayReview || has(u, "docImport", dept);
        boolean handles = handlesDocument(u, doc) && !closed(doc);
        boolean maySplit = handles && (has(u, "assign", dept) || leads(u, doc)) && !concluded(doc);
        boolean mayUpload = J.s(doc, "dir").equals("in") ? has(u, "docImport", dept) : author && J.s(doc, "status").equals("Dự thảo");
        return J.obj("dept", dept, "author", author, "mayReview", mayReview, "mayIssue", mayIssue,
            "mayRoute", handles, "mayClose", handles, "maySplit", maySplit, "mayAssignAll", maySplit && has(u, "assign", null),
            "mayUpload", mayUpload, "openTasks", openTasks(doc));
    }

    // Nút ở trang chi tiết lịch: tách và soạn kết luận, giao tất cả
    public synchronized JsonObject eventActions(JsonObject session, JsonObject event) {
        ensureSession(session);
        JsonObject u = me(session);
        boolean maySplit = draftsConclusion(u, event) && !concluded(event) && !J.s(event, "status").equals("cancelled");
        return J.obj("maySplit", maySplit,
            "mayAssignAll", maySplit && J.s(event, "host").equals(J.s(u, "id")) && has(u, "assign", null));
    }

    public synchronized JsonArray permittedDepartments(JsonObject session, String permission, boolean includeOwnDept) {
        ensureSession(session);
        JsonObject u = me(session);
        JsonArray out = new JsonArray();
        if (admin(u)) return out;
        for (JsonElement raw : list("depts")) {
            JsonObject d = raw.getAsJsonObject();
            if (!tenant(u).equals(J.s(d, "tenantId"))) continue;
            String id = J.s(d, "id");
            if (has(u, permission, id) || (includeOwnDept && id.equals(J.s(u, "dept")))) {
                out.add(d.deepCopy());
            }
        }
        return out;
    }

    public synchronized JsonArray approverCandidates(JsonObject session) {
        ensureSession(session);
        JsonObject u = me(session);
        JsonArray out = new JsonArray();
        if (admin(u)) return out;
        String uid = J.s(u, "id");
        for (JsonElement raw : list("users")) {
            JsonObject candidate = raw.getAsJsonObject();
            if (!tenant(u).equals(tenant(candidate)) || !active(candidate) || admin(candidate) || J.s(candidate, "id").equals(uid)) continue;
            if (has(candidate, "approve", null)) out.add(candidate.deepCopy());
        }
        return out;
    }

    public synchronized JsonObject readSupportData(JsonObject session, String id, String scope) throws IOException {
        ensureSession(session);
        JsonObject u = me(session);
        JsonObject backup = state.deepCopy();
        try {
            JsonElement res = supportAccess(u, id, scope);
            save();
            return res.getAsJsonObject();
        } catch (Exception err) {
            state = backup;
            if (err instanceof ApiError ae && ae.status == 403) {
                JsonObject sr = find("support", id);
                String targetTenant = sr == null ? "" : J.s(sr, "tenantId");
                if (sr != null && (admin(u) && J.s(sr, "requestedBy").equals(J.s(u, "id")) || tenant(u).equals(targetTenant))) {
                    J.a(sr, "log").add(J.obj("at", now(), "by", J.s(u, "id"), "scope", scope, "allowed", false, "text", "Từ chối truy cập ngoài quyền hỗ trợ"));
                }
                audit(u, "supportAccess.denied", id, targetTenant);
                try { save(); } catch (IOException saveErr) { state = backup; err.addSuppressed(saveErr); }
            }
            throw err;
        }
    }

    public synchronized JsonObject taskActions(JsonObject session, String taskId) {
        ensureSession(session);
        JsonObject user = me(session);
        JsonObject selected = task(user, taskId);
        String uid = J.s(user, "id");
        String status = J.s(selected, "st");
        boolean owner = J.s(selected, "owner").equals(uid);
        boolean assigner = J.s(selected, "assigner").equals(uid);
        boolean editable = Set.of("todo", "doing").contains(status);
        boolean canModify = involved(user, selected) || has(user, "edit", J.s(selected, "dept"));
        return J.obj(
            "owner", owner,
            "submit", owner && editable,
            "review", status.equals("review") && approver(user, selected),
            "move", editable && (owner || assigner || has(user, "edit", J.s(selected, "dept"))),
            "changeDue", !status.equals("done") && (assigner || has(user, "changeDue", J.s(selected, "dept"))),
            "editDraft", status.equals("draft") && assigner && has(user, "assign", J.s(selected, "dept")),
            "mayReject", owner && !assigner && editable && J.o(selected, "wrong").isEmpty(),
            "mayEdit", !status.equals("done") && (assigner || has(user, "edit", J.s(selected, "dept"))),
            "mayUrge", mayUrge(user, selected) && !businessNow().isBefore(urgeAgain(selected)),
            "mayUpload", editable && canModify,
            "mayComment", !status.equals("done") && canModify
        );
    }
    private JsonObject filtered(JsonObject session) {
        JsonObject u = me(session), result = workspace().deepCopy(); String t = tenant(u);
        for (String key : List.of("users", "depts", "docs", "tasks", "events", "grants", "notifs", "imports", "aiLog", "support", "logs", "leaders", "tickets")) {
            JsonArray visible = new JsonArray();
            for (JsonElement raw : list(key)) {
                JsonObject item = raw.getAsJsonObject(); boolean permitted = !admin(u) && !t.isBlank() && J.s(item, "tenantId").equals(t);
                if (admin(u)) permitted = switch (key) {
                    case "support" -> has(u, "qtHoTro", null);
                    case "logs" -> J.s(item, "uid").equals(J.s(u, "id")) || has(u, "qtNhatKy", null) && J.s(item, "area").equals("Khu quản trị");
                    case "notifs" -> J.s(item, "to").equals(J.s(u, "id"));
                    case "grants" -> ADMIN_PERMS.containsAll(strings(J.a(item, "perms"))) && (J.s(item, "to").equals(J.s(u, "id")) || has(u, "qtCapQuyen", null));
                    case "tickets" -> tickets.canSee(u, item);
                    default -> false;
                };
                else if (permitted) permitted = switch (key) {
                    case "tasks" -> canSeeTask(u, item);
                    case "docs" -> canSeeDocument(u, item);
                    case "events" -> canSeeEvent(u, item);
                    case "notifs" -> J.s(item, "to").equals(J.s(u, "id"));
                    case "grants" -> J.s(item, "to").equals(J.s(u, "id")) || J.s(item, "from").equals(J.s(u, "id")) || has(u, "regrant", J.s(item, "dept"));
                    case "imports" -> J.s(item, "by").equals(J.s(u, "id")) || has(u, "docImport", J.s(item, "dept").isBlank() ? defaultDept(t) : J.s(item, "dept"));
                    case "support" -> has(u, "dataAccess", null);
                    case "tickets" -> tickets.canSee(u, item);
                    case "leaders" -> leader(u);
                    case "logs" -> J.s(item, "uid").equals(J.s(u, "id")) || leader(u);
                    case "aiLog" -> J.s(item, "uid").equals(J.s(u, "id")) || leader(u);
                    default -> true;
                };
                if (permitted) {
                    JsonObject copy = item.deepCopy();
                    if (key.equals("tasks")) {
                        copy.addProperty("canApprove", J.s(item, "st").equals("review") && approver(u, item));
                    }
                    if (key.equals("grants")) {
                        copy.addProperty("effective", live(item));
                        copy.addProperty("canRevoke", canRevokeGrant(u, item));
                    }
                    if (key.equals("docs")) { JsonArray tasks = new JsonArray(), events = new JsonArray(); for (String id : strings(J.a(item, "tasks"))) { JsonObject task = find("tasks", id); if (task != null && canSeeTask(u, task)) tasks.add(id); } for (String id : strings(J.a(item, "events"))) { JsonObject event = find("events", id); if (event != null && canSeeEvent(u, event)) events.add(id); } copy.add("tasks", tasks); copy.add("events", events); }
                    if (key.equals("support")) copy.remove("expiresEpoch");
                    if (key.equals("events") && !J.s(item, "host").equals(J.s(u, "id")) && !J.s(item, "createdBy").equals(J.s(u, "id"))) {
                        JsonObject own = new JsonObject(); String note = J.s(J.o(item, "respNote"), J.s(u, "id"));
                        if (!note.isBlank()) own.addProperty(J.s(u, "id"), note);
                        copy.add("respNote", own);
                    }
                    visible.add(copy);
                }
            }
            result.add(key, visible);
        }
        result.add("org", admin(u) ? new JsonObject() : J.o(J.o(state, "orgSettings"), t).deepCopy());
        JsonObject ownPreferences = J.o(J.o(state, "userPrefs"), J.s(u, "id")).size() > 0 ? J.o(J.o(state, "userPrefs"), J.s(u, "id")).deepCopy() : J.o(workspace(), "prefs").deepCopy();
        if (!ownPreferences.has("taskReminders")) ownPreferences.add("taskReminders", new JsonObject());
        result.add("prefs", ownPreferences);
        JsonObject handovers = J.o(workspace(), "handovers");
        JsonObject h = handovers.has(t) ? J.o(handovers, t) : J.o(workspace(), "handover");
        result.add("handover", has(u, "handover", null) && t.equals(J.s(h, "tenantId")) ? h.deepCopy() : JsonNull.INSTANCE);
        JsonArray sessions = new JsonArray();
        for (JsonElement raw : J.o(state, "sessions").asMap().values()) { JsonObject s = raw.getAsJsonObject(); if (J.s(s, "uid").equals(J.s(u, "id")) && !J.b(s, "revoked") && J.n(s, "expires") > epoch()) sessions.add(J.obj("id", J.s(s, "id"), "dev", J.s(s, "device").isBlank() ? "Trình duyệt" : J.s(s, "device"), "place", "Cục bộ", "last", Instant.ofEpochSecond(J.n(s, "created")).toString(), "current", J.s(s, "id").equals(J.s(session, "id")), "icon", "monitor")); }
        result.add("sessions", sessions);
        result.addProperty("otpEmail", emailCheck.verified(J.s(u, "id")));
        result.addProperty("pendingEmail", emailCheck.pending(J.s(u, "id")));
        if (!admin(u)) { result.add("backups", new JsonArray()); result.add("restoreTests", new JsonArray()); JsonArray communes = new JsonArray(); for (JsonElement raw : list("communes")) if (J.s(raw.getAsJsonObject(), "id").equals(t.equals("namdan") ? "nd" : t)) communes.add(raw.deepCopy()); result.add("communes", communes); }
        return result;
    }
    public synchronized JsonObject command(JsonObject session, JsonObject input) throws Exception {
        ensureSession(session);
        // Khóa chung để hai yêu cầu không ghi đè nhau
        J.allow(input, "action", "args", "expectedVersion", "commandId", "clientId");
        String action = J.required(input, "action"), commandId = J.required(input, "commandId");
        J.check(commandId.length() <= 128 && commandId.matches("[A-Za-z0-9_-]+"), 400, "VALIDATION", "Mã yêu cầu không hợp lệ.");
        J.check(input.has("args") && input.get("args").isJsonArray(), 400, "VALIDATION", "args phải là danh sách.");
        JsonArray args = input.getAsJsonArray("args");
        J.check(args.size() <= 8 && input.has("expectedVersion") && input.get("expectedVersion").isJsonPrimitive() && input.get("expectedVersion").getAsString().matches("[0-9]{1,18}"), 400, "VALIDATION", "Thiếu phiên bản dữ liệu hợp lệ.");
        JsonObject u = me(session);
        J.check(active(u), 401, "UNAUTHENTICATED", "Vui lòng đăng nhập lại.");
        String scopeKey = J.s(session, "id") + ":" + J.s(u, "id") + ":" + commandId;
        String hash = J.sha(canonical(J.obj("action", action, "args", args, "clientId", input.get("clientId"))));
        JsonObject prior = J.o(J.o(state, "commands"), scopeKey);
        if (prior.has("hash")) {
            J.check(J.constant(J.s(prior, "hash"), hash), 409, "COMMAND_ID_CONFLICT", "Mã yêu cầu đã được dùng cho nội dung khác.");
            return J.obj("ok", true, "result", replayResult(session, action, prior.get("result")), "workspace", filtered(session), "version", J.n(prior, "version"), "currentVersion", version(), "replayed", true);
        }
        J.check(J.n(input, "expectedVersion") == version(), 409, "VERSION_CONFLICT", "Dữ liệu đã thay đổi. Vui lòng tải lại rồi thử lại.");
        JsonObject backup = state.deepCopy();
        try {
            JsonElement result = dispatch(session, action, args, J.s(input, "clientId"));
            state.addProperty("version", version() + 1);
            JsonElement receipt = result.deepCopy();
            if (INVITE_ACTIONS.contains(action) && receipt.isJsonObject()) J.o(receipt.getAsJsonObject(), "activation").remove("token");
            J.o(state, "commands").add(scopeKey, J.obj("hash", hash, "result", receipt, "version", version()));
            audit(u, action, admin(u) ? logObject(args, result) : commandId, tenant(u));
            save();
            return J.obj("ok", true, "result", result, "workspace", filtered(session), "version", version());
        } catch (Exception err) {
            state = backup;
            if (action.equals("supportAccess") && err instanceof ApiError ae && ae.status == 403) {
                String id = args.size() > 0 && args.get(0).isJsonPrimitive() ? args.get(0).getAsString() : "";
                String requested = args.size() > 1 && args.get(1).isJsonPrimitive() ? args.get(1).getAsString() : "";
                JsonObject sr = find("support", id);
                String targetTenant = sr == null ? "" : J.s(sr, "tenantId");
                if (sr != null && (admin(u) && J.s(sr, "requestedBy").equals(J.s(u, "id")) || tenant(u).equals(targetTenant))) J.a(sr, "log").add(J.obj("at", now(), "by", J.s(u, "id"), "scope", requested, "allowed", false, "text", "Từ chối truy cập ngoài quyền hỗ trợ"));
                audit(u, "supportAccess.denied", id, targetTenant); state.addProperty("version", version() + 1);
                try { save(); } catch (IOException saveErr) { state = backup; err.addSuppressed(saveErr); }
            }
            if (err instanceof IllegalStateException || err instanceof UnsupportedOperationException || err instanceof ClassCastException) throw new ApiError(400, "VALIDATION", "Kiểu dữ liệu không hợp lệ.");
            throw err;
        }
    }
    // Tên đối tượng ghi vào nhật ký khu quản trị
    private String logObject(JsonArray args, JsonElement result) {
        JsonObject target = result.isJsonObject() ? result.getAsJsonObject() : new JsonObject();
        if (target.isEmpty() && !args.isEmpty() && args.get(0).isJsonPrimitive()) {
            for (String key : List.of("users", "communes", "tickets", "grants")) {
                JsonObject found = find(key, args.get(0).getAsString());
                if (found != null) target = found;
            }
        }
        String code = J.s(target, "code");
        for (String key : List.of("display", "name", "title", "reason")) {
            if (!J.s(target, key).isBlank()) return code.startsWith("HT-") || code.startsWith("GY-") ? code + ", " + J.s(target, key) : J.s(target, key);
        }
        return "";
    }
    private static String canonical(JsonElement value) {
        if (value == null || value.isJsonNull()) return "null";
        if (value.isJsonObject()) { JsonObject result = new JsonObject(); new TreeSet<>(value.getAsJsonObject().keySet()).forEach(k -> result.add(k, J.GSON.fromJson(canonical(value.getAsJsonObject().get(k)), JsonElement.class))); return J.GSON.toJson(result); }
        if (value.isJsonArray()) { JsonArray result = new JsonArray(); for (JsonElement item : value.getAsJsonArray()) result.add(J.GSON.fromJson(canonical(item), JsonElement.class)); return J.GSON.toJson(result); }
        return J.GSON.toJson(value);
    }
    private JsonElement dispatch(JsonObject session, String action, JsonArray args, String clientId) throws Exception {
        JsonObject u = me(session);
        return switch (action) {
            case "createTask" -> createTask(u, argObj(args, 0), clientId);
            case "updateTask" -> updateTask(u, argString(args, 0), argObj(args, 1), optionalString(args, 2));
            case "rejectTask" -> rejectTask(u, argString(args, 0), argString(args, 1));
            case "moveTask" -> moveTask(u, argString(args, 0), argString(args, 1));
            case "toggleCheck", "togglePart" -> toggleTask(u, action, argString(args, 0), argString(args, 1));
            case "submitResult", "approve", "returnTask" -> reviewTask(u, action, argString(args, 0), argObj(args, 1));
            case "seenReturn", "addComment", "addFile" -> taskAccessory(u, action, args);
            case "createEvent" -> createEvent(u, argObj(args, 0), clientId);
            case "updateEvent" -> updateEvent(u, argString(args, 0), argObj(args, 1), optionalString(args, 2));
            case "cancelEvent", "respond" -> eventAction(u, action, argString(args, 0), argString(args, 1), optionalString(args, 2));
            case "markRead", "markAllRead", "markDocSeen" -> markRead(u, action, args);
            case "createGrant" -> createGrant(u, argObj(args, 0), clientId);
            case "revokeGrant" -> revokeGrant(u, argString(args, 0), optionalString(args, 1));
            case "inviteUser" -> inviteUser(session, u, argObj(args, 0), clientId);
            case "inviteLeader" -> inviteLeader(session, u, argObj(args, 0), clientId);
            case "reinviteUser" -> reinviteUser(session, u, argString(args, 0));
            case "cancelInvitation" -> cancelInvitation(u, argString(args, 0));
            case "getInvitation" -> getInvitation(u, argString(args, 0));
            case "setTaskReminder" -> setTaskReminder(u, argString(args, 0), argObj(args, 1));
            case "eventRead" -> eventRead(u, argString(args, 0));
            case "importEvents" -> importEvents(u, arg(args, 0));
            case "reactivate" -> reactivate(u, argString(args, 0));
            case "revokeSession" -> revokeSession(u, argString(args, 0));
            case "logoutOthers" -> logoutOthers(session, u);
            case "urgeTask" -> urgeTask(u, argString(args, 0), optionalString(args, 1));
            case "confirmHandover" -> handover(u, argObj(args, 0));
            case "adminRequest" -> requestSupport(u, argObj(args, 0), clientId);
            case "communeDecide" -> decideSupport(u, args);
            case "supportAccess" -> supportAccess(u, argString(args, 0), argString(args, 1));
            case "revokeSupport" -> revokeSupport(u, argString(args, 0));
            case "saveProfile" -> saveProfile(u, argString(args, 0), argObj(args, 1));
            case "setPref" -> setPref(u, argString(args, 0), argString(args, 1), arg(args, 2));
            case "saveOrgSettings" -> saveOrgSettings(u, argObj(args, 0));
            case "setOrgSwitch" -> setOrgSwitch(u, argString(args, 0), arg(args, 1).getAsBoolean());
            case "createTicket" -> tickets.create(u, argObj(args, 0));
            case "replyTicket" -> tickets.reply(u, argString(args, 0), argObj(args, 1));
            case "assignTicket" -> tickets.assign(u, argString(args, 0), argString(args, 1));
            case "rateTicket" -> tickets.rate(u, argString(args, 0), arg(args, 1).getAsInt(), optionalString(args, 2));
            case "inviteAdmin" -> adminDesk.invite(session, u, argObj(args, 0));
            case "lockUser" -> adminDesk.lock(u, argString(args, 0));
            case "unlockUser" -> adminDesk.unlock(u, argString(args, 0));
            case "logoutUser" -> adminDesk.logout(u, argString(args, 0));
            case "createCommune", "updateCommune" -> commune(u, action, args, clientId);
            case "addImportFile", "runImport", "retryImport", "approveImport" -> importAction(u, action, args, clientId);
            case "registerIncoming" -> registerIncoming(u, argObj(args, 0));
            case "saveConclusion" -> saveConclusion(u, argString(args, 0), argString(args, 1), argObj(args, 2));
            case "assignConclusion" -> assignConclusion(u, argString(args, 0), argString(args, 1), args.size() > 2 ? argObj(args, 2) : new JsonObject());
            case "routeDocument" -> routeDocument(u, argString(args, 0), argObj(args, 1));
            case "closeDocument" -> closeDocument(u, argString(args, 0), argObj(args, 1));
            case "saveOutgoing" -> saveOutgoing(u, argObj(args, 0), clientId);
            case "transitionOutgoing" -> transitionOutgoing(u, argString(args, 0), argString(args, 1), optionalString(args, 2));
            default -> throw new ApiError(400, "UNKNOWN_COMMAND", "Lệnh không được hỗ trợ.");
        };
    }
    private static JsonElement arg(JsonArray a, int i) { J.check(i < a.size() && !a.get(i).isJsonNull(), 400, "VALIDATION", "Thiếu tham số thao tác."); return a.get(i); }
    private static JsonObject argObj(JsonArray a, int i) { JsonElement v = arg(a, i); J.check(v.isJsonObject(), 400, "VALIDATION", "Tham số phải là đối tượng."); return v.getAsJsonObject(); }
    private static String argString(JsonArray a, int i) { JsonElement v = arg(a, i); J.check(v.isJsonPrimitive() && v.getAsJsonPrimitive().isString(), 400, "VALIDATION", "Tham số phải là chuỗi."); return v.getAsString(); }
    private static String optionalString(JsonArray a, int i) { return i < a.size() && !a.get(i).isJsonNull() ? argString(a, i) : ""; }
    String newId(String prefix, String proposed) {
        String id = proposed.isBlank() ? prefix + "_" + UUID.randomUUID() : proposed;
        J.check(id.matches("[A-Za-z0-9][A-Za-z0-9_-]{0,95}"), 400, "VALIDATION", "Mã đối tượng không hợp lệ.");
        for (String key : List.of("tasks", "events", "docs", "users", "grants", "imports", "support", "communes", "tickets")) J.check(find(key, id) == null, 409, "ID_CONFLICT", "Mã đối tượng đã tồn tại."); return id;
    }
    private JsonObject tenantObject(JsonObject u, String collection, String id) {
        JsonObject item = find(collection, id);
        J.check(!admin(u) && item != null && !tenant(u).isBlank() && tenant(u).equals(J.s(item, "tenantId")), 404, "NOT_FOUND", "Không tìm thấy đối tượng trong phạm vi của bạn."); return item;
    }
    private JsonObject participant(JsonObject u, String id) {
        JsonObject target = user(id);
        J.check(target != null && active(target) && !admin(target) && !tenant(u).isBlank() && tenant(u).equals(tenant(target)), 403, "FORBIDDEN", "Người tham gia không thuộc phạm vi tài khoản hoạt động của đơn vị."); return target;
    }
    private static LocalDateTime date(String value, boolean end) {
        try { J.check(value.matches("\\d{4}-\\d{2}-\\d{2}(T\\d{2}:\\d{2}(:\\d{2})?)?"), 400, "VALIDATION", "Ngày giờ không hợp lệ."); return value.length() == 10 ? LocalDate.parse(value).atTime(end ? LocalTime.of(23, 59, 59) : LocalTime.MIDNIGHT) : LocalDateTime.parse(value); }
        catch (java.time.format.DateTimeParseException e) { throw new ApiError(400, "VALIDATION", "Ngày giờ không hợp lệ."); }
    }
    private boolean scope(String parent, String child) { return parent.equals("*") || parent.equals(child); }
    private boolean live(JsonObject g, Set<String> visited) {
        if (g == null || !visited.add(J.s(g, "id")) || g.has("revoked") && !g.get("revoked").isJsonNull() || !active(user(J.s(g, "to")))) return false;
        if (!J.s(g, "start").isBlank() && date(J.s(g, "start"), false).isAfter(businessNow())) return false;
        if (!J.s(g, "end").isBlank() && date(J.s(g, "end"), true).isBefore(businessNow())) return false;
        // Quyền gốc do quản trị cấp cho lãnh đạo xã
        if (J.s(g, "from").equals("platform")) return Set.of("g0", "mh_g0").contains(J.s(g, "id")) || J.b(g, "platformRoot");
        JsonObject from = user(J.s(g, "from")), parent = find("grants", J.s(g, "parentId"));
        if (!active(from) || !tenant(from).equals(J.s(g, "tenantId")) || parent == null || !J.s(parent, "to").equals(J.s(g, "from")) || !scope(J.s(parent, "dept"), J.s(g, "dept")) || !J.b(parent, "regrant")) return false;
        for (JsonElement p : J.a(g, "perms")) if (!J.contains(J.a(parent, "perms"), p.getAsString())) return false;
        if (!J.s(parent, "end").isBlank() && (J.s(g, "end").isBlank() || date(J.s(g, "end"), true).isAfter(date(J.s(parent, "end"), true)))) return false;
        return live(parent, visited);
    }
    boolean live(JsonObject g) { return live(g, new HashSet<>()); }
    boolean has(JsonObject u, String permission, String dept) {
        if (!active(u) || admin(u) != ADMIN_PERMS.contains(permission)) return false;
        for (JsonElement raw : list("grants")) { JsonObject g = raw.getAsJsonObject(); if (tenant(u).equals(J.s(g, "tenantId")) && J.s(g, "to").equals(J.s(u, "id")) && J.contains(J.a(g, "perms"), permission) && (dept == null || scope(J.s(g, "dept"), dept)) && live(g)) return true; } return false;
    }
    // Mã những người đang có một quyền; tenantId rỗng là quản trị viên
    List<String> holders(String permission, String tenantId) {
        List<String> ids = new ArrayList<>();
        for (JsonElement raw : list("users")) {
            JsonObject u = raw.getAsJsonObject();
            if (tenant(u).equals(tenantId) && has(u, permission, null)) ids.add(J.s(u, "id"));
        }
        return ids;
    }
    private boolean leader(JsonObject u) { return !admin(u) && Set.of("ct", "pct").contains(J.s(u, "role")) && has(u, "regrant", null); }
    private boolean involved(JsonObject u, JsonObject t) { String uid = J.s(u, "id"); return J.s(t, "owner").equals(uid) || J.s(t, "assigner").equals(uid) || J.contains(J.a(t, "collab"), uid) || J.s(t, "approver").equals(uid) && delegates(u, J.s(t, "assigner"), "approve", J.s(t, "dept")); }
    boolean canSeeTask(JsonObject u, JsonObject t) { return !admin(u) && tenant(u).equals(J.s(t, "tenantId")) && (J.s(t, "st").equals("draft") ? J.s(t, "assigner").equals(J.s(u, "id")) : involved(u, t) || has(u, "view", J.s(t, "dept"))); }
    private JsonObject task(JsonObject u, String id) { JsonObject t = tenantObject(u, "tasks", id); J.check(canSeeTask(u, t), 404, "NOT_FOUND", "Không tìm thấy công việc trong phạm vi của bạn."); return t; }
    private boolean delegates(JsonObject u, String assigner, String permission, String dept) {
        for (JsonElement raw : list("grants")) { JsonObject g = raw.getAsJsonObject(); if (!J.s(g, "to").equals(J.s(u, "id")) || !J.contains(J.a(g, "perms"), permission) || !scope(J.s(g, "dept"), dept) || !live(g)) continue;
            JsonObject cursor = g; Set<String> seen = new HashSet<>(); while (cursor != null && seen.add(J.s(cursor, "id"))) { if (J.s(cursor, "from").equals(assigner)) return true; cursor = find("grants", J.s(cursor, "parentId")); }
        } return false;
    }
    boolean approver(JsonObject u, JsonObject t) { return !J.s(t, "owner").equals(J.s(u, "id")) && (J.s(t, "assigner").equals(J.s(u, "id")) || delegates(u, J.s(t, "assigner"), "approve", J.s(t, "dept"))); }
    private void mutable(JsonObject t) { J.check(!J.s(t, "st").equals("done"), 409, "WORKFLOW_CONFLICT", "Công việc đã hoàn thành; không thể mở lại hoặc sửa âm thầm."); }
    private void history(JsonObject t, JsonObject u, String type, String text) { J.a(t, "history").add(J.obj("at", now(), "by", J.s(u, "id"), "type", type, "text", text)); }
    // Người nhận có bật loại thông báo này không
    boolean wantsInApp(String userId, String type) {
        JsonObject prefs = prefsOf(userId);
        boolean groupOn = groupOn(prefs, "types");
        for (JsonElement raw : J.a(prefs, "types")) {
            JsonObject row = raw.getAsJsonObject();
            if (J.s(row, "key").equals(type)) return J.b(row, "locked") || groupOn && J.b(row, "app");
        }
        return groupOn;
    }
    // Lựa chọn của một người; chưa chỉnh gì thì dùng mặc định
    JsonObject prefsOf(String uid) {
        JsonObject own = J.o(J.o(state, "userPrefs"), uid);
        return own.isEmpty() ? J.o(workspace(), "prefs") : own;
    }
    // Công tắc chính của nhóm types, remind hoặc digest
    static boolean groupOn(JsonObject prefs, String group) {
        return !prefs.has("master") || J.b(J.o(prefs, "master"), group);
    }
    boolean inQuietHours(JsonObject u) {
        if (u == null || admin(u)) return false;   // quản trị không có mục giờ yên lặng
        JsonObject prefs = J.o(J.o(state, "userPrefs"), J.s(u, "id"));
        if (prefs.size() == 0) prefs = J.o(workspace(), "prefs");
        JsonObject quiet = J.o(prefs, "quiet");
        if (!J.b(quiet, "on")) return false;
        try {
            LocalTime from = LocalTime.parse(J.s(quiet, "from"));
            LocalTime to = LocalTime.parse(J.s(quiet, "to"));
            LocalTime nowTime = businessNow().toLocalTime();
            if (from.equals(to)) return false;
            return from.isBefore(to)
                ? !nowTime.isBefore(from) && nowTime.isBefore(to)
                : !nowTime.isBefore(from) || nowTime.isBefore(to);
        } catch (RuntimeException invalid) {
            return false;
        }
    }
    void notifyUsers(JsonObject u, Collection<String> to, String type, String title, String kind, String id) {
        for (String target : new LinkedHashSet<>(to)) {
            if (target.isBlank() || target.equals(J.s(u, "id")) || user(target) == null || !wantsInApp(target, type)) continue;
            list("notifs").add(J.obj("id", "n_" + UUID.randomUUID(), "to", target, "type", type, "title", title, "body", "", "at", now(), "read", false, "tenantId", tenant(user(target)), "target", J.obj("kind", kind, "id", id)));
        }
    }
    private List<String> strings(JsonArray items) { List<String> result = new ArrayList<>(); for (JsonElement raw : items) { J.check(raw.isJsonPrimitive() && raw.getAsJsonPrimitive().isString(), 400, "VALIDATION", "Danh sách phải gồm các chuỗi."); J.check(!result.contains(raw.getAsString()), 400, "VALIDATION", "Danh sách bị trùng."); result.add(raw.getAsString()); } return result; }
    private void validateTaskForm(JsonObject u, JsonObject f, boolean draft) {
        J.required(f, "title");
        if (!draft || !J.s(f, "owner").isBlank()) participant(u, J.required(f, "owner"));
        if (!draft || !J.s(f, "due").isBlank()) date(J.required(f, "due"), true);
        String dept = J.required(f, "dept"); JsonObject d = find("depts", dept);
        J.check(d != null && tenant(u).equals(J.s(d, "tenantId")), 403, "FORBIDDEN", "Phòng không thuộc đơn vị của bạn.");
        for (String id : strings(J.a(f, "collab"))) { participant(u, id); J.check(!id.equals(J.s(f, "owner")), 400, "VALIDATION", "Người phụ trách chính không đồng thời ở danh sách phối hợp."); }
        if (!J.s(f, "owner").isBlank()) J.check(J.s(user(J.s(f, "owner")), "dept").equals(dept), 400, "VALIDATION", "Người phụ trách phải thuộc phòng được giao.");
        if (!J.s(f, "pr").isBlank()) J.check(Set.of("low", "med", "high", "urgent").contains(J.s(f, "pr")), 400, "VALIDATION", "Mức ưu tiên không hợp lệ.");
        String reviewer = J.s(f, "approver");
        if (!reviewer.isBlank()) { JsonObject approver = participant(u, reviewer); String assigner = J.s(f, "assigner").isBlank() ? J.s(u, "id") : J.s(f, "assigner"); J.check(reviewer.equals(assigner) || delegates(approver, assigner, "approve", dept), 403, "FORBIDDEN", "Người duyệt phải là người giao hoặc người được ủy quyền duyệt còn hiệu lực."); }
        if (f.has("collab")) J.check(f.get("collab").isJsonArray(), 400, "VALIDATION", "Danh sách phối hợp không hợp lệ.");
    }
    private JsonArray fileMetadata(JsonObject u, JsonArray values, String contextType, String contextId) {
        JsonArray result = new JsonArray();
        for (JsonElement raw : values) {
            J.check(raw.isJsonObject(), 400, "VALIDATION", "Tệp đính kèm phải có mã tải lên."); String id = J.required(raw.getAsJsonObject(), "id"); JsonObject record = null;
            for (JsonElement file : J.a(state, "fileRecords")) if (J.s(file.getAsJsonObject(), "id").equals(id)) record = file.getAsJsonObject();
            J.check(record != null && tenant(u).equals(J.s(record, "tenantId")) && J.s(record, "contextType").equals(contextType) && J.s(record, "contextId").equals(contextId), 400, "VALIDATION", "Tệp chưa được tải lên trong đúng ngữ cảnh.");
            result.add(publicFile(record));
        } return result;
    }
    private JsonObject publicFile(JsonObject record) { return J.obj("id", J.s(record, "id"), "name", J.s(record, "name"), "size", J.s(record, "size"), "kind", J.s(record, "kind"), "mime", J.s(record, "mime"), "bytes", J.n(record, "bytes"), "stored", true); }
    private JsonObject createTask(JsonObject u, JsonObject f, String clientId) {
        J.allow(f, "title", "desc", "pr", "draft", "owner", "dept", "due", "collab", "cl", "tags", "doc", "event", "approver", "files");
        JsonObject fields = f.deepCopy(); boolean draft = J.b(f, "draft");
        if (J.s(fields, "dept").isBlank()) { JsonObject owner = user(J.s(f, "owner")); fields.addProperty("dept", owner == null ? J.s(u, "dept") : J.s(owner, "dept")); }
        validateTaskForm(u, fields, draft); String dept = J.s(fields, "dept");
        J.check(has(u, "assign", dept), 403, "FORBIDDEN", "Bạn không có quyền giao việc trong phòng này.");
        String id = newId("t", clientId); JsonArray checklist = new JsonArray(), parts = new JsonArray(); int index = 0;
        for (String text : strings(J.a(fields, "cl"))) if (!text.trim().isBlank()) checklist.add(J.obj("id", "c" + (++index), "text", text.trim(), "done", false, "verified", null));
        for (String member : strings(J.a(fields, "collab"))) parts.add(J.obj("uid", member, "part", "Phối hợp theo yêu cầu của người phụ trách chính", "done", false));
        String docId = J.s(f, "doc"); if (!docId.isBlank()) checkNotClosed(document(u, docId));
        String eventId = J.s(f, "event"); if (!eventId.isBlank()) event(u, eventId);
        JsonObject t = J.obj("id", id, "code", draft ? "Bản nháp" : "CV-" + UUID.randomUUID().toString().substring(0, 8), "title", J.required(f, "title"), "desc", J.s(f, "desc"), "pr", J.s(f, "pr").isBlank() ? "med" : J.s(f, "pr"), "st", draft ? "draft" : "todo", "owner", J.s(f, "owner").isBlank() ? null : J.s(f, "owner"), "assigner", J.s(u, "id"), "createdBy", J.s(u, "id"), "dept", dept, "due", J.s(f, "due").isBlank() ? null : J.s(f, "due"), "created", now(), "collab", J.a(f, "collab"), "collabParts", parts, "cl", checklist, "files", fileMetadata(u, J.a(f, "files"), "task", id), "comments", new JsonArray(), "history", new JsonArray(), "subs", new JsonArray(), "dueHist", new JsonArray(), "tags", strings(J.a(f, "tags")), "doc", docId.isBlank() ? null : docId, "event", eventId.isBlank() ? null : eventId, "approver", J.s(f, "approver").isBlank() ? J.s(u, "id") : J.s(f, "approver"), "returned", null, "progress", 0, "tenantId", tenant(u));
        history(t, u, "create", draft ? "Lưu bản nháp" : "Giao công việc"); list("tasks").add(t);
        if (!draft && !docId.isBlank()) attachTaskToDocument(docId, id);
        List<String> recipients = strings(J.a(t, "collab")); recipients.add(J.s(t, "owner"));
        if (!draft) notifyUsers(u, recipients, "assign", "Bạn được giao việc: " + J.s(t, "title"), "task", id); return t;
    }
    private JsonElement updateTask(JsonObject u, String id, JsonObject patch, String reason) {
        J.allow(patch, "title", "desc", "pr", "due", "dept", "owner", "collab", "approver");
        JsonObject t = task(u, id); mutable(t); String dept = J.s(t, "dept"); boolean assigner = J.s(t, "assigner").equals(J.s(u, "id"));
        patch.entrySet().removeIf(field -> field.getValue().equals(t.get(field.getKey()))); // form gửi đủ các ô, chỉ xét ô thật sự đổi
        J.check(assigner || has(u, "edit", dept) || has(u, "changeDue", dept) || has(u, "changeAssignee", dept), 403, "FORBIDDEN", "Bạn không có quyền sửa công việc này.");
        for (String key : patch.keySet()) { String permission = key.equals("due") ? "changeDue" : Set.of("dept", "owner", "collab", "approver").contains(key) ? "changeAssignee" : "edit"; J.check(assigner || has(u, permission, dept), 403, "FORBIDDEN", "Bạn không có quyền sửa trường này."); }
        if (patch.has("dept")) {
            J.check(has(u, "assign", J.s(patch, "dept")), 403, "FORBIDDEN", "Bạn không có quyền giao việc trong phòng mới.");
            if (!patch.has("approver")) patch.add("approver", t.get("assigner")); // người duyệt cũ có thể không có quyền ở phòng mới
        }
        JsonObject candidate = t.deepCopy(); for (var field : patch.entrySet()) candidate.add(field.getKey(), field.getValue().deepCopy());
        validateTaskForm(u, candidate, J.s(t, "st").equals("draft"));
        boolean dueChanged = patch.has("due") && !J.s(patch, "due").equals(J.s(t, "due"));
        if (dueChanged) {
            if (!J.s(t, "due").isBlank()) {
                J.check(!reason.trim().isBlank(), 400, "VALIDATION", "Phải nhập lý do đổi hạn.");
                J.a(t, "dueHist").add(J.obj("at", now(), "by", J.s(u, "id"), "from", t.get("due"), "to", patch.get("due"), "reason", reason));
            }
        }
        if (patch.has("owner") && J.s(t, "st").equals("review") && !J.s(patch, "owner").equals(J.s(t, "owner"))) throw new ApiError(409, "WORKFLOW_CONFLICT", "Hãy trả lại kết quả trước khi thay người đang chờ duyệt.");
        boolean assigneeChanged = patch.has("owner") && !J.s(patch, "owner").equals(J.s(t, "owner")) || patch.has("collab");
        for (var field : patch.entrySet()) t.add(field.getKey(), field.getValue().deepCopy());
        if (patch.has("collab")) { JsonArray parts = new JsonArray(); for (String member : strings(J.a(t, "collab"))) { JsonObject previous = null; for (JsonElement raw : J.a(t, "collabParts")) if (J.s(raw.getAsJsonObject(), "uid").equals(member)) previous = raw.getAsJsonObject(); parts.add(previous == null ? J.obj("uid", member, "part", "Phối hợp theo yêu cầu", "done", false) : previous); } t.add("collabParts", parts); }
        boolean answered = !J.o(t, "wrong").isEmpty() && !J.s(t, "owner").equals(J.s(u, "id")); // người giao đã xem lại báo "giao chưa đúng"
        if (answered) t.add("wrong", JsonNull.INSTANCE);
        if (!J.s(t, "st").equals("draft") && (dueChanged || assigneeChanged || answered)) {
            List<String> recips = new ArrayList<>(strings(J.a(t, "collab")));
            recips.add(J.s(t, "owner"));
            String msg = dueChanged ? "Cập nhật hạn xử lý: " + J.s(t, "title") : assigneeChanged ? "Cập nhật phân công: " + J.s(t, "title") : "Người giao đã xem lại việc: " + J.s(t, "title");
            notifyUsers(u, recips, "assign", msg, "task", id);
        }
        history(t, u, "edit", reason.isBlank() ? "Cập nhật thông tin công việc" : reason); return new JsonPrimitive(true);
    }
    // "Giao chưa đúng": người phụ trách báo lại người giao kèm lý do khi chưa nộp kết quả
    private JsonElement rejectTask(JsonObject u, String id, String reason) {
        JsonObject t = task(u, id);
        J.check(J.s(t, "owner").equals(J.s(u, "id")), 403, "FORBIDDEN", "Chỉ người phụ trách được báo giao chưa đúng.");
        J.check(Set.of("todo", "doing").contains(J.s(t, "st")), 409, "WORKFLOW_CONFLICT", "Chỉ báo giao chưa đúng khi việc chưa nộp kết quả.");
        J.check(J.o(t, "wrong").isEmpty(), 409, "WORKFLOW_CONFLICT", "Bạn đã báo rồi, hãy đợi người giao xem lại.");
        J.check(!reason.isBlank() && reason.length() <= 2000, 400, "VALIDATION", "Cần ghi lý do giao chưa đúng (tối đa 2000 ký tự).");
        t.add("wrong", J.obj("by", J.s(u, "id"), "at", now(), "reason", reason.trim()));
        history(t, u, "reject", "Báo giao chưa đúng: " + reason.trim());
        notifyUsers(u, List.of(J.s(t, "assigner")), "assign", "Báo giao chưa đúng: " + J.s(t, "title"), "task", id);
        return J.obj("id", id);
    }
    private JsonElement moveTask(JsonObject u, String id, String target) {
        JsonObject t = task(u, id); mutable(t); String from = J.s(t, "st");
        J.check(Set.of("todo", "doing").contains(target) && (Set.of("todo", "doing").contains(from) || from.equals("draft") && target.equals("todo")), 409, "WORKFLOW_CONFLICT", "Chuyển trạng thái không hợp lệ; cần dùng quy trình nộp và duyệt kết quả.");
        J.check(J.s(t, "owner").equals(J.s(u, "id")) || J.s(t, "assigner").equals(J.s(u, "id")) || has(u, "edit", J.s(t, "dept")), 403, "FORBIDDEN", "Bạn không được đổi trạng thái công việc.");
        if (from.equals("draft")) {
            J.check(J.s(t, "assigner").equals(J.s(u, "id")) && has(u, "assign", J.s(t, "dept")), 403, "FORBIDDEN", "Bạn không được phát hành bản nháp.");
            validateTaskForm(u, t, false);
            if (J.s(t, "code").isBlank() || J.s(t, "code").equals("Bản nháp")) {
                t.addProperty("code", "CV-" + UUID.randomUUID().toString().substring(0, 8));
            }
            String docId = J.s(t, "doc");
            if (!docId.isBlank()) attachTaskToDocument(docId, id);
            List<String> recipients = new ArrayList<>(strings(J.a(t, "collab")));
            recipients.add(J.s(t, "owner"));
            notifyUsers(u, recipients, "assign", "Bạn được giao việc: " + J.s(t, "title"), "task", id);
        }
        J.check(!from.equals(target), 409, "WORKFLOW_CONFLICT", "Công việc đã ở trạng thái này.");
        t.addProperty("st", target);
        String label = from.equals("draft") ? "Giao việc từ bản nháp" : (target.equals("doing") ? "Bắt đầu thực hiện" : "Đưa về chưa thực hiện");
        history(t, u, "status", label); return J.obj("ok", true, "via", "status");
    }
    private JsonElement toggleTask(JsonObject u, String action, String id, String item) {
        JsonObject t = task(u, id); mutable(t);
        J.check(Set.of("todo", "doing").contains(J.s(t, "st")), 409, "WORKFLOW_CONFLICT", "Chỉ cập nhật khi công việc đang thực hiện.");
        boolean found = false;
        String itemLabel = item;
        if (action.equals("toggleCheck")) {
            J.check(J.s(t, "owner").equals(J.s(u, "id")), 403, "FORBIDDEN", "Chỉ người phụ trách chính cập nhật checklist.");
            for (JsonElement raw : J.a(t, "cl")) { JsonObject c = raw.getAsJsonObject(); if (J.s(c, "id").equals(item)) { c.addProperty("done", !J.b(c, "done")); found = true; itemLabel = J.s(c, "text"); } }
            int done = 0; for (JsonElement raw : J.a(t, "cl")) if (J.b(raw.getAsJsonObject(), "done")) done++; t.addProperty("progress", J.a(t, "cl").isEmpty() ? 0 : done * 100 / J.a(t, "cl").size());
        } else {
            J.check(J.s(t, "owner").equals(J.s(u, "id")) || J.s(u, "id").equals(item), 403, "FORBIDDEN", "Chỉ cập nhật phần phối hợp của mình.");
            for (JsonElement raw : J.a(t, "collabParts")) {
                JsonObject p = raw.getAsJsonObject();
                if (J.s(p, "uid").equals(item)) {
                    boolean nextDone = !J.b(p, "done");
                    p.addProperty("done", nextDone);
                    found = true;
                    JsonObject member = user(item);
                    itemLabel = member == null ? item : J.s(member, "name");
                    if (nextDone && !J.s(t, "owner").equals(J.s(u, "id"))) {
                        notifyUsers(u, List.of(J.s(t, "owner")), "assign", itemLabel + " đã xong phần phối hợp: " + J.s(t, "title"), "task", id);
                    }
                }
            }
        }
        J.check(found, 404, "NOT_FOUND", "Không tìm thấy mục công việc."); history(t, u, "check", "Cập nhật mục: " + itemLabel); return new JsonPrimitive(true);
    }
    private JsonElement reviewTask(JsonObject u, String action, String id, JsonObject data) {
        JsonObject t = task(u, id); mutable(t);
        if (action.equals("submitResult")) {
            J.allow(data, "note", "text", "files");
            J.check(J.s(t, "owner").equals(J.s(u, "id")), 403, "FORBIDDEN", "Chỉ người phụ trách chính được nộp kết quả.");
            J.check(Set.of("todo", "doing").contains(J.s(t, "st")), 409, "WORKFLOW_CONFLICT", "Công việc không ở trạng thái được nộp kết quả.");
            JsonArray files = fileMetadata(u, J.a(data, "files"), "task", id); String note = J.s(data, "note").isBlank() ? J.s(data, "text") : J.s(data, "note");
            J.check(!note.isBlank() || !files.isEmpty(), 400, "VALIDATION", "Cần mô tả hoặc đính kèm kết quả.");
            for (JsonElement c : J.a(t, "cl")) J.check(J.b(c.getAsJsonObject(), "done"), 409, "WORKFLOW_CONFLICT", "Cần hoàn thành checklist trước khi nộp.");
            J.a(t, "subs").add(J.obj("n", J.a(t, "subs").size() + 1, "by", J.s(u, "id"), "at", now(), "note", note, "files", files, "review", null));
            Set<String> existingFiles = new HashSet<>();
            for (JsonElement existing : J.a(t, "files")) existingFiles.add(J.s(existing.getAsJsonObject(), "id"));
            for (JsonElement file : files) {
                if (existingFiles.add(J.s(file.getAsJsonObject(), "id"))) J.a(t, "files").add(file);
            }
            for (JsonElement c : J.a(t, "cl")) c.getAsJsonObject().add("verified", JsonNull.INSTANCE);
            t.addProperty("st", "review"); t.add("returned", JsonNull.INSTANCE); t.add("wrong", JsonNull.INSTANCE);
            List<String> reviewers = new ArrayList<>();
            reviewers.add(J.s(t, "assigner"));
            if (!J.s(t, "approver").isBlank()) reviewers.add(J.s(t, "approver"));
            for (JsonElement raw : list("users")) {
                JsonObject cand = raw.getAsJsonObject();
                if (tenant(u).equals(tenant(cand)) && active(cand) && delegates(cand, J.s(t, "assigner"), "approve", J.s(t, "dept"))) {
                    reviewers.add(J.s(cand, "id"));
                }
            }
            notifyUsers(u, reviewers, "review", "Chờ duyệt: " + J.s(t, "title"), "task", id);
        } else {
            J.check(approver(u, t), 403, "FORBIDDEN", "Người thực hiện không được tự duyệt; cần người giao hoặc ủy quyền hợp lệ.");
            J.check(J.s(t, "st").equals("review") && !J.a(t, "subs").isEmpty(), 409, "WORKFLOW_CONFLICT", "Công việc chưa có kết quả chờ duyệt.");
            J.allow(data, "comment", "verified", "reason", "items"); String reason = action.equals("returnTask") ? J.required(data, "reason") : J.s(data, "comment");
            JsonArray selected = J.a(data, "items"); for (String check : strings(selected)) { boolean exists = false; for (JsonElement c : J.a(t, "cl")) if (J.s(c.getAsJsonObject(), "id").equals(check)) exists = true; J.check(exists, 400, "VALIDATION", "Mục cần bổ sung không hợp lệ."); }
            JsonObject submission = J.a(t, "subs").get(J.a(t, "subs").size() - 1).getAsJsonObject();
            submission.add("review", J.obj("by", J.s(u, "id"), "at", now(), "result", action.equals("approve") ? "approved" : "returned", "reason", reason, "items", selected));
            List<String> recips = new ArrayList<>();
            recips.add(J.s(t, "owner"));
            if (action.equals("approve")) {
                t.addProperty("st", "done"); t.addProperty("completedAt", now()); t.addProperty("progress", 100); t.add("returned", JsonNull.INSTANCE);
                for (JsonElement raw : J.a(t, "cl")) { JsonObject c = raw.getAsJsonObject(); c.addProperty("verified", !J.o(data, "verified").has(J.s(c, "id")) || J.b(J.o(data, "verified"), J.s(c, "id"))); }
            } else {
                t.addProperty("st", "doing"); t.add("returned", J.obj("at", now(), "by", J.s(u, "id"), "reason", reason, "items", selected, "subN", J.n(submission, "n"), "seen", false));
                for (JsonElement raw : J.a(t, "cl")) if (J.contains(selected, J.s(raw.getAsJsonObject(), "id"))) { raw.getAsJsonObject().addProperty("done", false); raw.getAsJsonObject().addProperty("verified", false); }
                int done = 0; for (JsonElement raw : J.a(t, "cl")) if (J.b(raw.getAsJsonObject(), "done")) done++;
                t.addProperty("progress", J.a(t, "cl").isEmpty() ? 0 : done * 100 / J.a(t, "cl").size());
                recips.addAll(strings(J.a(t, "collab")));
            }
            notifyUsers(u, recips, "review", action.equals("approve") ? "Đã duyệt hoàn thành" : "Yêu cầu bổ sung kết quả", "task", id);
        }
        history(t, u, action, action.equals("submitResult") ? "Nộp kết quả" : action.equals("approve") ? "Duyệt hoàn thành" : "Trả lại bổ sung"); return new JsonPrimitive(true);
    }
    static final int URGE_AGAIN_MINUTES = 60;

    // Việc quá hạn, chưa nộp, do mình giao hoặc mình được ủy quyền giao thì nhắc khẩn được
    private boolean mayUrge(JsonObject u, JsonObject t) {
        String owner = J.s(t, "owner");
        return Set.of("todo", "doing").contains(J.s(t, "st")) && !owner.isBlank() && !owner.equals(J.s(u, "id"))
            && vn.ubnd.doan.model.TaskBoard.dueState(t, businessNow()).equals("late")
            && (J.s(t, "assigner").equals(J.s(u, "id")) || delegates(u, J.s(t, "assigner"), "assign", J.s(t, "dept")));
    }
    // Giờ sớm nhất được nhắc tiếp
    private static LocalDateTime urgeAgain(JsonObject t) {
        String at = J.s(J.o(t, "urged"), "at");
        return at.isBlank() ? LocalDateTime.MIN : LocalDateTime.parse(at).plusMinutes(URGE_AGAIN_MINUTES);
    }
    // Đưa việc lên đầu danh sách của người phụ trách và báo ngay, kể cả trong giờ yên lặng
    private JsonElement urgeTask(JsonObject u, String id, String note) {
        JsonObject t = task(u, id), last = J.o(t, "urged");
        J.check(mayUrge(u, t), 403, "FORBIDDEN", "Chỉ người giao được nhắc khẩn, và chỉ với việc đã quá hạn mà chưa nộp kết quả.");
        J.check(note.length() <= 500, 400, "VALIDATION", "Lời nhắc tối đa 500 ký tự.");
        LocalDateTime now = businessNow().withSecond(0).withNano(0);
        LocalDateTime again = urgeAgain(t);
        J.check(!now.isBefore(again), 409, "TOO_SOON", "Bạn vừa nhắc khẩn việc này. Có thể nhắc lại từ " + vn.ubnd.doan.model.Views.hm(again) + ".");
        t.add("urged", J.obj("by", J.s(u, "id"), "at", now.toString(), "note", note.trim(), "count", J.n(last, "count") + 1));
        t.addProperty("pr", "urgent");
        Set<String> people = new LinkedHashSet<>(List.of(J.s(t, "owner")));
        people.addAll(strings(J.a(t, "collab")));
        people.remove(J.s(u, "id"));
        for (String uid : people) list("notifs").add(J.obj("id", "n_" + UUID.randomUUID(), "to", uid, "type", "urge", "title", "Nhắc khẩn: " + J.s(t, "title"),
            "body", note.isBlank() ? J.s(u, "name") + " yêu cầu làm ngay việc này." : note.trim(), "at", now(), "read", false,
            "tenantId", tenant(u), "target", J.obj("kind", "task", "id", id)));
        history(t, u, "urgeTask", note.isBlank() ? "Nhắc khẩn" : "Nhắc khẩn: " + note.trim());
        return new JsonPrimitive(true);
    }
    private JsonElement taskAccessory(JsonObject u, String action, JsonArray args) {
        JsonObject t = task(u, argString(args, 0));
        if (action.equals("seenReturn")) { J.check(J.s(t, "owner").equals(J.s(u, "id")), 403, "FORBIDDEN", "Chỉ người phụ trách được xác nhận đã đọc."); if (t.has("returned") && t.get("returned").isJsonObject()) J.o(t, "returned").addProperty("seen", true); }
        else {
            mutable(t);
            J.check(involved(u, t) || has(u, "edit", J.s(t, "dept")), 403, "FORBIDDEN", "Bạn không có quyền bổ sung nội dung.");
            if (action.equals("addComment")) {
                String text = argString(args, 1).trim();
                J.check(!text.isBlank() && text.length() <= 10000, 400, "VALIDATION", "Nội dung bình luận không hợp lệ.");
                J.a(t, "comments").add(J.obj("by", J.s(u, "id"), "at", now(), "text", text));
                List<String> recips = new ArrayList<>(strings(J.a(t, "collab")));
                recips.add(J.s(t, "owner")); recips.add(J.s(t, "assigner"));
                if (!J.s(t, "approver").isBlank()) recips.add(J.s(t, "approver"));
                notifyUsers(u, recips, "review", "Ý kiến mới ở việc: " + J.s(t, "title"), "task", J.s(t, "id"));
            } else {
                JsonArray files = new JsonArray(); files.add(argObj(args, 1));
                JsonArray verified = fileMetadata(u, files, "task", J.s(t, "id"));
                Set<String> existingFiles = new HashSet<>();
                for (JsonElement existing : J.a(t, "files")) existingFiles.add(J.s(existing.getAsJsonObject(), "id"));
                for (JsonElement file : verified) {
                    if (existingFiles.add(J.s(file.getAsJsonObject(), "id"))) J.a(t, "files").add(file);
                }
            }
        } return new JsonPrimitive(true);
    }
    // Ủy quyền cho người khác trong cùng xã
    private JsonObject createGrant(JsonObject u, JsonObject f, String clientId) {
        J.allow(f, "to", "title", "perms", "dept", "start", "end", "regrant", "grantable", "reason", "parentId");
        String recipient = J.required(f, "to");
        String dept = J.required(f, "dept");
        if (admin(u)) J.check(has(u, "qtCapQuyen", null) && active(user(recipient)) && admin(user(recipient)), 403, "FORBIDDEN", "Quyền quản trị chỉ cấp cho quản trị viên đang hoạt động.");
        else participant(u, recipient); // người nhận phải cùng xã
        J.check(!recipient.equals(J.s(u, "id")), 403, "FORBIDDEN", "Không được tự cấp hoặc tạo vòng ủy quyền.");

        // 1. Kiểm tra danh sách quyền và thời hạn.
        J.check(f.has("perms") && f.get("perms").isJsonArray() && !J.a(f, "perms").isEmpty(), 400, "VALIDATION", "Phải chọn ít nhất một quyền.");
        List<String> perms = new ArrayList<>(strings(J.a(f, "perms")));
        for (String p : perms) J.check((admin(u) ? ADMIN_PERMS : PERMS).contains(p), 400, "VALIDATION", "Quyền không được hỗ trợ.");
        boolean allowRegrant = admin(u) ? perms.contains("qtCapQuyen") : J.b(f, "regrant");
        if (!admin(u) && allowRegrant && !f.has("grantable") && !perms.contains("regrant")) perms.add("regrant");
        LocalDateTime start = date(J.required(f, "start"), false);
        String endText = J.required(f, "end");
        LocalDateTime end = date(endText, true);
        J.check(end.isAfter(start), 400, "VALIDATION", "Ngày hết hạn phải sau ngày bắt đầu.");
        if (!dept.equals("*")) tenantObject(u, "depts", dept); // quản trị viên không có phòng nên chỉ dùng "*"

        // 2. Tìm ủy quyền cha bao trùm được lần cấp này. Không có thì là cấp vượt quyền.
        JsonObject parent = null;
        for (JsonElement raw : list("grants")) {
            JsonObject g = raw.getAsJsonObject();
            if (!J.s(f, "parentId").isBlank() && !J.s(g, "id").equals(J.s(f, "parentId"))) continue;
            if (coversGrant(u, g, perms, allowRegrant, dept, start, end)) { parent = g; break; }
        }
        J.check(parent != null, 403, "FORBIDDEN", "Không được cấp rộng hơn, lâu hơn hoặc vượt quyền được phép cấp tiếp.");

        // 3. Không được tạo vòng: người nhận không được là người đã cấp ở bất kỳ cấp nào phía trên.
        JsonObject cursor = parent;
        Set<String> ancestors = new HashSet<>();
        while (cursor != null && ancestors.add(J.s(cursor, "id"))) {
            J.check(!J.s(cursor, "from").equals(recipient), 403, "FORBIDDEN", "Không được tạo vòng ủy quyền.");
            cursor = find("grants", J.s(cursor, "parentId"));
        }

        // 4. Quyền người nhận được cấp tiếp phải nằm trong quyền vừa cấp.
        JsonArray grantable = f.has("grantable") ? J.a(f, "grantable") : allowRegrant ? J.GSON.toJsonTree(perms).getAsJsonArray() : new JsonArray();
        for (String p : strings(grantable)) J.check(perms.contains(p), 400, "VALIDATION", "Quyền được cấp tiếp phải là tập con của quyền vừa cấp.");
        J.check(allowRegrant || grantable.isEmpty(), 403, "FORBIDDEN", "Không được khai báo quyền cấp tiếp khi chưa cho phép ủy quyền tiếp.");

        // 5. Lưu ủy quyền và báo cho người nhận.
        JsonObject grant = J.obj("id", newId("g", clientId), "from", J.s(u, "id"), "to", recipient,
            "title", !J.s(f, "title").isBlank() ? J.s(f, "title") : admin(u) ? "Quyền quản trị" : "Ủy quyền", "perms", perms, "dept", dept,
            "start", J.s(f, "start"), "end", endText, "regrant", allowRegrant, "grantable", grantable,
            "reason", J.s(f, "reason"), "revoked", null, "parentId", J.s(parent, "id"),
            "onBehalf", perms.contains("approve") ? J.s(u, "id") : null, "tenantId", tenant(u));
        list("grants").add(grant);
        notifyUsers(u, List.of(recipient), "system", "Bạn được cấp quyền: " + J.s(grant, "title"), "access", J.s(grant, "id"));
        return grant;
    }

    // Kiểm tra ủy quyền này có đủ rộng để cấp tiếp không
    private boolean coversGrant(JsonObject u, JsonObject g, List<String> perms, boolean regrant, String dept,
            LocalDateTime start, LocalDateTime end) {
        boolean mine = J.s(g, "to").equals(J.s(u, "id")) && tenant(u).equals(J.s(g, "tenantId"));
        if (!mine || !live(g) || !J.b(g, "regrant") || !scope(J.s(g, "dept"), dept)) return false;

        JsonArray grantable = g.has("grantable") ? J.a(g, "grantable") : J.a(g, "perms");
        for (String p : perms) {
            if (p.equals("regrant")) continue;
            if (!J.contains(J.a(g, "perms"), p) || !J.contains(grantable, p)) return false;
        }
        if (regrant && !admin(u) && !(J.b(g, "regrant") && (J.contains(grantable, "regrant") || J.contains(J.a(g, "perms"), "regrant")))) return false;

        boolean startsTooEarly = start.isBefore(date(J.s(g, "start"), false));
        boolean endsTooLate = !J.s(g, "end").isBlank() && end.isAfter(date(J.s(g, "end"), true));
        return !startsTooEarly && !endsTooLate;
    }
    private boolean canRevokeGrant(JsonObject u, JsonObject grant) {
        if (J.s(grant, "from").equals("platform")) return false;
        if (grant.has("revoked") && !grant.get("revoked").isJsonNull()) return false;
        boolean ancestor = J.s(grant, "from").equals(J.s(u, "id"));
        JsonObject cursor = find("grants", J.s(grant, "parentId"));
        Set<String> seen = new HashSet<>();
        while (cursor != null && seen.add(J.s(cursor, "id"))) {
            if (J.s(cursor, "from").equals(J.s(u, "id"))) ancestor = true;
            cursor = find("grants", J.s(cursor, "parentId"));
        }
        if (admin(u)) return ancestor && has(u, "qtCapQuyen", null);
        return (ancestor || leader(u)) && has(u, "regrant", J.s(grant, "dept"));
    }
    private JsonElement revokeGrant(JsonObject u, String id, String reason) {
        JsonObject grant = find("grants", id);
        J.check(grant != null && tenant(u).equals(J.s(grant, "tenantId")), 404, "NOT_FOUND", "Không tìm thấy ủy quyền trong phạm vi của bạn.");
        J.check(!J.s(grant, "from").equals("platform"), 403, "FORBIDDEN", "Không thể thu hồi tài khoản gốc bằng thao tác này.");
        J.check(!(grant.has("revoked") && !grant.get("revoked").isJsonNull()), 409, "ALREADY_REVOKED", "Ủy quyền này đã được thu hồi trước đó.");
        J.check(canRevokeGrant(u, grant), 403, "FORBIDDEN", "Bạn không có quyền thu hồi ủy quyền này.");
        J.check(!reason.trim().isBlank(), 400, "VALIDATION", "Phải nhập lý do thu hồi.");
        grant.add("revoked", J.obj("at", now(), "by", J.s(u, "id"), "reason", reason)); notifyUsers(u, List.of(J.s(grant, "to")), "system", "Quyền đã bị thu hồi", "access", id); return new JsonPrimitive(true);
    }
    // Mời một cán bộ mới vào phòng
    private JsonObject inviteUser(JsonObject session, JsonObject u, JsonObject f, String clientId) throws Exception {
        J.check(!communePaused(u), 403, "COMMUNE_PAUSED", "Đơn vị đang tạm dừng dịch vụ.");
        J.allow(f, "name", "title", "dept", "email", "skills", "phone");
        String dept = J.required(f, "dept");
        tenantObject(u, "depts", dept); // phòng phải thuộc xã của người mời
        J.check(has(u, "regrant", dept), 403, "FORBIDDEN", "Bạn không có quyền mời tài khoản trong phòng này.");
        String email = newEmail(J.required(f, "email"));

        JsonObject invited = J.obj("id", newId("u", clientId), "name", J.required(f, "name"), "title", J.s(f, "title"),
            "dept", dept, "role", "cv", "email", email, "status", "invited", "skills", strings(J.a(f, "skills")),
            "cf", J.obj("Mã cán bộ", "(chờ cấp)"), "color", 0, "last", "—", "phone", J.s(f, "phone"),
            "tenantId", tenant(u), "commune", communeId(tenant(u)), "invitationDelivery", "manual");
        list("users").add(invited);
        JsonObject comm = find("communes", communeId(tenant(u)));
        if (comm != null) comm.addProperty("accounts", J.n(comm, "accounts") + 1);
        return withActivationLink(session, u, invited);
    }

    // Quản trị tạo tài khoản Chủ tịch hoặc Phó Chủ tịch xã
    private JsonObject inviteLeader(JsonObject session, JsonObject u, JsonObject f, String clientId) throws Exception {
        J.check(has(u, "qtTaiKhoan", null), 403, "FORBIDDEN", "Bạn chưa có quyền tạo tài khoản lãnh đạo xã.");
        J.allow(f, "commune", "name", "email", "role");

        // 1. Xã phải tồn tại và không bị tạm dừng.
        JsonObject commune = find("communes", J.required(f, "commune"));
        J.check(commune != null, 404, "NOT_FOUND", "Không tìm thấy xã.");
        J.check(!J.s(commune, "status").equals("paused"), 409, "COMMUNE_PAUSED", "Xã đang tạm dừng. Hãy mở lại xã trước khi tạo tài khoản lãnh đạo.");

        // 2. Chỉ tạo Chủ tịch (ct) hoặc Phó Chủ tịch (pct); email chưa ai dùng.
        String role = J.required(f, "role");
        J.check(role.equals("ct") || role.equals("pct"), 400, "VALIDATION", "Hãy chọn Chủ tịch hoặc Phó Chủ tịch.");
        String name = J.required(f, "name");
        String email = newEmail(J.required(f, "email"));
        boolean chairman = role.equals("ct");
        String tenantId = tenantAlias(J.s(commune, "id"));

        // 3. Xã mới chưa có phòng hay cấu hình thì tạo sẵn.
        String dept = leaderDepartment(tenantId);
        ensureOrgSettings(tenantId);

        // 4. Thêm tài khoản lãnh đạo, chờ kích hoạt.
        JsonObject leader = J.obj("id", newId("u", clientId), "name", name,
            "title", chairman ? "Chủ tịch UBND xã" : "Phó Chủ tịch UBND xã", "dept", dept, "role", role,
            "email", email, "status", "invited", "skills", new JsonArray(), "cf", new JsonObject(), "color", 0, "last", "—",
            "tenantId", tenantId, "commune", J.s(commune, "id"), "invitationDelivery", "manual");
        list("users").add(leader);

        // 5. Cấp quyền toàn xã: mọi phòng, mọi quyền, được ủy quyền tiếp. Người cấp là "platform".
        list("grants").add(J.obj("id", newId("g", ""), "from", "platform", "to", J.s(leader, "id"),
            "title", chairman ? "Chủ tài khoản xã" : "Quyền lãnh đạo xã", "perms", PERMS, "dept", "*",
            "start", businessNow().toLocalDate().toString(), "end", null, "regrant", true, "revoked", null,
            "platformRoot", true, "tenantId", tenantId));
        list("leaders").add(J.obj("id", newId("a", ""), "name", name, "title", chairman ? "Chủ tịch" : "Phó Chủ tịch",
            "commune", J.s(commune, "id"), "email", email, "status", "Chờ kích hoạt", "last", "—",
            "auth", "Mật khẩu và mã xác minh", "tenantId", tenantId));
        commune.addProperty("accounts", J.n(commune, "accounts") + 1);
        commune.addProperty("leaders", J.n(commune, "leaders") + 1);
        audit(u, "Tạo tài khoản lãnh đạo xã", name + " · " + J.s(commune, "name"), tenantId);
        return withActivationLink(session, u, leader);
    }

    // Chuẩn hóa email, kiểm tra đúng dạng và chưa ai dùng
    String newEmail(String value) {
        String email = value.toLowerCase(Locale.ROOT);
        J.check(email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s.]+"), 400, "VALIDATION", "Email không hợp lệ.");
        for (JsonElement raw : list("users")) {
            JsonObject u = raw.getAsJsonObject();
            J.check(!J.s(u, "email").equalsIgnoreCase(email) || J.s(u, "status").equals("cancelled"), 409, "ACCOUNT_CONFLICT", "Địa chỉ email đã được sử dụng.");
        }
        return email;
    }

    // Phòng đầu tiên của xã
    private String leaderDepartment(String tenantId) {
        for (JsonElement raw : list("depts")) {
            if (tenantId.equals(J.s(raw.getAsJsonObject(), "tenantId"))) return J.s(raw.getAsJsonObject(), "id");
        }
        String id = tenantId + "_ld";
        list("depts").add(J.obj("id", id, "name", "Lãnh đạo UBND", "head", null, "tenantId", tenantId));
        return id;
    }

    // Tạo cấu hình mặc định cho xã mới
    private void ensureOrgSettings(String tenantId) {
        JsonObject all = J.o(state, "orgSettings");
        if (all.has(tenantId)) return;
        JsonObject settings = J.o(workspace(), "org").deepCopy();
        for (JsonElement book : J.a(settings, "books")) book.getAsJsonObject().addProperty("next", 1);
        all.add(tenantId, settings);
    }

    // Mã xã ứng với mã dữ liệu
    static String communeId(String tenantId) { return tenantId.equals("namdan") ? "nd" : tenantId; }

    // Tạo lời mời dùng một lần, hết hạn sau 24 giờ, và trả về tài khoản kèm liên kết kích hoạt
    JsonObject withActivationLink(JsonObject session, JsonObject creator, JsonObject invited) throws GeneralSecurityException {
        JsonObject invitation = J.obj("id", J.token(), "uid", J.s(invited, "id"), "creatorSessionId", J.s(session, "id"),
            "createdBy", J.s(creator, "id"), "created", epoch(), "expires", epoch() + INVITATION_SECONDS, "used", false);
        String token = invitationToken(invitation);
        J.o(state, "invitations").add(J.sha(token), invitation);
        JsonObject result = invited.deepCopy();
        result.add("activation", activationDetails(invitation, token));
        return result;
    }
    private String invitationToken(JsonObject invitation) throws GeneralSecurityException {
        JsonObject creator = null; for (JsonElement raw : J.o(state, "sessions").asMap().values()) if (J.s(raw.getAsJsonObject(), "id").equals(J.s(invitation, "creatorSessionId"))) creator = raw.getAsJsonObject();
        J.check(creator != null, 409, "INVITATION_EXPIRED", "Không thể lấy lại liên kết kích hoạt này.");
        Mac hmac = Mac.getInstance("HmacSHA256"); hmac.init(new SecretKeySpec(J.s(creator, "csrf").getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return Base64.getUrlEncoder().withoutPadding().encodeToString(hmac.doFinal(("activation:" + J.s(invitation, "id") + ":" + J.s(creator, "id")).getBytes(StandardCharsets.UTF_8)));
    }
    private JsonObject activationDetails(JsonObject invitation, String token) { return J.obj("token", token, "expiresAt", Instant.ofEpochSecond(J.n(invitation, "expires")).toString(), "delivery", "manual"); }
    private JsonObject liveInvitation(String uid) { for (JsonElement raw : J.o(state, "invitations").asMap().values()) { JsonObject invitation = raw.getAsJsonObject(); if (J.s(invitation, "uid").equals(uid) && !J.b(invitation, "used") && J.n(invitation, "expires") > epoch()) return invitation; } return null; }
    private boolean mayInvite(JsonObject u, JsonObject target) { return admin(u) ? has(u, "qtTaiKhoan", null) : has(u, "regrant", J.s(target, "dept")); }
    private JsonObject getInvitation(JsonObject u, String id) throws GeneralSecurityException {
        JsonObject target = admin(u) ? find("users", id) : tenantObject(u, "users", id);
        J.check(target != null && mayInvite(u, target), 403, "FORBIDDEN", "Bạn không có quyền lấy liên kết kích hoạt trong phòng này.");
        JsonObject invitation = liveInvitation(id); J.check(J.s(target, "status").equals("invited") && invitation != null, 409, "INVITATION_EXPIRED", "Liên kết kích hoạt đã hết hạn hoặc tài khoản không còn chờ kích hoạt.");
        JsonObject result = target.deepCopy(); result.add("activation", activationDetails(invitation, invitationToken(invitation))); return result;
    }
    private JsonObject reinviteUser(JsonObject session, JsonObject u, String id) throws GeneralSecurityException {
        JsonObject target = admin(u) ? find("users", id) : tenantObject(u, "users", id);
        J.check(target != null && mayInvite(u, target), 403, "FORBIDDEN", "Bạn không có quyền tạo lại liên kết kích hoạt.");
        J.check(J.s(target, "status").equals("invited"), 409, "WORKFLOW_CONFLICT", "Chỉ tạo lại liên kết cho tài khoản đang chờ kích hoạt.");
        for (JsonElement raw : J.o(state, "invitations").asMap().values()) {
            JsonObject inv = raw.getAsJsonObject();
            if (J.s(inv, "uid").equals(id)) inv.addProperty("used", true);
        }
        return withActivationLink(session, u, target);
    }
    private JsonElement cancelInvitation(JsonObject u, String id) {
        JsonObject target = admin(u) ? find("users", id) : tenantObject(u, "users", id);
        J.check(target != null && mayInvite(u, target), 403, "FORBIDDEN", "Bạn không có quyền hủy lời mời này.");
        J.check(J.s(target, "status").equals("invited"), 409, "WORKFLOW_CONFLICT", "Chỉ hủy lời mời cho tài khoản đang chờ kích hoạt.");
        target.addProperty("status", "cancelled");
        JsonObject commune = find("communes", communeId(tenant(target)));
        if (commune != null) {
            commune.addProperty("accounts", Math.max(0, J.n(commune, "accounts") - 1));
            if (Set.of("ct", "pct").contains(J.s(target, "role"))) commune.addProperty("leaders", Math.max(0, J.n(commune, "leaders") - 1));
        }
        for (JsonElement raw : J.o(state, "invitations").asMap().values()) {
            JsonObject inv = raw.getAsJsonObject();
            if (J.s(inv, "uid").equals(id)) inv.addProperty("used", true);
        }
        return new JsonPrimitive(true);
    }
    private JsonElement replayResult(JsonObject session, String action, JsonElement receipt) throws GeneralSecurityException {
        if (!INVITE_ACTIONS.contains(action) || !receipt.isJsonObject()) return receipt;
        return getInvitation(me(session), J.s(receipt.getAsJsonObject(), "id"));
    }
    private JsonObject personalPrefs(JsonObject u) {
        JsonObject preferences = J.o(J.o(state, "userPrefs"), J.s(u, "id"));
        if (preferences.isEmpty()) { preferences = J.o(workspace(), "prefs").deepCopy(); J.o(state, "userPrefs").add(J.s(u, "id"), preferences); }
        if (!preferences.has("taskReminders")) preferences.add("taskReminders", new JsonObject()); return preferences;
    }
    private JsonElement setTaskReminder(JsonObject u, String taskId, JsonObject input) {
        JsonObject task = task(u, taskId); J.allow(input, "enabled", "startAt", "intervalMinutes");
        J.check(!J.s(task, "st").equals("draft") && !J.s(task, "st").equals("done"), 409, "WORKFLOW_CONFLICT", "Chỉ đặt nhắc việc cho công việc đang thực hiện hoặc chờ duyệt.");
        J.check(input.has("enabled") && input.get("enabled").isJsonPrimitive() && input.getAsJsonPrimitive("enabled").isBoolean(), 400, "VALIDATION", "Cần chọn bật hoặc tắt nhắc việc.");
        JsonObject rule;
        if (!J.b(input, "enabled")) rule = J.obj("enabled", false);
        else {
            String start = J.required(input, "startAt"); LocalDateTime startTime = localMinute(start);
            J.check(!J.s(task, "due").isBlank() && startTime.isBefore(date(J.s(task, "due"), true)), 400, "VALIDATION", "Giờ bắt đầu nhắc phải trước hạn công việc.");
            J.check(input.has("intervalMinutes") && input.get("intervalMinutes").isJsonPrimitive() && input.getAsJsonPrimitive("intervalMinutes").isNumber() && input.get("intervalMinutes").getAsString().matches("[0-9]+"), 400, "VALIDATION", "Tần suất nhắc phải là số phút nguyên.");
            long interval = J.n(input, "intervalMinutes"); J.check(interval >= 15 && interval <= 10080, 400, "VALIDATION", "Tần suất nhắc từ 15 đến 10080 phút.");
            rule = J.obj("enabled", true, "startAt", start, "intervalMinutes", interval);
        }
        JsonObject reminders = J.o(personalPrefs(u), "taskReminders"); JsonElement previous = reminders.get(taskId);
        if (previous == null || !previous.equals(rule)) J.o(J.o(state, "reminderCursors"), J.s(u, "id")).remove(taskId);
        reminders.add(taskId, rule); return rule;
    }
    // Được gọi mỗi 30 giây để gửi nhắc việc
    public synchronized int processReminders() throws IOException {
        LocalDateTime current = businessNow(); int emitted = 0;
        List<JsonObject> pendingNotifs = new ArrayList<>();
        List<Runnable> cursorUpdates = new ArrayList<>();
        for (var entry : J.o(state, "userPrefs").entrySet()) {
            JsonObject u = user(entry.getKey());
            if (!active(u) || admin(u) || communePaused(u) || !wantsInApp(entry.getKey(), "due") || inQuietHours(u)) continue;
            JsonObject reminders = J.o(entry.getValue().getAsJsonObject(), "taskReminders");
            for (var ruleEntry : reminders.entrySet()) {
                try {
                    JsonObject rule = ruleEntry.getValue().getAsJsonObject(); if (!J.b(rule, "enabled")) continue;
                    JsonObject task = find("tasks", ruleEntry.getKey());
                    if (task == null || !canSeeTask(u, task) || Set.of("done", "draft").contains(J.s(task, "st")) || J.s(task, "due").isBlank()) continue;
                    LocalDateTime start = localMinute(J.s(rule, "startAt")), due = date(J.s(task, "due"), true); long interval = J.n(rule, "intervalMinutes");
                    if (current.isBefore(start) || current.isAfter(due) || interval < 15 || interval > 10080) continue;
                    long slot = Duration.between(start, current).toMinutes() / interval;
                    JsonObject cursors = J.o(J.o(state, "reminderCursors"), J.s(u, "id"));
                    if (cursors.has(ruleEntry.getKey()) && J.n(J.o(cursors, ruleEntry.getKey()), "lastSlot") >= slot) continue;
                    cursorUpdates.add(() -> {
                        if (!J.o(state, "reminderCursors").has(J.s(u, "id"))) J.o(state, "reminderCursors").add(J.s(u, "id"), cursors);
                        cursors.add(ruleEntry.getKey(), J.obj("lastSlot", slot));
                    });
                    pendingNotifs.add(J.obj("id", "n_" + UUID.randomUUID(), "to", J.s(u, "id"), "type", "taskReminder",
                        "title", "Nhắc công việc: " + J.s(task, "title"),
                        "body", "Hạn công việc: " + vn.ubnd.doan.model.Views.dt(J.s(task, "due")) + ". Thông báo trong ứng dụng.",
                        "at", current.withSecond(0).withNano(0).toString(), "read", false, "tenantId", tenant(u),
                        "target", J.obj("kind", "task", "id", J.s(task, "id"))));
                    emitted++;
                } catch (RuntimeException ignored) { /* một bản ghi lỗi định dạng không làm dừng nhắc việc của người khác */ }
            }
        }
        if (emitted > 0) {
            JsonObject backup = state.deepCopy();
            try {
                cursorUpdates.forEach(Runnable::run);
                pendingNotifs.forEach(n -> list("notifs").add(n));
                save();
            } catch (IOException err) { state = backup; throw err; }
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
    private static final Map<String, String> TASK_ALERTS = Map.of("overdue", "Công việc đã quá hạn: ",
        "h3", "Sắp đến hạn trong 3 giờ: ", "h24", "Sắp đến hạn trong 24 giờ: ", "d3", "Sắp đến hạn trong 3 ngày: ");
    private static final Map<String, String> DOC_ALERTS = Map.of("overdue", "Văn bản quá hạn mà chưa giao việc: ",
        "h3", "Văn bản còn dưới 3 giờ, chưa giao việc: ", "h24", "Văn bản còn dưới 24 giờ, chưa giao việc: ", "d3", "Văn bản còn dưới 3 ngày, chưa giao việc: ");

    // Người này có đang nhận nhắc hạn trong ứng dụng không
    private boolean receivesAlerts(String uid) {
        JsonObject u = user(uid);
        return active(u) && !communePaused(u) && wantsInApp(uid, "due") && !inQuietHours(u);
    }
    // Công tắc nhắc việc (nhóm "remind") của một người
    private boolean remindOn(String uid, String key) {
        JsonObject prefs = prefsOf(uid);
        return groupOn(prefs, "remind") && J.b(J.o(prefs, "remind"), key);
    }
    private JsonObject dueNote(String to, String title, JsonObject item, String kind) {
        return J.obj("id", "n_" + UUID.randomUUID(), "to", to, "type", "due", "title", title + J.s(item, "title"),
            "body", "Hạn xử lý: " + vn.ubnd.doan.model.Views.dt(J.s(item, "due")), "at", businessNow().withSecond(0).withNano(0).toString(),
            "read", false, "tenantId", J.s(item, "tenantId"), "target", J.obj("kind", kind, "id", J.s(item, "id")));
    }
    // Người cần nhắc khi văn bản chưa giao việc
    private List<String> documentWatchers(JsonObject d) {
        for (JsonElement raw : J.a(d, "routes")) {
            JsonObject route = raw.getAsJsonObject();
            if (J.s(route, "role").equals("lead") && active(user(J.s(route, "to")))) return List.of(J.s(route, "to"));
        }
        List<String> watchers = new ArrayList<>();
        for (JsonElement raw : list("users")) if (has(raw.getAsJsonObject(), "assign", docDept(d)) && tenant(raw.getAsJsonObject()).equals(J.s(d, "tenantId"))) watchers.add(J.s(raw.getAsJsonObject(), "id"));
        return watchers;
    }

    // Tự nhắc việc sắp đến hạn và quá hạn
    public synchronized int processAutomaticAlerts() throws IOException {
        LocalDateTime current = businessNow();
        JsonObject alertCursors = J.o(state, "alertCursors");
        if (!state.has("alertCursors")) state.add("alertCursors", alertCursors);
        List<JsonObject> pendingNotifs = new ArrayList<>();
        List<String> cursorKeys = new ArrayList<>();
        for (JsonElement raw : list("tasks")) {
            JsonObject t = raw.getAsJsonObject();
            if (Set.of("done", "draft").contains(J.s(t, "st")) || J.s(t, "due").isBlank()) continue;
            LocalDateTime due;
            try { due = date(J.s(t, "due"), true); } catch (RuntimeException invalid) { continue; }
            String step = alertStep(Duration.between(current, due).toMinutes());
            String owner = J.s(t, "owner"), assigner = J.s(t, "assigner"), mark = J.s(t, "id") + ":";
            String key = owner + ":" + mark + step + ":" + J.s(t, "due");
            if (!step.isEmpty() && !alertCursors.has(key) && remindOn(owner, step) && receivesAlerts(owner)) {
                cursorKeys.add(key);
                pendingNotifs.add(dueNote(owner, TASK_ALERTS.get(step), t, "task"));
            }
            key = "esc:" + assigner + ":" + mark + J.s(t, "due");
            if (step.equals("overdue") && !alertCursors.has(key) && !assigner.equals(owner) && receivesAlerts(assigner)
                    && orgReminds(J.s(t, "tenantId"), "escalateLate")) {
                cursorKeys.add(key);
                pendingNotifs.add(dueNote(assigner, "Báo quá hạn: ", t, "task"));
            }
        }
        for (JsonElement raw : list("docs")) {
            JsonObject d = raw.getAsJsonObject();
            boolean finished = closed(d) || Set.of("Đã xử lý xong", "Để biết").contains(J.s(d, "status"));
            if (!J.s(d, "dir").equals("in") || finished || J.s(d, "due").isBlank() || !orgReminds(J.s(d, "tenantId"), "remindDocs")) continue;
            LocalDateTime due;
            try { due = date(J.s(d, "due"), true); } catch (RuntimeException invalid) { continue; }
            String step = alertStep(Duration.between(current, due).toMinutes());
            if (step.isEmpty() || !assignedTasks(d).isEmpty()) continue;
            for (String uid : documentWatchers(d)) {
                String key = "doc:" + uid + ":" + J.s(d, "id") + ":" + step + ":" + J.s(d, "due");
                if (alertCursors.has(key) || !remindOn(uid, "docDue") || !receivesAlerts(uid)) continue;
                cursorKeys.add(key);
                pendingNotifs.add(dueNote(uid, DOC_ALERTS.get(step), d, "document"));
            }
        }
        if (!pendingNotifs.isEmpty()) {
            JsonObject backup = state.deepCopy();
            try {
                cursorKeys.forEach(k -> alertCursors.addProperty(k, current.toString()));
                pendingNotifs.forEach(n -> list("notifs").add(n));
                save();
            } catch (IOException err) { state = backup; throw err; }
        }
        return pendingNotifs.size();
    }
    boolean isAncestorGrantor(JsonObject u, String targetUid) {
        if (targetUid == null || targetUid.isBlank()) return false;
        String uid = J.s(u, "id");
        for (JsonElement raw : list("grants")) {
            JsonObject g = raw.getAsJsonObject();
            if (!J.s(g, "to").equals(uid) || !live(g)) continue;
            JsonObject cursor = g;
            Set<String> seen = new HashSet<>();
            while (cursor != null && seen.add(J.s(cursor, "id"))) {
                if (J.s(cursor, "from").equals(targetUid)) return true;
                cursor = find("grants", J.s(cursor, "parentId"));
            }
        }
        return false;
    }

    public synchronized boolean canHandoverTarget(JsonObject session, String targetUid) {
        ensureSession(session);
        JsonObject u = me(session);
        if (targetUid.equals(J.s(u, "id"))) return false;
        JsonObject target = find("users", targetUid);
        if (!active(target) || admin(target) || !tenant(u).equals(tenant(target))) return false;
        if (isAncestorGrantor(u, targetUid)) return false;
        return has(u, "handover", J.s(target, "dept"));
    }

    private JsonElement reactivate(JsonObject u, String id) {
        JsonObject target = tenantObject(u, "users", id);
        J.check(has(u, "handover", J.s(target, "dept")), 403, "FORBIDDEN", "Bạn chưa có quyền khôi phục tài khoản trong phòng này.");
        J.check(!J.b(target, "lockedByAdmin"), 403, "FORBIDDEN", "Tài khoản do quản trị hệ thống khóa. Hãy gửi yêu cầu hỗ trợ để mở lại.");
        J.check(J.s(target, "status").equals("suspended"), 409, "WORKFLOW_CONFLICT", "Chỉ khôi phục tài khoản đang tạm ngưng."); target.addProperty("status", "active"); return new JsonPrimitive(true);
    }
    // Đăng xuất tài khoản khỏi mọi nơi, trừ nơi đang bấm
    private JsonElement logoutOthers(JsonObject session, JsonObject u) {
        for (JsonElement raw : J.o(state, "sessions").asMap().values()) {
            JsonObject other = raw.getAsJsonObject();
            if (J.s(other, "uid").equals(J.s(u, "id")) && !J.s(other, "id").equals(J.s(session, "id"))) other.addProperty("revoked", true);
        }
        return new JsonPrimitive(true);
    }
    private JsonElement revokeSession(JsonObject u, String id) {
        JsonObject target = null; for (JsonElement raw : J.o(state, "sessions").asMap().values()) if (J.s(raw.getAsJsonObject(), "id").equals(id)) target = raw.getAsJsonObject();
        J.check(target != null && (J.s(target, "uid").equals(J.s(u, "id")) || user(J.s(target, "uid")) != null && tenant(user(J.s(target, "uid"))).equals(tenant(u)) && has(u, "handover", J.s(user(J.s(target, "uid")), "dept"))), 404, "NOT_FOUND", "Không tìm thấy phiên đăng nhập trong phạm vi của bạn."); target.addProperty("revoked", true); return new JsonPrimitive(true);
    }
    // Bàn giao việc của người nghỉ rồi tạm ngưng tài khoản
    private JsonElement handover(JsonObject u, JsonObject f) {
        J.check(has(u, "handover", null), 403, "FORBIDDEN", "Bạn chưa có quyền bàn giao công việc của cán bộ.");
        J.allow(f, "uid", "choices", "items", "approver", "reason");
        String uid = J.required(f, "uid");
        JsonObject outgoing = tenantObject(u, "users", uid);
        J.check(active(outgoing) && !uid.equals(J.s(u, "id")), 403, "FORBIDDEN", "Không thể bàn giao tài khoản này.");
        J.check(!isAncestorGrantor(u, uid), 403, "FORBIDDEN", "Không thể tạm ngưng cấp trên đang ủy quyền cho bạn.");
        J.check(has(u, "handover", J.s(outgoing, "dept")), 403, "FORBIDDEN", "Không thể bàn giao cán bộ ngoài phạm vi quyền được cấp.");

        // 1. Đọc lựa chọn "việc -> người nhận".
        Map<String, String> choices = handoverChoices(f);

        // 2. Tìm mọi việc đang mở mà người nghỉ phụ trách hoặc phối hợp.
        List<JsonObject> open = new ArrayList<>();
        for (JsonElement raw : list("tasks")) {
            JsonObject t = raw.getAsJsonObject();
            boolean sameCommune = tenant(u).equals(J.s(t, "tenantId"));
            boolean finished = Set.of("done", "draft").contains(J.s(t, "st"));
            boolean involved = J.s(t, "owner").equals(uid) || J.contains(J.a(t, "collab"), uid);
            if (sameCommune && !finished && involved) open.add(t);
        }

        // 3. Người nhận phải khác người nghỉ và cùng phòng
        J.check(choices.size() == open.size(), 400, "VALIDATION", "Phải chọn đầy đủ người nhận cho mọi công việc đang mở.");
        for (JsonObject t : open) {
            String targetId = choices.get(J.s(t, "id"));
            J.check(targetId != null && !targetId.isBlank(), 400, "VALIDATION", "Chưa chọn người nhận cho mọi công việc.");
            JsonObject target = participant(u, targetId);
            J.check(!targetId.equals(uid), 400, "VALIDATION", "Người nhận phải khác người bàn giao.");
            boolean sameDept = J.s(target, "dept").equals(J.s(t, "dept"));
            // Người giao không được nhận lại việc mình đang chờ duyệt
            String excluded = J.s(t, "st").equals("review") && J.s(t, "owner").equals(uid) ? J.s(t, "assigner") : "";
            if (!sameDept) {
                boolean hasPeerInDept = false;
                for (JsonElement raw : list("users")) {
                    JsonObject peer = raw.getAsJsonObject();
                    if (tenant(u).equals(tenant(peer)) && active(peer) && !J.s(peer, "id").equals(uid)
                            && !J.s(peer, "id").equals(excluded) && J.s(peer, "dept").equals(J.s(t, "dept"))) {
                        hasPeerInDept = true;
                        break;
                    }
                }
                J.check(!hasPeerInDept && Set.of("ct", "pct").contains(J.s(target, "role")), 400, "VALIDATION",
                    "Người nhận phải thuộc đúng phòng hoặc là lãnh đạo đơn vị khi phòng không còn người khác.");
            }
            if (J.s(t, "st").equals("review") && J.s(t, "owner").equals(uid)) {
                J.check(!targetId.equals(J.s(t, "assigner")), 400, "VALIDATION",
                    "Không thể bàn giao việc đang chờ duyệt cho chính người giao việc.");
            }
        }

        // 4. Chuyển từng việc sang người nhận.
        JsonArray items = new JsonArray();
        for (JsonObject t : open) {
            String to = choices.get(J.s(t, "id"));
            boolean wasOwner = J.s(t, "owner").equals(uid);
            if (wasOwner) t.addProperty("owner", to);
            replaceCollaborator(t, uid, to);
            history(t, u, "handover", "Bàn giao " + uid + " → " + to);
            items.add(J.obj("taskId", J.s(t, "id"), "kind", wasOwner ? "owner" : "collab", "choice", to));
            notifyUsers(u, List.of(to), "assign", "Bạn nhận bàn giao: " + J.s(t, "title"), "task", J.s(t, "id"));
        }

        // 4b. Chuyển vai trò giao và duyệt của người nghỉ
        String myId = J.s(u, "id"), substitute = J.s(f, "approver");
        for (JsonElement raw : list("tasks")) {
            JsonObject t = raw.getAsJsonObject();
            if (!tenant(u).equals(J.s(t, "tenantId")) || J.s(t, "st").equals("done")) continue;
            if (J.s(t, "assigner").equals(uid) && !J.s(t, "st").equals("draft")) {
                String next = handoverApprover(u, uid, substitute, J.s(t, "owner"), J.s(t, "dept"), J.s(t, "title"));
                t.addProperty("assigner", next);
                if (!J.s(t, "approver").isBlank()) t.addProperty("approver", next);
                history(t, u, "handover", "Chuyển vai trò giao và duyệt việc " + uid + " → " + next);
            } else if (J.s(t, "approver").equals(uid) && !myId.equals(J.s(t, "owner"))) {
                t.addProperty("approver", myId);
            }
        }
        for (JsonElement raw : list("docs")) {
            JsonObject d = raw.getAsJsonObject();
            if (!tenant(u).equals(J.s(d, "tenantId")) || !J.s(d, "dir").equals("out")
                    || J.s(d, "status").startsWith("Đã ban hành")) continue;
            // Bản dự thảo của chính lãnh đạo thì tự chọn lại người duyệt khi sửa, không cần chuyển.
            if (J.s(d, "approver").equals(uid) && !(myId.equals(J.s(d, "author")) && J.s(d, "status").equals("Dự thảo"))) {
                d.addProperty("approver", handoverApprover(u, uid, substitute, J.s(d, "author"), docDept(d), J.s(d, "title")));
            }
        }

        // 5. Tạm ngưng tài khoản người nghỉ và đăng xuất mọi phiên của họ.
        outgoing.addProperty("status", "suspended");
        for (JsonElement raw : J.o(state, "sessions").asMap().values()) {
            if (J.s(raw.getAsJsonObject(), "uid").equals(uid)) raw.getAsJsonObject().addProperty("revoked", true);
        }
        JsonObject record = J.obj("uid", uid, "reason", J.s(f, "reason"), "items", items, "status", "done",
            "approvedBy", myId, "at", now(), "tenantId", tenant(u));
        workspace().add("handover", record);
        if (!workspace().has("handovers") || !workspace().get("handovers").isJsonObject()) {
            workspace().add("handovers", new JsonObject());
        }
        J.o(workspace(), "handovers").add(tenant(u), record.deepCopy());
        return new JsonPrimitive(true);
    }

    // Người duyệt thay người nghỉ
    private String handoverApprover(JsonObject u, String uid, String substitute, String worker, String dept, String title) {
        if (!J.s(u, "id").equals(worker)) return J.s(u, "id");
        J.check(!substitute.isBlank(), 400, "VALIDATION", "Hãy chọn người duyệt thay cho phần việc của chính bạn: " + title);
        JsonObject target = participant(u, substitute);
        J.check(!substitute.equals(uid) && !substitute.equals(worker) && has(target, "approve", dept), 400, "VALIDATION",
            "Người duyệt thay phải khác bạn, khác người bàn giao và có quyền duyệt trong phòng: " + title);
        return substitute;
    }

    // Đọc danh sách việc và người nhận bàn giao
    private Map<String, String> handoverChoices(JsonObject f) {
        Map<String, String> choices = new LinkedHashMap<>();
        JsonElement raw = f.has("choices") ? f.get("choices") : f.get("items");
        J.check(raw != null && (raw.isJsonObject() || raw.isJsonArray()), 400, "VALIDATION", "Cần chọn người nhận cho từng phần việc.");
        if (raw.isJsonObject()) {
            for (var entry : raw.getAsJsonObject().entrySet()) {
                J.check(entry.getValue().isJsonPrimitive(), 400, "VALIDATION", "Người nhận bàn giao không hợp lệ.");
                choices.put(entry.getKey(), entry.getValue().getAsString());
            }
        } else {
            for (JsonElement element : raw.getAsJsonArray()) {
                JsonObject item = element.getAsJsonObject();
                String taskId = J.required(item, "taskId");
                String target = J.s(item, "to").isBlank() ? J.required(item, "choice") : J.s(item, "to");
                J.check(!choices.containsKey(taskId), 400, "VALIDATION", "Bàn giao bị trùng công việc.");
                choices.put(taskId, target);
            }
        }
        return choices;
    }

    // Thay người nghỉ trong danh sách phối hợp
    private void replaceCollaborator(JsonObject task, String uid, String to) {
        LinkedHashSet<String> collaborators = new LinkedHashSet<>();
        for (String member : strings(J.a(task, "collab"))) {
            String replacement = member.equals(uid) ? to : member;
            if (!replacement.equals(J.s(task, "owner"))) collaborators.add(replacement); // người phụ trách không đồng thời là người phối hợp
        }
        task.add("collab", J.GSON.toJsonTree(collaborators));

        JsonArray parts = new JsonArray();
        Set<String> seen = new HashSet<>();
        for (JsonElement raw : J.a(task, "collabParts")) {
            JsonObject part = raw.getAsJsonObject();
            if (J.s(part, "uid").equals(uid)) part.addProperty("uid", to);
            if (collaborators.contains(J.s(part, "uid")) && seen.add(J.s(part, "uid"))) parts.add(part);
        }
        task.add("collabParts", parts);
    }
    // Lịch cá nhân (personal) chỉ người chủ trì và người tạo xem được
    boolean canSeeEvent(JsonObject u, JsonObject e) { return !admin(u) && tenant(u).equals(J.s(e, "tenantId")) && (J.s(e, "host").equals(J.s(u, "id")) || J.s(e, "createdBy").equals(J.s(u, "id")) || !J.s(e, "scope").equals("personal") && J.contains(J.a(e, "att"), J.s(u, "id"))); }
    // Người nhận thông báo của một lịch
    private List<String> eventAudience(JsonObject e) { return J.s(e, "scope").equals("personal") ? List.of(J.s(e, "host"), J.s(e, "createdBy")) : strings(J.a(e, "att")); }
    private JsonObject event(JsonObject u, String id) { JsonObject e = tenantObject(u, "events", id); J.check(canSeeEvent(u, e), 404, "NOT_FOUND", "Không tìm thấy lịch trong phạm vi của bạn."); return e; }
    // Không kiểm tra lại quyền xem văn bản đã gắn từ trước
    private void validateEvent(JsonObject u, JsonObject f, JsonArray attached) {
        J.required(f, "title"); participant(u, J.required(f, "host"));
        J.check(localMinute(J.required(f, "end")).isAfter(localMinute(J.required(f, "start"))), 400, "VALIDATION", "Giờ kết thúc phải sau giờ bắt đầu.");
        J.check(f.has("att") && f.get("att").isJsonArray(), 400, "VALIDATION", "Cần danh sách người tham dự.");
        for (String id : strings(J.a(f, "att"))) participant(u, id);
        if (!J.s(f, "scope").isBlank()) J.check(Set.of("shared", "personal").contains(J.s(f, "scope")), 400, "VALIDATION", "Phạm vi sự kiện không hợp lệ.");
        for (String id : strings(J.a(f, "docs"))) if (!J.contains(attached, id)) document(u, id);
        if (f.has("files")) J.check(f.get("files").isJsonArray(), 400, "VALIDATION", "Tệp sự kiện phải là danh sách tệp đã lưu.");
        if (f.has("requireRead")) J.check(f.get("requireRead").isJsonPrimitive() && f.getAsJsonPrimitive("requireRead").isBoolean(), 400, "VALIDATION", "Tùy chọn bắt buộc đọc phải là bật/tắt.");
        J.check(!J.b(f, "requireRead") || !J.a(f, "files").isEmpty(), 400, "VALIDATION", "Cần tải và đính kèm tài liệu trước khi bật bắt buộc đọc.");
    }
    private JsonObject createEvent(JsonObject u, JsonObject f, String clientId) {
        J.allow(f, "title", "desc", "host", "att", "start", "end", "place", "scope", "docs", "remind", "files", "requireRead"); validateEvent(u, f, new JsonArray());
        String host = J.s(f, "host"), hostDept = J.s(user(host), "dept");
        J.check(host.equals(J.s(u, "id")) || has(u, "assign", hostDept), 403, "FORBIDDEN", "Không được tổ chức lịch thay người khác ngoài phạm vi phân công.");
        for (String id : strings(J.a(f, "att"))) J.check(id.equals(J.s(u, "id")) || has(u, "assign", J.s(user(id), "dept")) || host.equals(J.s(u, "id")) && J.s(user(id), "dept").equals(J.s(u, "dept")), 403, "FORBIDDEN", "Người tham dự ngoài phạm vi tổ chức.");
        List<String> attendees = strings(J.a(f, "att")); if (!attendees.contains(host)) attendees.add(host); JsonObject responses = new JsonObject(); for (String id : attendees) responses.addProperty(id, id.equals(host) ? "accepted" : "pending");
        String eventId = newId("e", clientId); JsonArray files = fileMetadata(u, J.a(f, "files"), "event", eventId);
        JsonObject e = J.obj("id", eventId, "title", J.required(f, "title"), "desc", J.s(f, "desc"), "host", host, "createdBy", J.s(u, "id"), "att", attendees, "start", J.s(f, "start"), "end", J.s(f, "end"), "place", J.s(f, "place"), "scope", J.s(f, "scope").isBlank() ? "shared" : J.s(f, "scope"), "status", "scheduled", "docs", J.a(f, "docs"), "remind", J.s(f, "remind").isBlank() ? "30 phút trước" : J.s(f, "remind"), "resp", responses, "history", new JsonArray(), "tenantId", tenant(u), "files", files, "requireRead", J.b(f, "requireRead"), "readBy", new JsonArray());
        history(e, u, "create", "Tạo sự kiện"); list("events").add(e);
        for (String docId : strings(J.a(e, "docs"))) {
            JsonObject doc = find("docs", docId);
            if (doc != null && !J.contains(J.a(doc, "events"), eventId)) J.a(doc, "events").add(eventId);
        }
        notifyUsers(u, eventAudience(e), "invite", "Lời mời: " + J.s(e, "title"), "event", J.s(e, "id")); return e;
    }
    private JsonElement updateEvent(JsonObject u, String id, JsonObject patch, String reason) {
        J.allow(patch, "title", "desc", "host", "att", "start", "end", "place", "scope", "docs", "remind", "files", "requireRead"); JsonObject e = event(u, id);
        J.check(J.s(e, "host").equals(J.s(u, "id")) || J.s(e, "createdBy").equals(J.s(u, "id")), 403, "FORBIDDEN", "Chỉ người tổ chức được sửa lịch.");
        J.check(!J.s(e, "status").equals("cancelled"), 409, "WORKFLOW_CONFLICT", "Lịch đã hủy.");
        String previousStart = J.s(e, "start");
        JsonObject candidate = e.deepCopy(); for (var field : patch.entrySet()) {
            if (field.getKey().equals("scope") && J.s(patch, "scope").isBlank()) continue;
            candidate.add(field.getKey(), field.getValue());
        }
        validateEvent(u, candidate, J.a(e, "docs"));
        boolean timeChanged = !previousStart.equals(J.s(candidate, "start")) || !J.s(e, "end").equals(J.s(candidate, "end"));
        if (timeChanged) J.check(!reason.trim().isBlank(), 400, "VALIDATION", "Cần lý do thay đổi giờ.");
        for (String member : strings(J.a(candidate, "att"))) if (!J.contains(J.a(e, "att"), member)) J.check(has(u, "assign", J.s(user(member), "dept")) || J.s(user(member), "dept").equals(J.s(u, "dept")), 403, "FORBIDDEN", "Người tham dự mới nằm ngoài phạm vi.");
        if (!J.s(candidate, "host").equals(J.s(e, "host"))) J.check(has(u, "assign", J.s(user(J.s(candidate, "host")), "dept")), 403, "FORBIDDEN", "Không được đổi người chủ trì ngoài phạm vi.");
        if (patch.has("files")) candidate.add("files", fileMetadata(u, J.a(patch, "files"), "event", id));
        boolean materialChanged = false;
        for (String field : List.of("title", "desc", "host", "att", "start", "end", "place", "scope", "docs", "files", "requireRead")) if (!Objects.equals(e.get(field), candidate.get(field))) materialChanged = true;
        JsonArray previousAtt = J.a(e, "att").deepCopy();
        for (var field : patch.entrySet()) {
            if (field.getKey().equals("scope") && J.s(patch, "scope").isBlank()) continue;
            e.add(field.getKey(), field.getValue().deepCopy());
        }
        if (patch.has("files")) e.add("files", candidate.get("files").deepCopy());
        if (materialChanged) e.add("readBy", new JsonArray());
        for (String docId : strings(J.a(e, "docs"))) {
            JsonObject doc = find("docs", docId);
            if (doc != null && !J.contains(J.a(doc, "events"), id)) J.a(doc, "events").add(id);
        }
        List<String> attendees = strings(J.a(e, "att")); if (!attendees.contains(J.s(e, "host"))) attendees.add(J.s(e, "host")); e.add("att", J.GSON.toJsonTree(attendees));
        JsonObject responses = new JsonObject(); for (String member : attendees) responses.addProperty(member, member.equals(J.s(e, "host")) ? "accepted" : timeChanged || !J.contains(previousAtt, member) ? "pending" : J.s(J.o(e, "resp"), member)); e.add("resp", responses);
        J.o(e, "respNote").keySet().removeIf(member -> !J.s(responses, member).equals("declined")); // lý do chỉ giữ khi vẫn đang từ chối
        if (timeChanged) { e.addProperty("status", "changed"); if (!e.has("origStart")) e.addProperty("origStart", previousStart); }
        history(e, u, "edit", reason.isBlank() ? "Cập nhật lịch" : reason); notifyUsers(u, eventAudience(e), "invite", "Cập nhật lịch: " + J.s(e, "title"), "event", id); return new JsonPrimitive(true);
    }
    private JsonElement eventAction(JsonObject u, String action, String id, String value, String reason) {
        JsonObject e = event(u, id); J.check(!J.s(e, "status").equals("cancelled"), 409, "WORKFLOW_CONFLICT", "Sự kiện đã hủy.");
        if (action.equals("cancelEvent")) {
            J.check(J.s(e, "host").equals(J.s(u, "id")) || J.s(e, "createdBy").equals(J.s(u, "id")), 403, "FORBIDDEN", "Chỉ người tổ chức được hủy lịch."); J.check(!value.trim().isBlank(), 400, "VALIDATION", "Cần lý do hủy lịch."); e.addProperty("status", "cancelled"); notifyUsers(u, eventAudience(e), "invite", "Đã hủy lịch: " + J.s(e, "title"), "event", id);
        } else {
            J.check(!J.s(e, "host").equals(J.s(u, "id")), 400, "VALIDATION", "Người chủ trì mặc định tham dự sự kiện của mình.");
            J.check(J.contains(J.a(e, "att"), J.s(u, "id")), 403, "FORBIDDEN", "Bạn không ở danh sách tham dự.");
            J.check(Set.of("accepted", "declined").contains(value), 400, "VALIDATION", "Phản hồi không hợp lệ.");
            String oldResponse = J.s(J.o(e, "resp"), J.s(u, "id")), oldNote = J.s(J.o(e, "respNote"), J.s(u, "id"));
            J.o(e, "resp").addProperty(J.s(u, "id"), value);
            // Từ chối phải có lý do, chỉ người chủ trì và người tạo xem được
            String note = reason == null ? "" : reason.trim();
            if (!e.has("respNote")) e.add("respNote", new JsonObject());
            if (value.equals("declined")) {
                J.check(!note.isBlank() && note.length() <= 500, 400, "VALIDATION", "Cần nhập lý do từ chối (tối đa 500 ký tự).");
                J.o(e, "respNote").addProperty(J.s(u, "id"), note);
            } else J.o(e, "respNote").remove(J.s(u, "id"));
            boolean changed = !oldResponse.equals(value) || !oldNote.equals(J.s(J.o(e, "respNote"), J.s(u, "id")));
            if (changed) notifyUsers(u, List.of(J.s(e, "host"), J.s(e, "createdBy")), "invite",
                J.s(u, "name") + (value.equals("declined") ? " từ chối: " : " tham dự: ") + J.s(e, "title"), "event", id);
        }
        history(e, u, action, value); return new JsonPrimitive(true);
    }
    private JsonElement eventRead(JsonObject u, String id) {
        JsonObject e = event(u, id);
        J.check(J.contains(J.a(e, "att"), J.s(u, "id")) || J.s(e, "host").equals(J.s(u, "id")), 403, "FORBIDDEN", "Chỉ người tham dự hoặc chủ trì được xác nhận đã đọc.");
        J.check(J.b(e, "requireRead") && !J.s(e, "status").equals("cancelled"), 409, "INVALID_TRANSITION", "Sự kiện không yêu cầu xác nhận đọc hoặc đã bị hủy.");
        if (!J.contains(J.a(e, "readBy"), J.s(u, "id"))) { J.a(e, "readBy").add(J.s(u, "id")); history(e, u, "eventRead", "Xác nhận đã đọc tài liệu sự kiện"); }
        return new JsonPrimitive(true);
    }
    private String eventSignature(JsonObject row) { return J.required(row, "title").toLowerCase(Locale.ROOT) + "\u001f" + localMinute(J.required(row, "start")) + "\u001f" + localMinute(J.required(row, "end")) + "\u001f" + J.required(row, "host"); }
    private JsonElement importEvents(JsonObject u, JsonElement rawRows) {
        J.check(rawRows.isJsonArray() && rawRows.getAsJsonArray().size() >= 1 && rawRows.getAsJsonArray().size() <= 200, 400, "VALIDATION", "Cần nhập từ 1 đến 200 sự kiện mỗi lần.");
        Set<String> signatures = new HashSet<>(); for (JsonElement raw : list("events")) { JsonObject existing = raw.getAsJsonObject(); if (tenant(u).equals(J.s(existing, "tenantId"))) signatures.add(eventSignature(existing)); }
        for (JsonElement raw : rawRows.getAsJsonArray()) {
            J.check(raw.isJsonObject(), 400, "VALIDATION", "Mỗi dòng lịch phải là một đối tượng."); JsonObject row = raw.getAsJsonObject();
            J.allow(row, "title", "desc", "host", "att", "start", "end", "place", "scope", "docs", "remind", "files", "requireRead"); validateEvent(u, row, new JsonArray());
            J.check(signatures.add(eventSignature(row)), 409, "DUPLICATE_EVENT", "Có sự kiện trùng tiêu đề, thời gian và chủ trì trong đơn vị hoặc trong lô nhập.");
        }
        JsonArray events = new JsonArray(); for (JsonElement raw : rawRows.getAsJsonArray()) events.add(createEvent(u, raw.getAsJsonObject(), ""));
        return J.obj("events", events, "imported", events.size());
    }
    private String docDept(JsonObject d) {
        if (!J.s(d, "dept").isBlank()) return J.s(d, "dept");
        JsonObject recipient = user(J.s(d, "recipient")); if (recipient != null) return J.s(recipient, "dept");
        for (JsonElement raw : list("tasks")) { JsonObject t = raw.getAsJsonObject(); if (J.s(t, "doc").equals(J.s(d, "id")) || J.contains(J.a(d, "tasks"), J.s(t, "id"))) return J.s(t, "dept"); }
        return defaultDept(J.s(d, "tenantId"));
    }
    // Phòng mặc định khi dữ liệu chưa ghi phòng
    private String defaultDept(String tenantId) {
        String first = "";
        for (JsonElement raw : list("depts")) {
            String id = J.s(raw.getAsJsonObject(), "id");
            if (!tenantId.equals(J.s(raw.getAsJsonObject(), "tenantId"))) continue;
            if (first.isBlank()) first = id;
            boolean hasLeader = false;
            for (JsonElement person : list("users")) {
                JsonObject p = person.getAsJsonObject();
                if (J.s(p, "dept").equals(id) && Set.of("ct", "pct").contains(J.s(p, "role"))) hasLeader = true;
            }
            if (!hasLeader) return id;
        }
        return first;
    }
    private boolean canSeeDocument(JsonObject u, JsonObject d) {
        if (admin(u) || !tenant(u).equals(J.s(d, "tenantId"))) return false;
        String uid = J.s(u, "id"), approverId = J.s(d, "approver"), dept = docDept(d);
        if (J.s(d, "author").equals(uid) || J.s(d, "recipient").equals(uid) || approverId.equals(uid) || routeOf(d, uid) != null
                || (!approverId.isBlank() && delegates(u, approverId, "approve", dept))
                || has(u, "view", dept)) return true;
        for (JsonElement raw : list("tasks")) { JsonObject t = raw.getAsJsonObject(); if ((J.s(t, "doc").equals(J.s(d, "id")) || J.contains(J.a(d, "tasks"), J.s(t, "id"))) && canSeeTask(u, t)) return true; }
        for (JsonElement raw : list("events")) { JsonObject e = raw.getAsJsonObject(); if (J.contains(J.a(e, "docs"), J.s(d, "id")) && canSeeEvent(u, e)) return true; } return false;
    }
    private JsonObject document(JsonObject u, String id) { JsonObject d = tenantObject(u, "docs", id); J.check(canSeeDocument(u, d), 404, "NOT_FOUND", "Không tìm thấy văn bản trong phạm vi của bạn."); return d; }
    private static final String CLOSED = "Đã kết thúc";
    private boolean closed(JsonObject d) { return J.s(d, "status").equals(CLOSED); }
    private void checkNotClosed(JsonObject d) { J.check(!closed(d), 409, "WORKFLOW_CONFLICT", "Văn bản đã kết thúc, không chuyển hoặc giao việc thêm."); }
    // Dòng chuyển xử lý của một người trong văn bản, null nếu không được chuyển
    private JsonObject routeOf(JsonObject d, String uid) {
        for (JsonElement raw : J.a(d, "routes")) if (J.s(raw.getAsJsonObject(), "to").equals(uid)) return raw.getAsJsonObject();
        return null;
    }
    private boolean leads(JsonObject u, JsonObject d) {
        JsonObject route = routeOf(d, J.s(u, "id"));
        return route != null && J.s(route, "role").equals("lead");
    }
    // Người được chuyển và kết thúc văn bản đến
    private boolean handlesDocument(JsonObject u, JsonObject d) {
        String dept = docDept(d);
        return J.s(d, "dir").equals("in") && (has(u, "docImport", dept) || has(u, "assign", dept) || leads(u, d));
    }
    // Các việc đã giao từ văn bản; bản nháp chưa giao cho ai nên không tính
    private List<JsonObject> assignedTasks(JsonObject d) {
        List<JsonObject> found = new ArrayList<>();
        for (JsonElement raw : list("tasks")) {
            JsonObject t = raw.getAsJsonObject();
            boolean linked = J.s(t, "doc").equals(J.s(d, "id")) || J.contains(J.a(d, "tasks"), J.s(t, "id"));
            if (linked && !J.s(t, "st").equals("draft")) found.add(t);
        }
        return found;
    }
    private long openTasks(JsonObject d) { return assignedTasks(d).stream().filter(t -> !J.s(t, "st").equals("done")).count(); }
    // Gắn việc vừa giao vào văn bản nguồn
    private void attachTaskToDocument(String docId, String taskId) {
        JsonObject d = find("docs", docId);
        if (d == null) return;
        checkNotClosed(d);
        if (!J.contains(J.a(d, "tasks"), taskId)) J.a(d, "tasks").add(taskId);
        if (J.s(d, "dir").equals("in")) { d.addProperty("status", "Đã giao việc"); d.addProperty("updatedAt", now()); }
    }

    // Chuyển văn bản cho người chủ trì, phối hợp và để biết
    private JsonElement routeDocument(JsonObject u, String id, JsonObject f) {
        J.allow(f, "lead", "collab", "inform", "note");
        JsonObject d = document(u, id);
        J.check(handlesDocument(u, d), 403, "FORBIDDEN", "Bạn không có quyền chuyển văn bản này.");
        checkNotClosed(d);
        String lead = J.s(f, "lead"), note = J.s(f, "note").trim();
        J.check(!lead.isBlank(), 400, "VALIDATION", "Phải chọn một người chủ trì xử lý.");
        J.check(note.length() <= 2000, 400, "VALIDATION", "Ý kiến chuyển văn bản quá dài.");

        // 1. Gom người nhận theo vai trò, mỗi người chỉ có một vai trò.
        Map<String, String> roles = new LinkedHashMap<>();
        roles.put(lead, "lead");
        for (String role : List.of("collab", "inform")) {
            for (String to : strings(J.a(f, role))) {
                J.check(roles.put(to, role) == null, 400, "VALIDATION", "Mỗi người chỉ nhận một vai trò trong văn bản.");
            }
        }
        for (String to : roles.keySet()) participant(u, to);

        // 2. Cất danh sách cũ vào lịch sử rồi thay bằng danh sách mới.
        String at = now(), uid = J.s(u, "id");
        if (!J.a(d, "routes").isEmpty()) {
            if (!d.has("routeHistory")) d.add("routeHistory", new JsonArray());
            J.a(d, "routeHistory").add(J.obj("at", at, "by", uid, "routes", J.a(d, "routes")));
        }
        JsonArray routes = new JsonArray(), seenBy = new JsonArray();
        roles.forEach((to, role) -> routes.add(J.obj("to", to, "role", role, "note", note, "by", uid, "at", at,
            "seenAt", to.equals(uid) ? at : null)));
        for (String seen : strings(J.a(d, "seenBy"))) if (seen.equals(uid) || !roles.containsKey(seen)) seenBy.add(seen); // người nhận phải mở lại
        d.add("routes", routes);
        d.add("seenBy", seenBy);
        d.addProperty("updatedAt", at);

        // 3. Báo từng người theo vai trò.
        Map<String, String> titles = Map.of("lead", "Bạn chủ trì xử lý văn bản: ", "collab", "Bạn phối hợp xử lý văn bản: ", "inform", "Văn bản chuyển để biết: ");
        roles.forEach((to, role) -> notifyUsers(u, List.of(to), "doc", titles.get(role) + J.s(d, "title"), "document", id));
        return J.obj("id", id);
    }

    private boolean concluded(JsonObject holder) { return J.s(J.o(holder, "conclusion"), "status").equals("assigned"); }
    // Được soạn kết luận của lịch: người chủ trì hoặc người tạo lịch
    private boolean draftsConclusion(JsonObject u, JsonObject e) { return J.s(e, "host").equals(J.s(u, "id")) || J.s(e, "createdBy").equals(J.s(u, "id")); }

    // Lịch họp hoặc văn bản đến chứa kết luận, sau khi kiểm tra người này được soạn hoặc được giao
    private JsonObject conclusionHolder(JsonObject u, String kind, String id, boolean assigning) {
        J.check(Set.of("event", "doc").contains(kind), 400, "VALIDATION", "Nguồn kết luận không hợp lệ.");
        JsonObject holder;
        if (kind.equals("event")) {
            holder = event(u, id);
            J.check(draftsConclusion(u, holder), 403, "FORBIDDEN", "Chỉ người chủ trì hoặc người tạo lịch được soạn kết luận.");
            J.check(!assigning || J.s(holder, "host").equals(J.s(u, "id")), 403, "FORBIDDEN", "Chỉ người chủ trì cuộc họp được giao việc.");
            J.check(!J.s(holder, "status").equals("cancelled"), 409, "WORKFLOW_CONFLICT", "Lịch đã hủy.");
        } else {
            holder = document(u, id);
            J.check(J.s(holder, "dir").equals("in") && (has(u, "assign", docDept(holder)) || leads(u, holder)), 403, "FORBIDDEN", "Bạn không có quyền tách nhiệm vụ từ văn bản này.");
            checkNotClosed(holder);
        }
        J.check(!concluded(holder), 409, "WORKFLOW_CONFLICT", "Kết luận này đã giao việc, không sửa hoặc giao lại.");
        return holder;
    }

    private JsonElement saveConclusion(JsonObject u, String kind, String id, JsonObject f) {
        writeConclusion(u, conclusionHolder(u, kind, id, false), f);
        return J.obj("id", id);
    }

    // Ghi nội dung và bảng nháp
    private void writeConclusion(JsonObject u, JsonObject holder, JsonObject f) {
        J.allow(f, "text", "noticeNo", "noticeDate", "items", "split", "addRow");
        JsonObject c = J.o(holder, "conclusion");
        for (String key : List.of("text", "noticeNo", "noticeDate")) c.addProperty(key, (f.has(key) ? J.s(f, key) : J.s(c, key)).trim());
        String text = J.s(c, "text");
        J.check(text.length() <= 10_000 && J.s(c, "noticeNo").length() <= 100, 400, "VALIDATION", "Nội dung kết luận quá dài.");
        if (!J.s(c, "noticeDate").isBlank()) date(J.s(c, "noticeDate"), false);

        JsonArray items = J.a(c, "items");
        if (J.b(f, "split")) {
            J.check(!text.isBlank(), 400, "VALIDATION", "Chưa có nội dung kết luận để tách.");
            Map<String, String> names = new LinkedHashMap<>(), heads = new HashMap<>();
            for (JsonElement raw : list("depts")) {
                JsonObject d = raw.getAsJsonObject(), head = user(J.s(d, "head"));
                if (!tenant(u).equals(J.s(d, "tenantId"))) continue;
                names.put(J.s(d, "id"), J.s(d, "name"));
                if (active(head) && J.s(head, "dept").equals(J.s(d, "id"))) heads.put(J.s(d, "id"), J.s(head, "id"));
            }
            items = Conclusion.split(text, names, heads);
        } else if (f.has("items")) items = Conclusion.merge(items, J.a(f, "items"));
        if (J.b(f, "addRow")) items.add(Conclusion.emptyRow());
        J.check(items.size() <= Conclusion.MAX_ROWS, 400, "VALIDATION", "Bảng nháp tối đa " + Conclusion.MAX_ROWS + " dòng.");
        for (int i = 0; i < items.size(); i++) {
            JsonObject item = items.get(i).getAsJsonObject();
            inRow(i + 1, () -> checkDraftRow(u, item));
        }
        c.add("items", items);
        c.addProperty("status", "draft");
        c.addProperty("by", J.s(u, "id"));
        c.addProperty("at", now());
        holder.add("conclusion", c);
    }

    // Nháp được để trống, nhưng ô đã điền thì phải đúng
    private void checkDraftRow(JsonObject u, JsonObject item) {
        J.check(J.s(item, "title").length() <= 300 && J.s(item, "product").length() <= 500, 400, "VALIDATION", "tên việc hoặc kết quả quá dài.");
        if (!J.s(item, "dept").isBlank()) tenantObject(u, "depts", J.s(item, "dept"));
        if (!J.s(item, "owner").isBlank()) participant(u, J.s(item, "owner"));
        for (String uid : strings(J.a(item, "collab"))) participant(u, uid);
        if (!J.s(item, "due").isBlank()) date(J.s(item, "due"), true);
    }

    // Lỗi trong một dòng nháp phải nói rõ là dòng số mấy
    private static void inRow(int row, Runnable work) {
        try { work.run(); }
        catch (ApiError e) { throw new ApiError(e.status, e.code, "Dòng " + row + ": " + e.getMessage()); }
    }

    // Giao mọi dòng được chọn trong một lần
    private JsonElement assignConclusion(JsonObject u, String kind, String id, JsonObject f) {
        JsonObject holder = conclusionHolder(u, kind, id, true);
        if (!f.isEmpty()) writeConclusion(u, holder, f);
        JsonObject c = J.o(holder, "conclusion");
        JsonArray items = J.a(c, "items");
        int count = 0;
        for (int i = 0; i < items.size(); i++) {
            JsonObject item = items.get(i).getAsJsonObject();
            if (!J.b(item, "on")) continue;
            inRow(i + 1, () -> item.addProperty("taskId", J.s(createTask(u, Conclusion.taskForm(item, c, kind, id), ""), "id")));
            count++;
        }
        J.check(count > 0, 400, "VALIDATION", "Chưa chọn việc nào để giao.");
        c.addProperty("status", "assigned");
        c.addProperty("by", J.s(u, "id"));
        c.addProperty("at", now());
        return J.obj("id", id, "count", count);
    }

    // Kết thúc văn bản đến
    private JsonElement closeDocument(JsonObject u, String id, JsonObject f) {
        J.allow(f, "result");
        JsonObject d = document(u, id);
        J.check(handlesDocument(u, d), 403, "FORBIDDEN", "Bạn không có quyền kết thúc văn bản này.");
        J.check(!closed(d), 409, "WORKFLOW_CONFLICT", "Văn bản đã kết thúc.");
        String result = J.s(f, "result").trim();
        J.check(!result.isBlank() && result.length() <= 4000, 400, "VALIDATION", "Cần ghi kết quả xử lý (tối đa 4000 ký tự).");
        long open = openTasks(d);
        J.check(open == 0, 409, "WORKFLOW_CONFLICT", "Văn bản còn " + open + " công việc chưa hoàn thành nên chưa kết thúc được.");
        d.addProperty("status", CLOSED);
        d.addProperty("updatedAt", now());
        d.add("closed", J.obj("by", J.s(u, "id"), "at", now(), "result", result));
        return J.obj("id", id);
    }
    private JsonElement markRead(JsonObject u, String action, JsonArray args) {
        if (action.equals("markDocSeen")) { JsonObject d = document(u, argString(args, 0)); if (!J.contains(J.a(d, "seenBy"), J.s(u, "id"))) J.a(d, "seenBy").add(J.s(u, "id")); JsonObject route = routeOf(d, J.s(u, "id")); if (route != null && J.s(route, "seenAt").isBlank()) route.addProperty("seenAt", now()); }
        else if (action.equals("markAllRead")) { for (JsonElement raw : list("notifs")) if (tenant(u).equals(J.s(raw.getAsJsonObject(), "tenantId")) && J.s(raw.getAsJsonObject(), "to").equals(J.s(u, "id"))) raw.getAsJsonObject().addProperty("read", true); }
        else { JsonObject n = find("notifs", argString(args, 0)); J.check(n != null && J.s(n, "to").equals(J.s(u, "id")), 404, "NOT_FOUND", "Không tìm thấy thông báo của bạn."); n.addProperty("read", true); }
        return new JsonPrimitive(true);
    }
    private static final Set<String> SUPPORT_SCOPES = Set.of("Báo cáo điều hành (chỉ xem)", "Cấu hình hiển thị báo cáo", "Cấu hình thông báo email");
    String tenantAlias(String commune) { return commune.equals("nd") || commune.equals("namdan") ? "namdan" : commune; }
    private double hoursRequested(String value) {
        try { String n = value.replace("giờ", "").trim().replace(',', '.'); double hours = Double.parseDouble(n); J.check(Double.isFinite(hours) && hours > 0 && hours <= 24, 400, "VALIDATION", "Thời lượng hỗ trợ phải từ trên 0 đến 24 giờ."); return hours; }
        catch (NumberFormatException err) { throw new ApiError(400, "VALIDATION", "Thời lượng hỗ trợ không hợp lệ."); }
    }
    // Quản trị nền tảng xin xem một phần dữ liệu của xã để hỗ trợ
    private JsonObject requestSupport(JsonObject u, JsonObject f, String clientId) {
        J.check(has(u, "qtHoTro", null), 403, "FORBIDDEN", "Bạn chưa có quyền xử lý hỗ trợ.");
        J.allow(f, "commune", "reason", "scopeReq", "durReq", "ticket");

        String commune = J.required(f, "commune");
        String target = tenantAlias(commune);
        J.check(find("communes", communeId(target)) != null, 404, "NOT_FOUND", "Không tìm thấy đơn vị.");

        List<String> scopes = strings(J.a(f, "scopeReq"));
        J.check(!scopes.isEmpty() && SUPPORT_SCOPES.containsAll(scopes), 400, "UNSUPPORTED_SCOPE", "Phạm vi hỗ trợ không được triển khai.");
        hoursRequested(J.required(f, "durReq")); // chỉ để kiểm tra số giờ hợp lệ

        String ticketId = J.s(f, "ticket");
        if (!ticketId.isBlank()) tickets.checkDataRequest(u, ticketId, target);

        JsonObject request = J.obj("id", newId("sr", clientId), "ticket", ticketId, "commune", communeId(commune),
            "by", J.s(u, "name"), "requestedBy", J.s(u, "id"), "reason", J.required(f, "reason"),
            "scopeReq", scopes, "durReq", J.s(f, "durReq"), "status", "pending", "at", now(),
            "decidedBy", null, "decidedAt", null, "expiresAt", null, "scopeGranted", null,
            "log", new JsonArray(), "tenantId", target);
        list("support").add(request);
        String what = "Xin xem " + String.join(", ", scopes).toLowerCase(Locale.ROOT) + " trong " + J.s(f, "durReq");
        tickets.note(ticketId, u, what + ". Lý do: " + J.s(request, "reason"));
        notifyUsers(u, holders("dataAccess", target), "support", "Quản trị xin xem dữ liệu: " + J.s(request, "reason"),
            ticketId.isBlank() ? "support" : "ticket", ticketId.isBlank() ? J.s(request, "id") : ticketId);
        return request;
    }

    // Lãnh đạo xã cho phép hoặc từ chối yêu cầu hỗ trợ. args
    private JsonElement decideSupport(JsonObject u, JsonArray args) {
        J.check(has(u, "dataAccess", null), 403, "FORBIDDEN", "Bạn chưa có quyền cho quản trị xem dữ liệu.");
        JsonObject request = tenantObject(u, "support", argString(args, 0));
        J.check(!J.s(request, "requestedBy").equals(J.s(u, "id")), 403, "FORBIDDEN", "Không được tự duyệt yêu cầu hỗ trợ.");
        J.check(J.s(request, "status").equals("pending"), 409, "WORKFLOW_CONFLICT", "Yêu cầu đã được quyết định.");

        String decision = argString(args, 1);
        if (decision.equals("reject")) {
            request.addProperty("status", "rejected");
        } else {
            J.check(Set.of("grant", "accept", "approve").contains(decision), 400, "VALIDATION", "Quyết định không hợp lệ.");

            // Chỉ cho phép trong những phạm vi quản trị đã xin, và người duyệt phải có quyền xem.
            J.check(arg(args, 2).isJsonArray(), 400, "VALIDATION", "Phạm vi cấp phải là danh sách.");
            List<String> scopes = strings(args.get(2).getAsJsonArray());
            J.check(!scopes.isEmpty() && SUPPORT_SCOPES.containsAll(scopes), 400, "UNSUPPORTED_SCOPE", "Phạm vi hỗ trợ không được triển khai.");
            for (String scope : scopes) {
                J.check(J.contains(J.a(request, "scopeReq"), scope) && has(u, "view", null), 403, "FORBIDDEN", "Phạm vi cấp vượt yêu cầu hoặc thẩm quyền.");
            }

            // Thời gian cho phép không dài hơn thời gian xin.
            double hours = arg(args, 3).getAsDouble();
            J.check(Double.isFinite(hours) && hours > 0 && hours <= hoursRequested(J.s(request, "durReq")), 400, "VALIDATION", "Thời lượng cấp vượt yêu cầu.");
            long seconds = (long) (hours * 3600);

            // Ghi lại các phòng mà người duyệt đang được xem: quản trị chỉ thấy số liệu của các phòng này.
            List<String> departments = new ArrayList<>();
            for (JsonElement raw : list("depts")) {
                JsonObject department = raw.getAsJsonObject();
                if (tenant(u).equals(J.s(department, "tenantId")) && has(u, "view", J.s(department, "id"))) departments.add(J.s(department, "id"));
            }

            request.add("scopeDepts", J.GSON.toJsonTree(departments));
            request.addProperty("status", "granted");
            request.add("scopeGranted", J.GSON.toJsonTree(scopes));
            request.addProperty("expiresAt", businessNow().plusSeconds(seconds).withNano(0).toString());
            request.addProperty("expiresEpoch", epoch() + seconds);
        }
        request.addProperty("decidedBy", J.s(u, "id"));
        request.addProperty("decidedAt", now());
        J.a(request, "log").add(J.obj("at", now(), "by", J.s(u, "id"), "text", "Quyết định: " + decision));
        boolean granted = J.s(request, "status").equals("granted");
        tellRequester(u, request, granted ? "Đã cho phép xem dữ liệu đến " + vn.ubnd.doan.model.Views.dt(J.s(request, "expiresAt")) : "Đã từ chối cho xem dữ liệu");
        return new JsonPrimitive(true);
    }

    // Báo cho quản trị viên đã xin xem dữ liệu
    private void tellRequester(JsonObject u, JsonObject request, String text) {
        String ticketId = J.s(request, "ticket");
        tickets.note(ticketId, u, text + ".");
        notifyUsers(u, List.of(J.s(request, "requestedBy")), "support", text + ": " + J.s(request, "reason"),
            ticketId.isBlank() ? "support" : "ticket", ticketId.isBlank() ? J.s(request, "id") : ticketId);
    }

    // Quản trị nền tảng đọc dữ liệu trong phạm vi lãnh đạo xã đã cho phép
    private JsonElement supportAccess(JsonObject u, String id, String scope) {
        JsonObject request = find("support", id);
        J.check(has(u, "qtHoTro", null) && request != null && J.s(request, "requestedBy").equals(J.s(u, "id")), 403, "FORBIDDEN", "Không có quyền truy cập hỗ trợ.");

        boolean granted = J.s(request, "status").equals("granted") && J.contains(J.a(request, "scopeGranted"), scope);
        boolean notExpired = !J.s(request, "expiresAt").isBlank()
            && date(J.s(request, "expiresAt"), false).isAfter(businessNow())
            && (!request.has("expiresEpoch") || J.n(request, "expiresEpoch") > epoch());
        J.check(SUPPORT_SCOPES.contains(scope) && granted && notExpired, 403, "FORBIDDEN", "Quyền hỗ trợ chưa cấp, hết hạn, bị thu hồi hoặc không đúng phạm vi.");

        JsonObject grantor = user(J.s(request, "decidedBy"));
        J.check(active(grantor) && has(grantor, "dataAccess", null) && tenant(grantor).equals(J.s(request, "tenantId")), 403, "FORBIDDEN", "Thẩm quyền cấp hỗ trợ không còn hiệu lực.");
        J.a(request, "log").add(J.obj("at", now(), "by", J.s(u, "id"), "scope", scope, "allowed", true, "text", "Đọc đúng phạm vi được cấp: " + scope));

        String target = J.s(request, "tenantId");
        if (scope.equals("Báo cáo điều hành (chỉ xem)")) {
            // Đếm việc theo trạng thái, chỉ trong các phòng người duyệt được xem.
            int total = 0, open = 0, review = 0, done = 0;
            for (JsonElement raw : list("tasks")) {
                JsonObject t = raw.getAsJsonObject();
                boolean inScope = target.equals(J.s(t, "tenantId")) && !J.s(t, "st").equals("draft")
                    && J.contains(J.a(request, "scopeDepts"), J.s(t, "dept")) && has(grantor, "view", J.s(t, "dept"));
                if (!inScope) continue;
                total++;
                if (J.s(t, "st").equals("done")) done++;
                else if (J.s(t, "st").equals("review")) review++;
                else open++;
            }
            return J.obj("scope", scope, "readOnly", true, "report", J.obj("assigned", total, "open", open, "review", review, "approved", done));
        }
        JsonObject org = J.o(J.o(state, "orgSettings"), target);
        JsonObject configuration = scope.equals("Cấu hình hiển thị báo cáo")
            ? J.obj("clock", now(), "workFrom", J.s(org, "workFrom"), "workTo", J.s(org, "workTo"))
            : J.obj("delivery", "not_configured", "mode", "local-prototype");
        return J.obj("scope", scope, "readOnly", true, "configuration", configuration);
    }
    private JsonElement revokeSupport(JsonObject u, String id) {
        J.check(has(u, "dataAccess", null), 403, "FORBIDDEN", "Bạn chưa có quyền thu hồi việc xem dữ liệu."); JsonObject sr = tenantObject(u, "support", id);
        J.check(J.s(sr, "status").equals("granted"), 409, "WORKFLOW_CONFLICT", "Chỉ thu hồi được yêu cầu hỗ trợ đang hiệu lực.");
        sr.addProperty("status", "revoked"); J.a(sr, "log").add(J.obj("at", now(), "by", J.s(u, "id"), "text", "Thu hồi quyền hỗ trợ")); tellRequester(u, sr, "Đã thu hồi quyền xem dữ liệu"); return new JsonPrimitive(true);
    }
    private JsonElement saveProfile(JsonObject u, String id, JsonObject patch) {
        J.check(id.equals(J.s(u, "id")), 403, "FORBIDDEN", "Bạn chỉ được sửa hồ sơ cá nhân.");
        J.allow(patch, "name", "phone", "skills", "cf"); if (patch.has("name")) J.required(patch, "name");
        if (patch.has("phone")) J.check(J.s(patch, "phone").length() <= 40, 400, "VALIDATION", "Số điện thoại quá dài.");
        if (patch.has("skills")) { J.check(patch.get("skills").isJsonArray() && J.a(patch, "skills").size() <= 30, 400, "VALIDATION", "Danh sách chuyên môn không hợp lệ."); strings(J.a(patch, "skills")); }
        if (patch.has("cf")) { J.check(patch.get("cf").isJsonObject() && J.o(patch, "cf").size() <= 30, 400, "VALIDATION", "Thông tin bổ sung không hợp lệ."); for (var field : J.o(patch, "cf").entrySet()) J.check(field.getValue().isJsonPrimitive() && field.getValue().getAsJsonPrimitive().isString() && field.getKey().length() <= 100 && field.getValue().getAsString().length() <= 1000, 400, "VALIDATION", "Thông tin bổ sung phải là văn bản ngắn."); }
        for (var field : patch.entrySet()) u.add(field.getKey(), field.getValue().deepCopy()); return u;
    }
    private JsonElement setPref(JsonObject u, String group, String key, JsonElement value) {
        JsonObject preferences = J.o(J.o(state, "userPrefs"), J.s(u, "id")); if (preferences.size() == 0) { preferences = J.o(workspace(), "prefs").deepCopy(); J.o(state, "userPrefs").add(J.s(u, "id"), preferences); }
        J.check(preferences.has(group), 400, "VALIDATION", "Nhóm tùy chọn không được hỗ trợ.");
        if (group.equals("types")) {
            JsonObject type = null; for (JsonElement raw : J.a(preferences, "types")) if (J.s(raw.getAsJsonObject(), "key").equals(key)) type = raw.getAsJsonObject();
            J.check(type != null && value.isJsonObject(), 400, "VALIDATION", "Loại thông báo không hợp lệ."); JsonObject patch = value.getAsJsonObject(); J.allow(patch, "app", "push", "email", "zalo");
            for (var field : patch.entrySet()) {
                J.check(field.getValue().isJsonPrimitive() && field.getValue().getAsJsonPrimitive().isBoolean(), 400, "VALIDATION", "Cần giá trị bật/tắt.");
                J.check(field.getKey().equals("app"), 501, "INTEGRATION_NOT_CONFIGURED", "Chưa cấu hình kênh thông báo ngoài ứng dụng.");
                J.check(!J.b(type, "locked") || field.getValue().getAsBoolean(), 400, "VALIDATION", "Thông báo bảo mật bắt buộc không được tắt.");
                type.add(field.getKey(), field.getValue());
            }
            return preferences;
        }
        JsonObject settings = J.o(preferences, group); J.check(settings.has(key), 400, "VALIDATION", "Trường tùy chọn không được hỗ trợ."); JsonElement old = settings.get(key);
        J.check(value != null && value.isJsonPrimitive() && old.isJsonPrimitive(), 400, "VALIDATION", "Giá trị tùy chọn không hợp lệ.");
        JsonPrimitive oldValue = old.getAsJsonPrimitive(), newValue = value.getAsJsonPrimitive(); J.check(oldValue.isBoolean() == newValue.isBoolean() && oldValue.isString() == newValue.isString() && oldValue.isNumber() == newValue.isNumber(), 400, "VALIDATION", "Sai kiểu tùy chọn.");
        if (Set.of("from", "to", "at").contains(key) && newValue.isString()) { try { LocalTime.parse(newValue.getAsString()); } catch (Exception err) { throw new ApiError(400, "VALIDATION", "Giờ không hợp lệ."); } }
        if (group.equals("display") && key.equals("density")) J.check(Set.of("comfortable", "compact").contains(value.getAsString()), 400, "VALIDATION", "Mật độ không hợp lệ.");
        if (group.equals("display") && key.equals("pageSize")) J.check(Set.of(5, 10, 20, 25, 50, 100).contains(value.getAsInt()), 400, "VALIDATION", "Số dòng không hợp lệ.");
        if (group.equals("push") || group.equals("zalo")) J.check(value.equals(old), 501, "INTEGRATION_NOT_CONFIGURED", "Chưa cấu hình dịch vụ thông báo bên ngoài.");
        settings.add(key, value.deepCopy()); return preferences;
    }
    private JsonElement saveOrgSettings(JsonObject u, JsonObject patch) {
        J.check(has(u, "orgSettings", null), 403, "FORBIDDEN", "Bạn chưa có quyền sửa cài đặt của đơn vị.");
        J.allow(patch, "workFrom", "workTo", "lunch", "workDays", "holidays", "books", "dueDefault", "remindBefore", "escalateLate", "requireReturnReason", "allowSelfApprove", "ai", "integ");
        J.check(!patch.has("allowSelfApprove") || !J.b(patch, "allowSelfApprove"), 400, "VALIDATION", "Không cho phép tự duyệt công việc.");
        J.check(!patch.has("requireReturnReason") || J.b(patch, "requireReturnReason"), 400, "VALIDATION", "Trả lại kết quả bắt buộc có lý do.");
        JsonObject current = J.o(J.o(state, "orgSettings"), tenant(u));
        for (var field : patch.entrySet()) {
            JsonElement old = current.get(field.getKey()), value = field.getValue(); J.check(old != null && !value.isJsonNull() && old.isJsonObject() == value.isJsonObject() && old.isJsonArray() == value.isJsonArray() && old.isJsonPrimitive() == value.isJsonPrimitive(), 400, "VALIDATION", "Sai kiểu cấu hình tổ chức.");
            if (old.isJsonPrimitive()) J.check(old.getAsJsonPrimitive().isBoolean() == value.getAsJsonPrimitive().isBoolean() && old.getAsJsonPrimitive().isString() == value.getAsJsonPrimitive().isString(), 400, "VALIDATION", "Sai kiểu cấu hình.");
        }
        for (String key : List.of("workFrom", "workTo")) if (patch.has(key)) { try { LocalTime.parse(J.s(patch, key)); } catch (Exception err) { throw new ApiError(400, "VALIDATION", "Giờ làm việc không hợp lệ."); } }
        LocalTime nextFrom = LocalTime.parse(patch.has("workFrom") ? J.s(patch, "workFrom") : J.s(current, "workFrom"));
        LocalTime nextTo = LocalTime.parse(patch.has("workTo") ? J.s(patch, "workTo") : J.s(current, "workTo"));
        J.check(nextTo.isAfter(nextFrom), 400, "VALIDATION", "Giờ kết thúc làm việc phải sau giờ bắt đầu.");
        if (patch.has("ai")) { JsonObject ai = J.o(patch, "ai"); J.allow(ai, "read", "summary", "assign", "draft", "risk", "assistant", "weekly", "noClassified", "keep", "host"); J.check(!ai.has("noClassified") || J.b(ai, "noClassified"), 400, "VALIDATION", "Tài liệu mật không được gửi cho trợ lý."); }
        if (patch.has("integ")) { JsonObject integration = J.o(patch, "integ"); J.allow(integration, "ioffice", "sign", "zalo", "email", "sms"); for (var field : integration.entrySet()) J.check(Set.of("Chưa kết nối").contains(field.getValue().getAsString()), 400, "VALIDATION", "Chưa có kết nối nào được thiết lập."); }
        if (patch.has("dueDefault")) { J.allow(J.o(patch, "dueDefault"), "urgent", "high", "med", "low"); for (JsonElement value : J.o(patch, "dueDefault").asMap().values()) J.check(value.getAsInt() > 0 && value.getAsInt() < 366, 400, "VALIDATION", "Số ngày mặc định không hợp lệ."); }
        if (patch.has("books")) { J.check(J.a(patch, "books").size() == J.a(current, "books").size(), 400, "VALIDATION", "Cần giữ đủ sổ văn bản."); for (JsonElement raw : J.a(patch, "books")) { JsonObject b = raw.getAsJsonObject(); J.allow(b, "id", "name", "next", "pattern"); J.required(b, "name"); JsonObject old = null; for (JsonElement previous : J.a(current, "books")) if (J.s(previous.getAsJsonObject(), "id").equals(J.s(b, "id"))) old = previous.getAsJsonObject(); J.check(old != null && J.n(b, "next") >= J.n(old, "next"), 400, "VALIDATION", "Không được lùi số sổ văn bản."); } }
        for (var field : patch.entrySet()) { if (field.getValue().isJsonObject()) { JsonObject destination = J.o(current, field.getKey()); for (var nested : field.getValue().getAsJsonObject().entrySet()) destination.add(nested.getKey(), nested.getValue().deepCopy()); } else current.add(field.getKey(), field.getValue().deepCopy()); }
        return current;
    }
    // Bật hoặc tắt một công tắc của xã
    private JsonElement setOrgSwitch(JsonObject u, String key, boolean on) {
        J.check(has(u, "orgSettings", null), 403, "FORBIDDEN", "Bạn chưa có quyền sửa cài đặt của đơn vị.");
        JsonObject org = J.o(J.o(state, "orgSettings"), tenant(u));
        switch (key) {
            case "remindOn", "escalateLate", "remindDocs" -> org.addProperty(key, on);
            case "assistant" -> J.o(org, "ai").addProperty(key, on);
            default -> throw new ApiError(400, "VALIDATION", "Công tắc không được hỗ trợ.");
        }
        return new JsonPrimitive(on);
    }
    // Nhắc hạn chung của xã có đang bật mục này không
    private boolean orgReminds(String tenantId, String key) {
        JsonObject org = J.o(J.o(state, "orgSettings"), tenantId);
        return J.b(org, "remindOn") && J.b(org, key);
    }
    // Thêm xã hoặc sửa thông tin xã
    private JsonElement commune(JsonObject u, String action, JsonArray args, String clientId) {
        J.check(has(u, "qtDonVi", null), 403, "FORBIDDEN", "Bạn chưa có quyền quản lý đơn vị.");
        boolean creating = action.equals("createCommune");
        JsonObject form = argObj(args, creating ? 0 : 1);
        J.allow(form, "name", "province", "status", "short", "display", "code", "address", "abbr", "plan");

        JsonObject commune;
        if (creating) {
            // Xã mới luôn bắt đầu ở trạng thái "Đang chuẩn bị", chưa có tài khoản nào.
            commune = J.obj("id", newId("xa", clientId), "name", J.required(form, "name"), "status", "preparing",
                "accounts", 0, "leaders", 0, "since", "—", "storage", "0 GB", "backup", "—", "backupOk", null,
                "version", "—", "plan", "Đang chuẩn bị, chưa tạo tài khoản");
            list("communes").add(commune);
        } else {
            commune = find("communes", argString(args, 0));
            J.check(commune != null, 404, "NOT_FOUND", "Không tìm thấy đơn vị.");
        }

        if (form.has("status")) {
            J.check(Set.of("active", "preparing", "paused").contains(J.s(form, "status")), 400, "VALIDATION", "Trạng thái dịch vụ không hợp lệ.");
        }
        // Chép từng trường đã kiểm tra vào bản ghi xã.
        for (var field : form.entrySet()) {
            JsonElement value = field.getValue();
            boolean shortText = value.isJsonPrimitive() && value.getAsJsonPrimitive().isString() && value.getAsString().length() <= 1000;
            J.check(shortText, 400, "VALIDATION", "Thông tin đơn vị phải là văn bản ngắn.");
            commune.add(field.getKey(), value);
        }
        return commune;
    }
    private JsonObject registerIncoming(JsonObject user, JsonObject fields) {
        J.allow(fields, "variant", "no", "title", "issuer", "issued", "due", "summary");
        IncomingSample sample = IncomingSample.fromKey(J.s(fields, "variant")); // null khi văn thư tự nhập, không dùng mẫu
        J.check(sample != null || J.s(fields, "variant").isBlank(), 400, "VALIDATION", "Mẫu văn bản không đúng.");
        String summary = J.s(fields, "summary").trim();
        String serial = J.required(fields, "no"), issuer = J.required(fields, "issuer");
        String issued = J.required(fields, "issued"), due = J.s(fields, "due");
        String sourceId = J.sha(serial + "|" + issuer + "|" + issued).substring(0, 20);
        JsonArray source = J.GSON.toJsonTree(List.of("CongVanDen_" + sourceId + ".pdf", "pdf", "ioffice")).getAsJsonArray();
        JsonObject prepared = importAction(user, "addImportFile", source, "").getAsJsonObject();
        String importId = J.s(prepared, "id");
        importAction(user, "runImport", J.GSON.toJsonTree(List.of(importId)).getAsJsonArray(), "");
        JsonObject verified = J.obj("so", serial, "trichyeu", J.required(fields, "title"), "coquan", issuer,
            "ngayIso", issued, "hanIso", due, "loai", "Công văn");
        JsonObject result = importAction(user, "approveImport",
            J.GSON.toJsonTree(List.of(new JsonPrimitive(importId), verified)).getAsJsonArray(), "").getAsJsonObject();
        JsonObject document = find("docs", J.s(J.o(result, "doc"), "id"));
        document.addProperty("source", "Văn thư tiếp nhận");
        document.addProperty("summary", summary.isBlank() && sample != null ? sample.getSummary() : summary);
        if (sample == null) document.add("files", new JsonArray()); // tệp gốc do văn thư tải lên sau khi ghi sổ
        else document.add("suggestion", J.obj("sample", sample.getKey(), "title", sample.getTask(),
            "result", sample.getResult(), "evidence", sample.getEvidence(), "due", due,
            "needsReview", due.isBlank()));
        return document;
    }

    private String importDept(JsonObject u) {
        String ownDept = J.s(u, "dept");
        if (!ownDept.isBlank() && has(u, "docImport", ownDept)) return ownDept;
        for (JsonElement raw : list("depts")) {
            JsonObject d = raw.getAsJsonObject();
            if (tenant(u).equals(J.s(d, "tenantId")) && has(u, "docImport", J.s(d, "id"))) return J.s(d, "id");
        }
        return ownDept.isBlank() ? defaultDept(tenant(u)) : ownDept;
    }

    private JsonElement importAction(JsonObject u, String action, JsonArray args, String clientId) {
        J.check(has(u, "docImport", null), 403, "FORBIDDEN", "Bạn không có quyền nhập và kiểm tra văn bản.");
        if (action.equals("addImportFile")) {
            String name = argString(args, 0), kind = argString(args, 1), from = optionalString(args, 2);
            J.check(Set.of("pdf", "word", "image").contains(kind), 400, "CLASSIFIED_OR_UNSUPPORTED", "Không hỗ trợ loại tệp này; tài liệu mật không được nhập.");
            validateName(name); J.check(from.isBlank() || Set.of("upload", "ioffice").contains(from), 400, "VALIDATION", "Nguồn nhập không hợp lệ.");
            J.check(demo, 501, "INTEGRATION_NOT_CONFIGURED", "Chưa thiết lập việc đọc tệp tự động.");
            String identity = J.sha(tenant(u) + ":" + (from.isBlank() ? "upload" : from) + ":" + name.toLowerCase(Locale.ROOT)); String duplicate = "";
            for (JsonElement raw : list("imports")) { JsonObject old = raw.getAsJsonObject(); if (tenant(u).equals(J.s(old, "tenantId")) && identity.equals(J.s(old, "sourceIdentity")) && J.s(old, "status").equals("done")) duplicate = J.s(old, "docId"); }
            JsonObject im = J.obj("id", newId("i", clientId), "file", name, "kind", kind, "size", "Bản giấy", "status", duplicate.isBlank() ? "queued" : "dup", "progress", 0, "by", J.s(u, "id"), "dept", importDept(u), "at", now(), "from", from.isBlank() ? "upload" : from, "dupOf", duplicate.isBlank() ? null : duplicate, "lines", new JsonArray(), "head", new JsonObject(), "fields", new JsonObject(), "sugTasks", new JsonArray(), "sugEvents", new JsonArray(), "simulated", true, "stored", false, "sourceIdentity", identity, "tenantId", tenant(u), "integrationStatus", "not_configured"); list("imports").add(im); return im;
        }
        JsonObject im = tenantObject(u, "imports", argString(args, 0)); String dept = J.s(im, "dept").isBlank() ? defaultDept(tenant(u)) : J.s(im, "dept");
        J.check(has(u, "docImport", dept), 403, "FORBIDDEN", "Bản nhập nằm ngoài phạm vi văn thư của bạn.");
        if (action.equals("runImport") || action.equals("retryImport")) {
            J.check(demo, 501, "INTEGRATION_NOT_CONFIGURED", "Chưa thiết lập việc đọc tệp tự động."); J.check(!Set.of("done", "dup").contains(J.s(im, "status")), 409, "WORKFLOW_CONFLICT", "Văn bản này đã có trong sổ đến.");
            im.addProperty("simulated", true); im.addProperty("status", "ready"); im.addProperty("progress", 100); im.add("error", JsonNull.INSTANCE); im.addProperty("notice", "Nội dung chưa được đọc tự động. Cần nhập và kiểm tra trước khi duyệt."); return im;
        }
        J.check(J.s(im, "status").equals("ready") && J.s(im, "dupOf").isBlank(), 409, "IMPORT_CONFLICT", "Bản nhập chưa sẵn sàng, bị trùng hoặc đã được duyệt.");
        JsonObject f = argObj(args, 1); J.allow(f, "so", "trichyeu", "coquan", "ngayIso", "hanIso", "loai", "recipient", "classification", "sugTasks", "sugEvents");
        J.check(!f.has("classification") || Set.of("public", "normal", "Thường", "Không mật").contains(J.s(f, "classification")), 400, "CLASSIFIED_DOCUMENT", "Tài liệu mật không được nhập vào sổ này.");
        String no = J.required(f, "so"), title = J.required(f, "trichyeu"), issuer = J.required(f, "coquan"), issued = J.required(f, "ngayIso");
        LocalDateTime issuedDate = date(issued, false);
        if (!J.s(f, "hanIso").isBlank()) {
            LocalDateTime dueDate = date(J.s(f, "hanIso"), true);
            J.check(!dueDate.toLocalDate().isBefore(issuedDate.toLocalDate()), 400, "VALIDATION", "Hạn xử lý không được trước ngày ban hành.");
        }
        if (!J.s(f, "recipient").isBlank()) { participant(u, J.s(f, "recipient")); J.check(has(u, "docImport", J.s(user(J.s(f, "recipient")), "dept")), 403, "FORBIDDEN", "Người nhận ngoài phạm vi văn thư được cấp."); }
        String identity = J.sha(tenant(u) + ":" + no.trim().toLowerCase(Locale.ROOT) + ":" + issuer.trim().toLowerCase(Locale.ROOT) + ":" + issued);
        for (JsonElement raw : list("docs")) { JsonObject doc = raw.getAsJsonObject(); if (tenant(u).equals(J.s(doc, "tenantId"))) J.check(!identity.equals(J.s(doc, "sourceIdentity")) && !(no.equalsIgnoreCase(J.s(doc, "no")) && issued.equals(J.s(doc, "date"))), 409, "DUPLICATE_IMPORT", "Văn bản nguồn đã được nhập."); }
        JsonObject org = J.o(J.o(state, "orgSettings"), tenant(u)), book = null; for (JsonElement raw : J.a(org, "books")) if (J.s(raw.getAsJsonObject(), "id").equals("den")) book = raw.getAsJsonObject();
        J.check(book != null, 409, "CONFIGURATION", "Chưa có sổ văn bản đến.");
        JsonObject doc = J.obj("id", newId("d", clientId), "dir", "in", "inNo", J.n(book, "next"), "book", J.s(book, "name"), "seenBy", List.of(J.s(u, "id")), "no", no, "title", title, "issuer", issuer, "date", issued, "received", now(), "due", J.s(f, "hanIso").isBlank() ? null : J.s(f, "hanIso"), "type", J.s(f, "loai").isBlank() ? "Công văn" : J.s(f, "loai"), "urgency", "Thường", "source", "Văn thư nhập sổ", "status", "Chờ xử lý", "importedAt", now(), "updatedAt", now(), "files", List.of(J.obj("name", J.s(im, "file"), "size", J.s(im, "size"), "kind", J.s(im, "kind"), "stored", false, "simulated", true)), "tasks", new JsonArray(), "events", new JsonArray(), "recipient", J.s(f, "recipient").isBlank() ? null : J.s(f, "recipient"), "dept", dept, "summary", "Văn thư đã nhập và kiểm tra thông tin ghi sổ.", "sourceIdentity", identity, "simulated", true, "tenantId", tenant(u));
        list("docs").add(doc); book.addProperty("next", J.n(book, "next") + 1); JsonObject made = J.obj("tasks", new JsonArray(), "events", new JsonArray());
        List<String> docWatchers = new ArrayList<>();
        if (!J.s(f, "recipient").isBlank()) docWatchers.add(J.s(f, "recipient"));
        for (JsonElement raw : list("users")) {
            JsonObject candidate = raw.getAsJsonObject();
            if (tenant(u).equals(tenant(candidate)) && active(candidate) && !admin(candidate) && has(candidate, "assign", dept)) {
                docWatchers.add(J.s(candidate, "id"));
            }
        }
        notifyUsers(u, docWatchers, "doc", "Văn bản đến mới: " + title, "document", J.s(doc, "id"));
        JsonArray suggestedTasks = f.has("sugTasks") ? J.a(f, "sugTasks") : J.a(im, "sugTasks");
        for (JsonElement raw : suggestedTasks) { JsonObject suggestion = raw.getAsJsonObject(); if (!J.b(suggestion, "on")) continue; JsonObject taskFields = J.obj("title", J.s(suggestion, "title"), "owner", J.s(suggestion, "owner"), "due", J.s(suggestion, "due"), "collab", J.a(suggestion, "collab"), "pr", J.s(suggestion, "pr").isBlank() ? "med" : J.s(suggestion, "pr"), "doc", J.s(doc, "id")); JsonObject t = createTask(u, taskFields, ""); J.a(made, "tasks").add(J.s(t, "id")); }
        JsonArray suggestedEvents = f.has("sugEvents") ? J.a(f, "sugEvents") : J.a(im, "sugEvents");
        for (JsonElement raw : suggestedEvents) { JsonObject suggestion = raw.getAsJsonObject(); if (!J.b(suggestion, "on")) continue; JsonObject e = createEvent(u, J.obj("title", J.s(suggestion, "title"), "host", J.s(f, "recipient").isBlank() ? J.s(u, "id") : J.s(f, "recipient"), "att", List.of(J.s(u, "id")), "start", J.s(suggestion, "start"), "end", J.s(suggestion, "end"), "place", J.s(suggestion, "place"), "docs", List.of(J.s(doc, "id"))), ""); J.a(doc, "events").add(J.s(e, "id")); J.a(made, "events").add(J.s(e, "id")); }
        im.addProperty("status", "done"); im.addProperty("docId", J.s(doc, "id")); im.add("made", made); return J.obj("doc", doc, "made", made);
    }
    private void validateName(String name) { J.check(!name.isBlank() && name.length() <= 200 && !name.contains("/") && !name.contains("\\") && !name.equals(".") && !name.equals("..") && name.chars().noneMatch(c -> c < 32 || c == 127), 400, "VALIDATION", "Tên tệp không hợp lệ."); }
    private JsonObject saveOutgoing(JsonObject u, JsonObject f, String clientId) {
        J.check(!admin(u) && !tenant(u).isBlank(), 403, "FORBIDDEN", "Tài khoản vận hành không được soạn văn bản của xã."); J.allow(f, "id", "title", "type", "date", "to", "summary", "content", "body", "urgency", "approver", "signer", "dept", "files", "tasks", "events", "kinhGui", "thamQuyen");
        J.check(J.s(f, "body").length() <= TheThuc.DAI_TOI_DA, 400, "VALIDATION", "Nội dung văn bản tối đa 20.000 ký tự.");
        J.check(J.s(f, "type").isBlank() || TheThuc.LOAI.containsKey(J.s(f, "type")), 400, "VALIDATION", "Loại văn bản không hợp lệ.");
        J.check(J.s(f, "urgency").isBlank() || TheThuc.DO_KHAN.contains(J.s(f, "urgency")), 400, "VALIDATION", "Độ khẩn không hợp lệ.");
        if (!f.has("approver") && f.has("signer")) f.add("approver", f.get("signer"));
        if (!f.has("signer") && f.has("approver")) f.add("signer", f.get("approver"));
        JsonObject doc; boolean create = J.s(f, "id").isBlank(); String id = create ? newId("d", clientId) : J.s(f, "id");
        if (create) doc = J.obj("id", id, "dir", "out", "author", J.s(u, "id"), "dept", J.s(u, "dept"), "no", "(chưa cấp số)", "issuer", "{ORG}", "status", "Dự thảo", "source", "Soạn thảo", "files", new JsonArray(), "tasks", new JsonArray(), "events", new JsonArray(), "seenBy", List.of(J.s(u, "id")), "history", new JsonArray(), "tenantId", tenant(u), "integrationStatus", "not_configured");
        else { doc = document(u, id); J.check(J.s(doc, "dir").equals("out") && J.s(doc, "author").equals(J.s(u, "id")), 403, "FORBIDDEN", "Chỉ người soạn được sửa dự thảo của mình."); J.check(J.s(doc, "status").equals("Dự thảo"), 409, "WORKFLOW_CONFLICT", "Chỉ sửa văn bản ở trạng thái dự thảo."); }
        JsonObject candidate = doc.deepCopy(); for (var field : f.entrySet()) candidate.add(field.getKey(), field.getValue()); J.required(candidate, "title"); date(J.required(candidate, "date"), false);
        if (!J.s(candidate, "dept").equals(J.s(u, "dept"))) J.check(has(u, "assign", J.s(candidate, "dept")), 403, "FORBIDDEN", "Không được soạn thay phòng ngoài phạm vi."); tenantObject(u, "depts", J.s(candidate, "dept"));
        JsonObject reviewer = participant(u, J.required(candidate, "approver")); J.check(!J.s(reviewer, "id").equals(J.s(u, "id")) && has(reviewer, "approve", J.s(candidate, "dept")), 403, "FORBIDDEN", "Phải chọn người duyệt khác người soạn và có quyền trong phòng.");
        for (String taskId : strings(J.a(candidate, "tasks"))) task(u, taskId); for (String eventId : strings(J.a(candidate, "events"))) event(u, eventId);
        for (var field : f.entrySet()) {
            if (field.getKey().equals("files") || field.getKey().equals("id")) continue;
            if (field.getKey().equals("type") && J.s(f, "type").isBlank()) continue;
            doc.add(field.getKey(), field.getValue().deepCopy());
        }
        if (f.has("files")) doc.add("files", fileMetadata(u, J.a(f, "files"), "document", id));
        doc.addProperty("draftBy", J.s(doc, "author"));
        if (J.s(doc, "type").isBlank()) doc.addProperty("type", "Công văn"); if (!doc.has("summary")) doc.addProperty("summary", ""); doc.addProperty("updatedAt", now()); if (create) list("docs").add(doc); history(doc, u, "draft", "Lưu bản dự thảo"); return doc;
    }
    private JsonElement transitionOutgoing(JsonObject u, String id, String transition, String reason) {
        JsonObject d = document(u, id); J.check(J.s(d, "dir").equals("out"), 400, "VALIDATION", "Đây không phải văn bản đi.");
        String status = J.s(d, "status"), dept = docDept(d), approverId = J.s(d, "approver");
        boolean author = J.s(d, "author").equals(J.s(u, "id")), reviewer = !author && (approverId.equals(J.s(u, "id")) || delegates(u, approverId, "approve", dept)) && has(u, "approve", dept);
        String historyText = reason;
        switch (transition) {
            case "submit" -> {
                J.check(author, 403, "FORBIDDEN", "Chỉ người soạn được trình văn bản."); J.check(status.equals("Dự thảo"), 409, "WORKFLOW_CONFLICT", "Văn bản không ở trạng thái dự thảo.");
                d.addProperty("status", "Chờ trình duyệt");
                if (historyText.isBlank()) historyText = "Trình duyệt nội dung";
                List<String> approvers = new ArrayList<>();
                if (!approverId.isBlank()) approvers.add(approverId);
                for (JsonElement raw : list("users")) {
                    JsonObject cand = raw.getAsJsonObject();
                    if (tenant(u).equals(tenant(cand)) && active(cand) && delegates(cand, approverId, "approve", dept)) approvers.add(J.s(cand, "id"));
                }
                notifyUsers(u, approvers, "doc", "Văn bản đi chờ duyệt: " + J.s(d, "title"), "document", id);
            }
            case "approve" -> {
                J.check(reviewer, 403, "FORBIDDEN", "Chỉ người duyệt có thẩm quyền được phê duyệt; người soạn không tự duyệt."); J.check(status.equals("Chờ trình duyệt"), 409, "WORKFLOW_CONFLICT", "Văn bản chưa chờ duyệt.");
                d.addProperty("status", "Đã duyệt nội dung");
                if (historyText.isBlank()) historyText = "Duyệt nội dung";
                notifyUsers(u, List.of(J.s(d, "author")), "doc", "Đã duyệt nội dung văn bản đi: " + J.s(d, "title"), "document", id);
            }
            case "return" -> {
                J.check(reviewer, 403, "FORBIDDEN", "Không có quyền trả lại văn bản."); J.check(status.equals("Chờ trình duyệt") && !reason.isBlank(), 400, "VALIDATION", "Cần văn bản chờ duyệt và lý do trả lại.");
                d.addProperty("status", "Dự thảo");
                notifyUsers(u, List.of(J.s(d, "author")), "doc", "Trả lại dự thảo văn bản đi: " + J.s(d, "title"), "document", id);
            }
            case "sign", "issue" -> { J.check(reviewer || has(u, "docImport", dept), 403, "FORBIDDEN", "Không có quyền thực hiện ký hoặc ban hành."); throw new ApiError(501, "INTEGRATION_NOT_CONFIGURED", "Ký số chưa được thiết lập. Hãy ký, đóng dấu bản chính thức tại văn thư."); }
            case "sign-simulated" -> {
                J.check(reviewer, 403, "FORBIDDEN", "Không có thẩm quyền duyệt ký."); J.check(demo && status.equals("Đã duyệt nội dung"), 409, "WORKFLOW_CONFLICT", "Chỉ ký duyệt được văn bản đã duyệt nội dung.");
                d.addProperty("status", "Đã ký duyệt"); d.add("signature", J.obj("simulated", true, "qualified", false, "by", J.s(u, "id"), "at", now())); d.addProperty("simulated", true);
                if (historyText.isBlank()) historyText = "Ký duyệt văn bản";
                List<String> clerks = new ArrayList<>();
                clerks.add(J.s(d, "author"));
                for (JsonElement raw : list("users")) {
                    JsonObject cand = raw.getAsJsonObject();
                    if (tenant(u).equals(tenant(cand)) && active(cand) && has(cand, "docImport", dept)) clerks.add(J.s(cand, "id"));
                }
                notifyUsers(u, clerks, "doc", "Văn bản đi chờ cấp số phát hành: " + J.s(d, "title"), "document", id);
            }
            case "issue-simulated" -> {
                J.check(reviewer || has(u, "docImport", dept), 403, "FORBIDDEN", "Không có quyền cấp số, phát hành."); J.check(demo && status.startsWith("Đã ký"), 409, "WORKFLOW_CONFLICT", "Văn bản cần được ký duyệt trước khi cấp số.");
                JsonObject book = null; for (JsonElement raw : J.a(J.o(J.o(state, "orgSettings"), tenant(u)), "books")) if (J.s(raw.getAsJsonObject(), "id").equals("di")) book = raw.getAsJsonObject();
                J.check(book != null, 409, "CONFIGURATION", "Chưa có sổ văn bản đi.");
                d.addProperty("no", TheThuc.haiSo(J.n(book, "next")) + "/" + TheThuc.kyHieu(J.s(d, "type").isBlank() ? "Công văn" : J.s(d, "type"), J.s(d, "dept"))); d.addProperty("date", businessNow().toLocalDate().toString()); book.addProperty("next", J.n(book, "next") + 1); d.addProperty("status", "Đã ban hành"); d.addProperty("simulated", true); d.addProperty("issuedAt", now());
                if (historyText.isBlank()) historyText = "Cấp số và phát hành";
                notifyUsers(u, List.of(J.s(d, "author"), approverId), "doc", "Đã ban hành văn bản đi: " + J.s(d, "no"), "document", id);
            }
            default -> throw new ApiError(400, "UNKNOWN_TRANSITION", "Chuyển bước văn bản không được hỗ trợ.");
        }
        d.addProperty("updatedAt", now()); history(d, u, transition, historyText); return d;
    }
    private void fileContext(JsonObject u, String type, String id, boolean write) {
        if (type.equals("task")) {
            JsonObject t = task(u, id);
            if (write) {
                mutable(t);
                J.check(Set.of("draft", "todo", "doing").contains(J.s(t, "st")), 409, "WORKFLOW_CONFLICT", "Chỉ đính kèm tệp khi công việc đang thực hiện.");
                J.check(involved(u, t) || has(u, "edit", J.s(t, "dept")), 403, "FORBIDDEN", "Không được tải tệp vào công việc này.");
            }
        } else if (type.equals("document")) {
            JsonObject d = document(u, id);
            if (write) J.check(J.s(d, "dir").equals("out") ? J.s(d, "author").equals(J.s(u, "id")) && J.s(d, "status").equals("Dự thảo") : has(u, "docImport", docDept(d)), 403, "FORBIDDEN", "Không được tải tệp vào văn bản này.");
        } else if (type.equals("event")) {
            JsonObject e = event(u, id);
            if (write) J.check(!J.s(e, "status").equals("cancelled") && (J.s(e, "host").equals(J.s(u, "id")) || J.s(e, "createdBy").equals(J.s(u, "id"))), 403, "FORBIDDEN", "Chỉ người tổ chức hoặc chủ trì được tải tài liệu sự kiện.");
        } else if (type.equals("ticket")) {
            JsonObject ticket = tickets.open(u, id);
            if (write) J.check(J.s(ticket, "by").equals(J.s(u, "id")) && J.a(ticket, "files").isEmpty() && !J.s(ticket, "status").equals("closed"), 403, "FORBIDDEN", "Chỉ người gửi được đính kèm một ảnh.");
        } else throw new ApiError(400, "VALIDATION", "Ngữ cảnh tệp phải là task, document, event hoặc ticket.");
    }
    // Kiểm tra tên và loại tệp trước khi lưu
    public void checkFile(byte[] bytes, String name) {
        validateName(name);
        try { mime(bytes, name); }
        catch (ApiError loi) { throw new ApiError(400, "UNSUPPORTED_FILE", "Tệp " + name + " không đúng định dạng. Hãy dùng Word, Excel, PowerPoint, PDF, ảnh hoặc .txt."); }
    }
    // Kiểm tra ảnh trước khi gửi phiếu
    public void checkImage(byte[] bytes, String name) {
        validateName(name);
        J.check(mime(bytes, name).startsWith("image/"), 400, "UNSUPPORTED_FILE", "Chỉ đính kèm được ảnh PNG, JPG, GIF hoặc WEBP.");
    }
    private String mime(byte[] bytes, String name) {
        String extension = name.contains(".") ? name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT) : "";
        String start = new String(Arrays.copyOf(bytes, Math.min(bytes.length, 12)), StandardCharsets.ISO_8859_1);
        if (extension.equals("pdf") && start.startsWith("%PDF-")) return "application/pdf";
        if (extension.equals("png") && bytes.length >= 8 && HexFormat.of().formatHex(Arrays.copyOf(bytes, 8)).equals("89504e470d0a1a0a")) return "image/png";
        if (Set.of("jpg", "jpeg").contains(extension) && bytes.length >= 3 && (bytes[0] & 255) == 255 && (bytes[1] & 255) == 216 && (bytes[2] & 255) == 255) return "image/jpeg";
        if (extension.equals("gif") && (start.startsWith("GIF89a") || start.startsWith("GIF87a"))) return "image/gif";
        if (extension.equals("webp") && start.startsWith("RIFF") && start.endsWith("WEBP")) return "image/webp";
        if (start.startsWith("PK\u0003\u0004")) return switch (extension) { case "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"; case "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"; case "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"; default -> throw new ApiError(400, "UNSUPPORTED_FILE", "Định dạng tệp không được hỗ trợ."); };
        if (bytes.length >= 8 && HexFormat.of().formatHex(Arrays.copyOf(bytes, 8)).equals("d0cf11e0a1b11ae1") && Set.of("doc", "xls", "ppt").contains(extension)) return extension.equals("doc") ? "application/msword" : extension.equals("xls") ? "application/vnd.ms-excel" : "application/vnd.ms-powerpoint";
        if (Set.of("txt", "csv").contains(extension)) {
            try { StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)); for (byte b : bytes) J.check(b == 9 || b == 10 || b == 13 || (b & 255) >= 32, 400, "UNSUPPORTED_FILE", "Tệp văn bản có dữ liệu nhị phân."); return extension.equals("txt") ? "text/plain; charset=utf-8" : "text/csv; charset=utf-8"; }
            catch (java.nio.charset.CharacterCodingException err) { throw new ApiError(400, "UNSUPPORTED_FILE", "Văn bản phải dùng UTF-8."); }
        }
        throw new ApiError(400, "UNSUPPORTED_FILE", "Định dạng hoặc nội dung tệp không hợp lệ.");
    }
    public synchronized JsonObject upload(JsonObject session, JsonObject input) throws Exception {
        return storeFile(session, input, false);
    }

    // Tải tệp rồi gắn luôn vào công việc hoặc văn bản
    public synchronized void attachFile(JsonObject session, JsonObject input) throws Exception {
        storeFile(session, input, true);
    }

    private JsonObject storeFile(JsonObject session, JsonObject input, boolean attach) throws Exception {
        ensureSession(session); J.allow(input, "contextType", "contextId", "name", "contentBase64", "classification", "expectedVersion"); JsonObject u = me(session);
        String type = J.required(input, "contextType"), contextId = J.required(input, "contextId"), name = J.required(input, "name");
        fileContext(u, type, contextId, true); validateName(name);
        J.check(!input.has("classification") || Set.of("public", "normal", "Thường", "Không mật").contains(J.s(input, "classification")), 400, "CLASSIFIED_DOCUMENT", "Không tải tài liệu mật lên đây.");
        if (input.has("expectedVersion")) J.check(J.n(input, "expectedVersion") == version(), 409, "VERSION_CONFLICT", "Dữ liệu đã thay đổi; hãy tải lại.");
        String encoded = J.s(input, "contentBase64"); J.check(!encoded.isBlank(), 400, "VALIDATION", "Cần nội dung tệp Base64."); J.check(encoded.length() <= 7_000_000, 413, "UPLOAD_TOO_LARGE", "Tệp vượt giới hạn 5 MiB.");
        byte[] bytes; try { bytes = Base64.getDecoder().decode(encoded); } catch (IllegalArgumentException err) { throw new ApiError(400, "VALIDATION", "Dữ liệu tệp không phải Base64 hợp lệ."); }
        J.check(bytes.length > 0 && bytes.length <= 5 * 1024 * 1024, bytes.length == 0 ? 400 : 413, "UPLOAD_TOO_LARGE", "Tệp phải có nội dung và không vượt 5 MiB.");
        String mime = mime(bytes, name), id = "f_" + UUID.randomUUID(); Path folder = directory.resolve("files"), file = folder.resolve(id + ".blob"), temporary = folder.resolve(id + ".tmp"); Files.createDirectories(folder);
        JsonObject backup = state.deepCopy();
        try {
            try (FileChannel channel = FileChannel.open(temporary, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)) { ByteBuffer buffer = ByteBuffer.wrap(bytes); while (buffer.hasRemaining()) channel.write(buffer); channel.force(true); }
            Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE);
            String kind = mime.equals("application/pdf") ? "pdf" : mime.startsWith("image/") ? "image" : mime.contains("sheet") || mime.contains("excel") ? "xls" : "doc";
            JsonObject record = J.obj("id", id, "name", name, "size", bytes.length + " B", "bytes", bytes.length, "kind", kind, "mime", mime, "contextType", type, "contextId", contextId, "tenantId", tenant(u), "by", J.s(u, "id"), "at", now());
            J.a(state, "fileRecords").add(record);
            if (attach) {
                J.check(Set.of("task", "document", "event", "ticket").contains(type), 400, "VALIDATION", "Chỉ đính kèm tệp vào công việc, văn bản, lịch hoặc yêu cầu hỗ trợ.");
                if (type.equals("ticket")) checkImage(bytes, name);
                JsonObject holder = switch (type) {
                    case "task" -> task(u, contextId);
                    case "document" -> document(u, contextId);
                    case "event" -> event(u, contextId);
                    default -> tickets.open(u, contextId);
                };
                J.a(holder, "files").add(publicFile(record));
                if (!type.equals("ticket")) history(holder, u, "file", "Đính kèm " + name);
            }
            state.addProperty("version", version() + 1); audit(u, "upload", id, tenant(u)); save();
            return J.obj("ok", true, "result", publicFile(record), "workspace", filtered(session), "version", version());
        } catch (Exception err) { state = backup; Files.deleteIfExists(temporary); Files.deleteIfExists(file); throw err; }
    }
    public record Download(JsonObject metadata, byte[] bytes) {}
    public synchronized Download download(JsonObject session, String id) throws IOException {
        ensureSession(session); JsonObject u = me(session), record = null;
        J.check(id.matches("f_[a-f0-9-]{36}"), 404, "NOT_FOUND", "Không tìm thấy tệp.");
        for (JsonElement raw : J.a(state, "fileRecords")) if (J.s(raw.getAsJsonObject(), "id").equals(id)) record = raw.getAsJsonObject();
        boolean ofTicket = record != null && J.s(record, "contextType").equals("ticket"); // quản trị được mở ảnh của phiếu mình xử lý
        J.check(record != null && (ofTicket || !tenant(u).isBlank() && tenant(u).equals(J.s(record, "tenantId"))), 404, "NOT_FOUND", "Không tìm thấy tệp trong phạm vi của bạn.");
        fileContext(u, J.s(record, "contextType"), J.s(record, "contextId"), false);
        Path file = directory.resolve("files").resolve(id + ".blob"); J.check(Files.isRegularFile(file), 404, "NOT_FOUND", "Tệp chưa có dữ liệu lưu trữ."); return new Download(publicFile(record), Files.readAllBytes(file));
    }
    @Override public synchronized void close() throws IOException { store.close(); }
}
