package vn.ubnd.doan.controller;

import com.google.gson.JsonObject;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import vn.ubnd.doan.config.DemoApplication;
import vn.ubnd.doan.service.ApiError;
import vn.ubnd.doan.service.WorkspaceService;

public final class Web {
    public static final String AUTH_COOKIE = "ubnd_doan_session";
    public static final String SESSION_ATTRIBUTE = "workspaceSession";

    private Web() {}

    public static WorkspaceService service(HttpServletRequest request) {
        return DemoApplication.service(request.getServletContext());
    }

    public static JsonObject session(HttpServletRequest request) {
        return (JsonObject) request.getAttribute(SESSION_ATTRIBUTE);
    }

    public static String text(HttpServletRequest request, String name) {
        String value = request.getParameter(name);
        return value == null ? "" : value.trim();
    }

    public static String urlPart(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }

    public static void redirect(HttpServletRequest request, HttpServletResponse response, String path) {
        response.setStatus(HttpServletResponse.SC_SEE_OTHER);
        response.setHeader("Location", request.getContextPath() + path);
    }

    public static void view(HttpServletRequest request, HttpServletResponse response, String page)
            throws IOException, ServletException {
        response.setContentType("text/html; charset=UTF-8");
        request.getRequestDispatcher("/WEB-INF/views/" + page + ".jsp").forward(request, response);
    }

    public static void error(HttpServletRequest request, HttpServletResponse response, ApiError error)
            throws IOException, ServletException {
        error(request, response, error.status(), error.getMessage());
    }

    public static void error(HttpServletRequest request, HttpServletResponse response, int status, String message)
            throws IOException, ServletException {
        response.setStatus(status);
        request.setAttribute("status", status);
        request.setAttribute("errorMessage", message);
        view(request, response, "error");
    }

    public static String cookie(HttpServletRequest request, String name) {
        Cookie[] cookies = request.getCookies();
        if (cookies != null) {
            for (Cookie cookie : cookies) {
                if (cookie.getName().equals(name)) return cookie.getValue();
            }
        }
        return "";
    }

    public static void setSessionCookie(HttpServletRequest request, HttpServletResponse response, String token, int age) {
        Cookie cookie = new Cookie(AUTH_COOKIE, token);
        String context = request.getContextPath();
        cookie.setPath(context.isEmpty() ? "/" : context);
        cookie.setMaxAge(age);
        cookie.setHttpOnly(true);
        cookie.setSecure(request.isSecure());
        cookie.setAttribute("SameSite", "Lax");
        response.addCookie(cookie);
    }
}
