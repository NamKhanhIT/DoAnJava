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
 * /quan-tri          danh sách các xã
 * /quan-tri/xa?id=   chi tiết một xã, tạo tài khoản lãnh đạo xã
 * /quan-tri/ho-tro   yêu cầu hỗ trợ đã gửi
 * /quan-tri/nhat-ky  nhật ký thao tác của quản trị
 * Các nút bấm gửi về /thao-tac (WorkflowServlet), không xử lý ở đây.
 */
@WebServlet({"/quan-tri", "/quan-tri/xa", "/quan-tri/ho-tro", "/quan-tri/nhat-ky"})
public final class AdminServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        WorkspacePage.handle(request, response, ctx -> {
            J.check(ctx.admin(), 403, "FORBIDDEN", "Khu này chỉ dành cho đội vận hành nền tảng.");
            switch (request.getServletPath()) {
                case "/quan-tri/xa" -> showCommune(request, response, ctx);
                case "/quan-tri/ho-tro" -> showSupport(request, response, ctx);
                case "/quan-tri/nhat-ky" -> showTab(request, response, ctx, "logs");
                default -> showTab(request, response, ctx, "communes");
            }
        });
    }

    /** Ba thẻ của trang admin.jsp: các xã, yêu cầu hỗ trợ, nhật ký. */
    private static void showTab(HttpServletRequest request, HttpServletResponse response, WorkspacePage.Context ctx,
            String tab) throws IOException, ServletException {
        List<JsonObject> logs = Views.rows(J.a(ctx.workspace(), "logs"));
        logs.sort(Comparator.comparing((JsonObject log) -> J.s(log, "at")).reversed()); // mới nhất lên đầu

        List<JsonObject> communes = Views.rows(J.a(ctx.workspace(), "communes"));
        Map<String, String> communeNames = new LinkedHashMap<>();
        for (JsonObject c : communes) {
            String cname = J.s(c, "display").isBlank() ? J.s(c, "name") : J.s(c, "display");
            communeNames.put(J.s(c, "id"), cname);
        }

        request.setAttribute("communes", Views.of(J.a(ctx.workspace(), "communes")));
        request.setAttribute("communeNames", communeNames);
        request.setAttribute("supportRequests", enrichSupport(Views.rows(J.a(ctx.workspace(), "support")), ctx.time()));
        request.setAttribute("logs", logs.stream().map(Views::map).toList());
        request.setAttribute("adminTab", tab);
        WorkspacePage.page(request, response, "admin", "Khu quản trị nền tảng", "admin");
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
        showTab(request, response, ctx, "support");
    }

    private static List<Map<String, Object>> enrichSupport(List<JsonObject> rows, java.time.LocalDateTime time) {
        String nowStr = time.withNano(0).toString();
        List<Map<String, Object>> out = new ArrayList<>();
        for (JsonObject sr : rows) {
            Map<String, Object> row = Views.map(sr);
            String st = J.s(sr, "status");
            String exp = J.s(sr, "expiresAt");
            if (st.equals("granted") && !exp.isBlank() && exp.compareTo(nowStr) <= 0) {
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

        List<JsonObject> support = Views.rows(J.a(ctx.workspace(), "support")).stream()
            .filter(item -> J.s(item, "commune").equals(J.s(commune, "id")))
            .sorted(Comparator.comparing((JsonObject item) -> J.s(item, "at")).reversed())
            .toList();

        request.setAttribute("commune", Views.of(commune));
        request.setAttribute("communeSupport", enrichSupport(support, ctx.time()));
        String name = J.s(commune, "display").isBlank() ? J.s(commune, "name") : J.s(commune, "display");
        WorkspacePage.page(request, response, "admin-commune", name, "admin");
    }
}
