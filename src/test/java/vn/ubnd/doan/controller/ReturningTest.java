package vn.ubnd.doan.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

/** Màn đăng nhập: kiểm tra dạng email, nhớ người đã vào để hiện "Chào mừng quay trở lại". */
class ReturningTest {
    @Test
    void emailNeedsFullDomain() {
        assertTrue(Returning.emailLooksValid("lan.ttm@namdan.gov.vn"));
        assertTrue(Returning.emailLooksValid("lan.ttm@namdan.example"));
        assertFalse(Returning.emailLooksValid("lan.ttm@namdan"));
        assertFalse(Returning.emailLooksValid("lan.ttm"));
        assertFalse(Returning.emailLooksValid("@namdan.gov.vn"));
        assertFalse(Returning.emailLooksValid(""));
    }

    @Test
    void cookieRoundTripsNameAndEmail() {
        String value = Returning.encode("Trần Thị Mai Lan", "lan.ttm@namdan.example");
        assertTrue(value.matches("[A-Za-z0-9_-]+"));
        Map<String, String> back = Returning.decode(value);
        assertEquals("Trần Thị Mai Lan", back.get("name"));
        assertEquals("lan.ttm@namdan.example", back.get("email"));
        assertEquals("ML", back.get("initials"));
        assertNull(Returning.decode("khong-hop-le"));
        assertNull(Returning.decode(null));
    }

    @Test
    void vietnamTime() {
        assertEquals("28/10/2026 09:12", Returning.vnTime(java.time.Instant.parse("2026-10-28T02:12:00Z").getEpochSecond()));
    }

    @Test
    void rememberOnlyWhenTicked() {
        // Máy dùng chung ở UBND: chỉ nhớ người đã vào khi họ tự tích "Ghi nhớ đăng nhập 14 ngày".
        assertTrue(Returning.keepsReturning("true"));
        assertFalse(Returning.keepsReturning(null));
        assertFalse(Returning.keepsReturning(""));
    }
}
