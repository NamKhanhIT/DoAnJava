package vn.ubnd.doan.controller;

import com.google.gson.JsonObject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.Set;
import vn.ubnd.doan.model.Access;
import vn.ubnd.doan.model.People;
import vn.ubnd.doan.model.Views;
import vn.ubnd.doan.service.ApiError;
import vn.ubnd.doan.service.J;
import vn.ubnd.doan.service.WorkspaceService;

// Trang cá nhân của cán bộ và quản trị viên: hồ sơ, email, thông báo, giao diện, quyền
@WebServlet({"/ho-so", "/thong-bao"})
public final class PersonalServlet extends HttpServlet {
    private static final Set<String> TABS = Set.of("ho-so", "bao-mat", "thong-bao", "giao-dien", "quyen");
    private static final String DEMO_CODE = "emailDemoCode";

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        if (request.getServletPath().equals("/thong-bao")) {
            WorkspacePage.handle(request, response, ctx -> showNotifications(request, response, ctx));
        } else {
            showPersonal(request, response, Web.text(request, "muc"));
        }
    }

    // Gửi mã, xác nhận mã hoặc bỏ email nhận mã
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        WorkspaceService service = Web.service(request);
        JsonObject session = Web.session(request);
        try {
            switch (Web.text(request, "step")) {
                case "gui" -> {
                    JsonObject sent = service.sendEmailCode(session, Web.text(request, "email"), request.getParameter("password"));
                    request.getSession().setAttribute(DEMO_CODE, J.s(sent, "demoCode"));
                    Web.message(request, sent.has("demoCode") ? "Đã tạo mã xác minh." : "Đã gửi mã tới " + J.s(sent, "email") + ".");
                }
                case "xac-nhan" -> {
                    service.confirmEmailCode(session, Web.text(request, "code"));
                    request.getSession().removeAttribute(DEMO_CODE);
                    Web.message(request, "Đã xác minh email.");
                }
                case "bo" -> {
                    service.removeOtpEmail(session, request.getParameter("password"));
                    request.getSession().removeAttribute(DEMO_CODE);
                    Web.message(request, "Đã bỏ email nhận mã.");
                }
                default -> J.check(false, 400, "VALIDATION", "Thao tác không được hỗ trợ.");
            }
            Web.redirect(request, response, "/ho-so?muc=bao-mat");
        } catch (ApiError failure) {
            response.setStatus(failure.status());
            request.setAttribute("emailError", failure.getMessage());
            showPersonal(request, response, "bao-mat");
        } catch (Exception failure) {
            getServletContext().log("Lỗi xác minh email.", failure);
            Web.error(request, response, 500, "Chưa lưu được thay đổi.");
        }
    }

    private static void showPersonal(HttpServletRequest request, HttpServletResponse response, String wanted)
            throws IOException, ServletException {
        String tab = TABS.contains(wanted) ? wanted : "ho-so";
        WorkspacePage.handle(request, response, ctx -> {
            request.setAttribute("tab", tab);
            request.setAttribute("me", People.member(ctx.account(), ctx.tasks(), ctx.time()));
            request.setAttribute("sessions", WorkspacePage.sessions(ctx.workspace()));
            request.setAttribute("prefs", Views.of(J.o(ctx.workspace(), "prefs")));
            request.setAttribute("mailReady", ctx.service().mailReady());
            request.setAttribute("canVerify", ctx.service().mailReady() || !ctx.service().isShared());
            request.setAttribute("demoCode", request.getSession().getAttribute(DEMO_CODE));
            var perms = ctx.admin() ? Access.ADMIN_PERMS : Access.PERMS;
            request.setAttribute("myPerms", perms.entrySet().stream()
                .filter(perm -> ctx.quyen().contains(perm.getKey())).map(java.util.Map.Entry::getValue).toList());
            request.setAttribute("myGrants", Access.grants(Views.rows(J.a(ctx.workspace(), "grants")), ctx.uid(), ctx.time().toLocalDate())
                .stream().filter(grant -> "in".equals(grant.get("direction"))).toList());
            String title = switch (tab) {
                case "bao-mat" -> "Email và bảo mật";
                case "thong-bao" -> "Cài đặt thông báo";
                case "giao-dien" -> "Giao diện";
                case "quyen" -> "Quyền của tôi";
                default -> "Hồ sơ cá nhân";
            };
            WorkspacePage.page(request, response, "personal", title, "personal");
        });
    }

    // Thông báo của người đăng nhập, mới nhất lên đầu
    private static void showNotifications(HttpServletRequest request, HttpServletResponse response, WorkspacePage.Context ctx)
            throws IOException, ServletException {
        var notes = WorkspacePage.notifications(ctx.workspace()).stream().map(n -> WorkspacePage.note(n, ctx.admin())).toList();
        request.setAttribute("listing", ListPage.from(request, notes,
            n -> n.get("title") + " " + n.getOrDefault("body", ""),
            List.of(new ListPage.Choice<>("chua-doc", "Chưa đọc", n -> !Boolean.TRUE.equals(n.get("read"))),
                new ListPage.Choice<>("da-doc", "Đã đọc", n -> Boolean.TRUE.equals(n.get("read")))), 5, 0));
        WorkspacePage.page(request, response, "notifications", "Thông báo", "notifs");
    }
}
