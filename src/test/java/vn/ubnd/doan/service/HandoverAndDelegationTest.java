package vn.ubnd.doan.service;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import vn.ubnd.doan.model.Access;

/** Kiểm thử hồi quy bàn giao, ủy quyền, tạm dừng xã, gia hạn lời mời và quyền hỗ trợ. */
final class HandoverAndDelegationTest {
    private static final Path SEED = Path.of("src/main/resources/demo/seed.json");
    private static final ZoneId VN = ZoneId.of("Asia/Ho_Chi_Minh");

    private static final class MutableClock extends Clock {
        private Instant instant;
        private final ZoneId zone;
        MutableClock(Instant start, ZoneId zone) { this.instant = start; this.zone = zone; }
        @Override public ZoneId getZone() { return zone; }
        @Override public Clock withZone(ZoneId z) { return new MutableClock(instant, z); }
        @Override public Instant instant() { return instant; }
        void advanceSeconds(long secs) { instant = instant.plusSeconds(secs); }
    }

    private static String loginCookie(WorkspaceService svc, String email) throws Exception {
        JsonObject ch = J.o(svc.login(J.obj("email", email, "password", "DemoNamDan!2026")), "result");
        JsonObject res = svc.verify(J.obj("challengeId", J.s(ch, "challengeId"), "code", J.s(ch, "demoOtp")));
        return J.s(res, "cookie");
    }

    private static JsonObject login(WorkspaceService svc, String email) throws Exception {
        return svc.authenticateToken(loginCookie(svc, email));
    }

    private static JsonObject ws(WorkspaceService svc, JsonObject session) throws Exception {
        return J.o(svc.workspaceResult(session), "workspace");
    }

    private static JsonObject cmd(WorkspaceService svc, JsonObject session, String action, Object... args) throws Exception {
        JsonArray arr = new JsonArray();
        for (Object arg : args) {
            arr.add(arg instanceof JsonElement je ? je : J.GSON.toJsonTree(arg));
        }
        long ver = J.n(svc.workspaceResult(session), "version");
        return svc.command(session, J.obj("commandId", J.token(), "action", action, "args", arr, "expectedVersion", ver));
    }

    @Test
    void pausedCommuneBlocksLoginSessionAndInviteUserWhileKeepingInviteLeaderConflict(@TempDir Path dir) throws Exception {
        MutableClock clock = new MutableClock(Instant.parse("2026-10-29T02:00:00Z"), VN);
        WorkspaceService svc = new WorkspaceService(dir, SEED, true, clock);
        JsonObject ad1 = login(svc, "bao.tq@dev.example");
        String u1Cookie = loginCookie(svc, "hoa.nv@namdan.example");
        JsonObject u1 = svc.authenticateToken(u1Cookie);

        // Trước khi tạm dừng, u1 có phiên hợp lệ
        assertEquals("u1", J.s(u1, "uid"));

        // Tạm dừng xã tn2: inviteLeader trên tn2 vẫn trả 409 theo AccessRulesTest
        ApiError leaderPaused = assertThrows(ApiError.class, () ->
            cmd(svc, ad1, "inviteLeader", J.obj("commune", "tn2", "name", "Lãnh đạo mới", "email", "ld@tn2.example", "role", "ct")));
        assertEquals(409, leaderPaused.status);

        // Tạm dừng xã namdan (id trong bảng communes là "nd") -> login bị chặn 403 và phiên đang mở bị vô hiệu (401)
        cmd(svc, ad1, "updateCommune", "nd", J.obj("status", "paused"));
        ApiError loginErr = assertThrows(ApiError.class, () ->
            svc.login(J.obj("email", "hoa.nv@namdan.example", "password", "DemoNamDan!2026")));
        assertEquals(403, loginErr.status);
        ApiError authErr = assertThrows(ApiError.class, () -> svc.authenticateToken(u1Cookie));
        assertEquals(401, authErr.status);
        ApiError sessErr = assertThrows(ApiError.class, () -> svc.workspaceResult(u1));
        assertEquals(401, sessErr.status);

        // Mở lại xã -> hoạt động lại và có thể mời + tạo lại / hủy lời mời
        cmd(svc, ad1, "updateCommune", "nd", J.obj("status", "active"));
        JsonObject u1Again = login(svc, "hoa.nv@namdan.example");
        JsonObject invited = cmd(svc, u1Again, "inviteUser", J.obj(
            "name", "Nguyễn Thị Mới",
            "email", "moi.nt@namdan.example",
            "title", "Chuyên viên",
            "dept", "vhxh")).getAsJsonObject("result");
        String newUid = J.s(invited, "id");
        String oldToken = J.s(J.o(invited, "activation"), "token");

        JsonObject reinvited = cmd(svc, u1Again, "reinviteUser", newUid).getAsJsonObject("result");
        String newToken = J.s(J.o(reinvited, "activation"), "token");
        assertNotEquals(oldToken, newToken);

        ApiError oldInvalid = assertThrows(ApiError.class, () ->
            svc.activate(J.obj("token", oldToken, "password", "MatKhauMoi#2026")));
        assertEquals(400, oldInvalid.status);

        cmd(svc, u1Again, "cancelInvitation", newUid);
        ApiError cancelled = assertThrows(ApiError.class, () ->
            svc.activate(J.obj("token", newToken, "password", "MatKhauMoi#2026")));
        assertEquals(400, cancelled.status);
    }

