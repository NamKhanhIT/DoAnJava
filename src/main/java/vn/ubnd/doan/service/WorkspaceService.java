package vn.ubnd.doan.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import vn.ubnd.doan.dal.JsonFileStore;
import vn.ubnd.doan.dal.StateStore;

// Giữ dữ liệu, kiểm tra quyền, nhận lệnh rồi chuyển cho lớp phụ trách từng chức năng
public final class WorkspaceService implements AutoCloseable {
    final boolean demo;
    final Clock clock;
    final Path directory;
    private final StateStore store;
    private final boolean realBusinessClock;
    final boolean shared;
    private JsonObject state;
    private final Instant boot;
    // Quyền cấp trong một xã
    static final List<String> PERMS = List.of("view", "edit", "assign", "changeDue", "changeAssignee", "approve", "export",
        "regrant", "docImport",
        "orgSettings", "handover", "dataAccess");
    // Quyền chỉ cấp cho quản trị viên
    static final List<String> ADMIN_PERMS = List.of("qtDonVi", "qtTaiKhoan", "qtHoTro", "qtGopY", "qtCapQuyen", "qtNhatKy");
    static final String ROOT_ADMIN = "ad1";
    static final Set<String> INVITE_ACTIONS = Set.of("inviteUser", "inviteLeader", "inviteAdmin", "getInvitation",
        "reinviteUser");
    final Tickets tickets = new Tickets(this);
    final EmailCheck emailCheck = new EmailCheck(this);
    private final Digest digest = new Digest(this);
    private final AdminDesk adminDesk = new AdminDesk(this);
    final PhongBan phongBan = new PhongBan(this);
    final DuLieuBanDau duLieuBanDau = new DuLieuBanDau(this);
    final DangNhap dangNhap = new DangNhap(this);
    final ThongBao thongBao = new ThongBao(this);
    final CongViec congViec = new CongViec(this);
    final UyQuyen uyQuyen = new UyQuyen(this);
    final LoiMoi loiMoi = new LoiMoi(this);
    final NhacViec nhacViec = new NhacViec(this);
    final BanGiao banGiao = new BanGiao(this);
    final LichHop lichHop = new LichHop(this);
    final VanBan vanBan = new VanBan(this);
    final VanBanDen vanBanDen = new VanBanDen(this);
    final VanBanDi vanBanDi = new VanBanDi(this);
    final KetLuanHop ketLuanHop = new KetLuanHop(this);
    final XemDuLieuXa xemDuLieuXa = new XemDuLieuXa(this);
    final CaiDat caiDat = new CaiDat(this);
    final TepTin tepTin = new TepTin(this);
    private WebPush push = new WebPush(this);
    MailSender mail = new MailSender("", "", "", "");

