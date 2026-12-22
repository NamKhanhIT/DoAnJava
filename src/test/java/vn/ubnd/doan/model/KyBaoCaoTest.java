package vn.ubnd.doan.model;

import static org.junit.jupiter.api.Assertions.*;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import vn.ubnd.doan.service.ApiError;
import vn.ubnd.doan.service.J;

/** Kỳ báo cáo đọc từ tham số ky, tu, den. */
class KyBaoCaoTest {
    private static final LocalDate HOM_NAY = LocalDate.of(2026, 12, 22);

    private static KyBaoCao doc(String ky, String tu, String den) { return KyBaoCao.doc(ky, tu, den, HOM_NAY); }

    @Test void defaultsToTheCurrentQuarter() {
        KyBaoCao ky = doc("", "", "");
        assertEquals(new KyBaoCao("quy", LocalDate.of(2026, 10, 1), LocalDate.of(2026, 12, 31), "Quý IV/2026"), ky);
        assertEquals(ky, doc("khong-co", "", ""));
        assertEquals("Quý I/2027", KyBaoCao.doc("quy", "", "", LocalDate.of(2027, 2, 1)).nhan());
    }

    @Test void monthYearAndAllTime() {
        assertEquals(new KyBaoCao("thang", LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31), "Tháng 12/2026"), doc("thang", "", ""));
        assertEquals(new KyBaoCao("nam", LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), "Năm 2026"), doc("nam", "", ""));
        assertEquals(new KyBaoCao("tat-ca", null, null, "Tất cả thời gian"), doc("tat-ca", "", ""));
    }

    @Test void customRangeMayBeOpenOnEitherSide() {
        assertEquals("Từ 01/11/2026 đến 15/11/2026", doc("tuy-chon", "2026-11-01", "2026-11-15").nhan());
        KyBaoCao tuNgay = doc("tuy-chon", "2026-11-01", "");
        assertEquals("Từ 01/11/2026", tuNgay.nhan());
        assertTrue(tuNgay.chua(LocalDate.of(2030, 1, 1)));
        assertFalse(tuNgay.chua(LocalDate.of(2026, 10, 31)));
        assertEquals("Đến 15/11/2026", doc("tuy-chon", "", "2026-11-15").nhan());
        // Có ngày mà quên chọn kỳ thì hiểu là tùy chọn.
        assertEquals("tuy-chon", doc("", "2026-11-01", "").khoa());
    }

    @Test void reversedOrUnreadableRangeIsRejected() {
        ApiError nguoc = assertThrows(ApiError.class, () -> doc("tuy-chon", "2026-11-15", "2026-11-01"));
        assertEquals(400, nguoc.status());
        assertEquals("Từ ngày phải trước hoặc bằng đến ngày.", nguoc.getMessage());
        assertEquals(400, assertThrows(ApiError.class, () -> doc("tuy-chon", "15/11/2026", "")).status());
    }

    @Test void taskBelongsWhenAssignedDueOrCompletedInside() {
        KyBaoCao ky = doc("quy", "", "");
        assertTrue(ky.coViec(J.obj("created", "2026-10-01T08:00", "due", "2027-01-05T17:00")));
        assertTrue(ky.coViec(J.obj("created", "2026-09-20T08:00", "due", "2026-12-31T17:00")));
        assertTrue(ky.coViec(J.obj("created", "2026-08-01T08:00", "due", "2026-09-01T17:00", "completedAt", "2026-10-02T09:00")));
        assertFalse(ky.coViec(J.obj("created", "2026-08-01T08:00", "due", "2026-09-01T17:00")));
        assertTrue(doc("tat-ca", "", "").coViec(J.obj()));
    }
}