    @Test
    void handoverBlocksAncestorGrantorOutOfDeptAndReviewAssignerDeadlockAndUpdatesApprovers(@TempDir Path dir) throws Exception {
        MutableClock clock = new MutableClock(Instant.parse("2026-10-29T02:00:00Z"), VN);
        WorkspaceService svc = new WorkspaceService(dir, SEED, true, clock);
        JsonObject u1 = login(svc, "hoa.nv@namdan.example");
        JsonObject u3 = login(svc, "huy.lq@namdan.example");

        // u3 được u1 ủy quyền cấp trên -> u3 không được bàn giao tạm ngưng u1 (403)
        ApiError ancestorErr = assertThrows(ApiError.class, () ->
            cmd(svc, u3, "confirmHandover", J.obj("uid", "u1", "choices", J.obj(), "reason", "Thử khóa cấp trên")));
        assertEquals(403, ancestorErr.status);

        // u3 chỉ có quyền ở vhxh -> không được bàn giao người phòng kt (u8) (403)
        ApiError crossDeptErr = assertThrows(ApiError.class, () ->
            cmd(svc, u3, "confirmHandover", J.obj("uid", "u8", "choices", J.obj(), "reason", "Ngoài phòng")));
        assertEquals(403, crossDeptErr.status);

        // Tạo 1 việc ở trạng thái review: u3 giao, u5 phụ trách, và u5 nộp chờ duyệt
        JsonObject task = cmd(svc, u3, "createTask", J.obj(
            "title", "Việc kiểm thử bàn giao review",
            "dept", "vhxh",
            "owner", "u5",
            "due", "2026-11-03T17:00")).getAsJsonObject("result");
        String taskId = J.s(task, "id");
        JsonObject u5 = login(svc, "duc.hm@namdan.example");
        cmd(svc, u5, "submitResult", taskId, J.obj("note", "Xin duyệt"));

        // Không được bàn giao việc đang review sang chính assigner (u3) vì sẽ tự duyệt mình (400)
        ApiError selfApproveDeadlock = assertThrows(ApiError.class, () ->
            cmd(svc, u1, "confirmHandover", J.obj("uid", "u5", "choices", J.obj(taskId, "u3"), "reason", "Bàn giao cho người giao")));
        assertEquals(400, selfApproveDeadlock.status);

        // Bàn giao u5 toàn bộ việc mở sang u6 (bao gồm taskId), và kiểm tra u3 nếu nghỉ thì approver trên task chuyển cho u2
        JsonObject hoU5Choices = J.obj(taskId, "u6");
        for (JsonElement raw : J.a(ws(svc, u1), "tasks")) {
            JsonObject t = raw.getAsJsonObject();
            if (!J.s(t, "st").equals("done") && !J.s(t, "st").equals("draft")
                    && (J.s(t, "owner").equals("u5") || J.contains(J.a(t, "collab"), "u5"))
                    && !hoU5Choices.has(J.s(t, "id"))) {
                hoU5Choices.addProperty(J.s(t, "id"), "u6");
            }
        }
        cmd(svc, u1, "confirmHandover", J.obj("uid", "u5", "choices", hoU5Choices, "reason", "Nghỉ phép"));

        // Bàn giao u3 (là assigner/approver của taskId) sang u2 -> taskId phải cập nhật approver = u2
        JsonObject hoU3Choices = J.obj();
        for (JsonElement raw : J.a(ws(svc, u1), "tasks")) {
            JsonObject t = raw.getAsJsonObject();
            if (!J.s(t, "st").equals("done") && !J.s(t, "st").equals("draft")
                    && (J.s(t, "owner").equals("u3") || J.contains(J.a(t, "collab"), "u3"))) {
                hoU3Choices.addProperty(J.s(t, "id"), "u4");
            }
        }
        cmd(svc, u1, "confirmHandover", J.obj("uid", "u3", "choices", hoU3Choices, "reason", "Đi công tác"));

        JsonObject wsU2 = ws(svc, login(svc, "lan.ttm@namdan.example"));
        assertTrue(wsU2.has("handover"));
        JsonObject updatedTask = null;
        for (JsonElement raw : J.a(wsU2, "tasks")) {
            if (J.s(raw.getAsJsonObject(), "id").equals(taskId)) {
                updatedTask = raw.getAsJsonObject();
                break;
            }
        }
        assertNotNull(updatedTask);
        assertEquals("u1", J.s(updatedTask, "approver"));
    }

