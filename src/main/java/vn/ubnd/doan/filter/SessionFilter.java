package vn.ubnd.doan.filter;

import com.google.gson.JsonObject;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Set;
import vn.ubnd.doan.controller.Web;
import vn.ubnd.doan.service.ApiError;
import vn.ubnd.doan.service.J;
import vn.ubnd.doan.service.WorkspaceService;

@WebFilter("/*")
public final class SessionFilter implements Filter {
    private static final Set<String> LOCAL = Set.of("localhost", "127.0.0.1", "::1", "[::1]", "0:0:0:0:0:0:0:1");

    @Override
    public void doFilter(ServletRequest input, ServletResponse output, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) input;
        HttpServletResponse response = (HttpServletResponse) output;
        request.setCharacterEncoding("UTF-8");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("Referrer-Policy", "same-origin");
        response.setHeader("Content-Security-Policy",
            "default-src 'self'; img-src 'self' blob:; frame-src 'self' blob:; object-src 'none'; frame-ancestors 'none'; base-uri 'self'; form-action 'self'");
        WorkspaceService service = Web.service(request);
        if (service == null) {
            Web.error(request, response, 503, "Trang đang khởi động, vui lòng đợi ít phút.");
            return;
        }
        if (service.isShared() && !request.isSecure()) {
            Web.error(request, response, 403, "Hãy dùng địa chỉ bắt đầu bằng https://.");
            return;
        }
        if (!service.isShared()
                && (!LOCAL.contains(request.getServerName()) || !LOCAL.contains(request.getRemoteAddr()))) {
            Web.error(request, response, 403, "Địa chỉ này dùng cấu hình chạy trên máy cá nhân.");
            return;
        }
        String path = request.getServletPath();
        if (PublicRoutes.isStaticAsset(path)) {
            response.setHeader("Cache-Control", PublicRoutes.assetCache(request.getParameter("v") != null));
            chain.doFilter(request, response);
            return;
        }
        boolean reading = request.getMethod().equals("GET") || request.getMethod().equals("HEAD");
        if (PublicRoutes.isPublicContent(path)) {
            response.setHeader("Cache-Control", PublicRoutes.cacheControl(path, false, reading));
            chain.doFilter(request, response);
            return;
        }
        if (PublicRoutes.isAuthOrHealth(path)) {
            response.setHeader("Cache-Control", PublicRoutes.cacheControl(path, false, reading));
            chain.doFilter(request, response);
            return;
        }
        boolean root = PublicRoutes.isRoot(path);
        if (root) {
            response.setHeader("Vary", "Cookie");
        }
        try {
            JsonObject session = service.authenticateToken(Web.cookie(request, Web.AUTH_COOKIE));
            response.setHeader("Cache-Control", PublicRoutes.cacheControl(path, true));
            if (!reading) {
                J.check(J.constant(J.s(session, "csrf"), request.getParameter("csrf")), 403,
                    "CSRF_INVALID", "Phiên xác thực thao tác không hợp lệ.");
            }
            request.setAttribute(Web.SESSION_ATTRIBUTE, session);
        } catch (ApiError failure) {
            if (reading && failure.status() == 401) {
                if (root) {
                    response.setHeader("Cache-Control", PublicRoutes.cacheControl(path, false));
                    request.getRequestDispatcher("/gioi-thieu").forward(request, response);
                } else {
                    response.setHeader("Cache-Control", "no-store");
                    Web.redirect(request, response, "/dang-nhap");
                }
            } else {
                response.setHeader("Cache-Control", "no-store");
                Web.error(request, response, failure);
            }
            return;
        } catch (IllegalStateException oversized) {
            response.setHeader("Cache-Control", "no-store");
            Web.error(request, response, 413, "Tệp vượt giới hạn tải lên.");
            return;
        }
        chain.doFilter(request, response);
    }
}
