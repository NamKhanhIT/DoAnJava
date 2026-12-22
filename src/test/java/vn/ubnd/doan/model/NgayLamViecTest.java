package vn.ubnd.doan.model;

import static org.junit.jupiter.api.Assertions.*;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import vn.ubnd.doan.service.J;

/** Cộng ngày làm việc: bỏ thứ Bảy, Chủ nhật và ngày nghỉ của đơn vị. */
class NgayLamViecTest {
    private static LocalDate ngay(String value) { return LocalDate.parse(value); }

    @Test void skipsWeekends() {
        // Thứ Ba 22/12/2026 cộng 3 ngày là thứ Sáu, cộng 5 ngày thì qua cuối tuần đến thứ Ba.
        assertEquals(ngay("2026-12-25"), NgayLamViec.cong(ngay("2026-12-22"), 3, Set.of()));
        assertEquals(ngay("2026-12-29"), NgayLamViec.cong(ngay("2026-12-22"), 5, Set.of()));
        assertEquals(ngay("2026-12-28"), NgayLamViec.cong(ngay("2026-12-26"), 1, Set.of()));
        assertEquals(ngay("2026-12-22"), NgayLamViec.cong(ngay("2026-12-22"), 0, Set.of()));
    }

    @Test void skipsHolidays() {
        // 01/01/2027 là thứ Sáu và là ngày nghỉ: một ngày làm việc sau 31/12 là thứ Hai 04/01.
        Set<LocalDate> nghi = Set.of(ngay("2027-01-01"));
        assertEquals(ngay("2027-01-04"), NgayLamViec.cong(ngay("2026-12-31"), 1, nghi));
        assertFalse(NgayLamViec.laNgayLam(ngay("2027-01-01"), nghi));
        assertFalse(NgayLamViec.laNgayLam(ngay("2027-01-03"), nghi));
        assertTrue(NgayLamViec.laNgayLam(ngay("2027-01-04"), nghi));
    }

    @Test void readsHolidaysFromSettingsAndSkipsVagueOnes() {
        var org = J.obj("holidays", List.of(J.obj("d", "01-01-2027", "n", "Tết Dương lịch"),
            J.obj("d", "30/4/2027", "n", "Ngày Giải phóng"), J.obj("d", "Tháng 2-2027", "n", "Tết Nguyên đán")));
        assertEquals(Set.of(ngay("2027-01-01"), ngay("2027-04-30")), NgayLamViec.ngayNghi(org));
        assertTrue(NgayLamViec.ngayNghi(J.obj()).isEmpty());
    }
}