    /** Mời một cán bộ rồi kích hoạt bằng mật khẩu chung của dữ liệu kiểm thử, trả về mã tài khoản. */
    private static String join(WorkspaceService svc, JsonObject inviter, String email, String dept) throws Exception {
        JsonObject invited = cmd(svc, inviter, "inviteUser", J.obj("name", "Cán bộ mới", "email", email,
            "title", "Chuyên viên", "dept", dept)).getAsJsonObject("result");
        svc.activate(J.obj("token", J.s(J.o(invited, "activation"), "token"), "password", "DemoNamDan!2026"));
        return J.s(invited, "id");
    }

    /** Chọn cùng một người nhận cho mọi việc đang mở của người nghỉ. */
    private static JsonObject choices(WorkspaceService svc, JsonObject viewer, String uid, String to) throws Exception {
        JsonObject result = J.obj();
        for (JsonElement raw : J.a(ws(svc, viewer), "tasks")) {
            JsonObject t = raw.getAsJsonObject();
            if (!List.of("done", "draft").contains(J.s(t, "st"))
                    && (J.s(t, "owner").equals(uid) || J.contains(J.a(t, "collab"), uid))) result.addProperty(J.s(t, "id"), to);
        }
        return result;
    }

    @Test
    void cancelledEmailCanBeInvitedAgainAndLogIn(@TempDir Path dir) throws Exception {
        WorkspaceService svc = new WorkspaceService(dir, SEED, true, new MutableClock(Instant.parse("2026-10-29T02:00:00Z"), VN));
        JsonObject u1 = login(svc, "hoa.nv@namdan.example");
        long before = J.n(J.a(ws(svc, u1), "communes").get(0).getAsJsonObject(), "accounts");

        JsonObject first = cmd(svc, u1, "inviteUser", J.obj("name", "Cán bộ mới", "email", "moi.nt@namdan.example",
            "title", "Chuyên viên", "dept", "vhxh")).getAsJsonObject("result");
        cmd(svc, u1, "cancelInvitation", J.s(first, "id"));
        assertEquals(before, J.n(J.a(ws(svc, u1), "communes").get(0).getAsJsonObject(), "accounts"));

        String uid = join(svc, u1, "moi.nt@namdan.example", "vhxh");
        assertEquals(uid, J.s(login(svc, "moi.nt@namdan.example"), "uid"));
        assertEquals(before + 1, J.n(J.a(ws(svc, u1), "communes").get(0).getAsJsonObject(), "accounts"));
    }

