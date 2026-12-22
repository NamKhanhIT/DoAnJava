package vn.ubnd.doan.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;
import vn.ubnd.doan.model.Agenda;
import vn.ubnd.doan.model.Views;
import vn.ubnd.doan.service.J;

/**
 * Phân hệ lịch công tác: xem theo ngày/tuần/tháng/danh sách và chi tiết sự kiện.
 * Tạo, sửa, hủy và phản hồi lịch vẫn gửi qua /thao-tac (WorkflowServlet); sau khi lưu, hệ thống quay về
 * /lich/chi-tiet, nơi trang chi tiết hiện cảnh báo nếu lịch vừa tạo hoặc sửa bị trùng giờ.
 */
@WebServlet({"/lich", "/lich/chi-tiet"})
public final class CalendarServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        WorkspacePage.handle(request, response, ctx -> {
            request.setAttribute("rsvp", Agenda.RSVP);
            if (request.getServletPath().equals("/lich/chi-tiet")) {
                // Lịch riêng tư của người khác trả 404 giống như không tồn tại, không để lộ tiêu đề hay giờ họp.
                Map<String, Object> event = Agenda.detail(
                    Views.rows(J.a(ctx.workspace(), "events")), Web.text(request, "id"), ctx.uid());
                J.check(event != null, 404, "NOT_FOUND", "Không tìm thấy lịch trong phạm vi của bạn.");
                request.setAttribute("event", event);
                String id = Web.text(request, "id");
                ConclusionPage.prepare(request, ctx, ctx.service().eventActions(ctx.session(),
                    WorkspacePage.find(ctx.workspace(), "events", id)), "event", id);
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
