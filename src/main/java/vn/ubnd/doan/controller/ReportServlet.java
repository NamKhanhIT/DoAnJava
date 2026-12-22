package vn.ubnd.doan.controller;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import vn.ubnd.doan.model.Charts;
import vn.ubnd.doan.model.KyBaoCao;
import vn.ubnd.doan.model.Reports;
import vn.ubnd.doan.model.Views;
import vn.ubnd.doan.service.J;

/**
 * Phân hệ báo cáo điều hành theo kỳ: KPI theo cán bộ và theo phòng ban, xuất tệp Excel (.xlsx) ở /bao-cao/xuat.
 * Cả hai đường dẫn nhận cùng tham số ky, tu, den, phong, nguoi.
 */
@WebServlet({"/bao-cao", "/bao-cao/xuat"})
public final class ReportServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        WorkspacePage.handle(request, response, ctx -> {
            KyBaoCao period = KyBaoCao.doc(Web.text(request, "ky"), Web.text(request, "tu"), Web.text(request, "den"),
                ctx.time().toLocalDate());
            String dept = Web.text(request, "phong");
            String person = Web.text(request, "nguoi");
            JsonArray tasks = Reports.filter(J.a(ctx.workspace(), "tasks"), J.a(ctx.workspace(), "users"), period, dept, person);
            List<Map<String, Object>> rows = Reports.rows(tasks, ctx.people(), ctx.time());
            List<Map<String, Object>> departments = Reports.departments(tasks, J.a(ctx.workspace(), "depts"),
                J.a(ctx.workspace(), "users"), ctx.time());
            if (request.getServletPath().equals("/bao-cao/xuat")) {
                J.check(ctx.service().may(ctx.session(), "export", null), 403, "FORBIDDEN", "Bạn chưa có quyền xuất báo cáo.");
                byte[] body = Reports.xlsx(rows, departments, Reports.total(rows));
                response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
                response.setHeader("Content-Disposition", "attachment; filename=\"bao-cao-kpi-" + ctx.time().toLocalDate() + ".xlsx\"");
                response.setContentLength(body.length);
                response.getOutputStream().write(body);
                return;
            }
            request.setAttribute("report", rows);
            request.setAttribute("reportDepartments", departments);
            request.setAttribute("reportTotal", Reports.total(rows));
            request.setAttribute("reportGrades", Reports.grades(rows));
            // Hạn mức xuất sắc tính trên cả cơ quan, nên chỉ cảnh báo khi đang xem mọi phòng, mọi người.
            request.setAttribute("seesWholeAgency", dept.isBlank() && person.isBlank()
                && ctx.service().may(ctx.session(), "view", "*"));

            request.setAttribute("period", period);
            request.setAttribute("periods", KyBaoCao.cacKy(ctx.time().toLocalDate()));
            request.setAttribute("reportFilter", Map.of("dept", dept, "person", person));
            request.setAttribute("reportPeople", Views.rows(J.a(ctx.workspace(), "users")).stream()
                .filter(user -> !J.s(user, "role").equals("admin") && (dept.isBlank() || dept.equals(J.s(user, "dept"))))
                .map(user -> Map.of("id", J.s(user, "id"), "name", J.s(user, "name"))).toList());
            List<JsonObject> taskList = Views.rows(tasks);
            request.setAttribute("reportSummary", Reports.summary(Reports.total(rows)));
            request.setAttribute("reportTrend", Charts.trend(taskList, period, ctx.time().toLocalDate()));
            request.setAttribute("reportStatus", Charts.donut(taskList));
            request.setAttribute("reportPriority", Reports.priorities(tasks, ctx.time()));
            request.setAttribute("reportSenders", Reports.senders(incoming(ctx, period, dept)));
            WorkspacePage.page(request, response, "report", "Báo cáo và KPI", "report");
        });
    }

    /** Văn bản đến nhận trong kỳ của phòng đang chọn. */
    private static List<JsonObject> incoming(WorkspacePage.Context ctx, KyBaoCao period, String dept) {
        return Views.rows(J.a(ctx.workspace(), "docs")).stream()
            .filter(doc -> J.s(doc, "dir").equals("in"))
            .filter(doc -> period.khongGioiHan() || period.chua(Views.day(J.s(doc, "received"))))
            .filter(doc -> dept.isBlank() || dept.equals(J.s(ctx.service().documentActions(ctx.session(), doc), "dept")))
            .toList();
    }
}
