package vn.ubnd.doan.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import vn.ubnd.doan.model.Agenda;
import vn.ubnd.doan.model.Assistant;
import vn.ubnd.doan.model.Dashboard;
import vn.ubnd.doan.model.TaskBoard;
import vn.ubnd.doan.model.Views;
import vn.ubnd.doan.service.J;

// Màn hình tổng quan, việc cần xử lý, tìm kiếm toàn hệ thống
@WebServlet({"", "/viec-can-xu-ly", "/tim-kiem", "/tro-ly", "/tro-ly/hoi", "/huong-dan"})
public final class DashboardServlet extends HttpServlet {
    public record Hit(String kind, String text, Map<String, Object> row) {}

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        WorkspacePage.handle(request, response, ctx -> {
            switch (request.getServletPath()) {
                case "/viec-can-xu-ly" -> {
                    J.check(!ctx.admin(), 403, "FORBIDDEN", "Trang này chỉ dành cho cán bộ đơn vị.");
                    request.setAttribute("board", board(ctx));
                    WorkspacePage.page(request, response, "can-xu-ly", "Việc cần xử lý", "home");
                }
                case "/tim-kiem" -> {
                    J.check(!ctx.admin(), 403, "FORBIDDEN", "Khu tìm kiếm nghiệp vụ chỉ dành cho cán bộ đơn vị.");
                    List<Hit> hits = new ArrayList<>();
                    if (Web.text(request, "q").length() >= 2) {
                        for (var t : ctx.tasks()) {
                            hits.add(new Hit("viec", J.s(t, "title") + " " + J.s(t, "code") + " " + J.s(t, "desc"),
                                TaskBoard.decorate(t, ctx.time())));
                        }
                        for (var d : Views.rows(J.a(ctx.workspace(), "docs"))) {
                            hits.add(new Hit("van-ban", J.s(d, "no") + " " + J.s(d, "title") + " "
                                + J.s(d, "issuer") + " " + J.s(d, "to") + " " + J.s(d, "summary"), Views.map(d)));
                        }
                        for (var e : Views.rows(J.a(ctx.workspace(), "events"))) {
                            if (!Agenda.visible(e, ctx.uid())) continue;   // lịch cá nhân của người khác không hiện khi tìm
                            hits.add(new Hit("lich", J.s(e, "title") + " " + J.s(e, "place") + " " + J.s(e, "desc"),
                                Views.map(e)));
                        }
                        for (var p : Views.rows(J.a(ctx.workspace(), "users"))) {
                            if (J.s(p, "role").equals("admin")) continue;
                            hits.add(new Hit("can-bo", J.s(p, "name") + " " + J.s(p, "title") + " " + J.s(p, "email"),
                                Views.map(p)));
                        }
                    }
                    var listing = ListPage.from(request, hits, Hit::text, List.of(
                        new ListPage.Choice<>("viec", "Công việc", h -> h.kind().equals("viec")),
                        new ListPage.Choice<>("van-ban", "Văn bản", h -> h.kind().equals("van-ban")),
                        new ListPage.Choice<>("lich", "Lịch công tác", h -> h.kind().equals("lich")),
                        new ListPage.Choice<>("can-bo", "Cán bộ", h -> h.kind().equals("can-bo"))), 10, 2);
                    request.setAttribute("listing", listing);
                    request.setAttribute("query", listing.query());
                    WorkspacePage.page(request, response, "search", "Tìm kiếm", "search");
                }
                case "/tro-ly" -> {
                    J.check(!ctx.admin(), 403, "FORBIDDEN", "Trợ lý nghiệp vụ chỉ dành cho cán bộ đơn vị.");
                    checkAssistant(request);
                    // Trang trợ lý, câu trả lời lấy qua /tro-ly/hoi
                    request.setAttribute("cards", Assistant.CARDS);
                    request.setAttribute("groups", Assistant.GROUPS);
                    request.setAttribute("counts", Assistant.counts(ctx.workspace(), ctx.uid(), ctx.time()));
                    request.setAttribute("asked", Web.text(request, "hoi"));
                    request.setAttribute("group", Assistant.group(Web.text(request, "nhom")));
                    request.setAttribute("astQuery", Web.text(request, "q"));
                    WorkspacePage.page(request, response, "assistant", "Trợ lý", "assistant");
                }
                case "/tro-ly/hoi" -> {
                    J.check(!ctx.admin(), 403, "FORBIDDEN", "Trợ lý nghiệp vụ chỉ dành cho cán bộ đơn vị.");
                    checkAssistant(request);
                    Map<String, Object> answer = Assistant.answer(Web.text(request, "hoi"), Web.text(request, "q"),
                        Assistant.group(Web.text(request, "nhom")), ctx.workspace(), ctx.uid(), ctx.time());
                    response.setContentType("application/json; charset=UTF-8");
                    response.setHeader("Cache-Control", "no-store");
                    if (answer == null) response.setStatus(400);
                    response.getWriter().write(J.GSON.toJson(answer == null
                        ? Map.of("error", "Câu hỏi cần ít nhất 2 ký tự.") : answer));
                }
                case "/huong-dan" -> WorkspacePage.page(request, response, "guide", "Hướng dẫn", "guide");
                default -> {
                    if (ctx.admin()) {
                        Web.redirect(request, response, "/quan-tri");
                        return;
                    }
                    request.setAttribute("board", board(ctx));
                    WorkspacePage.page(request, response, "home", "Tổng quan", "home");
                }
            }
        });
    }

    private static void checkAssistant(HttpServletRequest request) {
        J.check(Boolean.TRUE.equals(request.getAttribute("assistantOn")), 403, "FORBIDDEN", "Đơn vị đang tắt trợ lý.");
    }

    private static Map<String, Object> board(WorkspacePage.Context ctx) {
        return Dashboard.build(ctx.workspace(), ctx.uid(), ctx.service().may(ctx.session(), "assign", null), ctx.time());
    }
}
