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
import vn.ubnd.doan.model.Views;
import vn.ubnd.doan.service.ApiError;
import vn.ubnd.doan.service.J;

/**
 * Khu quản trị nền tảng (chỉ tài khoản quản trị vào được):
 * /quan-tri          danh sách các xã, tìm theo tên (?q=) và lọc theo tỉnh (?tinh=)
 * /quan-tri/xa?id=   chi tiết một xã, tạo tài khoản lãnh đạo xã
 * /quan-tri/ho-tro   yêu cầu hỗ trợ đã gửi
 * /quan-tri/nhat-ky  nhật ký thao tác của quản trị
 * Các nút bấm gửi về /thao-tac (WorkflowServlet), không xử lý ở đây.
 */
@WebServlet({"/quan-tri", "/quan-tri/xa", "/quan-tri/ho-tro", "/quan-tri/nhat-ky"})
public final class AdminServlet extends HttpServlet {
    private static final List<String> CITIES = List.of("Cần Thơ", "Đà Nẵng", "Hà Nội", "Hải Phòng", "Hồ Chí Minh", "Huế");
    private static final List<String> PROVINCES = List.of("An Giang", "Bắc Ninh", "Cà Mau", "Cao Bằng", "Đắk Lắk",
        "Điện Biên", "Đồng Nai", "Đồng Tháp", "Gia Lai", "Hà Tĩnh", "Hưng Yên", "Khánh Hòa", "Lai Châu", "Lạng Sơn",
        "Lào Cai", "Lâm Đồng", "Nghệ An", "Ninh Bình", "Phú Thọ", "Quảng Ngãi", "Quảng Ninh", "Quảng Trị", "Sơn La",
        "Tây Ninh", "Thái Nguyên", "Thanh Hóa", "Tuyên Quang", "Vĩnh Long");
    /** Tên dễ đọc của các lệnh ghi trong nhật ký bằng mã. */
    private static final Map<String, String> ACTION_NAMES = Map.of("createCommune", "Thêm đơn vị",
        "updateCommune", "Đổi thông tin hoặc trạng thái đơn vị", "inviteLeader", "Tạo liên kết kích hoạt cho lãnh đạo",
        "reinviteUser", "Tạo lại liên kết kích hoạt", "adminRequest", "Gửi yêu cầu hỗ trợ");

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        WorkspacePage.handle(request, response, ctx -> {
            J.check(ctx.admin(), 403, "FORBIDDEN", "Khu này chỉ dành cho bộ phận vận hành.");
            switch (request.getServletPath()) {
                case "/quan-tri/xa" -> showCommune(request, response, ctx);
                case "/quan-tri/ho-tro" -> showSupport(request, response, ctx);
                case "/quan-tri/nhat-ky" -> showLogs(request, response, ctx);
                default -> showCommunes(request, response, ctx);
            }
        });
    }

    /** Danh sách xã sau khi tìm và lọc, kèm các yêu cầu hỗ trợ xã chưa trả lời. */
    private static void showCommunes(HttpServletRequest request, HttpServletResponse response, WorkspacePage.Context ctx)
            throws IOException, ServletException {
        List<JsonObject> all = Views.rows(J.a(ctx.workspace(), "communes"));
        String query = ListPage.normalize(Web.text(request, "q"));
        String province = Web.text(request, "tinh");
        List<JsonObject> found = all.stream()
            .filter(c -> ListPage.normalize(J.s(c, "name") + " " + J.s(c, "display")).contains(query))
            .filter(c -> province.isEmpty() || J.s(c, "province").equals(province))
            .toList();

        // Đếm theo từng trạng thái của danh sách đang hiện.
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (JsonObject c : found) counts.merge(J.s(c, "status"), 1, Integer::sum);

        request.setAttribute("communes", found.stream().map(Views::map).toList());
        request.setAttribute("counts", counts);
        request.setAttribute("filtering", !query.isEmpty() || !province.isEmpty());
        request.setAttribute("usedProvinces", all.stream().map(c -> J.s(c, "province")).filter(p -> !p.isBlank()).distinct().sorted().toList());
        request.setAttribute("cities", CITIES);
        request.setAttribute("provinces", PROVINCES);
        request.setAttribute("pendingSupport", supportRows(ctx, "").stream().filter(row -> "pending".equals(row.get("status"))).toList());
        show(request, response, ctx, "communes", "Các xã, phường");
    }

    private static void showSupport(HttpServletRequest request, HttpServletResponse response, WorkspacePage.Context ctx)
            throws IOException, ServletException {
        String viewId = Web.text(request, "xem");
        String scope = Web.text(request, "pham-vi");
        if (!viewId.isBlank() && !scope.isBlank()) {
            try {
                request.setAttribute("supportView", Views.of(ctx.service().readSupportData(ctx.session(), viewId, scope)));
                request.setAttribute("supportViewId", viewId);
            } catch (ApiError failure) {
                request.setAttribute("supportViewError", failure.getMessage());
            }
        }
        request.setAttribute("communes", Views.of(J.a(ctx.workspace(), "communes")));
        request.setAttribute("supportRequests", supportRows(ctx, ""));
        show(request, response, ctx, "support", "Yêu cầu hỗ trợ");
    }

    private static void showLogs(HttpServletRequest request, HttpServletResponse response, WorkspacePage.Context ctx)
            throws IOException, ServletException {
        List<Map<String, Object>> logs = Views.rows(J.a(ctx.workspace(), "logs")).stream()
            .sorted(Comparator.comparing((JsonObject log) -> J.s(log, "at")).reversed()) // mới nhất lên đầu
            .map(AdminServlet::logRow).toList();
        request.setAttribute("listing", ListPage.from(request, logs, log -> "", List.of(), 30, 0));
        show(request, response, ctx, "logs", "Nhật ký");
    }

    /** Một dòng nhật ký để hiện: đổi mã lệnh thành tên, bỏ mã phiên và mã lệnh ngẫu nhiên ở cột đối tượng. */
    private static Map<String, Object> logRow(JsonObject log) {
        String action = J.s(log, "action").isBlank() ? J.s(log, "text") : J.s(log, "action");
        String object = J.s(log, "object");
        boolean randomCode = object.length() >= 20 && !object.contains(" ");
        return Map.of("at", J.s(log, "at"), "action", ACTION_NAMES.getOrDefault(action, action),
            "object", randomCode ? "" : object.replace(" · ", ", "));
    }

    /** Ba trang dùng chung admin.jsp: các xã, yêu cầu hỗ trợ, nhật ký. */
    private static void show(HttpServletRequest request, HttpServletResponse response, WorkspacePage.Context ctx,
            String tab, String title) throws IOException, ServletException {
        Map<String, String> names = new LinkedHashMap<>();
        for (JsonObject c : Views.rows(J.a(ctx.workspace(), "communes"))) names.put(J.s(c, "id"), nameOf(c));
        request.setAttribute("communeNames", names);
        request.setAttribute("adminTab", tab);
        WorkspacePage.page(request, response, "admin", title, "admin");
    }

    /** Yêu cầu hỗ trợ, mới nhất lên đầu. communeId rỗng là lấy của mọi xã. Hết giờ được xem thì ghi là hết hạn. */
    private static List<Map<String, Object>> supportRows(WorkspacePage.Context ctx, String communeId) {
        String now = ctx.time().withNano(0).toString();
        List<JsonObject> rows = new ArrayList<>(Views.rows(J.a(ctx.workspace(), "support")));
        rows.sort(Comparator.comparing((JsonObject item) -> J.s(item, "at")).reversed());
        List<Map<String, Object>> out = new ArrayList<>();
        for (JsonObject item : rows) {
            if (!communeId.isEmpty() && !J.s(item, "commune").equals(communeId)) continue;
            Map<String, Object> row = Views.map(item);
            String expires = J.s(item, "expiresAt");
            if (J.s(item, "status").equals("granted") && !expires.isBlank() && expires.compareTo(now) <= 0) {
                row.put("status", "expired");
            }
            out.add(row);
        }
        return out;
    }

    /** Chi tiết một xã: thông tin, trạng thái, tạo tài khoản lãnh đạo và các yêu cầu hỗ trợ gửi cho xã đó. */
    private static void showCommune(HttpServletRequest request, HttpServletResponse response, WorkspacePage.Context ctx)
            throws IOException, ServletException {
        JsonObject commune = WorkspacePage.find(ctx.workspace(), "communes", Web.text(request, "id"));
        String province = J.s(commune, "province");
        String prefix = CITIES.contains(province) ? "Thành phố " : PROVINCES.contains(province) ? "Tỉnh " : "";

        request.setAttribute("commune", Views.of(commune));
        request.setAttribute("provinceLabel", prefix + province);
        request.setAttribute("communeSupport", supportRows(ctx, J.s(commune, "id")));
        WorkspacePage.page(request, response, "admin-commune", nameOf(commune), "admin");
    }

    private static String nameOf(JsonObject commune) {
        return J.s(commune, "display").isBlank() ? J.s(commune, "name") : J.s(commune, "display");
    }
}
