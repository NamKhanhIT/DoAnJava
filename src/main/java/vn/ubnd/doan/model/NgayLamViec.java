package vn.ubnd.doan.model;

import com.google.gson.JsonObject;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Set;
import java.util.TreeSet;
import vn.ubnd.doan.service.J;

/** Tính ngày làm việc: bỏ thứ Bảy, Chủ nhật và ngày nghỉ khai trong cấu hình đơn vị. */
public final class NgayLamViec {
    private static final DateTimeFormatter DMY = DateTimeFormatter.ofPattern("d-M-yyyy");

    private NgayLamViec() {}

    public static boolean laNgayLam(LocalDate ngay, Set<LocalDate> nghi) {
        DayOfWeek thu = ngay.getDayOfWeek();
        return thu != DayOfWeek.SATURDAY && thu != DayOfWeek.SUNDAY && !nghi.contains(ngay);
    }

    /** Ngày làm việc thứ {@code soNgay} sau ngày {@code tu} (không tính ngày {@code tu}). */
    public static LocalDate cong(LocalDate tu, int soNgay, Set<LocalDate> nghi) {
        LocalDate ngay = tu;
        while (soNgay > 0) {
            ngay = ngay.plusDays(1);
            if (laNgayLam(ngay, nghi)) soNgay--;
        }
        return ngay;
    }

    /** Ngày nghỉ trong cấu hình đơn vị, dạng "01-01-2027". Dòng chưa rõ ngày như "Tháng 2-2027" được bỏ qua. */
    public static Set<LocalDate> ngayNghi(JsonObject org) {
        Set<LocalDate> nghi = new TreeSet<>();
        for (JsonObject dong : Views.rows(J.a(org, "holidays"))) {
            try {
                nghi.add(LocalDate.parse(J.s(dong, "d").trim().replace('/', '-'), DMY));
            } catch (DateTimeParseException chuaRo) {
                // chưa có ngày cụ thể thì chưa tính là ngày nghỉ
            }
        }
        return nghi;
    }
}
