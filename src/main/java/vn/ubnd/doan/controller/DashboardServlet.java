package vn.ubnd.doan.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Locale;
import vn.ubnd.doan.model.Assistant;
import vn.ubnd.doan.model.Dashboard;
import vn.ubnd.doan.model.TaskBoard;
import vn.ubnd.doan.model.Views;
import vn.ubnd.doan.service.J;

/** Màn hình tổng quan, tìm kiếm toàn hệ thống, trợ lý hỏi nhanh và hướng dẫn sử dụng. */
@WebServlet({"", "/tim-kiem", "/tro-ly", "/huong-dan"})
public final class DashboardServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        WorkspacePage.handle(request, response, ctx -> {
            switch (request.getServletPath()) {
                case "/tim-kiem" -> {
                    J.check(!ctx.admin(), 403, "FORBIDDEN", "Khu tìm kiếm nghiệp vụ chỉ dành cho cán bộ đơn vị.");
                    String query = Web.text(request, "q");
                    String needle = query.toLowerCase(Locale.ROOT);
                    if (needle.length() >= 2) {
                        request.setAttribute("foundTasks", ctx.tasks().stream()
                            .filter(task -> (J.s(task, "title") + " " + J.s(task, "code") + " " + J.s(task, "desc"))
                                .toLowerCase(Locale.ROOT).contains(needle))
                            .limit(20).map(task -> TaskBoard.decorate(task, ctx.time())).toList());
                        request.setAttribute("foundDocs", Views.rows(J.a(ctx.workspace(), "docs")).stream()
                            .filter(doc -> (J.s(doc, "no") + " " + J.s(doc, "title") + " " + J.s(doc, "issuer") + " "
                                + J.s(doc, "to") + " " + J.s(doc, "summary")).toLowerCase(Locale.ROOT).contains(needle))
                            .limit(20).map(Views::map).toList());
                        request.setAttribute("foundEvents", Views.rows(J.a(ctx.workspace(), "events")).stream()
                            .filter(event -> (J.s(event, "title") + " " + J.s(event, "place") + " " + J.s(event, "desc"))
                                .toLowerCase(Locale.ROOT).contains(needle))
                            .limit(20).map(Views::map).toList());
                        request.setAttribute("foundUsers", Views.rows(J.a(ctx.workspace(), "users")).stream()
                            .filter(user -> !J.s(user, "role").equals("admin") && (J.s(user, "name") + " " + J.s(user, "title")
                                + " " + J.s(user, "email")).toLowerCase(Locale.ROOT).contains(needle))
                            .limit(20).map(Views::map).toList());
                    }
                    request.setAttribute("query", query);
                    WorkspacePage.page(request, response, "search", "Tìm kiếm", "search");
                }
                case "/tro-ly" -> {
                    J.check(!ctx.admin(), 403, "FORBIDDEN", "Trợ lý nghiệp vụ chỉ dành cho cán bộ đơn vị.");
                    request.setAttribute("questions", Assistant.QUESTIONS);
                    request.setAttribute("asked", Web.text(request, "hoi"));
                    request.setAttribute("assistantQuery", Web.text(request, "q"));
                    request.setAttribute("answer", Assistant.answer(
                        Web.text(request, "hoi"), Web.text(request, "q"), ctx.workspace(), ctx.uid(), ctx.time()));
                    WorkspacePage.page(request, response, "assistant", "Trợ lý hỏi nhanh", "assistant");
                }
                case "/huong-dan" -> WorkspacePage.page(request, response, "guide", "Hướng dẫn sử dụng", "guide");
                default -> {
                    if (ctx.admin()) {
                        Web.redirect(request, response, "/quan-tri");
                        return;
                    }
                    request.setAttribute("board", Dashboard.build(ctx.workspace(), ctx.uid(), ctx.time()));
                    WorkspacePage.page(request, response, "home", "Tổng quan", "home");
                }
            }
        });
    }
}
