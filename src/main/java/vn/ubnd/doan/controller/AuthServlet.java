package vn.ubnd.doan.controller;

import com.google.gson.JsonObject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import vn.ubnd.doan.service.ApiError;
import vn.ubnd.doan.service.J;
import vn.ubnd.doan.service.WorkspaceService;

@WebServlet({"/dang-nhap", "/dang-xuat", "/kich-hoat"})
public final class AuthServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        if (request.getServletPath().equals("/kich-hoat")) {
            showActivation(request, response, null, false);
            return;
        }
        if (!request.getServletPath().equals("/dang-nhap")) {
            response.sendError(405);
            return;
        }
        showLogin(request, response, null);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        WorkspaceService service = Web.service(request);
        try {
            if (request.getServletPath().equals("/dang-xuat")) {
                service.logout(Web.session(request));
                Web.setSessionCookie(request, response, "", 0);
                HttpSession session = request.getSession(false);
                if (session != null) session.invalidate();
                Web.redirect(request, response, "/dang-nhap");
                return;
            }
            HttpSession browser = request.getSession(false);
            J.check(browser != null && J.constant((String) browser.getAttribute("loginCsrf"),
                    request.getParameter("csrf")), 403, "CSRF_INVALID", "Vui lòng tải lại trang đăng nhập.");
            if (request.getServletPath().equals("/kich-hoat")) {
                try {
                    J.check(J.constant(request.getParameter("password"), request.getParameter("password2")), 400,
                        "VALIDATION", "Hai mật khẩu chưa trùng nhau.");
                    service.activate(J.obj("token", Web.text(request, "token"), "password", request.getParameter("password")));
                    showActivation(request, response, null, true);
                } catch (ApiError failure) {
                    response.setStatus(failure.status());
                    showActivation(request, response, failure.getMessage(), false);
                }
                return;
            }
            String step = Web.text(request, "step");
            JsonObject result;
            if (step.equals("verify") && !service.isShared()) {
                result = service.verify(J.obj("challengeId", browser.getAttribute("challenge"),
                    "code", Web.text(request, "code")));
            } else {
                J.check(step.equals("login"), 400, "VALIDATION", "Bước đăng nhập không hợp lệ.");
                result = service.login(J.obj("email", Web.text(request, "email"),
                    "password", request.getParameter("password"), "remember", request.getParameter("remember") != null));
            }
            if (!result.has("cookie")) {
                JsonObject otp = J.o(result, "result");
                browser.setAttribute("challenge", J.s(otp, "challengeId"));
                request.setAttribute("demoOtp", J.s(otp, "demoOtp"));
                showLogin(request, response, null);
                return;
            }
            browser.invalidate();
            Web.setSessionCookie(request, response, J.s(result, "cookie"), Math.toIntExact(J.n(result, "maxAge")));
            Web.redirect(request, response, "/");
        } catch (ApiError failure) {
            response.setStatus(failure.status());
            showLogin(request, response, failure.getMessage());
        } catch (Exception failure) {
            getServletContext().log("Lỗi đăng nhập bản demo.", failure);
            Web.error(request, response, 500, "Chưa hoàn tất đăng nhập.");
        }
    }

    private void showActivation(HttpServletRequest request, HttpServletResponse response, String error, boolean done)
            throws ServletException, IOException {
        HttpSession session = request.getSession();
        if (session.getAttribute("loginCsrf") == null) session.setAttribute("loginCsrf", J.token());
        request.setAttribute("csrf", session.getAttribute("loginCsrf"));
        request.setAttribute("token", Web.text(request, "token"));
        request.setAttribute("errorMessage", error);
        request.setAttribute("activated", done);
        Web.view(request, response, "activate");
    }

    private void showLogin(HttpServletRequest request, HttpServletResponse response, String error)
            throws ServletException, IOException {
        HttpSession session = request.getSession();
        if (session.getAttribute("loginCsrf") == null) {
            session.setAttribute("loginCsrf", J.token());
        }
        request.setAttribute("csrf", session.getAttribute("loginCsrf"));
        request.setAttribute("otpStep", request.getAttribute("demoOtp") != null || (error != null
            && Web.text(request, "step").equals("verify") && session.getAttribute("challenge") != null));
        request.setAttribute("shared", Web.service(request).isShared());
        request.setAttribute("errorMessage", error);
        Web.view(request, response, "login");
    }
}
