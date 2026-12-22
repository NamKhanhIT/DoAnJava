package vn.ubnd.doan.controller;

import com.google.gson.JsonObject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import vn.ubnd.doan.model.Access;
import vn.ubnd.doan.model.People;
import vn.ubnd.doan.model.Views;
import vn.ubnd.doan.service.J;

// Các trang của khu quản trị, mỗi trang cần một quyền
@WebServlet({"/quan-tri", "/quan-tri/xa", "/quan-tri/tai-khoan", "/quan-tri/ho-tro", "/quan-tri/gop-y", "/quan-tri/cap-quyen",
    "/quan-tri/nhat-ky"})
public final class AdminServlet extends HttpServlet {
    private static final List<String> CITIES = List.of("Cần Thơ", "Đà Nẵng", "Hà Nội", "Hải Phòng", "Hồ Chí Minh", "Huế");
    private static final List<String> PROVINCES = List.of("An Giang", "Bắc Ninh", "Cà Mau", "Cao Bằng", "Đắk Lắk",
        "Điện Biên", "Đồng Nai", "Đồng Tháp", "Gia Lai", "Hà Tĩnh", "Hưng Yên", "Khánh Hòa", "Lai Châu", "Lạng Sơn",
        "Lào Cai", "Lâm Đồng", "Nghệ An", "Ninh Bình", "Phú Thọ", "Quảng Ngãi", "Quảng Ninh", "Quảng Trị", "Sơn La",
        "Tây Ninh", "Thái Nguyên", "Thanh Hóa", "Tuyên Quang", "Vĩnh Long");
    // Tên dễ đọc của các lệnh ghi trong nhật ký bằng mã
    private static final Map<String, String> ACTION_NAMES = Map.ofEntries(Map.entry("createCommune", "Thêm đơn vị"),
        Map.entry("updateCommune", "Đổi trạng thái đơn vị"), Map.entry("inviteLeader", "Tạo tài khoản lãnh đạo"),
        Map.entry("inviteAdmin", "Thêm quản trị viên"), Map.entry("reinviteUser", "Tạo lại liên kết kích hoạt"),
        Map.entry("lockUser", "Khóa tài khoản"), Map.entry("unlockUser", "Mở khóa tài khoản"), Map.entry("logoutUser",
            "Đăng xuất tài khoản"),
        Map.entry("adminRequest", "Xin xem dữ liệu"), Map.entry("replyTicket", "Trả lời phiếu"), Map.entry("assignTicket",
            "Chuyển người xử lý"),
        Map.entry("createGrant", "Cấp quyền"), Map.entry("revokeGrant", "Thu hồi quyền"), Map.entry("saveProfile", "Sửa hồ sơ"),
        Map.entry("revokeSession", "Đăng xuất một phiên"), Map.entry("logoutOthers", "Đăng xuất khỏi các nơi khác"));
    // Việc nhỏ không cần hiện trong nhật ký
    private static final Set<String> HIDDEN_ACTIONS = Set.of("markRead", "markAllRead", "setPref");

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        WorkspacePage.handle(request, response, ctx -> {
            J.check(ctx.admin(), 403, "FORBIDDEN", "Khu này chỉ dành cho quản trị viên.");
            switch (request.getServletPath()) {
                case "/quan-tri/xa" -> {
                    need(ctx, "qtDonVi");
                    if (Web.text(request, "id").isBlank()) showCommunes(request, response, ctx);
                    else showCommune(request, response, ctx);
                }
                case "/quan-tri/tai-khoan" -> {
                    need(ctx, "qtTaiKhoan");
                    showAccounts(request, response, ctx);
                }
                case "/quan-tri/ho-tro" -> {
                    need(ctx, "qtHoTro");
                    showTickets(request, response, ctx, "support");
                }
                case "/quan-tri/gop-y" -> {
                    need(ctx, "qtGopY");
                    showTickets(request, response, ctx, "feedback");
                }
                case "/quan-tri/cap-quyen" -> {
                    need(ctx, "qtCapQuyen");
                    showGrants(request, response, ctx);
                }
                case "/quan-tri/nhat-ky" -> showLogs(request, response, ctx);
                default -> showHome(request, response, ctx);
            }
        });
    }

    private static void need(WorkspacePage.Context ctx, String perm) {
        J.check(ctx.quyen().contains(perm), 403, "FORBIDDEN", "Bạn chưa được cấp quyền " + Access.label(perm) + ".");
    }

    // Việc cần làm, tình hình các xã và thao tác gần đây
    private static void showHome(HttpServletRequest request, HttpServletResponse response, WorkspacePage.Context ctx)
            throws IOException, ServletException {
        List<Map<String, Object>> open = new ArrayList<>();
        for (String kind : List.of("support", "feedback")) {
            // Phiếu mới hoặc đang do mình xử lý
            for (Map<String, Object> t : SupportServlet.tickets(ctx, kind)) {
                if (t.get("status").equals("new") || t.get("status").equals("doing") && t.get("handler").equals(ctx.uid()))
                    open.add(t);
            }
        }
        open.sort(Comparator.comparing((Map<String, Object> t) -> !Boolean.TRUE.equals(t.get("late")))
            .thenComparing(t -> List.of("high", "med", "low", "").indexOf(t.get("level")))
            .thenComparing(t -> String.valueOf(t.get("at"))));
        request.setAttribute("openCount", open.size());
        request.setAttribute("openTickets", open.stream().limit(6).toList());

        List<Map<String, Object>> communes = communes(ctx);
        request.setAttribute("communes", communes);
        request.setAttribute("noLeader",
            communes.stream().filter(c -> "preparing".equals(c.get("status")) && Integer.valueOf(0).equals(c.get("leaders")))
            .toList());
        String limit = ctx.time().toLocalDate().plusDays(7).toString();
        request.setAttribute("endingGrants",
            Access.grants(Views.rows(J.a(ctx.workspace(), "grants")), ctx.uid(), ctx.time().toLocalDate()).stream()
            .filter(g -> "active".equals(g.get("state")) && g.get("end") != null
                && String.valueOf(g.get("end")).compareTo(limit) <= 0).toList());
        request.setAttribute("adminNames", adminNames(ctx));
        request.setAttribute("logs", logs(ctx).stream().limit(8).toList());
        show(request, response, ctx, "admin-home", "Tổng quan");
    }

    // Các xã kèm số liệu đếm từ dữ liệu thật
    private static List<Map<String, Object>> communes(WorkspacePage.Context ctx) {
        if (!ctx.quyen().contains("qtDonVi")) return List.of();
        JsonObject numbers = J.o(ctx.service().adminDesk(ctx.session()), "communes");
        List<Map<String, Object>> rows = new ArrayList<>();
        for (JsonObject c : Views.rows(J.a(ctx.workspace(), "communes"))) {
            JsonObject own = J.o(numbers, J.s(c, "id"));
            Map<String, Object> row = Views.map(c);
            row.put("display", nameOf(c));
            row.put("accounts", (int) J.n(own, "accounts"));
            row.put("leaders", (int) J.n(own, "leaders"));
            row.put("last", J.s(own, "last"));
            row.put("size", J.s(own, "size"));
            rows.add(row);
        }
        return rows;
    }

    private static void showCommunes(HttpServletRequest request, HttpServletResponse response, WorkspacePage.Context ctx)
            throws IOException, ServletException {
        List<Map<String, Object>> all = communes(ctx);
        String query = ListPage.normalize(Web.text(request, "q")), province = Web.text(request, "tinh");
        List<Map<String, Object>> found = all.stream()
            .filter(c -> ListPage.normalize(c.get("name") + " " + c.get("display")).contains(query))
            .filter(c -> province.isEmpty() || province.equals(c.get("province"))).toList();
        // Đếm theo từng trạng thái của danh sách đang hiện
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (Map<String, Object> c : found) counts.merge(String.valueOf(c.get("status")), 1, Integer::sum);

        request.setAttribute("communes", found);
        request.setAttribute("counts", counts);
        request.setAttribute("filtering", !query.isEmpty() || !province.isEmpty());
        request.setAttribute("usedProvinces",
            all.stream().map(c -> String.valueOf(c.getOrDefault("province", ""))).filter(p -> !p.isBlank()).distinct().sorted()
            .toList());
        request.setAttribute("cities", CITIES);
        request.setAttribute("provinces", PROVINCES);
        show(request, response, ctx, "admin-communes", "Đơn vị");
    }

    private static void showCommune(HttpServletRequest request, HttpServletResponse response, WorkspacePage.Context ctx)
            throws IOException, ServletException {
        String id = Web.text(request, "id");
        WorkspacePage.find(ctx.workspace(), "communes", id); // không có thì báo 404
        Map<String, Object> commune = communes(ctx).stream().filter(c -> id.equals(c.get("id"))).findFirst().orElseThrow();
        String province = String.valueOf(commune.getOrDefault("province", ""));
        String prefix = CITIES.contains(province) ? "Thành phố " : PROVINCES.contains(province) ? "Tỉnh " : "";
        request.setAttribute("commune", commune);
        request.setAttribute("provinceLabel", prefix + province);
        request.setAttribute("tickets",
            SupportServlet.tickets(ctx, "support").stream().filter(t -> id.equals(t.get("commune"))).limit(6).toList());
        show(request, response, ctx, "admin-commune", String.valueOf(commune.get("display")));
    }

    private static void showAccounts(HttpServletRequest request, HttpServletResponse response, WorkspacePage.Context ctx)
            throws IOException, ServletException {
        Map<String, String> names = communeNames(ctx);
        List<Map<String, Object>> rows = Views.rows(J.a(ctx.service().adminDesk(ctx.session()), "accounts")).stream()
            .map(user -> {
            Map<String, Object> row = Views.map(user);
            boolean admin = J.s(user, "role").equals("admin");
            row.put("unit", admin ? "Quản trị" : names.getOrDefault(J.s(user, "commune"), ""));
            row.put("statusLabel", J.b(user, "lockedByAdmin") ? "Quản trị khóa"
                : People.STATUS.getOrDefault(J.s(user, "status"), ""));
            return row;
        }).sorted(Comparator.comparing((Map<String, Object> r) -> !"admin".equals(r.get("role")))
            .thenComparing(r -> String.valueOf(r.get("unit")))).toList();
        request.setAttribute("listing",
            ListPage.from(request, rows, r -> r.get("name") + " " + r.get("email") + " " + r.get("title") + " " + r.get("unit"),
            List.of(new ListPage.Choice<>("quan-tri", "Quản trị viên", r -> "admin".equals(r.get("role"))),
                new ListPage.Choice<>("lanh-dao", "Lãnh đạo xã", r -> Set.of("ct", "pct").contains(r.get("role"))),
                new ListPage.Choice<>("cho-kich-hoat", "Chờ kích hoạt", r -> "invited".equals(r.get("status"))),
                new ListPage.Choice<>("khoa", "Đang khóa", r -> "suspended".equals(r.get("status")))), 12, 0));
        show(request, response, ctx, "admin-accounts", "Tài khoản");
    }

    private static void showTickets(HttpServletRequest request, HttpServletResponse response, WorkspacePage.Context ctx,
        String kind)
            throws IOException, ServletException {
        List<ListPage.Choice<Map<String, Object>>> choices = new ArrayList<>(List.of(
            new ListPage.Choice<>("moi", "Mới", t -> "new".equals(t.get("status"))),
            new ListPage.Choice<>("cua-toi", "Tôi xử lý", t -> ctx.uid().equals(t.get("handler"))
                && !"closed".equals(t.get("status")))));
        choices.addAll(SupportServlet.stateChoices());
        Map<String, String> names = communeNames(ctx);
        request.setAttribute("kind", kind);
        request.setAttribute("listing", ListPage.from(request, SupportServlet.tickets(ctx, kind),
            t -> t.get("code") + " " + t.get("title") + " " + t.get("byName") + " " + names.get(t.get("commune")), choices, 12, 0));
        if (kind.equals("support")) {
            SupportServlet.readData(request, ctx);
            // Yêu cầu xem dữ liệu còn chờ hoặc đang mở, gồm cả yêu cầu cũ không gắn phiếu
            request.setAttribute("dataRequests", SupportServlet.dataRequests(ctx, "").stream()
                .filter(r -> Set.of("pending", "granted").contains(r.get("status"))).toList());
        }
        show(request, response, ctx, "admin-tickets", kind.equals("support") ? "Hỗ trợ" : "Góp ý");
    }

    // Quyền đã cấp cho quản trị viên và form cấp mới
    private static void showGrants(HttpServletRequest request, HttpServletResponse response, WorkspacePage.Context ctx)
            throws IOException, ServletException {
        Map<String, String> perms = new LinkedHashMap<>(Access.ADMIN_PERMS);
        perms.keySet().retainAll(ctx.service().grantablePerms(ctx.session()));
        request.setAttribute("perms", perms);
        request.setAttribute("people", adminNames(ctx));
        request.setAttribute("grants",
            Access.grants(Views.rows(J.a(ctx.workspace(), "grants")), ctx.uid(), ctx.time().toLocalDate()));
        request.setAttribute("staffList", Views.rows(J.a(ctx.service().adminDesk(ctx.session()), "admins")).stream()
            .filter(a -> J.s(a, "status").equals("active") && !J.s(a, "id").equals(ctx.uid())).map(Views::map).toList());
        show(request, response, ctx, "admin-grants", "Cấp quyền");
    }

    private static void showLogs(HttpServletRequest request, HttpServletResponse response, WorkspacePage.Context ctx)
            throws IOException, ServletException {
        request.setAttribute("listing", ListPage.from(request, logs(ctx),
            log -> log.get("actor") + " " + log.get("action") + " " + log.get("object"), List.of(), 25, 0));
        show(request, response, ctx, "admin-logs", "Nhật ký");
    }

    // Nhật ký bằng chữ dễ đọc, mới nhất lên đầu
    private static List<Map<String, Object>> logs(WorkspacePage.Context ctx) {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (JsonObject log : Views.rows(J.a(ctx.workspace(), "logs"))) {
            String action = J.s(log, "action").isBlank() ? J.s(log, "text") : J.s(log, "action"), object = J.s(log, "object");
            if (HIDDEN_ACTIONS.contains(action)) continue;
            boolean randomCode = object.length() >= 20 && !object.contains(" ");
            rows.add(Map.of("at", J.s(log, "at"), "actor", J.s(log, "actor"), "action", ACTION_NAMES.getOrDefault(action, action),
                "object", randomCode ? "" : object.replace(" · ", ", ")));
        }
        java.util.Collections.reverse(rows); // cùng phút thì dòng ghi sau đứng trước
        rows.sort(Comparator.comparing((Map<String, Object> row) -> String.valueOf(row.get("at"))).reversed());
        return rows;
    }

    private static Map<String, String> communeNames(WorkspacePage.Context ctx) {
        Map<String, String> names = new LinkedHashMap<>();
        for (JsonObject c : Views.rows(J.a(ctx.workspace(), "communes"))) names.put(J.s(c, "id"), nameOf(c));
        return names;
    }

    private static Map<String, String> adminNames(WorkspacePage.Context ctx) {
        Map<String, String> names = new LinkedHashMap<>();
        for (JsonObject a : Views.rows(J.a(ctx.service().adminDesk(ctx.session()), "admins")))
            names.put(J.s(a, "id"), J.s(a, "name"));
        return names;
    }

    private static void show(HttpServletRequest request, HttpServletResponse response, WorkspacePage.Context ctx,
            String view, String title) throws IOException, ServletException {
        request.setAttribute("communeNames", communeNames(ctx));
        WorkspacePage.page(request, response, view, title, "admin");
    }

    private static String nameOf(JsonObject commune) {
        return J.s(commune, "display").isBlank() ? J.s(commune, "name") : J.s(commune, "display");
    }
}
