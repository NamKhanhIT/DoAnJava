package vn.ubnd.doan.service;

import static org.junit.jupiter.api.Assertions.*;
import static vn.ubnd.doan.service.UxClockTest.command;
import static vn.ubnd.doan.service.UxClockTest.login;
import static vn.ubnd.doan.service.UxClockTest.rejected;

import com.google.gson.*;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

// Quyền mới thay cho kiểm tra theo chức danh
class NewPermissionsTest {
    private static final Path SEED = Path.of("src/main/resources/demo/seed.json");
    @TempDir Path data;
    private final UxClockTest.MutableClock clock = new UxClockTest.MutableClock();
    private WorkspaceService s;

    @BeforeEach void open() throws Exception { s = new WorkspaceService(data, SEED, true, clock); }
    @AfterEach void close() throws Exception { s.close(); }

    private static JsonObject grant(String to, List<String> perms) {
        return J.obj("to", to, "title", "Giao thêm việc", "perms", perms, "dept", "*", "start", "2026-10-29", "end", "2026-11-30", "regrant", false, "reason", "Phân công");
    }

    // Thêm quản trị viên thứ hai và đăng nhập
    static JsonObject secondAdmin(WorkspaceService s, JsonObject root, String email) throws Exception {
        JsonObject invited = command(s, root, "inviteAdmin", J.obj("name", "Quản trị hai", "email", email)).getAsJsonObject();
        s.activate(J.obj("token", J.s(J.o(invited, "activation"), "token"), "password", "DemoNamDan!2026"));
        return login(s, email);
    }

    static String id(WorkspaceService s, JsonObject session) { return J.s(J.o(J.o(s.sessionResult(session), "result"), "user"), "id"); }

    @Test
    void leadersKeepWorkingAndOfficersNeedAGrant() throws Exception {
        JsonObject chuTich = login(s, "khanh.nn@namdan.example"), canBo = login(s, "quyen.nh@namdan.example");
        command(s, chuTich, "setOrgSwitch", "escalateLate", false);
        rejected(403, () -> command(s, canBo, "setOrgSwitch", "escalateLate", true), "chưa được cấp quyền");
        command(s, chuTich, "createGrant", grant("u5", List.of("view", "orgSettings")));
        command(s, canBo, "setOrgSwitch", "escalateLate", true);
        assertTrue(s.permissions(canBo).contains("orgSettings"));
        assertFalse(s.permissions(canBo).contains("handover"));
        rejected(400, () -> command(s, chuTich, "createGrant", grant("u5", List.of("qtDonVi"))), "xã không cấp quyền quản trị");
    }

    @Test
    void handoverFollowsTheDepartmentOfTheGrant() throws Exception {
        JsonObject pct = login(s, "mao.ns@namdan.example");
        assertTrue(s.canHandoverTarget(pct, "u5"));
        JsonObject workspace = J.o(s.workspaceResult(pct), "workspace");
        for (JsonElement raw : J.a(workspace, "users")) {
            JsonObject u = raw.getAsJsonObject();
            if (!J.s(u, "dept").equals("vhxh")) assertFalse(s.canHandoverTarget(pct, J.s(u, "id")), J.s(u, "id"));
        }
    }

    @Test
    void oldDataGetsTheNewPermissionsOnce() throws Exception {
        s.close();
        Path file = data.resolve("state.json");
        JsonObject old = J.GSON.fromJson(Files.readString(file), JsonObject.class);
        old.remove("permVersion");
        J.o(old, "workspace").remove("tickets");
        JsonArray kept = new JsonArray();
        for (JsonElement raw : J.a(J.o(old, "workspace"), "grants")) {
            JsonObject g = raw.getAsJsonObject();
            if (J.s(g, "to").equals("ad1")) continue;
            for (String p : List.of("orgSettings", "handover", "dataAccess")) J.a(g, "perms").remove(new JsonPrimitive(p));
            kept.add(g);
        }
        J.o(old, "workspace").add("grants", kept);
        Files.writeString(file, J.GSON.toJson(old));
        s = new WorkspaceService(data, SEED, true, clock);
        JsonObject pct = login(s, "mao.ns@namdan.example"), admin = login(s, "hanhchinhso@pmcv.com");
        assertTrue(s.permissions(pct).containsAll(List.of("orgSettings", "handover", "dataAccess")));
        assertEquals(Set.copyOf(WorkspaceService.ADMIN_PERMS), s.permissions(admin));
        command(s, pct, "setOrgSwitch", "remindDocs", false);
        assertTrue(s.canHandoverTarget(pct, "u5"));
    }

    @Test
    void adminRightsComeOnlyFromGrants() throws Exception {
        JsonObject root = login(s, "hanhchinhso@pmcv.com");
        JsonObject hai = secondAdmin(s, root, "hai@dev.example");
        rejected(403, () -> command(s, hai, "createCommune", J.obj("name", "Xã Thử", "province", "Nghệ An")), "chưa có quyền đơn vị");
        String grantId = J.s(command(s, root, "createGrant", grant(id(s, hai), List.of("qtDonVi"))).getAsJsonObject(), "id");
        command(s, hai, "createCommune", J.obj("name", "Xã Thử", "province", "Nghệ An"));
        assertEquals(Set.of("qtDonVi"), s.permissions(hai));
        assertTrue(s.grantablePerms(hai).isEmpty());
        rejected(403, () -> command(s, root, "createGrant", grant("u5", List.of("qtDonVi"))), "cán bộ xã không nhận quyền quản trị");
        rejected(400, () -> command(s, root, "createGrant", grant(id(s, hai), List.of("view"))), "quản trị không nhận quyền nghiệp vụ");
        assertTrue(J.a(J.o(s.workspaceResult(root), "workspace"), "tasks").isEmpty());
        command(s, root, "revokeGrant", grantId, "Hết việc");
        assertTrue(s.permissions(hai).isEmpty());
        rejected(403, () -> command(s, hai, "revokeGrant", "qt_g0", "Thử"), "không thu hồi được quyền gốc");
    }

    @Test
    void grantCannotGoBeyondWhatTheGiverHas() throws Exception {
        JsonObject root = login(s, "hanhchinhso@pmcv.com");
        JsonObject hai = secondAdmin(s, root, "hai@dev.example"), ba = secondAdmin(s, root, "ba@dev.example");
        command(s, root, "createGrant", grant(id(s, hai), List.of("qtCapQuyen", "qtGopY")));
        command(s, hai, "createGrant", grant(id(s, ba), List.of("qtGopY")));
        assertEquals(Set.of("qtGopY"), s.permissions(ba));
        rejected(403, () -> command(s, hai, "createGrant", grant(id(s, ba), List.of("qtDonVi"))), "không cấp quyền mình không có");
        JsonObject longer = grant(id(s, ba), List.of("qtGopY"));
        longer.addProperty("end", "2027-01-30");
        rejected(403, () -> command(s, hai, "createGrant", longer), "không cấp dài hơn hạn của mình");
    }
}
