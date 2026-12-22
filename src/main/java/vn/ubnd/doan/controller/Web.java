package vn.ubnd.doan.controller;

import com.google.gson.JsonObject;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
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
        if (guiNgam(request)) {
            response.setHeader("X-Den", request.getContextPath() + path);
            return;
        }
        response.setStatus(HttpServletResponse.SC_SEE_OTHER);
        response.setHeader("Location", request.getContextPath() + path);
    }

    // Form gửi bằng app.js: trả đường dẫn hoặc câu báo lỗi trong header thay cho cả trang
    private static boolean guiNgam(HttpServletRequest request) {
        return request.getHeader("X-Gui-Ngam") != null;
    }

    // Tên dễ nhận ra của nơi đăng nhập, ví dụ "Edge trên Windows"
    static String device(String userAgent) {
        String ua = userAgent == null ? "" : userAgent;
        String trinhDuyet = ua.contains("Edg") ? "Edge" : ua.contains("coc_coc") ? "Cốc Cốc" : ua.contains("OPR/") ? "Opera"
            : ua.contains("Firefox") ? "Firefox" : ua.contains("Chrome") ? "Chrome" : ua.contains("Safari") ? "Safari"
                : "Trình duyệt";
        String may = ua.contains("Android") ? "Android" : ua.contains("iPhone") ? "iPhone" : ua.contains("iPad") ? "iPad"
            : ua.contains("Windows") ? "Windows" : ua.contains("Mac OS") ? "máy Mac" : ua.contains("Linux") ? "Linux" : "";
        return may.isEmpty() ? trinhDuyet : trinhDuyet + " trên " + may;
    }

    static String successMessage(String action) {
        if (action.startsWith("delete") || action.startsWith("remove")) return "Đã xóa thành công.";
        if (action.startsWith("update")) return "Đã cập nhật thành công.";
        if (action.equals("createTicket")) return "Đã gửi. Bạn sẽ được báo khi có trả lời.";
        if (action.startsWith("create") || action.startsWith("add") || List.of("registerIncoming", "attachTaskFile").contains(action)) {
            return "Đã thêm thành công.";
        }
        return switch (action) {
            case "markAllRead" -> "Đã đánh dấu tất cả thông báo là đã đọc.";
            case "markRead" -> "Đã đánh dấu thông báo là đã đọc.";
            case "inviteUser", "inviteLeader", "inviteAdmin" -> "Đã tạo lời mời.";
            case "replyTicket" -> "Đã gửi trả lời.";
            case "assignTicket" -> "Đã chuyển người xử lý.";
            case "rateTicket" -> "Cảm ơn bạn đã chấm điểm.";
            case "adminRequest" -> "Đã gửi yêu cầu xem dữ liệu.";
            case "saveDept" -> "Đã lưu phòng ban.";
            case "closeDept" -> "Đã ngừng dùng phòng ban.";
            case "openDept" -> "Đã mở lại phòng ban.";
            case "lockUser" -> "Đã khóa tài khoản.";
            case "unlockUser" -> "Đã mở khóa tài khoản.";
            case "logoutUser" -> "Đã đăng xuất tài khoản khỏi mọi thiết bị.";
            case "logoutOthers" -> "Đã đăng xuất khỏi các nơi khác.";
            case "urgeTask" -> "Đã nhắc khẩn. Việc này đứng đầu danh sách của người phụ trách.";
            case "cancelEvent" -> "Đã hủy lịch công tác.";
            case "revokeGrant", "revokeSession", "revokeSupport" -> "Đã thu hồi thành công.";
            case "saveProfile" -> "Đã lưu hồ sơ cá nhân.";
            case "saveConclusion" -> "Đã lưu bản nháp.";
            case "assignConclusion" -> "Đã giao các công việc.";
            case "routeDocument" -> "Đã chuyển văn bản.";
            case "closeDocument" -> "Đã kết thúc văn bản.";
            case "rejectTask" -> "Đã báo lại người giao.";
            default -> "Đã lưu thay đổi.";
        };
    }

    static void success(HttpServletRequest request, String action) {
        message(request, successMessage(action));
    }

    static void message(HttpServletRequest request, String text) {
        request.getSession().setAttribute("successMessage", text);
    }

    public static void view(HttpServletRequest request, HttpServletResponse response, String page)
            throws IOException, ServletException {
        request.setAttribute("huongDan", vn.ubnd.doan.model.HuongDan.cua(page));
        var browser = request.getSession(false);
        if (browser != null && session(request) != null && !page.equals("error")) {
            synchronized (browser) {
                request.setAttribute("successMessage", browser.getAttribute("successMessage"));
                browser.removeAttribute("successMessage");
            }
        }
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
        if (guiNgam(request)) {
            response.setHeader("X-Loi", urlPart(message));
            return;
        }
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