    WorkspaceService(Path directory, Path seedPath, boolean demo, Clock clock) throws Exception {
        this(new JsonFileStore(directory), () -> Files.readString(seedPath, StandardCharsets.UTF_8), demo, clock, false,
            Map.of());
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
                DuLieuBanDau.shiftSampleDates(seed, days);
                duLieuBanDau.initialize(seed);
                if (realBusinessClock) {
                    state.addProperty("profile", shared ? "shared" : "local");
                }
            } else {
                state = J.GSON.fromJson(snapshot, JsonObject.class);
            }
            J.check(state != null && state.has("workspace") && state.has("version"),
                500, "STORE_INVALID", "Kho dữ liệu không hợp lệ.");
            if (realBusinessClock) {
                J.check(J.s(state, "profile").equals(shared ? "shared" : "local"), 500,
                    "STORE_PROFILE", "Hãy dùng thư mục dữ liệu riêng cho chế độ đang chạy.");
            }
            boolean migrated = snapshot == null;
            if (shared && duLieuBanDau.synchronizeAccounts(teamPasswords)) {
                migrated = true;
            }
            for (String key : List.of("invitations", "reminderCursors", "alertCursors", "emailChecks", "otpEmails", "digestSent"))
                if (!state.has(key)) {
                state.add(key, new JsonObject());
                migrated = true;
            }
            if (!workspace().has("tickets")) {
                workspace().add("tickets", new JsonArray());
                migrated = true;
            }
            if (duLieuBanDau.addNewPermissions()) migrated = true;
            for (JsonElement org : J.o(state, "orgSettings").asMap().values())
                if (DuLieuBanDau.addOrgSwitches(org.getAsJsonObject())) migrated = true;
            if (DuLieuBanDau.addOrgSwitches(J.o(workspace(), "org"))) migrated = true;
            for (JsonElement raw : list("events")) {
                JsonObject event = raw.getAsJsonObject();
                if (!event.has("files")) {
                    event.add("files", new JsonArray());
                    migrated = true;
                }
                if (!event.has("readBy")) {
                    event.add("readBy", new JsonArray());
                    migrated = true;
                }
                if (!event.has("requireRead")) {
                    event.addProperty("requireRead", false);
                    migrated = true;
                }
            }
            if (DuLieuBanDau.addReminderSwitches(J.o(workspace(), "prefs"))) migrated = true;
            for (JsonElement prefs : J.o(state, "userPrefs").asMap().values())
                if (DuLieuBanDau.addReminderSwitches(prefs.getAsJsonObject())) migrated = true;
            if (migrated) save();
            push.start();
        } catch (Exception err) {
            try {
                store.close();
            } catch (Exception closeErr) {
                err.addSuppressed(closeErr);
            }
            throw err;
        }
    }

    // Dọn phiên, mã và lệnh cũ để dữ liệu không phình to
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

    // Ghi toàn bộ dữ liệu xuống tệp hoặc PostgreSQL
    void save() throws IOException {
        pruneState();
        store.save(J.GSON.toJson(state));
        push.afterSave();
    }

    JsonObject state() { return state; }
    void restore(JsonObject backup) { state = backup; }
    JsonObject workspace() { return J.o(state, "workspace"); }
    JsonArray list(String name) { return J.a(workspace(), name); }

    // Tìm một bản ghi theo mã, không có thì trả null
    JsonObject find(String name, String id) {
        for (JsonElement raw : list(name)) if (J.s(raw.getAsJsonObject(), "id").equals(id)) return raw.getAsJsonObject();
        return null;
    }

    JsonObject user(String id) { return find("users", id); }
    long version() { return J.n(state, "version"); }
    long epoch() { return clock.instant().getEpochSecond(); }
    LocalDateTime businessNow() {
        return demo && !realBusinessClock
            ? LocalDateTime.parse("2026-10-29T08:30").plusSeconds(Duration.between(boot, clock.instant()).getSeconds())
            : LocalDateTime.ofInstant(clock.instant(), ZoneId.of("Asia/Ho_Chi_Minh"));
    }

    public LocalDateTime currentBusinessTime() { return businessNow(); }
    public boolean isShared() { return shared; }
    String now() { return businessNow().withNano(0).toString(); }
    JsonObject me(JsonObject session) { return user(J.s(session, "uid")); }
    String tenant(JsonObject user) { return J.s(user, "tenantId"); }
    boolean active(JsonObject u) { return u != null && J.s(u, "status").equals("active"); }
    boolean admin(JsonObject u) { return J.s(u, "role").equals("admin"); }
    boolean communePaused(JsonObject u) {
        if (u == null || admin(u) || tenant(u).isBlank()) return false;
        JsonObject c = find("communes", communeId(tenant(u)));
        return c != null && J.s(c, "status").equals("paused");
    }

    // Ghi nhật ký
    void audit(JsonObject u, String action, String object, String tenantId) {
        list("logs").add(J.obj("at", now(), "actor", J.s(u, "name"), "uid", J.s(u, "id"), "tenantId", tenantId,
            "area", admin(u) ? "Khu quản trị" : "Khu nghiệp vụ", "action", action, "object", object));
    }

    synchronized JsonObject authenticate(String cookie) {
        String token = "";
        if (cookie != null) for (String piece : cookie.split(";")) {
            String[] parts = piece.trim().split("=", 2);
            if (parts.length == 2 && parts[0].equals("ubnd_session")) token = parts[1];
        }
        return dangNhap.authenticateToken(token);
    }

    // Phiên phải còn hạn và tài khoản đang hoạt động
    JsonObject ensureSession(JsonObject session) {
        JsonObject stored = null;
        for (JsonElement raw : J.o(state, "sessions").asMap().values())
            if (J.s(raw.getAsJsonObject(), "id").equals(J.s(session, "id"))) {
            stored = raw.getAsJsonObject();
            break;
        }
        JsonObject user = stored == null ? null : me(stored);
        J.check(stored != null && !J.b(stored, "revoked") && J.n(stored, "expires") > epoch() && active(user)
            && !communePaused(user),
            401, "UNAUTHENTICATED", "Vui lòng đăng nhập lại.");
        return stored;
    }

    public synchronized JsonObject sessionResult(JsonObject session) {
        ensureSession(session);
        return J.ok(J.obj("user", me(session), "csrfToken", J.s(session, "csrf")));
    }

    // Dữ liệu cho mọi trang, đã lọc theo quyền
    public synchronized JsonObject workspaceResult(JsonObject session) {
        ensureSession(session);
        JsonObject w = filtered(session);
        return J.obj("ok", true, "result", w, "workspace", w, "version", version());
    }

    // Người đăng nhập có quyền này ở phòng này không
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

    // Dùng dịch vụ gửi thư đã cấu hình
    public void useMail(MailSender sender) { mail = sender; }
    MailSender mail() { return mail; }
    void usePush(WebPush sender) { push = sender; push.start(); }

    // Khóa công khai để trình duyệt đăng ký nhận thông báo đẩy
    public synchronized String pushKey() throws Exception { return push.publicKey(); }
    public synchronized void setPush(JsonObject session, String endpoint, boolean on) throws Exception {
        String uid = J.s(me(ensureSession(session)), "id");
        if (on) push.turnOn(uid, endpoint);
        else push.turnOff(endpoint);
    }

    public boolean mailReady() { return mail.ready(); }
    public JsonObject sendEmailCode(JsonObject session, String email, String password) throws Exception {
        return emailCheck.send(session, email, password);
    }

    public JsonObject confirmEmailCode(JsonObject session, String code) throws Exception {
        return emailCheck.confirm(session, code);
    }

    public void removeOtpEmail(JsonObject session, String password) throws Exception { emailCheck.remove(session, password); }
    public synchronized int processDigests() throws IOException { return digest.run(); }
    public synchronized JsonObject adminDesk(JsonObject session) {
        ensureSession(session);
        return adminDesk.read(me(session));
    }

    // Các phòng người đăng nhập được dùng một quyền
    public synchronized JsonArray permittedDepartments(JsonObject session, String permission, boolean includeOwnDept) {
        ensureSession(session);
        JsonObject u = me(session);
        JsonArray out = new JsonArray();
        if (admin(u)) return out;
        for (JsonElement raw : list("depts")) {
            JsonObject d = raw.getAsJsonObject();
            if (!tenant(u).equals(J.s(d, "tenantId")) || J.b(d, "closed")) continue;
            String id = J.s(d, "id");
            if (has(u, permission, id) || (includeOwnDept && id.equals(J.s(u, "dept")))) {
                out.add(d.deepCopy());
            }
        }
        return out;
    }

    // Những người có thể duyệt
    public synchronized JsonArray approverCandidates(JsonObject session) {
        ensureSession(session);
        JsonObject u = me(session);
        JsonArray out = new JsonArray();
        if (admin(u)) return out;
        String uid = J.s(u, "id");
        for (JsonElement raw : list("users")) {
            JsonObject candidate = raw.getAsJsonObject();
            if (!tenant(u).equals(tenant(candidate)) || !active(candidate) || admin(candidate)
                || J.s(candidate, "id").equals(uid))
                continue;
            if (has(candidate, "approve", null)) out.add(candidate.deepCopy());
        }
        return out;
    }

    // Quản trị viên xem dữ liệu xã đã cho phép
    public synchronized JsonObject readSupportData(JsonObject session, String id, String scope) throws IOException {
        ensureSession(session);
        JsonObject u = me(session);
        JsonObject backup = state.deepCopy();
        try {
            JsonElement res = xemDuLieuXa.supportAccess(u, id, scope);
            save();
            return res.getAsJsonObject();
        } catch (Exception err) {
            state = backup;
            if (err instanceof ApiError ae && ae.status == 403) {
                JsonObject sr = find("support", id);
                String targetTenant = sr == null ? "" : J.s(sr, "tenantId");
                if (sr != null && (admin(u) && J.s(sr, "requestedBy").equals(J.s(u, "id")) || tenant(u).equals(targetTenant))) {
                    J.a(sr, "log").add(J.obj("at", now(), "by", J.s(u, "id"), "scope", scope, "allowed", false,
                        "text", "Từ chối truy cập ngoài quyền hỗ trợ"));
                }
                audit(u, "supportAccess.denied", id, targetTenant);
                try {
                    save();
                } catch (IOException saveErr) {
                    state = backup;
                    err.addSuppressed(saveErr);
                }
            }
            throw err;
        }
    }

    // Chỉ giữ lại những gì người này được xem
    JsonObject filtered(JsonObject session) {
        JsonObject u = me(session), result = workspace().deepCopy();
        String t = tenant(u);
        for (String key : List.of("users", "depts", "docs", "tasks", "events", "grants", "notifs", "imports", "aiLog", "support",
            "logs", "leaders", "tickets")) {
            JsonArray visible = new JsonArray();
            for (JsonElement raw : list(key)) {
                JsonObject item = raw.getAsJsonObject();
                boolean permitted = !admin(u) && !t.isBlank() && J.s(item, "tenantId").equals(t);
                if (admin(u)) permitted = switch (key) {
                    case "support" -> has(u, "qtHoTro", null);
                    case "logs" -> J.s(item, "uid").equals(J.s(u, "id")) || has(u, "qtNhatKy", null)
                        && J.s(item, "area").equals("Khu quản trị");
                    case "notifs" -> J.s(item, "to").equals(J.s(u, "id"));
                    case "grants" -> ADMIN_PERMS.containsAll(J.strings(J.a(item, "perms")))
                        && (J.s(item, "to").equals(J.s(u, "id")) || has(u, "qtCapQuyen", null));
                    case "tickets" -> tickets.canSee(u, item);
                    default -> false;
                };
                else if (permitted) permitted = switch (key) {
                    case "tasks" -> congViec.canSeeTask(u, item);
                    case "docs" -> vanBan.canSeeDocument(u, item);
                    case "events" -> lichHop.canSeeEvent(u, item);
                    case "notifs" -> J.s(item, "to").equals(J.s(u, "id"));
                    case "grants" -> J.s(item, "to").equals(J.s(u, "id")) || J.s(item, "from").equals(J.s(u, "id"))
                        || has(u, "regrant", J.s(item, "dept"));
                    case "imports" -> J.s(item, "by").equals(J.s(u, "id"))
                        || has(u, "docImport", J.s(item, "dept").isBlank() ? vanBan.defaultDept(t) : J.s(item, "dept"));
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
                        copy.addProperty("canApprove", J.s(item, "st").equals("review") && congViec.approver(u, item));
                    }
                    if (key.equals("grants")) {
                        copy.addProperty("effective", live(item));
                        copy.addProperty("canRevoke", uyQuyen.canRevokeGrant(u, item));
                    }
                    if (key.equals("docs")) {
                        JsonArray tasks = new JsonArray(), events = new JsonArray();
                        for (String id : J.strings(J.a(item, "tasks"))) {
                            JsonObject task = find("tasks", id);
                            if (task != null && congViec.canSeeTask(u, task)) tasks.add(id);
                        }
                        for (String id : J.strings(J.a(item, "events"))) {
                            JsonObject event = find("events", id);
                            if (event != null && lichHop.canSeeEvent(u, event)) events.add(id);
                        }
                        copy.add("tasks", tasks);
                        copy.add("events", events);
                    }
                    if (key.equals("support")) copy.remove("expiresEpoch");
                    if (key.equals("events") && !J.s(item, "host").equals(J.s(u, "id"))
                        && !J.s(item, "createdBy").equals(J.s(u, "id"))) {
                        JsonObject own = new JsonObject();
                        String note = J.s(J.o(item, "respNote"), J.s(u, "id"));
                        if (!note.isBlank()) own.addProperty(J.s(u, "id"), note);
                        copy.add("respNote", own);
                    }
                    visible.add(copy);
                }
            }
            result.add(key, visible);
        }
        result.add("org", admin(u) ? new JsonObject() : J.o(J.o(state, "orgSettings"), t).deepCopy());
        JsonObject ownPreferences = J.o(J.o(state, "userPrefs"), J.s(u, "id")).size() > 0
            ? J.o(J.o(state, "userPrefs"), J.s(u, "id")).deepCopy() : J.o(workspace(), "prefs").deepCopy();
        if (!ownPreferences.has("taskReminders")) ownPreferences.add("taskReminders", new JsonObject());
        result.add("prefs", ownPreferences);
        JsonObject handovers = J.o(workspace(), "handovers");
        JsonObject h = handovers.has(t) ? J.o(handovers, t) : J.o(workspace(), "handover");
        result.add("handover", has(u, "handover", null) && t.equals(J.s(h, "tenantId")) ? h.deepCopy() : JsonNull.INSTANCE);
        JsonArray sessions = new JsonArray();
        for (JsonElement raw : J.o(state, "sessions").asMap().values()) {
            JsonObject s = raw.getAsJsonObject();
            if (J.s(s, "uid").equals(J.s(u, "id")) && !J.b(s, "revoked") && J.n(s, "expires") > epoch())
                sessions.add(J.obj("id", J.s(s, "id"), "dev", J.s(s, "device").isBlank() ? "Trình duyệt" : J.s(s, "device"),
                    "place", "Cục bộ", "last", Instant.ofEpochSecond(J.n(s, "created")).toString(),
                    "current", J.s(s, "id").equals(J.s(session, "id")), "icon", "monitor"));
        }
        result.add("sessions", sessions);
        result.addProperty("otpEmail", emailCheck.verified(J.s(u, "id")));
        result.addProperty("pendingEmail", emailCheck.pending(J.s(u, "id")));
        if (!admin(u)) {
            result.add("backups", new JsonArray());
            result.add("restoreTests", new JsonArray());
            JsonArray communes = new JsonArray();
            for (JsonElement raw : list("communes"))
                if (J.s(raw.getAsJsonObject(), "id").equals(t.equals("namdan") ? "nd" : t)) communes.add(raw.deepCopy());
            result.add("communes", communes);
        }
        return result;
    }

    // Mọi thao tác ghi đều đi qua đây: kiểm tra phiên bản, chạy lệnh, lưu, lỗi thì trả lại dữ liệu cũ
    public synchronized JsonObject command(JsonObject session, JsonObject input) throws Exception {
        ensureSession(session);
        // Khóa chung để hai yêu cầu không ghi đè nhau
        J.allow(input, "action", "args", "expectedVersion", "commandId", "clientId");
        String action = J.required(input, "action"), commandId = J.required(input, "commandId");
        J.check(commandId.length() <= 128 && commandId.matches("[A-Za-z0-9_-]+"), 400, "VALIDATION", "Mã yêu cầu không hợp lệ.");
        J.check(input.has("args") && input.get("args").isJsonArray(), 400, "VALIDATION", "args phải là danh sách.");
        JsonArray args = input.getAsJsonArray("args");
        J.check(args.size() <= 8 && input.has("expectedVersion") && input.get("expectedVersion").isJsonPrimitive()
            && input.get("expectedVersion").getAsString().matches("[0-9]{1,18}"),
            400, "VALIDATION", "Thiếu phiên bản dữ liệu hợp lệ.");
        JsonObject u = me(session);
        J.check(active(u), 401, "UNAUTHENTICATED", "Vui lòng đăng nhập lại.");
        String scopeKey = J.s(session, "id") + ":" + J.s(u, "id") + ":" + commandId;
        String hash = J.sha(canonical(J.obj("action", action, "args", args, "clientId", input.get("clientId"))));
        JsonObject prior = J.o(J.o(state, "commands"), scopeKey);
        if (prior.has("hash")) {
            J.check(J.constant(J.s(prior, "hash"), hash),
                409, "COMMAND_ID_CONFLICT", "Mã yêu cầu đã được dùng cho nội dung khác.");
            return J.obj("ok", true, "result", loiMoi.replayResult(session, action, prior.get("result")),
                "workspace", filtered(session), "version", J.n(prior, "version"), "currentVersion", version(), "replayed", true);
        }
        J.check(J.n(input, "expectedVersion") == version(),
            409, "VERSION_CONFLICT", "Dữ liệu đã thay đổi. Vui lòng tải lại rồi thử lại.");
        JsonObject backup = state.deepCopy();
        try {
            JsonElement result = dispatch(session, action, args, J.s(input, "clientId"));
            state.addProperty("version", version() + 1);
            JsonElement receipt = result.deepCopy();
            if (INVITE_ACTIONS.contains(action) && receipt.isJsonObject())
                J.o(receipt.getAsJsonObject(), "activation").remove("token");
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
                if (sr != null && (admin(u) && J.s(sr, "requestedBy").equals(J.s(u, "id")) || tenant(u).equals(targetTenant)))
                    J.a(sr, "log").add(J.obj("at", now(), "by", J.s(u, "id"), "scope", requested, "allowed", false,
                        "text", "Từ chối truy cập ngoài quyền hỗ trợ"));
                audit(u, "supportAccess.denied", id, targetTenant);
                state.addProperty("version", version() + 1);
                try {
                    save();
                } catch (IOException saveErr) {
                    state = backup;
                    err.addSuppressed(saveErr);
                }
            }
            if (err instanceof IllegalStateException || err instanceof UnsupportedOperationException
                || err instanceof ClassCastException)
                throw new ApiError(400, "VALIDATION", "Kiểu dữ liệu không hợp lệ.");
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
            if (!J.s(target, key).isBlank())
                return code.startsWith("HT-") || code.startsWith("GY-") ? code + ", " + J.s(target, key) : J.s(target, key);
        }
        return "";
    }

    private static String canonical(JsonElement value) {
        if (value == null || value.isJsonNull()) return "null";
        if (value.isJsonObject()) {
            JsonObject result = new JsonObject();
            new TreeSet<>(value.getAsJsonObject().keySet())
                .forEach(k -> result.add(k, J.GSON.fromJson(canonical(value.getAsJsonObject().get(k)), JsonElement.class)));
            return J.GSON.toJson(result);
        }
        if (value.isJsonArray()) {
            JsonArray result = new JsonArray();
            for (JsonElement item : value.getAsJsonArray()) result.add(J.GSON.fromJson(canonical(item), JsonElement.class));
            return J.GSON.toJson(result);
        }
        return J.GSON.toJson(value);
    }

    // Mỗi lệnh gọi một hàm. Muốn biết nút nào làm gì thì tìm tên lệnh ở đây
    private JsonElement dispatch(JsonObject session, String action, JsonArray args, String clientId) throws Exception {
        JsonObject u = me(session);
        return switch (action) {
            case "createTask" -> congViec.createTask(u, J.argObj(args, 0), clientId);
            case "updateTask" -> congViec.updateTask(u, J.argString(args, 0), J.argObj(args, 1), J.optionalString(args, 2));
            case "rejectTask" -> congViec.rejectTask(u, J.argString(args, 0), J.argString(args, 1));
            case "moveTask" -> congViec.moveTask(u, J.argString(args, 0), J.argString(args, 1));
            case "toggleCheck", "togglePart" -> congViec.toggleTask(u, action, J.argString(args, 0), J.argString(args, 1));
            case "submitResult", "approve", "returnTask" ->
                congViec.reviewTask(u, action, J.argString(args, 0), J.argObj(args, 1));
            case "seenReturn", "addComment", "addFile" -> congViec.taskAccessory(u, action, args);
            case "createEvent" -> lichHop.createEvent(u, J.argObj(args, 0), clientId);
            case "updateEvent" -> lichHop.updateEvent(u, J.argString(args, 0), J.argObj(args, 1), J.optionalString(args, 2));
            case "cancelEvent", "respond" ->
                lichHop.eventAction(u, action, J.argString(args, 0), J.argString(args, 1), J.optionalString(args, 2));
            case "markRead", "markAllRead", "markDocSeen" -> thongBao.markRead(u, action, args);
            case "createGrant" -> uyQuyen.createGrant(u, J.argObj(args, 0), clientId);
            case "revokeGrant" -> uyQuyen.revokeGrant(u, J.argString(args, 0), J.optionalString(args, 1));
            case "inviteUser" -> loiMoi.inviteUser(session, u, J.argObj(args, 0), clientId);
            case "inviteLeader" -> loiMoi.inviteLeader(session, u, J.argObj(args, 0), clientId);
            case "reinviteUser" -> loiMoi.reinviteUser(session, u, J.argString(args, 0));
            case "cancelInvitation" -> loiMoi.cancelInvitation(u, J.argString(args, 0));
            case "getInvitation" -> loiMoi.getInvitation(u, J.argString(args, 0));
            case "setTaskReminder" -> nhacViec.setTaskReminder(u, J.argString(args, 0), J.argObj(args, 1));
            case "eventRead" -> lichHop.eventRead(u, J.argString(args, 0));
            case "importEvents" -> lichHop.importEvents(u, J.arg(args, 0));
            case "reactivate" -> banGiao.reactivate(u, J.argString(args, 0));
            case "revokeSession" -> dangNhap.revokeSession(u, J.argString(args, 0));
            case "logoutOthers" -> dangNhap.logoutOthers(session, u);
            case "urgeTask" -> congViec.urgeTask(u, J.argString(args, 0), J.optionalString(args, 1));
            case "confirmHandover" -> banGiao.handover(u, J.argObj(args, 0));
            case "adminRequest" -> xemDuLieuXa.requestSupport(u, J.argObj(args, 0), clientId);
            case "communeDecide" -> xemDuLieuXa.decideSupport(u, args);
            case "supportAccess" -> xemDuLieuXa.supportAccess(u, J.argString(args, 0), J.argString(args, 1));
            case "revokeSupport" -> xemDuLieuXa.revokeSupport(u, J.argString(args, 0));
            case "saveProfile" -> caiDat.saveProfile(u, J.argString(args, 0), J.argObj(args, 1));
            case "setPref" -> caiDat.setPref(u, J.argString(args, 0), J.argString(args, 1), J.arg(args, 2));
            case "saveOrgSettings" -> caiDat.saveOrgSettings(u, J.argObj(args, 0));
            case "setOrgSwitch" -> caiDat.setOrgSwitch(u, J.argString(args, 0), J.arg(args, 1).getAsBoolean());
            case "createTicket" -> tickets.create(u, J.argObj(args, 0));
            case "replyTicket" -> tickets.reply(u, J.argString(args, 0), J.argObj(args, 1));
            case "assignTicket" -> tickets.assign(u, J.argString(args, 0), J.argString(args, 1));
            case "rateTicket" -> tickets.rate(u, J.argString(args, 0), J.arg(args, 1).getAsInt(), J.optionalString(args, 2));
            case "inviteAdmin" -> adminDesk.invite(session, u, J.argObj(args, 0));
            case "lockUser" -> adminDesk.lock(u, J.argString(args, 0));
            case "unlockUser" -> adminDesk.unlock(u, J.argString(args, 0));
            case "logoutUser" -> adminDesk.logout(u, J.argString(args, 0));
            case "saveDept" -> phongBan.save(u, J.argObj(args, 0));
            case "closeDept" -> phongBan.close(u, J.argString(args, 0));
            case "openDept" -> phongBan.reopen(u, J.argString(args, 0));
            case "createCommune", "updateCommune" -> caiDat.commune(u, action, args, clientId);
            case "addImportFile", "runImport", "retryImport", "approveImport" ->
                vanBanDen.importAction(u, action, args, clientId);
            case "registerIncoming" -> vanBanDen.registerIncoming(u, J.argObj(args, 0));
            case "saveConclusion" -> ketLuanHop.saveConclusion(u, J.argString(args, 0), J.argString(args, 1), J.argObj(args, 2));
            case "assignConclusion" ->
                ketLuanHop.assignConclusion(u, J.argString(args, 0), J.argString(args, 1), args.size() > 2 ? J.argObj(args, 2)
                : new JsonObject());
            case "routeDocument" -> vanBan.routeDocument(u, J.argString(args, 0), J.argObj(args, 1));
            case "closeDocument" -> vanBan.closeDocument(u, J.argString(args, 0), J.argObj(args, 1));
            case "saveOutgoing" -> vanBanDi.saveOutgoing(u, J.argObj(args, 0), clientId);
            case "transitionOutgoing" ->
                vanBanDi.transitionOutgoing(u, J.argString(args, 0), J.argString(args, 1), J.optionalString(args, 2));
            default -> throw new ApiError(400, "UNKNOWN_COMMAND", "Lệnh không được hỗ trợ.");
        };
    }

    // Tạo mã mới, không trùng mã đã có
    String newId(String prefix, String proposed) {
        String id = proposed.isBlank() ? prefix + "_" + UUID.randomUUID() : proposed;
        J.check(id.matches("[A-Za-z0-9][A-Za-z0-9_-]{0,95}"), 400, "VALIDATION", "Mã đối tượng không hợp lệ.");
        for (String key : List.of("tasks", "events", "docs", "users", "grants", "imports", "support", "communes", "tickets"))
            J.check(find(key, id) == null, 409, "ID_CONFLICT", "Mã đối tượng đã tồn tại.");
        return id;
    }

    // Lấy bản ghi thuộc đúng xã của người dùng
    JsonObject tenantObject(JsonObject u, String collection, String id) {
        JsonObject item = find(collection, id);
        J.check(!admin(u) && item != null && !tenant(u).isBlank() && tenant(u).equals(J.s(item, "tenantId")),
            404, "NOT_FOUND", "Không tìm thấy đối tượng trong phạm vi của bạn.");
        return item;
    }

    // Người được chọn phải cùng xã và đang hoạt động
    JsonObject participant(JsonObject u, String id) {
        JsonObject target = user(id);
        J.check(target != null && active(target) && !admin(target) && !tenant(u).isBlank() && tenant(u).equals(tenant(target)),
            403, "FORBIDDEN", "Người tham gia không thuộc phạm vi tài khoản hoạt động của đơn vị.");
        return target;
    }

    // Ủy quyền "*" là toàn xã, nếu không thì phải đúng phòng
    boolean scope(String parent, String child) { return parent.equals("*") || parent.equals(child); }

    // Ủy quyền còn hiệu lực, kể cả các ủy quyền cấp phía trên
    boolean live(JsonObject g, Set<String> visited) {
        if (g == null || !visited.add(J.s(g, "id")) || g.has("revoked") && !g.get("revoked").isJsonNull()
            || !active(user(J.s(g, "to"))))
            return false;
        if (!J.s(g, "start").isBlank() && J.date(J.s(g, "start"), false).isAfter(businessNow())) return false;
        if (!J.s(g, "end").isBlank() && J.date(J.s(g, "end"), true).isBefore(businessNow())) return false;
        // Quyền gốc do quản trị cấp cho lãnh đạo xã
        if (J.s(g, "from").equals("platform")) return Set.of("g0", "mh_g0").contains(J.s(g, "id")) || J.b(g, "platformRoot");
        JsonObject from = user(J.s(g, "from")), parent = find("grants", J.s(g, "parentId"));
        if (!active(from) || !tenant(from).equals(J.s(g, "tenantId")) || parent == null
            || !J.s(parent, "to").equals(J.s(g, "from")) || !scope(J.s(parent, "dept"), J.s(g, "dept"))
            || !J.b(parent, "regrant"))
            return false;
        for (JsonElement p : J.a(g, "perms")) if (!J.contains(J.a(parent, "perms"), p.getAsString())) return false;
        if (!J.s(parent, "end").isBlank()
            && (J.s(g, "end").isBlank() || J.date(J.s(g, "end"), true).isAfter(J.date(J.s(parent, "end"), true))))
            return false;
        return live(parent, visited);
    }

    boolean live(JsonObject g) { return live(g, new HashSet<>()); }

    // Người này có quyền không. dept là null thì phòng nào cũng được
    boolean has(JsonObject u, String permission, String dept) {
        if (!active(u) || admin(u) != ADMIN_PERMS.contains(permission)) return false;
        for (JsonElement raw : list("grants")) {
            JsonObject g = raw.getAsJsonObject();
            if (tenant(u).equals(J.s(g, "tenantId")) && J.s(g, "to").equals(J.s(u, "id"))
                && J.contains(J.a(g, "perms"), permission) && (dept == null || scope(J.s(g, "dept"), dept)) && live(g))
                return true;
        }
        return false;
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

    // Chủ tịch hoặc Phó Chủ tịch
    boolean leader(JsonObject u) { return !admin(u) && Set.of("ct", "pct").contains(J.s(u, "role")) && has(u, "regrant", null); }

    // Người này có được ủy quyền từ người giao không
    boolean delegates(JsonObject u, String assigner, String permission, String dept) {
        for (JsonElement raw : list("grants")) {
            JsonObject g = raw.getAsJsonObject();
            if (!J.s(g, "to").equals(J.s(u, "id")) || !J.contains(J.a(g, "perms"), permission) || !scope(J.s(g, "dept"), dept)
                || !live(g))
                continue;
            JsonObject cursor = g;
            Set<String> seen = new HashSet<>();
            while (cursor != null && seen.add(J.s(cursor, "id"))) {
                if (J.s(cursor, "from").equals(assigner)) return true;
                cursor = find("grants", J.s(cursor, "parentId"));
            }
        } return false;
    }

    // Thêm một dòng vào lịch sử của việc hoặc văn bản
    void history(JsonObject t, JsonObject u, String type, String text) {
        J.a(t, "history").add(J.obj("at", now(), "by", J.s(u, "id"), "type", type, "text", text));
    }

    // Mã xã ứng với mã dữ liệu
    static String communeId(String tenantId) { return tenantId.equals("namdan") ? "nd" : tenantId; }
    String tenantAlias(String commune) { return commune.equals("nd") || commune.equals("namdan") ? "namdan" : commune; }
    public record Download(JsonObject metadata, byte[] bytes) {}
    @Override public synchronized void close() throws IOException { store.close(); }

    // Các hàm dưới đây chỉ gọi sang lớp tương ứng, giữ khóa để hai người không ghi đè nhau

    public JsonObject login(JsonObject input) throws Exception {
        return dangNhap.login(input);
    }

    public JsonObject sendLoginCode(String challengeId, String email) throws Exception {
        return dangNhap.sendCode(challengeId, email);
    }

    public synchronized JsonObject verify(JsonObject input) throws Exception {
        return dangNhap.verify(input);
    }

    // Trạng thái của liên kết kích hoạt
    public synchronized boolean hasLiveChallenge(String id) {
        return dangNhap.hasLiveChallenge(id);
    }

    public synchronized JsonObject invitationStatus(String token) {
        return dangNhap.invitationStatus(token);
    }

    public JsonObject activate(JsonObject input) throws Exception {
        return dangNhap.activate(input);
    }

    public synchronized JsonObject authenticateToken(String token) {
        return dangNhap.authenticateToken(token);
    }

    public synchronized void logout(JsonObject session) throws IOException {
        dangNhap.logout(session);
    }

    public synchronized JsonObject taskActions(JsonObject session, String taskId) {
        return congViec.taskActions(session, taskId);
    }

    // Những quyền người đăng nhập được cấp lại cho người khác
    public synchronized Set<String> grantablePerms(JsonObject session) {
        return uyQuyen.grantablePerms(session);
    }

    // Được gọi mỗi 30 giây để gửi nhắc việc
    public synchronized int processReminders() throws IOException {
        return nhacViec.processReminders();
    }

    // Tự nhắc việc sắp đến hạn và quá hạn
    public synchronized int processAutomaticAlerts() throws IOException {
        return nhacViec.processAutomaticAlerts();
    }

    public synchronized boolean canHandoverTarget(JsonObject session, String targetUid) {
        return banGiao.canHandoverTarget(session, targetUid);
    }

    // Nút ở trang chi tiết lịch: tách và soạn kết luận, giao tất cả
    public synchronized JsonObject eventActions(JsonObject session, JsonObject event) {
        return lichHop.eventActions(session, event);
    }

    public synchronized JsonObject documentActions(JsonObject session, JsonObject doc) {
        return vanBan.documentActions(session, doc);
    }

    // Kiểm tra tên và loại tệp trước khi lưu
    public void checkFile(byte[] bytes, String name) {
        tepTin.checkFile(bytes, name);
    }

    // Kiểm tra ảnh trước khi gửi phiếu
    public void checkImage(byte[] bytes, String name) {
        tepTin.checkImage(bytes, name);
    }

    public synchronized JsonObject upload(JsonObject session, JsonObject input) throws Exception {
        return tepTin.upload(session, input);
    }

    // Tải tệp rồi gắn luôn vào công việc hoặc văn bản
    public synchronized void attachFile(JsonObject session, JsonObject input) throws Exception {
        tepTin.attachFile(session, input);
    }

    public synchronized Download download(JsonObject session, String id) throws IOException {
        return tepTin.download(session, id);
    }
}
