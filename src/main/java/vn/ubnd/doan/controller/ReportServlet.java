package vn.ubnd.doan.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import vn.ubnd.doan.model.Reports;
import vn.ubnd.doan.service.J;

/** Phân hệ báo cáo điều hành, tính KPI và xuất CSV. */
@WebServlet({"/bao-cao", "/bao-cao/xuat"})
public final class ReportServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        WorkspacePage.handle(request, response, ctx -> {
            List<Map<String, Object>> rows = Reports.rows(J.a(ctx.workspace(), "tasks"), ctx.people(), ctx.time());
            if (request.getServletPath().equals("/bao-cao/xuat")) {
                J.check(ctx.service().may(ctx.session(), "export", null), 403, "FORBIDDEN", "Bạn chưa có quyền xuất báo cáo.");
                byte[] body = ("\uFEFF" + Reports.csv(rows, Reports.total(rows))).getBytes(StandardCharsets.UTF_8);
                response.setContentType("text/csv; charset=UTF-8");
                response.setHeader("Content-Disposition", "attachment; filename=\"bao-cao-kpi-" + ctx.time().toLocalDate() + ".csv\"");
                response.setContentLength(body.length);
                response.getOutputStream().write(body);
                return;
            }
            request.setAttribute("report", rows);
            request.setAttribute("reportTotal", Reports.total(rows));
            WorkspacePage.page(request, response, "report", "Báo cáo và KPI", "report");
        });
    }
}
