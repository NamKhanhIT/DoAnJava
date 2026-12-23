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
            JsonObject status = Web.service(request).invitationStatus(Web.text(request, "token"));
            String st = J.s(status, "state");
            if (st.equals("expired")) { showExpired(request, response, status); return; }
            boolean valid = st.equals("valid");
            request.setAttribute("inviteValid", valid);
            showActivation(request, response, valid ? null
                : "Liên kết kích hoạt không hợp lệ hoặc đã được dùng.", false);
            return;
        }
        if (Web.text(request, "khac").equals("1")) {
            Returning.clear(request, response);
            request.setAttribute("forgetReturning", true);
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
            if (request.getServletPath().equals("/kich-hoat")) {
                try {
                    J.check(browser != null && J.constant((String) browser.getAttribute("loginCsrf"),
                        request.getParameter("csrf")), 403, "CSRF_INVALID", "Vui lòng tải lại trang kích hoạt.");
                    J.check(J.constant(request.getParameter("password"), request.getParameter("password2")), 400,
                        "VALIDATION", "Hai mật khẩu chưa trùng nhau.");
                    service.activate(J.obj("token", Web.text(request, "token"), "password", request.getParameter("password")));
                    showActivation(request, response, null, true);
                } catch (ApiError failure) {
                    response.setStatus(failure.status());
                    if (failure.code().equals("ACTIVATION_EXPIRED"))
                        showExpired(request, response, service.invitationStatus(Web.text(request, "token")));
                    else {
                        JsonObject st = service.invitationStatus(Web.text(request, "token"));
                        request.setAttribute("inviteValid", J.s(st, "state").equals("valid"));
                        showActivation(request, response, failure.getMessage(), false);
                    }
                }
                return;
            }
            J.check(browser != null && J.constant((String) browser.getAttribute("loginCsrf"),
                    request.getParameter("csrf")), 403, "CSRF_INVALID", "Vui lòng tải lại trang đăng nhập.");
            String step = Web.text(request, "step");
            if (step.equals("login")) browser.setAttribute("rememberChoice", request.getParameter("remember"));
            String rememberChoice = (String) browser.getAttribute("rememberChoice");
            JsonObject result;
            if (step.equals("verify")) {
                Object ch = browser.getAttribute("challenge");
                J.check(ch != null, 401, "INVALID_OTP", "Phiên xác minh đã hết hạn. Vui lòng đăng nhập lại.");
                try {
                    result = service.verify(J.obj("challengeId", ch, "code", Web.text(request, "code"),
                        "device", Web.device(request.getHeader("User-Agent"))));
                } catch (ApiError failure) {
                    if (!service.hasLiveChallenge(String.valueOf(ch))) browser.removeAttribute("challenge");
                    throw failure;
                }
            } else if (step.equals("email")) {
                Object ch = browser.getAttribute("challenge");
                J.check(ch != null, 401, "INVALID_OTP", "Phiên xác minh đã hết hạn. Vui lòng đăng nhập lại.");
                result = service.sendLoginCode(String.valueOf(ch), Web.text(request, "email"));
            } else {
                J.check(step.equals("login"), 400, "VALIDATION", "Bước đăng nhập không hợp lệ.");
                if (!Returning.emailLooksValid(Web.text(request, "email"))) {
                    response.setStatus(400);
                    request.setAttribute("emailInvalid", true);
                    request.setAttribute("emailValue", Web.text(request, "email"));
                    showLogin(request, response, null);
                    return;
                }
                result = service.login(J.obj("email", Web.text(request, "email"),
                    "password", request.getParameter("password"), "remember", request.getParameter("remember") != null,
                    "device", Web.device(request.getHeader("User-Agent"))));
            }
            if (!result.has("cookie")) {
                JsonObject otp = J.o(result, "result");
                browser.setAttribute("challenge", J.s(otp, "challengeId"));
                if (J.b(otp, "askEmail")) {
                    request.setAttribute("emailStep", true);
                    showLogin(request, response, null);
                    return;
                }
                request.setAttribute("demoOtp", J.s(otp, "demoOtp"));
                // Có email đã xác minh thì mã gửi về đó, không hiện trên màn hình
                browser.setAttribute("mailedTo", J.s(otp, "demoOtp").isBlank() ? J.s(otp, "maskedEmail") : "");
                showLogin(request, response, null);
                return;
            }
            browser.invalidate();
            Web.setSessionCookie(request, response, J.s(result, "cookie"), Math.toIntExact(J.n(result, "maxAge")));
            JsonObject user = J.o(J.o(result, "result"), "user");
            if (Returning.keepsReturning(rememberChoice))
                Returning.remember(request, response, J.s(user, "name"), J.s(user, "email"));
            else Returning.clear(request, response);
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
        request.setAttribute("pageTitle", "Kích hoạt tài khoản");
        request.setAttribute("pageDescription", "Kích hoạt tài khoản nội bộ trên phần mềm Hành chính số.");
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
        // Nhập sai email thì ở lại bước nhập email, trừ khi đã quá giờ
        if (error != null && Web.text(request, "step").equals("email")
            && Web.service(request).hasLiveChallenge((String) session.getAttribute("challenge"))) request.setAttribute("emailStep", true);
        request.setAttribute("mailedTo", session.getAttribute("mailedTo"));
        request.setAttribute("shared", Web.service(request).isShared());
        request.setAttribute("errorMessage", error);
        request.setAttribute("returning", request.getAttribute("forgetReturning") == null ? Returning.read(request) : null);
        request.setAttribute("pageTitle", "Đăng nhập");
        request.setAttribute("pageDescription",
            "Đăng nhập phần mềm Hành chính số do Nguyễn Nam Khánh phát triển.");
        Web.view(request, response, "login");
    }

    // Trang báo liên kết kích hoạt đã hết hạn
    private void showExpired(HttpServletRequest request, HttpServletResponse response, JsonObject status)
            throws ServletException, IOException {
        request.setAttribute("expired", true);
        request.setAttribute("expiredEmail", J.s(status, "email"));
        request.setAttribute("sentAt", Returning.vnTime(J.n(status, "sentEpoch")));
        request.setAttribute("expiresAt", Returning.vnTime(J.n(status, "expiresEpoch")));
        request.setAttribute("pageTitle", "Liên kết kích hoạt đã hết hạn");
        request.setAttribute("pageDescription", "Liên kết kích hoạt tài khoản phần mềm Hành chính số đã hết hiệu lực.");
        Web.view(request, response, "activate");
    }
}
