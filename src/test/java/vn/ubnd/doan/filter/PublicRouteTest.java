package vn.ubnd.doan.filter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Kiểm tra phân loại đường dẫn công khai, đường dẫn gốc và Cache-Control. */
class PublicRouteTest {
    @Test
    void businessRoutesAndLookalikesRequireSession() {
        for (String path : new String[]{"/ho-so", "/thong-bao", "/tim-kiem", "/huong-dan", "/quan-tri",
                "/thao-tac", "/viec-can-xu-ly", "/lich", "/cong-viec", "/van-ban", "/gioi-thieu/khac", "/api/healthz"}) {
            assertFalse(PublicRoutes.isPublicContent(path), path);
            assertFalse(PublicRoutes.isAuthOrHealth(path), path);
            assertFalse(PublicRoutes.isStaticAsset(path), path);
            assertFalse(PublicRoutes.isRoot(path), path);
            assertEquals("no-store", PublicRoutes.cacheControl(path, true), path);
        }
    }

    @Test
    void servletMappingsMatchGuestRoutes() {
        var publicPages = vn.ubnd.doan.controller.PublicServlet.class
            .getAnnotation(jakarta.servlet.annotation.WebServlet.class);
        assertEquals(java.util.Set.of("/gioi-thieu", "/chinh-sach"), java.util.Set.of(publicPages.value()));
        for (String path : publicPages.value()) {
            assertTrue(PublicRoutes.isPublicContent(path));
            assertEquals("no-store", PublicRoutes.cacheControl(path, false, false));
        }
        var health = vn.ubnd.doan.controller.HealthServlet.class
            .getAnnotation(jakarta.servlet.annotation.WebServlet.class);
        assertEquals(java.util.Set.of("/api/health"), java.util.Set.of(health.value()));
        assertTrue(PublicRoutes.isAuthOrHealth(health.value()[0]));
    }

    @Test
    void classifiesPublicAndStaticPaths() {
        assertTrue(PublicRoutes.isStaticAsset("/assets/css/cong-khai.css"));
        assertFalse(PublicRoutes.isStaticAsset("/gioi-thieu"));

        assertTrue(PublicRoutes.isPublicContent("/gioi-thieu"));
        assertTrue(PublicRoutes.isPublicContent("/chinh-sach"));
        assertTrue(PublicRoutes.isPublicContent("/robots.txt"));
        assertFalse(PublicRoutes.isPublicContent("/dang-nhap"));
        assertFalse(PublicRoutes.isPublicContent("/cong-viec"));

        assertTrue(PublicRoutes.isAuthOrHealth("/dang-nhap"));
        assertTrue(PublicRoutes.isAuthOrHealth("/kich-hoat"));
        assertTrue(PublicRoutes.isAuthOrHealth("/api/health"));
        assertFalse(PublicRoutes.isAuthOrHealth("/"));
    }

    @Test
    void detectsRootPathOnly() {
        assertTrue(PublicRoutes.isRoot(""));
        assertTrue(PublicRoutes.isRoot("/"));
        assertTrue(PublicRoutes.isRoot(null));
        assertFalse(PublicRoutes.isRoot("/cong-viec"));
        assertFalse(PublicRoutes.isRoot("/khong-ton-tai"));
    }

    @Test
    void selectsSafeCacheHeaders() {
        assertEquals("public, max-age=300", PublicRoutes.cacheControl("/gioi-thieu", false));
        assertEquals("public, max-age=300", PublicRoutes.cacheControl("/chinh-sach", true));
        assertEquals("public, max-age=300", PublicRoutes.cacheControl("/robots.txt", false));
        assertEquals("no-store", PublicRoutes.cacheControl("/chinh-sach", false, false));
        assertEquals("no-store", PublicRoutes.cacheControl("/gioi-thieu", false, false));
        assertEquals("private, no-cache", PublicRoutes.cacheControl("", false));
        assertEquals("private, no-cache", PublicRoutes.cacheControl("/", false));
        assertEquals("no-store", PublicRoutes.cacheControl("/", true));
        assertEquals("no-store", PublicRoutes.cacheControl("/dang-nhap", false));
        assertEquals("no-store", PublicRoutes.cacheControl("/cong-viec", true));
    }
}
