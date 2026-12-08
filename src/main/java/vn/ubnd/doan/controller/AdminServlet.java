package vn.ubnd.doan.controller;

import com.google.gson.JsonObject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Comparator;
import vn.ubnd.doan.model.Views;
import vn.ubnd.doan.service.J;

/** Khu quản trị nền tảng: danh sách các xã, yêu cầu hỗ trợ có thời hạn và nhật ký vận hành. */
@WebServlet({"/quan-tri", "/quan-tri/ho-tro", "/quan-tri/nhat-ky"})
public final class AdminServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        WorkspacePage.handle(request, response, ctx -> {
            J.check(ctx.admin(), 403, "FORBIDDEN", "Khu này chỉ dành cho đội vận hành nền tảng.");
            request.setAttribute("communes", Views.of(J.a(ctx.workspace(), "communes")));
            request.setAttribute("supportRequests", Views.of(J.a(ctx.workspace(), "support")));
            request.setAttribute("logs", Views.rows(J.a(ctx.workspace(), "logs")).stream()
                .sorted(Comparator.comparing((JsonObject log) -> J.s(log, "at")).reversed()).map(Views::map).toList());
            String path = request.getServletPath();
            request.setAttribute("adminTab", path.endsWith("ho-tro") ? "support" : path.endsWith("nhat-ky") ? "logs" : "communes");
            WorkspacePage.page(request, response, "admin", "Khu quản trị nền tảng", "admin");
        });
    }
}
