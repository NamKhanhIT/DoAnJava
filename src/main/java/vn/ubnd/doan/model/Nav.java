package vn.ubnd.doan.model;

import com.google.gson.JsonObject;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import vn.ubnd.doan.service.J;

// Menu trái chia nhóm
public final class Nav {
    private static final Set<String> OPEN = Set.of("todo", "doing", "review");

    public record Item(String key, String label, String href, String icon, long count, boolean hot) {}

    // Một nhóm thả xuống; open khi đang xem một mục trong nhóm
    public record Group(String key, String label, String icon, List<Item> items, boolean open) {
        // Số việc cần xử lý ngay, hiện cạnh tên nhóm khi nhóm đang đóng
        public long hotCount() { return items.stream().filter(Item::hot).mapToLong(Item::count).sum(); }
    }

    public record Menu(List<Group> groups, List<Item> foot) {}

    private Nav() {}

    // Menu theo quyền của người đăng nhập
    public static Menu build(JsonObject workspace, JsonObject account, String current, Set<String> quyen,
            long docsOut, long todo, LocalDateTime now) {
        String uid = J.s(account, "id");
        if (J.s(account, "role").equals("admin")) {
            List<Item> admin = new ArrayList<>();
            admin.add(item("qt-tong", "Tổng quan", "/quan-tri", "i-home", 0, false));
            if (quyen.contains("qtDonVi")) admin.add(item("qt-xa", "Đơn vị", "/quan-tri/xa", "i-folder", 0, false));
            if (quyen.contains("qtTaiKhoan")) admin.add(item("qt-taikhoan", "Tài khoản", "/quan-tri/tai-khoan", "i-users", 0, false));
            if (quyen.contains("qtHoTro")) admin.add(item("qt-hotro", "Hỗ trợ", "/quan-tri/ho-tro", "i-chat", newTickets(workspace, "support"), true));
            if (quyen.contains("qtGopY")) admin.add(item("qt-gopy", "Góp ý", "/quan-tri/gop-y", "i-mail", newTickets(workspace, "feedback"), true));
            if (quyen.contains("qtCapQuyen")) admin.add(item("qt-capquyen", "Cấp quyền", "/quan-tri/cap-quyen", "i-key", 0, false));
            admin.add(item("qt-nhatky", "Nhật ký", "/quan-tri/nhat-ky", "i-list", 0, false));
            return new Menu(List.of(group("qt", "Quản trị", "i-shield", current, admin)), List.of());
        }
        List<JsonObject> tasks = Views.rows(J.a(workspace, "tasks"));
        List<JsonObject> docs = Views.rows(J.a(workspace, "docs"));
        long assigned = tasks.stream().filter(t -> J.s(t, "assigner").equals(uid) && OPEN.contains(J.s(t, "st"))).count();
        long review = tasks.stream().filter(t -> TaskBoard.inScope(t, "review", uid, now)).count();
        List<JsonObject> mine = tasks.stream().filter(t -> J.s(t, "owner").equals(uid) && OPEN.contains(J.s(t, "st"))).toList();
        boolean mineLate = mine.stream().anyMatch(t -> TaskBoard.dueState(t, now).equals("late"));
        long docsIn = docs.stream().filter(d -> J.s(d, "dir").equals("in") && !J.contains(J.a(d, "seenBy"), uid)).count();

        List<Item> docItems = new ArrayList<>();
        docItems.add(item("vb-den", "Văn bản đến", "/van-ban?huong=in", "i-inbox", docsIn, false));
        if (quyen.contains("docImport")) docItems.add(item("vb-tiep", "Tiếp nhận văn bản", "/van-ban/tiep-nhan", "i-upload", 0, false));
        docItems.add(item("vb-di", "Văn bản đi", "/van-ban?huong=out", "i-send", docsOut, docsOut > 0));

        List<Item> manage = new ArrayList<>(List.of(
            item("bao-cao", "Thống kê, báo cáo", "/bao-cao", "i-chart", 0, false),
            item("can-bo", "Danh bạ và lịch cán bộ", "/can-bo", "i-users", 0, false),
            item("uy-quyen", "Ủy quyền", "/uy-quyen", "i-key", 0, false)));
        if (quyen.contains("handover")) manage.add(item("ban-giao", "Bàn giao", "/ban-giao", "i-return", 0, false));

        List<Group> groups = List.of(
            group("tq", "Tổng quan", "i-home", current, List.of(
                item("bang", "Bảng tổng quan", "/", "i-home", 0, false),
                item("can-xu-ly", "Việc cần xử lý", "/viec-can-xu-ly", "i-list", todo, true))),
            group("viec", "Công việc", "i-tasks", current, List.of(
                item("viec-giao", "Việc tôi giao", "/cong-viec?pham-vi=assigned", "i-tasks", assigned, false),
                item("duyet", "Chờ tôi duyệt", "/cho-duyet", "i-check", review, review > 0),
                item("viec-toi", "Việc của tôi", "/cong-viec?pham-vi=mine", "i-user", mine.size(), mineLate),
                item("viec-phong", "Việc của phòng ban", "/cong-viec?pham-vi=all", "i-users", 0, false))),
            group("vb", "Kho văn bản", "i-inbox", current, docItems),
            group("lich", "Lịch công tác", "i-cal", current, List.of(
                item("lich-toi", "Lịch của tôi", "/lich", "i-cal", 0, false),
                item("lich-chung", "Lịch chung", "/lich?pham-vi=chung", "i-cal", 0, false))),
            group("dh", "Điều hành", "i-chart", current, manage));
        // Phiếu đang chờ mình trả lời và yêu cầu xem dữ liệu chờ quyết định
        long waiting = Views.rows(J.a(workspace, "tickets")).stream()
            .filter(t -> J.s(t, "by").equals(uid) && Set.of("waiting", "solved").contains(J.s(t, "status"))).count()
            + Views.rows(J.a(workspace, "support")).stream().filter(r -> J.s(r, "status").equals("pending")).count();
        List<Item> foot = new ArrayList<>();
        if (quyen.contains("orgSettings")) foot.add(item("cai-dat", "Cài đặt", "/cai-dat", "i-gear", 0, false));
        foot.add(item("ho-tro", "Hỗ trợ", "/ho-tro", "i-chat", waiting, true));
        foot.add(item("huong-dan", "Hướng dẫn", "/huong-dan", "i-help", 0, false));
        return new Menu(groups, foot);
    }

