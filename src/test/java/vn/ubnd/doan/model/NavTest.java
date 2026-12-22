package vn.ubnd.doan.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import vn.ubnd.doan.service.J;
import vn.ubnd.doan.service.WorkspaceService;

// Menu chia nhóm: số đếm theo người đăng nhập, ẩn mục theo vai trò, mở nhóm đang xem
class NavTest {
    private static final Path SEED = Path.of("src/main/resources/demo/seed.json");
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-25T02:15:00Z"), ZoneOffset.UTC);
    private static final String PASSWORD = "DemoNamDan!2026";

    private static final Set<String> LEADER = Set.of("docImport", "handover", "orgSettings");

    @TempDir
    Path data;
    private WorkspaceService service;

    @BeforeEach
    void start() throws Exception {
        service = WorkspaceService.browserDemo(data, SEED, CLOCK, Map.of());
    }

    @AfterEach
    void stop() throws Exception {
        service.close();
    }

    private record View(JsonObject workspace, JsonObject account, LocalDateTime now) {}

    private View view(String email) throws Exception {
        // Chế độ chạy trên máy: mật khẩu mẫu rồi mã OTP hiện sẵn trong kết quả.
        JsonObject otp = J.o(service.login(J.obj("email", email, "password", PASSWORD)), "result");
        JsonObject login = service.verify(J.obj("challengeId", J.s(otp, "challengeId"), "code", J.s(otp, "demoOtp")));
        JsonObject session = service.authenticateToken(J.s(login, "cookie"));
        JsonObject workspace = J.o(service.workspaceResult(session), "workspace");
        JsonObject account = J.o(J.o(service.sessionResult(session), "result"), "user");
        return new View(workspace, account, service.currentBusinessTime());
    }

    private static Nav.Group group(Nav.Menu menu, String key) {
        return menu.groups().stream().filter(g -> g.key().equals(key)).findFirst().orElseThrow();
    }

    private static Nav.Item item(Nav.Group group, String key) {
        return group.items().stream().filter(i -> i.key().equals(key)).findFirst().orElseThrow();
    }

    @Test
    void navCountsForLeader() throws Exception {
        View v = view("mao.ns@namdan.example");
        Nav.Menu menu = Nav.build(v.workspace(), v.account(), "bang", LEADER, 2, 8, 3, v.now());
        List<JsonObject> tasks = Views.rows(J.a(v.workspace(), "tasks"));
        long assigned = tasks.stream().filter(t -> J.s(t, "assigner").equals("u2")
            && Set.of("todo", "doing", "review").contains(J.s(t, "st"))).count();
        long review = tasks.stream().filter(t -> TaskBoard.inScope(t, "review", "u2", v.now())).count();
        long unreadDocs = Views.rows(J.a(v.workspace(), "docs")).stream()
            .filter(d -> J.s(d, "dir").equals("in") && !J.contains(J.a(d, "seenBy"), "u2")).count();

        Nav.Group work = group(menu, "viec");
        assertEquals(assigned, item(work, "viec-giao").count());
        assertTrue(review > 0);
        assertEquals(review, item(work, "duyet").count());
        assertEquals(unreadDocs, item(group(menu, "vb"), "vb-den").count());
        item(group(menu, "dh"), "ban-giao");
        assertEquals(2, item(group(menu, "vb"), "vb-di").count());
        assertEquals(List.of("thong-bao", "cai-dat", "ho-tro", "huong-dan"), menu.foot().stream().map(Nav.Item::key).toList());
        assertEquals(3, menu.foot().getFirst().count());
    }

    @Test
    void navHidesItemsByRole() throws Exception {
        View officer = view("quyen.nh@namdan.example");
        Nav.Menu menu = Nav.build(officer.workspace(), officer.account(), "bang", Set.of(), 0, 0, 3, officer.now());
        assertFalse(group(menu, "vb").items().stream().anyMatch(i -> i.key().equals("vb-tiep")));
        // Không có quyền bàn giao thì không hiện trong menu
        assertFalse(group(menu, "dh").items().stream().anyMatch(i -> i.key().equals("ban-giao")));

        View admin = view("hanhchinhso@pmcv.com");
        Nav.Menu adminMenu = Nav.build(admin.workspace(), admin.account(), "qt-xa", Set.of(), 0, 0, 3, admin.now());
        assertEquals(List.of("qt"), adminMenu.groups().stream().map(Nav.Group::key).toList());
        assertTrue(adminMenu.foot().isEmpty());
        // Chưa được cấp quyền nào thì chỉ còn Tổng quan và nhật ký của mình
        assertEquals(List.of("qt-tong", "qt-nhatky"), group(adminMenu, "qt").items().stream().map(Nav.Item::key).toList());
        Nav.Menu support = Nav.build(admin.workspace(), admin.account(), "qt-hotro", Set.of("qtHoTro"), 0, 0, 3, admin.now());
        assertEquals(List.of("qt-tong", "qt-hotro", "qt-nhatky"), group(support, "qt").items().stream().map(Nav.Item::key).toList());
        // Cán bộ không có quyền Cài đặt đơn vị thì không thấy mục Cài đặt
        assertEquals(List.of("thong-bao", "ho-tro", "huong-dan"), menu.foot().stream().map(Nav.Item::key).toList());
    }

