package vn.ubnd.doan.filter;

// Danh sách đường dẫn công khai
public final class PublicRoutes {
    public static final String LANDING = "/gioi-thieu";
    public static final String POLICY = "/chinh-sach";
    public static final String HEALTH = "/api/health";

    private PublicRoutes() {}

    public static boolean isStaticAsset(String path) {
        return path != null && path.startsWith("/assets/");
    }

    // Trang và tệp công khai thuần, không phụ thuộc phiên đăng nhập
    public static boolean isPublicContent(String path) {
        return LANDING.equals(path) || POLICY.equals(path) || "/robots.txt".equals(path);
    }

    // Điểm xác thực và kiểm tra trạng thái không yêu cầu phiên trước
    public static boolean isAuthOrHealth(String path) {
        return "/dang-nhap".equals(path) || "/kich-hoat".equals(path) || HEALTH.equals(path);
    }

    // Trang chủ khi chưa và đã đăng nhập
    public static boolean isRoot(String path) {
        return path == null || path.isEmpty() || "/".equals(path);
    }

    // Giá trị header Cache-Control phù hợp cho từng loại đường dẫn và phương thức HTTP
    public static String cacheControl(String path, boolean authenticated, boolean reading) {
        if (!reading) return "no-store";
        if (isPublicContent(path)) return "public, max-age=300";
        if (isRoot(path) && !authenticated) return "private, no-cache";
        return "no-store";
    }

    public static String cacheControl(String path, boolean authenticated) {
        return cacheControl(path, authenticated, true);
    }
}
