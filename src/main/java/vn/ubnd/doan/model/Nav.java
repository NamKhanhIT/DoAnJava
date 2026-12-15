package vn.ubnd.doan.model;

import com.google.gson.JsonObject;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import vn.ubnd.doan.service.J;

/**
 * Menu trái chia nhóm của khung B+F (design-template/pages/bf-nav.html).
 * Số trên từng mục đếm theo người đang đăng nhập, trên dữ liệu đã lọc quyền.
 * Mục chưa có trang thì chưa có ở đây; mỗi đợt sau thêm mục của mình.
 */
public final class Nav {
    private static final Set<String> OPEN = Set.of("todo", "doing", "review");

    public record Item(String key, String label, String href, String icon, long count, boolean hot) {}

    /** Một nhóm thả xuống, hoặc một mục đơn khi {@code items} rỗng và {@code href} có giá trị. */
    public record Group(String key, String label, String icon, String href, List<Item> items, boolean open, long count, boolean hot) {
        public boolean single() { return items.isEmpty(); }
        public boolean here() { return open && !items.isEmpty(); }
    }

    public record Menu(List<Group> groups, List<Item> foot) {}

    private Nav() {}

    /** {@code canImport}: được tiếp nhận văn bản; {@code isLeader}: lãnh đạo xã, được vào Bàn giao. */
    public static Menu build(JsonObject workspace, JsonObject account, String current, boolean canImport, boolean isLeader,
            LocalDateTime now) {
        String uid = J.s(account, "id");
        if (J.s(account, "role").equals("admin")) {
            return new Menu(List.of(group("qt", "Quản trị nền tảng", "i-shield", current, List.of(
                item("qt-xa", "Các xã", "/quan-tri", "i-home", 0, false),
                item("qt-hotro", "Yêu cầu hỗ trợ", "/quan-tri/ho-tro", "i-chat", 0, false),
                item("qt-nhatky", "Nhật ký", "/quan-tri/nhat-ky", "i-list", 0, false)))), List.of());
        }
        List<JsonObject> tasks = Views.rows(J.a(workspace, "tasks"));
        List<JsonObject> docs = Views.rows(J.a(workspace, "docs"));
        long assigned = tasks.stream().filter(t -> J.s(t, "assigner").equals(uid) && OPEN.contains(J.s(t, "st"))).count();
        long review = tasks.stream().filter(t -> TaskBoard.inScope(t, "review", uid, now)).count();
        List<JsonObject> mine = tasks.stream().filter(t -> J.s(t, "owner").equals(uid) && OPEN.contains(J.s(t, "st"))).toList();
        boolean mineLate = mine.stream().anyMatch(t -> TaskBoard.dueState(t, now).equals("late"));
        long docsIn = docs.stream().filter(d -> J.s(d, "dir").equals("in") && !J.contains(J.a(d, "seenBy"), uid)).count();
        long docsOut = docs.stream().filter(d -> J.s(d, "dir").equals("out") && J.s(d, "status").equals("Chờ trình duyệt")
            && J.s(d, "approver").equals(uid)).count();
        long unread = Views.rows(J.a(workspace, "notifs")).stream().filter(n -> !J.b(n, "read")).count();

        List<Item> docItems = new ArrayList<>();
        docItems.add(item("vb-den", "Văn bản đến", "/van-ban?huong=in", "i-inbox", docsIn, false));
        if (canImport) docItems.add(item("vb-tiep", "Tiếp nhận văn bản", "/van-ban/tiep-nhan", "i-upload", 0, false));
        docItems.add(item("vb-di", "Văn bản đi", "/van-ban?huong=out", "i-send", docsOut, docsOut > 0));

        List<Item> manage = new ArrayList<>(List.of(
            item("bao-cao", "Báo cáo điều hành", "/bao-cao", "i-chart", 0, false),
            item("can-bo", "Danh bạ và lịch cán bộ", "/can-bo", "i-users", 0, false),
            item("uy-quyen", "Ủy quyền", "/uy-quyen", "i-key", 0, false)));
        if (isLeader) manage.add(item("ban-giao", "Bàn giao", "/ban-giao", "i-return", 0, false));

        List<Group> groups = List.of(
            single("bang", "Tổng quan", "i-home", "/"),
            group("ly", "Trợ lý", "i-chat", current, List.of(
                item("ai-ask", "Hỏi trợ lý", "/tro-ly", "i-chat", 0, false))),
            group("viec", "Công việc", "i-tasks", current, List.of(
                item("viec-giao", "Việc tôi giao", "/cong-viec?pham-vi=assigned", "i-tasks", assigned, false),
                item("duyet", "Chờ tôi duyệt", "/cho-duyet", "i-check", review, review > 0),
                item("viec-toi", "Việc của tôi", "/cong-viec?pham-vi=mine", "i-user", mine.size(), mineLate),
                item("viec-phong", "Việc của phòng ban", "/cong-viec?pham-vi=all", "i-users", 0, false))),
            group("vb", "Kho văn bản", "i-inbox", current, docItems),
            single("lich", "Lịch công tác", "i-cal", "/lich"),
            group("dh", "Điều hành", "i-chart", current, manage));
        List<Item> foot = List.of(
            item("thong-bao", "Thông báo", "/thong-bao", "i-bell", unread, false),
            item("cai-dat", "Cài đặt", "/cai-dat", "i-gear", 0, false),
            item("huong-dan", "Hướng dẫn", "/huong-dan", "i-help", 0, false));
        return new Menu(groups, foot);
    }

    /** Mục menu đang xem, suy ra từ đường dẫn và tham số {@code pham-vi}, {@code huong}; chuỗi rỗng khi không thuộc mục nào. */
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
        if (p.equals("/lich") || p.startsWith("/lich/")) return "lich";
        if (p.equals("/bao-cao") || p.startsWith("/bao-cao/")) return "bao-cao";
        return switch (p) {
            case "/cho-duyet" -> "duyet";
            case "/thong-bao" -> "thong-bao";
            case "/can-bo" -> "can-bo";
            case "/ban-giao" -> "ban-giao";
            case "/uy-quyen" -> "uy-quyen";
            case "/cai-dat" -> "cai-dat";
            case "/huong-dan" -> "huong-dan";
            case "/tro-ly" -> "ai-ask";
            case "/quan-tri", "/quan-tri/xa" -> "qt-xa";
            case "/quan-tri/ho-tro" -> "qt-hotro";
            case "/quan-tri/nhat-ky" -> "qt-nhatky";
            default -> "";
        };
    }

    private static Item item(String key, String label, String href, String icon, long count, boolean hot) {
        return new Item(key, label, href, icon, count, hot);
    }

    private static Group single(String key, String label, String icon, String href) {
        return new Group(key, label, icon, href, List.of(), false, 0, false);
    }

    private static Group group(String key, String label, String icon, String current, List<Item> items) {
        boolean open = items.stream().anyMatch(i -> i.key().equals(current));
        long count = items.stream().mapToLong(Item::count).sum();
        boolean hot = items.stream().anyMatch(Item::hot);
        return new Group(key, label, icon, null, items, open, count, hot);
    }
}
