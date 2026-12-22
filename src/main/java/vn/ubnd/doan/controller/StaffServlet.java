package vn.ubnd.doan.controller;

import com.google.gson.JsonObject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import vn.ubnd.doan.model.Access;
import vn.ubnd.doan.model.People;
import vn.ubnd.doan.model.Views;
import vn.ubnd.doan.service.J;

// Trang cán bộ, phòng ban, bàn giao, ủy quyền, cài đặt đơn vị
@WebServlet({"/can-bo", "/phong-ban", "/ban-giao", "/uy-quyen", "/cai-dat"})
public final class StaffServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        WorkspacePage.handle(request, response, ctx -> {
            J.check(!ctx.admin(), 403, "FORBIDDEN", "Khu nghiệp vụ chỉ dành cho cán bộ đơn vị.");
            switch (request.getServletPath()) {
                case "/can-bo" -> showStaff(request, response, ctx);
                case "/phong-ban" -> showDepartments(request, response, ctx);
                case "/ban-giao" -> showHandover(request, response, ctx);
                case "/uy-quyen" -> showAccess(request, response, ctx);
                default -> showSettings(request, response, ctx);
            }
        });
    }

    // Danh sách phòng ban, mỗi phòng kèm cán bộ và số việc đang làm
    private static void showStaff(HttpServletRequest request, HttpServletResponse response, WorkspacePage.Context ctx)
            throws IOException, ServletException {
        List<JsonObject> users = users(ctx);
        List<JsonObject> departments = Views.rows(J.a(ctx.workspace(), "depts"));
        request.setAttribute("directory", StaffDirectory.build(departments, users, ctx.tasks(), ctx.time(),
            Web.text(request, "q"), Web.text(request, "phong"), Web.text(request, "loc"), Web.text(request, "sap")));
        request.setAttribute("depts", departments.stream().filter(d -> !J.b(d, "closed")).map(Views::map).toList());
        // Chỉ hiện nút Bàn giao ở những người mà trang bàn giao cho phép.
        request.setAttribute("handoverIds", users.stream().map(user -> J.s(user, "id"))
            .filter(id -> ctx.service().canHandoverTarget(ctx.session(), id)).toList());
        request.setAttribute("inviteDepts", Views.of(ctx.service().permittedDepartments(ctx.session(), "regrant", false)));
        WorkspacePage.page(request, response, "staff", "Danh bạ và lịch cán bộ", "staff");
    }

    // Danh sách phòng ban để thêm, sửa, ngừng dùng
    private static void showDepartments(HttpServletRequest request, HttpServletResponse response, WorkspacePage.Context ctx)
            throws IOException, ServletException {
        J.check(ctx.quyen().contains("orgSettings"), 403, "FORBIDDEN", "Bạn chưa có quyền quản lý phòng ban.");
        List<JsonObject> departments = Views.rows(J.a(ctx.workspace(), "depts"));
        List<JsonObject> users = users(ctx).stream().filter(user -> !J.s(user, "status").equals("cancelled")).toList();
        request.setAttribute("phong", People.departments(departments, users, ctx.tasks(), ctx.time()));

        // Người có thể chuyển phòng, xếp theo phòng hiện tại
        Map<String, List<Map<String, Object>>> staff = new LinkedHashMap<>();
        for (JsonObject dept : departments) {
            staff.put(J.s(dept, "id"), users.stream().filter(user -> J.s(user, "dept").equals(J.s(dept, "id")))
                .filter(user -> J.s(user, "status").equals("active") && !List.of("ct", "pct").contains(J.s(user, "role")))
                .map(Views::map).toList());
        }
        request.setAttribute("staffByDept", staff);
        WorkspacePage.page(request, response, "phong-ban", "Phòng ban", "phong-ban");
    }

    // Chọn người nghỉ và người nhận từng việc
    private static void showHandover(HttpServletRequest request, HttpServletResponse response, WorkspacePage.Context ctx)
            throws IOException, ServletException {
        J.check(ctx.quyen().contains("handover"), 403, "FORBIDDEN", "Bạn chưa có quyền bàn giao công việc của cán bộ.");
        List<JsonObject> users = users(ctx);

        // Những người có thể bàn giao việc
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

    // Ủy quyền đã cấp và đã nhận, danh sách quyền, phiên đăng nhập và người có thể nhận ủy quyền
    private static void showAccess(HttpServletRequest request, HttpServletResponse response, WorkspacePage.Context ctx)
            throws IOException, ServletException {
        List<JsonObject> grants = Views.rows(J.a(ctx.workspace(), "grants"));
        request.setAttribute("grants", Access.grants(grants, ctx.uid(), ctx.time().toLocalDate()));
        // Chỉ hiện những quyền người này được cấp lại
        Map<String, String> perms = new LinkedHashMap<>(Access.PERMS);
        perms.keySet().retainAll(ctx.service().grantablePerms(ctx.session()));
        request.setAttribute("perms", perms);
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

    // Cài đặt chung của đơn vị
    private static void showSettings(HttpServletRequest request, HttpServletResponse response, WorkspacePage.Context ctx)
            throws IOException, ServletException {
        J.check(ctx.quyen().contains("orgSettings"), 403, "FORBIDDEN", "Bạn chưa có quyền sửa cài đặt của đơn vị.");
        request.setAttribute("org", Views.of(J.o(ctx.workspace(), "org")));
        WorkspacePage.page(request, response, "settings", "Cài đặt đơn vị", "settings");
    }

    private static List<JsonObject> users(WorkspacePage.Context ctx) {
        return Views.rows(J.a(ctx.workspace(), "users"));
    }
}