    // Mục menu đang xem, suy ra từ đường dẫn và tham số pham-vi, huong
    public static String current(String path, String scope, String direction) {
        String p = path == null ? "" : path;
        String s = scope == null ? "" : scope;
        if (p.isEmpty() || p.equals("/")) return "bang";
        if (p.equals("/cong-viec/giao")) return "viec-giao";
        if (p.equals("/cong-viec") || p.startsWith("/cong-viec/")) {
            return switch (s) {
                case "assigned" -> "viec-giao";
                case "mine" -> "viec-toi";
                case "review" -> "duyet";
                default -> "viec-phong";
            };
        }
        if (p.equals("/van-ban/tiep-nhan")) return "vb-tiep";
        if (p.equals("/van-ban/soan")) return "vb-di";
        if (p.equals("/van-ban") || p.startsWith("/van-ban/")) return "out".equals(direction) ? "vb-di" : "vb-den";
        if (p.equals("/lich") || p.startsWith("/lich/")) return "chung".equals(s) ? "lich-chung" : "lich-toi";
        if (p.equals("/bao-cao") || p.startsWith("/bao-cao/")) return "bao-cao";
        return switch (p) {
            case "/viec-can-xu-ly" -> "can-xu-ly";
            case "/cho-duyet" -> "duyet";
            case "/can-bo" -> "can-bo";
            case "/ban-giao" -> "ban-giao";
            case "/uy-quyen" -> "uy-quyen";
            case "/cai-dat" -> "cai-dat";
            case "/huong-dan" -> "huong-dan";
            case "/ho-tro", "/ho-tro/chi-tiet", "/gop-y" -> "ho-tro";
            case "/quan-tri" -> "qt-tong";
            case "/quan-tri/xa" -> "qt-xa";
            case "/quan-tri/tai-khoan" -> "qt-taikhoan";
            case "/quan-tri/gop-y" -> "qt-gopy";
            case "/quan-tri/cap-quyen" -> "qt-capquyen";
            case "/quan-tri/ho-tro" -> "qt-hotro";
            case "/quan-tri/nhat-ky" -> "qt-nhatky";
            default -> "";
        };
    }

    private static long newTickets(JsonObject workspace, String kind) {
        return Views.rows(J.a(workspace, "tickets")).stream()
            .filter(t -> J.s(t, "kind").equals(kind) && J.s(t, "status").equals("new")).count();
    }

    private static Item item(String key, String label, String href, String icon, long count, boolean hot) {
        return new Item(key, label, href, icon, count, hot);
    }

    private static Group group(String key, String label, String icon, String current, List<Item> items) {
        return new Group(key, label, icon, items, items.stream().anyMatch(i -> i.key().equals(current)));
    }
}