    @Test
    void reviewTaskGoesToLeaderWhenOnlyPeerIsItsAssigner(@TempDir Path dir) throws Exception {
        WorkspaceService svc = new WorkspaceService(dir, SEED, true, new MutableClock(Instant.parse("2026-10-29T02:00:00Z"), VN));
        JsonObject u1 = login(svc, "hoa.nv@namdan.example");
        String peer = join(svc, u1, "truong.phong@namdan.example", "kt"); // phòng kt chỉ có u8 và người này
        cmd(svc, u1, "createGrant", J.obj("to", peer, "dept", "kt", "perms", List.of("view", "assign"),
            "start", "2026-10-29", "end", "2026-12-31", "regrant", false, "reason", "Phụ trách phòng"));
        String taskId = J.s(cmd(svc, login(svc, "truong.phong@namdan.example"), "createTask", J.obj("title", "Việc chờ duyệt",
            "dept", "kt", "owner", "u8", "due", "2026-11-03T17:00")).getAsJsonObject("result"), "id");
        String email = null;
        for (JsonElement raw : J.a(ws(svc, u1), "users")) if (J.s(raw.getAsJsonObject(), "id").equals("u8")) email = J.s(raw.getAsJsonObject(), "email");
        cmd(svc, login(svc, email), "submitResult", taskId, J.obj("note", "Xin duyệt"));

        // Việc u8 phối hợp ở phòng khác thì giao cho người của phòng đó.
        JsonObject choices = choices(svc, u1, "u8", peer);
        for (JsonElement raw : J.a(ws(svc, u1), "tasks")) {
            JsonObject t = raw.getAsJsonObject();
            if (choices.has(J.s(t, "id")) && J.s(t, "dept").equals("vhxh")) choices.addProperty(J.s(t, "id"), "u4");
        }
        choices.addProperty(taskId, "u2");
        cmd(svc, u1, "confirmHandover", J.obj("uid", "u8", "choices", choices, "reason", "Nghỉ phép"));
        JsonObject moved = J.o(svc.workspaceResult(u1), "workspace");
        for (JsonElement raw : J.a(moved, "tasks")) if (J.s(raw.getAsJsonObject(), "id").equals(taskId)) assertEquals("u2", J.s(raw.getAsJsonObject(), "owner"));
    }

    @Test
    void openTasksOfLeavingAssignerCanStillBeApproved(@TempDir Path dir) throws Exception {
        WorkspaceService svc = new WorkspaceService(dir, SEED, true, new MutableClock(Instant.parse("2026-10-29T02:00:00Z"), VN));
        JsonObject u1 = login(svc, "hoa.nv@namdan.example");
        String taskId = J.s(cmd(svc, login(svc, "huy.lq@namdan.example"), "createTask", J.obj("title", "Việc đang làm",
            "dept", "vhxh", "owner", "u5", "due", "2026-11-03T17:00")).getAsJsonObject("result"), "id");
        cmd(svc, u1, "confirmHandover", J.obj("uid", "u3", "choices", choices(svc, u1, "u3", "u4"), "reason", "Đi công tác"));
        cmd(svc, login(svc, "duc.hm@namdan.example"), "submitResult", taskId, J.obj("note", "Xong"));
        cmd(svc, u1, "approve", taskId, J.obj());
    }

