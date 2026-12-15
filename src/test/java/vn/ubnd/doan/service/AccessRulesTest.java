package vn.ubnd.doan.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Ba quy tắc phân quyền trong phiếu giao việc US-4.2:
 * 1. Người được mời hoặc được ủy quyền không có quyền cao hơn người mời.
 * 2. Quản trị nền tảng không đọc dữ liệu nghiệp vụ của xã khi lãnh đạo xã chưa cho phép.
 * 3. Bàn giao phải chuyển đủ mọi việc đang mở của người nghỉ.
 *
 * Dữ liệu mẫu (seed.json): u1 Chủ tịch, u2 Phó Chủ tịch, u3 Trưởng phòng VH-XH,
 * u5 và u6 là chuyên viên VH-XH. u3 chỉ được cấp tiếp ba quyền: view, assign, changeDue.
 */
class AccessRulesTest {
    private static final Path SEED = Path.of("src/main/resources/demo/seed.json");
    private static final String REPORT_SCOPE = "Báo cáo điều hành (chỉ xem)";

    @TempDir
    Path data;

    // ---------- Quy tắc 1: không cấp vượt quyền của mình ----------

    @Test
    void truongPhongKhongDuocCapQuyenMaMinhKhongDuocCapTiep() throws Exception {
        try (WorkspaceService service = new WorkspaceService(data, SEED, true, new UxClockTest.MutableClock())) {
            JsonObject truongPhong = UxClockTest.login(service, "huy.lq@namdan.example");

            // "approve" không nằm trong danh sách u3 được cấp tiếp, nên bị từ chối.
            ApiError tooWide = assertThrows(ApiError.class, () -> UxClockTest.command(service, truongPhong, "createGrant",
                grant("u5", List.of("view", "approve"), "2026-12-31")));
            assertEquals(403, tooWide.status());

            // Hạn ủy quyền dài hơn hạn của chính u3 (31/12/2026) cũng bị từ chối.
            ApiError tooLong = assertThrows(ApiError.class, () -> UxClockTest.command(service, truongPhong, "createGrant",
                grant("u5", List.of("view"), "2027-06-30")));
            assertEquals(403, tooLong.status());

            // Cấp đúng trong phạm vi của mình thì được.
            JsonObject ok = UxClockTest.command(service, truongPhong, "createGrant",
                grant("u5", List.of("view", "assign"), "2026-12-31")).getAsJsonObject();
            assertEquals("u5", J.s(ok, "to"));
        }
    }

    @Test
    void nguoiDuocMoiKhongCoQuyenNghiepVuVaChuyenVienKhongDuocMoi() throws Exception {
        try (WorkspaceService service = new WorkspaceService(data, SEED, true, new UxClockTest.MutableClock())) {
            JsonObject chuyenVien = UxClockTest.login(service, "duc.hm@namdan.example");
            ApiError forbidden = assertThrows(ApiError.class, () -> UxClockTest.command(service, chuyenVien, "inviteUser",
                J.obj("name", "Người lạ", "email", "nguoi.la@namdan.example", "dept", "vhxh")));
            assertEquals(403, forbidden.status());

            JsonObject phoChuTich = UxClockTest.login(service, "lan.ttm@namdan.example");
            JsonObject invited = UxClockTest.command(service, phoChuTich, "inviteUser",
                J.obj("name", "Cán bộ mới", "email", "can.bo.moi@namdan.example", "dept", "vhxh")).getAsJsonObject();
            String newId = J.s(invited, "id");

            // Tài khoản mới chỉ là chuyên viên chờ kích hoạt, không được cấp sẵn quyền nào.
            assertEquals("cv", J.s(invited, "role"));
            assertEquals("invited", J.s(invited, "status"));
            for (JsonObject grant : rows(service, phoChuTich, "grants")) {
                assertFalse(J.s(grant, "to").equals(newId), "Người được mời không được có ủy quyền sẵn");
            }
        }
    }

