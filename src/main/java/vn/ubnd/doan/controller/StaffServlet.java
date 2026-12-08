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

/** Phân hệ nhân sự, bàn giao, ủy quyền, hồ sơ cá nhân, cài đặt và thông báo. */
@WebServlet({"/can-bo", "/ban-giao", "/uy-quyen", "/ho-so", "/cai-dat", "/thong-bao"})
public final class StaffServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        WorkspacePage.handle(request, response, ctx -> {
            switch (request.getServletPath()) {
                case "/can-bo" -> {
                    List<JsonObject> users = Views.rows(J.a(ctx.workspace(), "users"));
                    request.setAttribute("depts", People.departments(
                        Views.rows(J.a(ctx.workspace(), "depts")), users, ctx.tasks(), ctx.time()));
                    request.setAttribute("userStatuses", People.STATUS);
                    WorkspacePage.page(request, response, "staff", "Cán bộ và phòng ban", "staff");
                }
                case "/ban-giao" -> {
                    J.check(ctx.leader(), 403, "FORBIDDEN", "Chỉ lãnh đạo xã được quyết định bàn giao.");
                    List<JsonObject> users = Views.rows(J.a(ctx.workspace(), "users"));
                    request.setAttribute("staffList", users.stream().filter(user -> J.s(user, "status").equals("active")
                        && !J.s(user, "id").equals(ctx.uid()) && !J.s(user, "role").equals("admin")).map(Views::map).toList());
                    String who = Web.text(request, "cb");
                    if (!who.isBlank()) {
                        request.setAttribute("leaving", Views.of(WorkspacePage.find(ctx.workspace(), "users", who)));
                        request.setAttribute("handoverItems", People.handover(who, users, ctx.tasks()));
                    }
                    request.setAttribute("lastHandover", Views.of(ctx.workspace().get("handover")));
                    WorkspacePage.page(request, response, "handover", "Bàn giao khi tạm ngưng", "handover");
                }
                case "/uy-quyen" -> {
                    request.setAttribute("grants", Access.grants(
                        Views.rows(J.a(ctx.workspace(), "grants")), ctx.uid(), ctx.time().toLocalDate()));
                    request.setAttribute("perms", Access.PERMS);
                    request.setAttribute("sessions", WorkspacePage.sessions(ctx.workspace()));
                    request.setAttribute("staffList", Views.rows(J.a(ctx.workspace(), "users")).stream()
                        .filter(user -> J.s(user, "status").equals("active") && !J.s(user, "id").equals(ctx.uid()))
                        .map(Views::map).toList());
                    WorkspacePage.page(request, response, "access", "Tài khoản và ủy quyền", "access");
                }
                case "/ho-so" -> {
                    JsonObject me = WorkspacePage.find(ctx.workspace(), "users", ctx.uid());
                    request.setAttribute("me", People.member(me, ctx.tasks(), ctx.time()));
                    request.setAttribute("myGrants", Access.grants(
                        Views.rows(J.a(ctx.workspace(), "grants")), ctx.uid(), ctx.time().toLocalDate())
                        .stream().filter(grant -> "in".equals(grant.get("direction"))).toList());
                    request.setAttribute("sessions", WorkspacePage.sessions(ctx.workspace()));
                    WorkspacePage.page(request, response, "profile", "Hồ sơ cá nhân", "profile");
                }
                case "/cai-dat" -> {
                    request.setAttribute("prefs", Views.of(J.o(ctx.workspace(), "prefs")));
                    request.setAttribute("org", Views.of(J.o(ctx.workspace(), "org")));
                    request.setAttribute("supportRequests", Views.of(J.a(ctx.workspace(), "support")));
                    WorkspacePage.page(request, response, "settings", "Cấu hình và tùy chọn", "settings");
                }
                default -> {
                    List<Map<String, Object>> notes = Views.rows(J.a(ctx.workspace(), "notifs")).stream()
                        .sorted(Comparator.comparing((JsonObject note) -> J.s(note, "at")).reversed())
                        .map(Views::map).toList();
                    request.setAttribute("notes", notes);
                    WorkspacePage.page(request, response, "notifications", "Thông báo", "notifs");
                }
            }
        });
    }
}
