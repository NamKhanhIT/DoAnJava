package vn.ubnd.doan.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import vn.ubnd.doan.filter.PublicRoutes;

/** Các trang công khai giới thiệu phần mềm và công bố chính sách minh bạch. */
@WebServlet({PublicRoutes.LANDING, PublicRoutes.POLICY})
public final class PublicServlet extends HttpServlet {
    private static final String LANDING_DESC =
        "Phần mềm Quản lý công vụ do Nguyễn Nam Khánh phát triển, cung cấp giải pháp quản lý văn bản, công việc và lịch công tác định hướng triển khai cho các đơn vị cấp xã.";
    private static final String POLICY_DESC =
        "Chính sách bảo mật và cam kết minh bạch của Phần mềm Quản lý công vụ do Nguyễn Nam Khánh phát triển và vận hành tại phanmemcongvu.com.";

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        boolean policy = PublicRoutes.POLICY.equals(request.getServletPath());
        request.setAttribute("publicPage", true);
        request.setAttribute("publicNav", policy ? "policy" : "landing");
        request.setAttribute("pageTitle", policy ? "Chính sách và Minh bạch" : "Giới thiệu");
        request.setAttribute("pageDescription", policy ? POLICY_DESC : LANDING_DESC);
        Web.view(request, response, policy ? "policy" : "landing");
    }
}