    // ---------- Quy tắc 2: quản trị nền tảng chỉ xem khi xã cho phép ----------

    @Test
    void quanTriChiXemBaoCaoKhiLanhDaoXaChoPhepVaTrongThoiHan() throws Exception {
        UxClockTest.MutableClock clock = new UxClockTest.MutableClock();
        try (WorkspaceService service = new WorkspaceService(data, SEED, true, clock)) {
            JsonObject admin = UxClockTest.login(service, "bao.tq@dev.example");

            // Trước khi có yêu cầu: không thấy văn bản, công việc hay cán bộ của xã.
            assertTrue(rows(service, admin, "tasks").isEmpty());
            assertTrue(rows(service, admin, "docs").isEmpty());
            assertTrue(rows(service, admin, "users").isEmpty());

            JsonObject request = UxClockTest.command(service, admin, "adminRequest", J.obj("commune", "nd",
                "reason", "Kiểm tra số liệu báo cáo", "scopeReq", List.of(REPORT_SCOPE), "durReq", "2 giờ")).getAsJsonObject();
            String requestId = J.s(request, "id");

            // Gửi yêu cầu rồi nhưng lãnh đạo chưa duyệt: vẫn bị chặn.
            ApiError pending = assertThrows(ApiError.class,
                () -> UxClockTest.command(service, admin, "supportAccess", requestId, REPORT_SCOPE));
            assertEquals(403, pending.status());

            // Chủ tịch xã cho phép 1 giờ: quản trị xem được báo cáo, chỉ đọc.
            JsonObject chuTich = UxClockTest.login(service, "hoa.nv@namdan.example");
            UxClockTest.command(service, chuTich, "communeDecide", requestId, "grant", List.of(REPORT_SCOPE), 1);
            JsonObject report = UxClockTest.command(service, admin, "supportAccess", requestId, REPORT_SCOPE).getAsJsonObject();
            assertTrue(J.b(report, "readOnly"));

            // Dù được hỗ trợ, danh sách công việc của xã vẫn không lộ ra.
            assertTrue(rows(service, admin, "tasks").isEmpty());

            // Hết 1 giờ thì quyền xem tự hết.
            clock.advance(3601);
            ApiError expired = assertThrows(ApiError.class,
                () -> UxClockTest.command(service, admin, "supportAccess", requestId, REPORT_SCOPE));
            assertEquals(403, expired.status());
        }
    }

    // ---------- Quy tắc 3: bàn giao phải đủ việc đang mở ----------

    @Test
    void banGiaoPhaiChuyenDuMoiViecDangMo() throws Exception {
        try (WorkspaceService service = new WorkspaceService(data, SEED, true, new UxClockTest.MutableClock())) {
            JsonObject chuTich = UxClockTest.login(service, "hoa.nv@namdan.example");
            List<String> openTasks = openTasksOf(service, chuTich, "u5");
            assertTrue(openTasks.size() >= 2, "Dữ liệu mẫu cần ít nhất hai việc đang mở của u5");

            // Bỏ sót một việc thì không cho bàn giao.
            JsonObject missingOne = new JsonObject();
            for (String taskId : openTasks.subList(1, openTasks.size())) missingOne.addProperty(taskId, "u6");
            ApiError incomplete = assertThrows(ApiError.class, () -> UxClockTest.command(service, chuTich, "confirmHandover",
                J.obj("uid", "u5", "choices", missingOne, "reason", "Nghỉ phép dài ngày")));
            assertEquals(400, incomplete.status());

            // Chọn đủ người nhận cho mọi việc: bàn giao xong, u5 bị tạm ngưng.
            JsonObject all = new JsonObject();
            for (String taskId : openTasks) all.addProperty(taskId, "u6");
            UxClockTest.command(service, chuTich, "confirmHandover", J.obj("uid", "u5", "choices", all, "reason", "Nghỉ phép dài ngày"));

            assertTrue(openTasksOf(service, chuTich, "u5").isEmpty(), "Không còn việc đang mở nào của u5");
            JsonObject u5 = rows(service, chuTich, "users").stream().filter(u -> J.s(u, "id").equals("u5")).findFirst().orElseThrow();
            assertEquals("suspended", J.s(u5, "status"));
        }
    }

