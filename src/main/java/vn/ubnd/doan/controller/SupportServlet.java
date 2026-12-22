package vn.ubnd.doan.controller;

import com.google.gson.JsonObject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import vn.ubnd.doan.model.Support;
import vn.ubnd.doan.model.Views;
import vn.ubnd.doan.service.ApiError;
import vn.ubnd.doan.service.J;
import vn.ubnd.doan.service.WorkspaceService;

// Hỗ trợ và góp ý: xã gửi, theo dõi; trang chi tiết dùng chung với quản trị
@WebServlet({"/ho-tro", "/gop-y", "/ho-tro/chi-tiet"})
@MultipartConfig(maxFileSize = 5 * 1024 * 1024, maxRequestSize = 5 * 1024 * 1024 + 128 * 1024)
public final class SupportServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        WorkspacePage.handle(request, response, ctx -> {
            if (request.getServletPath().equals("/ho-tro/chi-tiet")) showTicket(request, response, ctx);
            else showList(request, response, ctx, request.getServletPath().equals("/ho-tro") ? "support" : "feedback");
        });
    }

    // Phiếu của mình; người có quyền cho xem dữ liệu thấy yêu cầu hỗ trợ của cả xã
    private static void showList(HttpServletRequest request, HttpServletResponse response, WorkspacePage.Context ctx, String kind)
            throws IOException, ServletException {
        if (ctx.admin()) {
            Web.redirect(request, response, kind.equals("support") ? "/quan-tri/ho-tro" : "/quan-tri/gop-y");
            return;
        }
        request.setAttribute("kind", kind);
        request.setAttribute("types", Support.types(kind));
        request.setAttribute("levels", Support.LEVELS);
        request.setAttribute("listing", ListPage.from(request, tickets(ctx, kind),
            t -> t.get("code") + " " + t.get("title") + " " + t.get("byName"), stateChoices(), 8, 0));
        // Yêu cầu xem dữ liệu còn chờ hoặc đang mở
        request.setAttribute("dataRequests", kind.equals("support") ? dataRequests(ctx, "").stream()
            .filter(r -> Set.of("pending", "granted").contains(r.get("status"))).toList() : List.of());
        WorkspacePage.page(request, response, "tickets", kind.equals("support") ? "Hỗ trợ" : "Góp ý", "support");
    }

    static List<ListPage.Choice<Map<String, Object>>> stateChoices() {
        return List.of(new ListPage.Choice<>("dang-mo", "Đang mở", t -> !Set.of("solved", "closed").contains(t.get("status"))),
            new ListPage.Choice<>("da-xong", "Đã xong", t -> Set.of("solved", "closed").contains(t.get("status"))));
    }

    // Phiếu một loại, mới cập nhật lên đầu
    static List<Map<String, Object>> tickets(WorkspacePage.Context ctx, String kind) {
        return Views.rows(J.a(ctx.workspace(), "tickets")).stream().filter(t -> J.s(t, "kind").equals(kind))
            .sorted(Comparator.comparing((JsonObject t) -> J.s(t, "updatedAt")).reversed())
            .map(t -> Support.row(t, ctx.time())).toList();
    }

    // Yêu cầu xem dữ liệu, của một phiếu hoặc tất cả khi ticketId rỗng
    static List<Map<String, Object>> dataRequests(WorkspacePage.Context ctx, String ticketId) {
        String now = ctx.time().withNano(0).toString();
        List<JsonObject> found = new ArrayList<>(Views.rows(J.a(ctx.workspace(), "support")));
        found.sort(Comparator.comparing((JsonObject r) -> J.s(r, "at")).reversed());
        List<Map<String, Object>> rows = new ArrayList<>();
        for (JsonObject request : found) {
            if (!ticketId.isEmpty() && !J.s(request, "ticket").equals(ticketId)) continue;
            Map<String, Object> row = Views.map(request);
            String expires = J.s(request, "expiresAt");
            if (J.s(request, "status").equals("granted") && !expires.isBlank() && expires.compareTo(now) <= 0)
                row.put("status", "expired");
            row.put("maxHours", J.s(request, "durReq").replace("giờ", "").trim().replace(',', '.'));
            rows.add(row);
        }
        return rows;
    }

    private static void showTicket(HttpServletRequest request, HttpServletResponse response, WorkspacePage.Context ctx)
            throws IOException, ServletException {
        String id = Web.text(request, "id");
        JsonObject ticket = WorkspacePage.find(ctx.workspace(), "tickets", id);
        String kind = J.s(ticket, "kind");
        boolean support = kind.equals("support");
        request.setAttribute("ticket", Support.row(ticket, ctx.time()));
        request.setAttribute("statusNames", statusNames(ticket));
        request.setAttribute("isSender", J.s(ticket, "by").equals(ctx.uid()));
        // Quản trị thấy mọi yêu cầu của phiếu, xã chỉ thấy khi có quyền cho xem dữ liệu
        request.setAttribute("dataRequests", support ? dataRequests(ctx, id) : List.of());
        request.setAttribute("scopes", Support.SCOPES);
        for (JsonObject commune : Views.rows(J.a(ctx.workspace(), "communes"))) {
            if (J.s(commune, "id").equals(J.s(ticket, "commune")))
                request.setAttribute("communeName", J.s(commune, "display").isBlank() ? J.s(commune, "name")
                    : J.s(commune, "display"));
        }
        if (ctx.admin()) {
            String perm = support ? "hoTro" : "gopY";
            request.setAttribute("handlers", Views.rows(J.a(ctx.service().adminDesk(ctx.session()), "admins")).stream()
                .filter(a -> J.b(a, perm)).map(Views::map).toList());
            readData(request, ctx);
        }
        request.setAttribute("navCurrent", ctx.admin() ? support ? "qt-hotro" : "qt-gopy" : support ? "ho-tro" : "");
        WorkspacePage.page(request, response, "ticket", J.s(ticket, "code"), "support");
    }

    // Quản trị mở phần dữ liệu đã được cho xem
    static void readData(HttpServletRequest request, WorkspacePage.Context ctx) throws IOException {
        String viewId = Web.text(request, "xem"), scope = Web.text(request, "pham-vi");
        if (viewId.isBlank() || scope.isBlank()) return;
        try {
            request.setAttribute("dataView", Views.of(ctx.service().readSupportData(ctx.session(), viewId, scope)));
        } catch (ApiError failure) {
            request.setAttribute("dataError", failure.getMessage());
        }
    }

    // Tên trạng thái theo loại phiếu, dùng cho dòng trao đổi
    private static Map<String, String> statusNames(JsonObject ticket) {
        Map<String, String> names = new java.util.LinkedHashMap<>();
        for (String status : List.of("doing", "waiting", "solved", "closed"))
            names.put(status, Support.status(J.s(ticket, "kind"), status));
        return names;
    }

    // Gửi phiếu mới, có thể kèm một ảnh
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        try {
            J.check(!request.getServletPath().equals("/ho-tro/chi-tiet"), 405, "METHOD", "Thao tác không được hỗ trợ.");
            WorkspaceService service = Web.service(request);
            String kind = request.getServletPath().equals("/ho-tro") ? "support" : "feedback";
            String version = Web.text(request, "version");
            J.check(version.matches("[0-9]{1,18}"), 400, "VALIDATION", "Thiếu phiên bản dữ liệu.");
            // không kèm ảnh thì JS gửi biểu mẫu thường
            boolean multipart = String.valueOf(request.getContentType()).startsWith("multipart/");
            Part part = multipart ? request.getPart("file") : null;
            boolean hasImage = part != null && part.getSize() > 0;
            byte[] image = {};
            if (hasImage) {
                try (var input = part.getInputStream()) { image = input.readAllBytes(); }
                service.checkImage(image, String.valueOf(part.getSubmittedFileName()));
            }
            JsonObject saved = service.command(Web.session(request),
                J.obj("action", "createTicket", "args", List.of(J.obj("kind", kind,
                "type", Web.text(request, "type"), "level", Web.text(request, "level"), "title", Web.text(request,
                    "title"), "body", Web.text(request, "body"))),
                "expectedVersion", version, "commandId", Web.text(request, "commandId")));
            String id = J.s(J.o(saved, "result"), "id");
            if (hasImage) {
                service.attachFile(Web.session(request),
                    J.obj("contextType", "ticket", "contextId", id, "name", part.getSubmittedFileName(),
                    "contentBase64", Base64.getEncoder().encodeToString(image)));
            }
            Web.success(request, "createTicket");
            Web.redirect(request, response, "/ho-tro/chi-tiet?id=" + Web.urlPart(id));
        } catch (ApiError failure) {
            Web.error(request, response, failure);
        } catch (IllegalStateException oversized) {
            Web.error(request, response, 413, "Ảnh vượt giới hạn 5 MiB.");
        } catch (Exception failure) {
            getServletContext().log("Lỗi gửi yêu cầu hỗ trợ.", failure);
            Web.error(request, response, 500, "Chưa gửi được yêu cầu.");
        }
    }
}