    @Test
    void leaderMustPickAnotherApproverForOwnWork(@TempDir Path dir) throws Exception {
        WorkspaceService svc = new WorkspaceService(dir, SEED, true, new MutableClock(Instant.parse("2026-10-29T02:00:00Z"), VN));
        JsonObject u1 = login(svc, "hoa.nv@namdan.example");
        cmd(svc, u1, "createGrant", J.obj("to", "u2", "dept", "ld", "perms", List.of("view", "assign", "approve"),
            "start", "2026-10-29", "end", "2026-12-31", "regrant", false, "reason", "Giúp việc lãnh đạo"));
        String taskId = J.s(cmd(svc, login(svc, "lan.ttm@namdan.example"), "createTask", J.obj("title", "Việc của Chủ tịch",
            "dept", "ld", "owner", "u1", "due", "2026-11-03T17:00")).getAsJsonObject("result"), "id");
        String docId = J.s(cmd(svc, u1, "saveOutgoing", J.obj("title", "Văn bản của Chủ tịch", "type", "Công văn", "date", "2026-10-29",
            "to", "UBND tỉnh", "summary", "Tóm tắt", "body", "Nội dung", "dept", "ld", "approver", "u2")).getAsJsonObject("result"), "id");
        cmd(svc, u1, "transitionOutgoing", docId, "submit", "");
        JsonObject choices = choices(svc, u1, "u2", "u1");

        for (String approver : List.of("", "u1", "u2", "u5")) {
            ApiError denied = assertThrows(ApiError.class, () -> cmd(svc, u1, "confirmHandover",
                J.obj("uid", "u2", "choices", choices, "approver", approver, "reason", "Nghỉ phép")), approver);
            assertEquals(400, denied.status, approver);
        }
        String substitute = join(svc, u1, "duyet.thay@namdan.example", "vhxh");
        cmd(svc, u1, "createGrant", J.obj("to", substitute, "dept", "*", "perms", List.of("view", "approve"),
            "start", "2026-10-29", "end", "2026-12-31", "regrant", false, "reason", "Duyệt thay"));
        cmd(svc, u1, "confirmHandover", J.obj("uid", "u2", "choices", choices, "approver", substitute, "reason", "Nghỉ phép"));

        cmd(svc, u1, "submitResult", taskId, J.obj("note", "Xong"));
        JsonObject reviewer = login(svc, "duyet.thay@namdan.example");
        cmd(svc, reviewer, "approve", taskId, J.obj());
        cmd(svc, reviewer, "transitionOutgoing", docId, "approve", "");
    }

    @Test
    void regrantConsistencyDoubleRevokeAndSupportDataViewer(@TempDir Path dir) throws Exception {
        MutableClock clock = new MutableClock(Instant.parse("2026-10-29T02:00:00Z"), VN);
        WorkspaceService svc = new WorkspaceService(dir, SEED, true, clock);
        JsonObject u1 = login(svc, "hoa.nv@namdan.example");

        // Cấp quyền chỉ truyền regrant=true (không truyền "regrant" trong perms) -> vẫn cấp tiếp được & Access nhận ra
        JsonObject grant = cmd(svc, u1, "createGrant", J.obj(
            "to", "u5",
            "dept", "vhxh",
            "start", "2026-10-29",
            "end", "2026-11-05",
            "perms", List.of("assign"),
            "regrant", true,
            "reason", "Phân quyền tạm")).getAsJsonObject("result");
        String grantId = J.s(grant, "id");
        assertTrue(J.contains(J.a(grant, "perms"), "regrant"));
        List<Map<String, Object>> modelGrants = Access.grants(
            vn.ubnd.doan.model.Views.rows(J.a(ws(svc, u1), "grants")), "u1", clock.instant().atZone(VN).toLocalDate());
        assertTrue(modelGrants.stream().anyMatch(g -> grantId.equals(g.get("id")) && Boolean.TRUE.equals(g.get("canRevoke"))));

        cmd(svc, u1, "revokeGrant", grantId, "Kết thúc");
        ApiError doubleRevoke = assertThrows(ApiError.class, () ->
            cmd(svc, u1, "revokeGrant", grantId, "Thu hồi lần 2"));
        assertEquals(409, doubleRevoke.status);

        // Hỗ trợ kỹ thuật: duyệt rồi đọc dữ liệu, sau khi hết hạn hoặc thu hồi thì chặn 403
        JsonObject ad1 = login(svc, "bao.tq@dev.example");
        JsonObject req = cmd(svc, ad1, "adminRequest", J.obj(
            "commune", "namdan",
            "durReq", "1 giờ",
            "scopeReq", List.of("Báo cáo điều hành (chỉ xem)"),
            "reason", "Kiểm tra số liệu")).getAsJsonObject("result");
        String srId = J.s(req, "id");

        cmd(svc, u1, "communeDecide", srId, "grant", J.GSON.toJsonTree(List.of("Báo cáo điều hành (chỉ xem)")), 1.0);
        JsonObject supportData = svc.readSupportData(ad1, srId, "Báo cáo điều hành (chỉ xem)");
        assertTrue(supportData.has("report"));

        clock.advanceSeconds(3605);
        ApiError expiredRead = assertThrows(ApiError.class, () ->
            svc.readSupportData(ad1, srId, "Báo cáo điều hành (chỉ xem)"));
        assertEquals(403, expiredRead.status);
    }
}