    @Test
    void navOpensCurrentGroup() throws Exception {
        View v = view("mao.ns@namdan.example");
        Nav.Menu menu = Nav.build(v.workspace(), v.account(), "vb-di", LEADER, 2, 8, 3, v.now());
        assertTrue(group(menu, "vb").open());
        Nav.Group work = group(menu, "viec");
        assertFalse(work.open());
        // Nhóm đang đóng hiện tổng số của các mục.
        assertEquals(work.items().stream().mapToLong(Nav.Item::count).sum(), work.count());
        assertTrue(work.count() > 0);
        assertEquals("/", item(group(menu, "tq"), "bang").href());
        assertEquals(8, item(group(menu, "tq"), "can-xu-ly").count());
    }

    @Test
    void leadersAndDelegatedStaffHaveIndependentMenuRights() {
        for (String role : List.of("ct", "pct")) {
            Nav.Menu menu = Nav.build(new JsonObject(), J.obj("role", role), "ban-giao",
                Set.of("handover"), 0, 0, 3, LocalDateTime.of(2026, 1, 1, 8, 0));
            assertTrue(group(menu, "dh").open());
            assertEquals("/ban-giao", item(group(menu, "dh"), "ban-giao").href());
            assertFalse(group(menu, "vb").items().stream().anyMatch(i -> i.key().equals("vb-tiep")));
        }
        Nav.Menu staff = Nav.build(new JsonObject(), J.obj("role", "cc"), "vb-tiep",
            Set.of("docImport"), 0, 0, 3, LocalDateTime.of(2026, 1, 1, 8, 0));
        assertTrue(group(staff, "vb").open());
        assertFalse(group(staff, "dh").items().stream().anyMatch(i -> i.key().equals("ban-giao")));
    }

    @Test
    void currentKeyFromPath() {
        for (String path : List.of("/lich-su", "/bao-cao-khac", "/van-ban-moi", "/cong-viec-khac")) {
            assertEquals("", Nav.current(path, null, null));
        }
        assertEquals("bang", Nav.current("", "", ""));
        assertEquals("viec-giao", Nav.current("/cong-viec", "assigned", ""));
        assertEquals("viec-toi", Nav.current("/cong-viec", "mine", ""));
        assertEquals("duyet", Nav.current("/cong-viec", "review", ""));
        assertEquals("viec-phong", Nav.current("/cong-viec", "", ""));
        assertEquals("viec-giao", Nav.current("/cong-viec/giao", "", ""));
        assertEquals("duyet", Nav.current("/cho-duyet", "", ""));
        assertEquals("vb-di", Nav.current("/van-ban", "", "out"));
        assertEquals("vb-den", Nav.current("/van-ban/chi-tiet", "", ""));
        assertEquals("vb-tiep", Nav.current("/van-ban/tiep-nhan", "", ""));
        assertEquals("vb-di", Nav.current("/van-ban/soan", "", ""));
        assertEquals("lich-toi", Nav.current("/lich/chi-tiet", "", ""));
        assertEquals("lich-chung", Nav.current("/lich", "chung", ""));
        assertEquals("can-xu-ly", Nav.current("/viec-can-xu-ly", "", ""));
        assertEquals("", Nav.current("/tro-ly", "", ""));
        assertEquals("qt-hotro", Nav.current("/quan-tri/ho-tro", "", ""));
        assertEquals("qt-xa", Nav.current("/quan-tri/xa", "", ""));
        assertEquals("ho-tro", Nav.current("/ho-tro/chi-tiet", "", ""));
        assertEquals("", Nav.current("/ho-so", "", ""));
    }
}
