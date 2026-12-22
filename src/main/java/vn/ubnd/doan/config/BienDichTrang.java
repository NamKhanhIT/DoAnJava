package vn.ubnd.doan.config;

import jakarta.servlet.ServletContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.lang.reflect.Proxy;
import java.util.Collections;
import java.util.Enumeration;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

// Biên dịch sẵn các trang JSP ở nền sau khi khởi động, để người mở trang đầu tiên không phải đợi
final class BienDichTrang {
    private static final String THU_MUC = "/WEB-INF/views/";

    private BienDichTrang() {}

    static ExecutorService chayNen(ServletContext context) {
        ExecutorService nen = Executors.newFixedThreadPool(3, viec -> {
            Thread thread = new Thread(viec, "bien-dich-trang");
            thread.setDaemon(true);
            return thread;
        });
        for (String trang : context.getResourcePaths(THU_MUC)) {
            if (trang.endsWith(".jsp")) nen.execute(() -> bienDich(context, trang));
        }
        nen.shutdown();
        return nen;
    }

    // Tham số jsp_precompile bảo máy chủ chỉ biên dịch, không chạy trang
    private static void bienDich(ServletContext context, String trang) {
        try {
            context.getRequestDispatcher(trang).include(gia(HttpServletRequest.class, context),
                gia(HttpServletResponse.class, context));
        } catch (Exception failure) {
            context.log("Chưa biên dịch sẵn được " + trang, failure);
        }
    }

    // Yêu cầu rỗng, vì lúc này chưa có người dùng nào mở trang
    private static <T> T gia(Class<T> kieu, ServletContext context) {
        return kieu.cast(Proxy.newProxyInstance(kieu.getClassLoader(), new Class<?>[] { kieu }, (self, ham, args) -> {
            if (ham.getName().equals("getQueryString")) return "jsp_precompile=true";
            if (ham.getName().equals("getMethod")) return "GET";
            Class<?> tra = ham.getReturnType();
            if (tra == ServletContext.class) return context;
            if (tra == boolean.class) return false;
            if (tra == int.class) return 0;
            if (tra == long.class) return 0L;
            if (tra == Map.class) return Map.of();
            if (tra == Enumeration.class) return Collections.emptyEnumeration();
            return null;
        }));
    }
}
