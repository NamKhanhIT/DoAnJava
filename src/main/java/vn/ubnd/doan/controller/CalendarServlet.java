package vn.ubnd.doan.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import vn.ubnd.doan.model.Agenda;
import vn.ubnd.doan.model.Views;
import vn.ubnd.doan.service.J;

/** Phân hệ lịch công tác: xem theo ngày/tuần/tháng/danh sách và chi tiết sự kiện. */
@WebServlet({"/lich", "/lich/chi-tiet"})
public final class CalendarServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        WorkspacePage.handle(request, response, ctx -> {
            if (request.getServletPath().equals("/lich/chi-tiet")) {
                request.setAttribute("event", Views.of(WorkspacePage.find(ctx.workspace(), "events", Web.text(request, "id"))));
                WorkspacePage.page(request, response, "event-detail", "Chi tiết lịch", "calendar");
                return;
            }
            Agenda.Filter filter = Agenda.Filter.from(request::getParameter, ctx.time().toLocalDate());
            request.setAttribute("cal", Agenda.view(
                Views.rows(J.a(ctx.workspace(), "events")), ctx.tasks(), filter, ctx.uid(), ctx.time()));
            WorkspacePage.page(request, response, "calendar", "Lịch công tác", "calendar");
        });
    }
}
