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

// Tài khoản trong khu quản trị
class AdminDeskTest {
    private static final Path SEED = Path.of("src/main/resources/demo/seed.json");
    @TempDir Path data;
    private final UxClockTest.MutableClock clock = new UxClockTest.MutableClock();
    private WorkspaceService s;

    @BeforeEach void open() throws Exception { s = new WorkspaceService(data, SEED, true, clock); }
    @AfterEach void close() throws Exception { s.close(); }

    @Test
    void lockingEndsSessionsAndOnlyAdminsUnlock() throws Exception {
        JsonObject root = login(s, "hanhchinhso@pmcv.com"), duc = login(s, "quyen.nh@namdan.example"), hoa = login(s, "khanh.nn@namdan.example");
        command(s, root, "lockUser", "u5");
        rejected(401, () -> s.workspaceResult(duc), "phiên cũ hết hiệu lực");
        rejected(401, () -> login(s, "quyen.nh@namdan.example"), "không đăng nhập lại được");
        rejected(403, () -> command(s, hoa, "reactivate", "u5"), "xã không tự mở tài khoản do quản trị khóa");
        command(s, root, "unlockUser", "u5");
        login(s, "quyen.nh@namdan.example");
    }

    @Test
    void rootAndSelfAreProtected() throws Exception {
        JsonObject root = login(s, "hanhchinhso@pmcv.com");
        rejected(403, () -> command(s, root, "lockUser", "ad1"), "không tự khóa");
        JsonObject hai = NewPermissionsTest.secondAdmin(s, root, "hai@dev.example");
        rejected(403, () -> command(s, hai, "lockUser", "u5"), "chưa có quyền tài khoản");
        assertTrue(J.a(s.adminDesk(hai), "accounts").isEmpty());
        command(s, root, "createGrant", J.obj("to", NewPermissionsTest.id(s, hai), "title", "Tài khoản", "perms", List.of("qtTaiKhoan"), "dept", "*", "start", "2026-10-29", "end", "2026-11-30", "regrant", false, "reason", "Phân công"));
        rejected(403, () -> command(s, hai, "lockUser", "ad1"), "không khóa quản trị viên gốc");
        command(s, hai, "logoutUser", "u5");
        assertFalse(J.a(s.adminDesk(hai), "accounts").isEmpty());
        rejected(403, () -> s.adminDesk(login(s, "khanh.nn@namdan.example")), "cán bộ xã không xem được");
    }

    @Test
    void numbersComeFromRealData() throws Exception {
        JsonObject nd = J.o(J.o(s.adminDesk(login(s, "hanhchinhso@pmcv.com")), "communes"), "nd");
        assertEquals(24, J.n(nd, "accounts"));
        assertTrue(J.n(nd, "leaders") >= 3);
        assertEquals("2026-10-29", J.s(nd, "last").substring(0, 10));
    }
}
