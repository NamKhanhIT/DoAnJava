package vn.ubnd.doan.controller;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import vn.ubnd.doan.filter.PublicRoutes;

@WebServlet(PublicRoutes.HEALTH)
public final class HealthServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setContentType("application/json; charset=UTF-8");
        response.getWriter().write("{\"ok\":true,\"service\":\"doan\",\"runtime\":\"servlet-jsp\"}");
    }
}