    // ---------- Tạo tài khoản lãnh đạo xã (khu quản trị) ----------

    @Test
    void quanTriTaoTaiKhoanLanhDaoChoXaChuaTamDung() throws Exception {
        try (WorkspaceService service = new WorkspaceService(data, SEED, true, new UxClockTest.MutableClock())) {
            JsonObject admin = UxClockTest.login(service, "bao.tq@dev.example");
            JsonObject chuTich = UxClockTest.login(service, "hoa.nv@namdan.example");

            // Chỉ quản trị nền tảng được tạo; xã đang tạm dừng (tn2) thì bị từ chối.
            ApiError notAdmin = assertThrows(ApiError.class, () -> UxClockTest.command(service, chuTich, "inviteLeader",
                J.obj("commune", "tn1", "name", "A", "email", "a@tn1.example", "role", "ct")));
            assertEquals(403, notAdmin.status());
            ApiError paused = assertThrows(ApiError.class, () -> UxClockTest.command(service, admin, "inviteLeader",
                J.obj("commune", "tn2", "name", "B", "email", "b@tn2.example", "role", "ct")));
            assertEquals(409, paused.status());

            JsonObject created = UxClockTest.command(service, admin, "inviteLeader",
                J.obj("commune", "tn1", "name", "Lê Văn Mới", "email", "moi@tn1.example", "role", "ct")).getAsJsonObject();
            assertEquals("ct", J.s(created, "role"));
            assertEquals("tn1", J.s(created, "tenantId"));

            // Lãnh đạo mới kích hoạt, đăng nhập: có quyền ủy quyền trong xã mình, không thấy việc của xã Nam Đàn.
            String token = J.s(J.o(created, "activation"), "token");
            String matKhau = "Kt-" + UUID.randomUUID(); // mật khẩu tạm, sinh lúc chạy test
            service.activate(J.obj("token", token, "password", matKhau));
            JsonObject c = J.o(service.login(J.obj("email", "moi@tn1.example", "password", matKhau)), "result");
            JsonObject v = service.verify(J.obj("challengeId", J.s(c, "challengeId"), "code", J.s(c, "demoOtp")));
            JsonObject leader = service.authenticate("ubnd_session=" + J.s(v, "cookie"));
            assertTrue(service.may(leader, "regrant", null));
            assertTrue(rows(service, leader, "tasks").isEmpty());
        }
    }

    // ---------- Hàm phụ ----------

    private static JsonObject grant(String to, List<String> perms, String end) {
        return J.obj("to", to, "title", "Ủy quyền thử", "perms", perms, "dept", "vhxh",
            "start", "2026-10-29", "end", end, "regrant", false, "reason", "Kiểm thử");
    }

    /** Danh sách bản ghi mà tài khoản này được thấy (đã lọc theo quyền). */
    private static List<JsonObject> rows(WorkspaceService service, JsonObject session, String key) {
        List<JsonObject> rows = new ArrayList<>();
        for (JsonElement raw : J.a(J.o(service.workspaceResult(session), "result"), key)) rows.add(raw.getAsJsonObject());
        return rows;
    }

    /** Việc chưa xong mà người này là người phụ trách hoặc người phối hợp. */
    private static List<String> openTasksOf(WorkspaceService service, JsonObject session, String uid) {
        List<String> ids = new ArrayList<>();
        for (JsonObject task : rows(service, session, "tasks")) {
            String status = J.s(task, "st");
            if (status.equals("done") || status.equals("draft")) continue;
            if (J.s(task, "owner").equals(uid) || J.contains(J.a(task, "collab"), uid)) ids.add(J.s(task, "id"));
        }
        return ids;
    }
}
