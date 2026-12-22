package vn.ubnd.doan.controller;

import com.google.gson.JsonObject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import vn.ubnd.doan.model.Access;
import vn.ubnd.doan.model.People;
import vn.ubnd.doan.model.Views;
import vn.ubnd.doan.service.J;

/**
 * Các trang về con người, mỗi đường dẫn một hàm:
 * /can-bo (cán bộ và phòng ban), /ban-giao (bàn giao khi tạm ngưng), /uy-quyen (tài khoản và ủy quyền),
 * /ho-so (hồ sơ cá nhân), /cai-dat (cấu hình), /thong-bao (thông báo).
 * Servlet chỉ chuẩn bị dữ liệu cho JSP; mọi thao tác thay đổi đi qua /thao-tac (WorkflowServlet).
 */
@WebServlet({"/can-bo", "/ban-giao", "/uy-quyen", "/ho-so", "/cai-dat", "/thong-bao"})
public final class StaffServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        WorkspacePage.handle(request, response, ctx -> {
            J.check(!ctx.admin(), 403, "FORBIDDEN", "Khu nghiệp vụ chỉ dành cho cán bộ đơn vị.");
            switch (request.getServletPath()) {
                case "/can-bo" -> showStaff(request, response, ctx);
                case "/ban-giao" -> showHandover(request, response, ctx);
                case "/uy-quyen" -> showAccess(request, response, ctx);
                case "/ho-so" -> showProfile(request, response, ctx);
                case "/cai-dat" -> showSettings(request, response, ctx);
                default -> showNotifications(request, response, ctx);
            }
        });
    }

    /** Danh sách phòng ban, mỗi phòng kèm cán bộ và số việc đang làm. */
    private static void showStaff(HttpServletRequest request, HttpServletResponse response, WorkspacePage.Context ctx)
            throws IOException, ServletException {
        List<JsonObject> users = users(ctx);
        List<JsonObject> departments = Views.rows(J.a(ctx.workspace(), "depts"));
        request.setAttribute("directory", StaffDirectory.build(departments, users, ctx.tasks(), ctx.time(),
            Web.text(request, "q"), Web.text(request, "phong"), Web.text(request, "loc"), Web.text(request, "sap")));
        request.setAttribute("depts", departments.stream().map(Views::map).toList());
        // Chỉ hiện nút Bàn giao ở những người mà trang bàn giao cho phép.
        request.setAttribute("handoverIds", users.stream().map(user -> J.s(user, "id"))
            .filter(id -> ctx.leader() && ctx.service().canHandoverTarget(ctx.session(), id)).toList());
        request.setAttribute("inviteDepts", Views.of(ctx.service().permittedDepartments(ctx.session(), "regrant", false)));
        WorkspacePage.page(request, response, "staff", "Danh bạ và lịch cán bộ", "staff");
    }

    /**
     * Bàn giao: lãnh đạo chọn người sắp nghỉ (tham số cb), trang liệt kê mọi việc đang mở của người đó
     * để chọn người nhận cho từng việc.
     */
    private static void showHandover(HttpServletRequest request, HttpServletResponse response, WorkspacePage.Context ctx)
            throws IOException, ServletException {
        J.check(ctx.leader(), 403, "FORBIDDEN", "Chỉ lãnh đạo xã được quyết định bàn giao.");
        List<JsonObject> users = users(ctx);

        // Người có thể bàn giao: đang hoạt động, không phải chính mình, không phải cấp trên đang ủy quyền cho mình, trong phạm vi được giao.
        List<Map<String, Object>> staff = users.stream()
            .filter(user -> ctx.service().canHandoverTarget(ctx.session(), J.s(user, "id")))
            .map(Views::map).toList();
        request.setAttribute("staffList", staff);

        String leavingId = Web.text(request, "cb");
        if (!leavingId.isBlank()) {
            J.check(ctx.service().canHandoverTarget(ctx.session(), leavingId), 403, "FORBIDDEN",
                "Không thể bàn giao tài khoản này.");
            request.setAttribute("leaving", Views.of(WorkspacePage.find(ctx.workspace(), "users", leavingId)));
            request.setAttribute("handoverItems", People.handover(leavingId, users, ctx.tasks()));
            request.setAttribute("approverCandidates", Views.rows(ctx.service().approverCandidates(ctx.session())).stream()
                .filter(user -> !J.s(user, "id").equals(leavingId)).map(Views::map).toList());
        }
        request.setAttribute("lastHandover", Views.of(ctx.workspace().get("handover")));
        WorkspacePage.page(request, response, "handover", "Bàn giao", "handover");
    }

    /** Ủy quyền đã cấp và đã nhận, danh sách quyền, phiên đăng nhập và người có thể nhận ủy quyền. */
    private static void showAccess(HttpServletRequest request, HttpServletResponse response, WorkspacePage.Context ctx)
            throws IOException, ServletException {
        List<JsonObject> grants = Views.rows(J.a(ctx.workspace(), "grants"));
        request.setAttribute("grants", Access.grants(grants, ctx.uid(), ctx.time().toLocalDate()));
        request.setAttribute("perms", Access.PERMS);
        request.setAttribute("canRegrantAll", ctx.service().may(ctx.session(), "regrant", "*"));
        request.setAttribute("grantDepts", Views.of(ctx.service().permittedDepartments(ctx.session(), "regrant", false)));
        request.setAttribute("sessions", WorkspacePage.sessions(ctx.workspace()));

        // Người nhận ủy quyền: đang hoạt động và không phải chính mình.
        List<Map<String, Object>> staff = users(ctx).stream()
            .filter(user -> J.s(user, "status").equals("active"))
            .filter(user -> !J.s(user, "id").equals(ctx.uid()))
            .map(Views::map).toList();
        request.setAttribute("staffList", staff);
        WorkspacePage.page(request, response, "access", "Ủy quyền", "access");
    }

    /** Hồ sơ của chính người đăng nhập và các quyền họ đang được nhận. */
    private static void showProfile(HttpServletRequest request, HttpServletResponse response, WorkspacePage.Context ctx)
            throws IOException, ServletException {
        JsonObject me = WorkspacePage.find(ctx.workspace(), "users", ctx.uid());
        request.setAttribute("me", People.member(me, ctx.tasks(), ctx.time()));

        List<JsonObject> grants = Views.rows(J.a(ctx.workspace(), "grants"));
        List<Map<String, Object>> received = Access.grants(grants, ctx.uid(), ctx.time().toLocalDate()).stream()
            .filter(grant -> "in".equals(grant.get("direction")))
            .toList();
        request.setAttribute("myGrants", received);
        request.setAttribute("sessions", WorkspacePage.sessions(ctx.workspace()));
        WorkspacePage.page(request, response, "profile", "Hồ sơ cá nhân", "profile");
    }

    /** Tùy chọn cá nhân, cấu hình của xã và các yêu cầu hỗ trợ chờ lãnh đạo quyết định. */
    private static void showSettings(HttpServletRequest request, HttpServletResponse response, WorkspacePage.Context ctx)
            throws IOException, ServletException {
        request.setAttribute("prefs", Views.of(J.o(ctx.workspace(), "prefs")));
        request.setAttribute("org", Views.of(J.o(ctx.workspace(), "org")));
        List<Map<String, Object>> supports = new java.util.ArrayList<>();
        String nowStr = ctx.time().withNano(0).toString();
        for (JsonObject sr : Views.rows(J.a(ctx.workspace(), "support"))) {
            Map<String, Object> row = Views.map(sr);
            String st = J.s(sr, "status");
            String exp = J.s(sr, "expiresAt");
            if (st.equals("granted") && !exp.isBlank() && exp.compareTo(nowStr) <= 0) {
                st = "expired";
                row.put("status", "expired");
            }
            double reqHours = 1.0;
            try {
                reqHours = Math.min(24.0, Math.max(0.5, Double.parseDouble(J.s(sr, "durReq").replace("giờ", "").trim().replace(',', '.'))));
            } catch (RuntimeException ignored) { }
            row.put("maxHours", reqHours);
            row.put("defaultHours", Math.min(1.0, reqHours));
            supports.add(row);
        }
        request.setAttribute("supportRequests", supports);
        WorkspacePage.page(request, response, "settings", "Cài đặt", "settings");
    }

    /** Thông báo của người đăng nhập, mới nhất lên đầu. */
    private static void showNotifications(HttpServletRequest request, HttpServletResponse response, WorkspacePage.Context ctx)
            throws IOException, ServletException {
        var notes = WorkspacePage.notifications(ctx.workspace()).stream().map(Views::map).toList();
        request.setAttribute("listing", ListPage.from(request, notes,
            n -> n.get("title") + " " + n.getOrDefault("body", ""),
            List.of(new ListPage.Choice<>("chua-doc", "Chưa đọc", n -> !Boolean.TRUE.equals(n.get("read"))),
                new ListPage.Choice<>("da-doc", "Đã đọc", n -> Boolean.TRUE.equals(n.get("read")))), 5, 0));
        WorkspacePage.page(request, response, "notifications", "Thông báo", "notifs");
    }

    private static List<JsonObject> users(WorkspacePage.Context ctx) {
        return Views.rows(J.a(ctx.workspace(), "users"));
    }
}
