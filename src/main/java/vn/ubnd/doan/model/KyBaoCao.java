package vn.ubnd.doan.model;

import com.google.gson.JsonObject;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import vn.ubnd.doan.service.J;

/**
 * Kỳ báo cáo. {@code tu} hoặc {@code den} bằng null nghĩa là không giới hạn phía đó.
 * {@code khoa}: thang, quy, nam, tuy-chon, tat-ca.
 */
public record KyBaoCao(String khoa, LocalDate tu, LocalDate den, String nhan) {
    private static final List<String> LA_MA = List.of("I", "II", "III", "IV");

    /** Đọc tham số trên địa chỉ trang; kỳ trống hoặc lạ thì lấy quý hiện tại. */
    public static KyBaoCao doc(String khoa, String tu, String den, LocalDate homNay) {
        if (khoa.isBlank() && !(tu + den).isBlank()) khoa = "tuy-chon";
        int nam = homNay.getYear();
        return switch (khoa) {
            case "thang" -> new KyBaoCao(khoa, homNay.withDayOfMonth(1), homNay.with(TemporalAdjusters.lastDayOfMonth()),
                "Tháng " + homNay.getMonthValue() + "/" + nam);
            case "nam" -> new KyBaoCao(khoa, LocalDate.of(nam, 1, 1), LocalDate.of(nam, 12, 31), "Năm " + nam);
            case "tat-ca" -> new KyBaoCao(khoa, null, null, "Tất cả thời gian");
            case "tuy-chon" -> tuyChon(ngay(tu), ngay(den));
            default -> {
                int quy = (homNay.getMonthValue() - 1) / 3;   // 0 đến 3
                LocalDate dau = LocalDate.of(nam, quy * 3 + 1, 1);
                yield new KyBaoCao("quy", dau, dau.plusMonths(3).minusDays(1), "Quý " + LA_MA.get(quy) + "/" + nam);
            }
        };
    }

    /** Các kỳ có sẵn cho ô chọn; "tùy chọn" do trang tự thêm vì cần hai ô ngày. */
    public static List<KyBaoCao> cacKy(LocalDate homNay) {
        return List.of("thang", "quy", "nam", "tat-ca").stream().map(khoa -> doc(khoa, "", "", homNay)).toList();
    }

    public boolean khongGioiHan() {
        return tu == null && den == null;
    }

    public boolean chua(LocalDate ngay) {
        return ngay != null && (tu == null || !ngay.isBefore(tu)) && (den == null || !ngay.isAfter(den));
    }

    /** Việc thuộc kỳ khi ngày giao, hạn hoặc ngày hoàn thành nằm trong kỳ. */
    public boolean coViec(JsonObject viec) {
        return khongGioiHan() || chua(Views.day(J.s(viec, "created")))
            || chua(Views.day(J.s(viec, "due"))) || chua(Views.day(J.s(viec, "completedAt")));
    }

    private static KyBaoCao tuyChon(LocalDate tu, LocalDate den) {
        J.check(tu == null || den == null || !tu.isAfter(den), 400, "VALIDATION", "Từ ngày phải trước hoặc bằng đến ngày.");
        String nhan = tu == null && den == null ? "Tất cả thời gian"
            : tu == null ? "Đến " + Views.d(den)
            : den == null ? "Từ " + Views.d(tu)
            : "Từ " + Views.d(tu) + " đến " + Views.d(den);
        return new KyBaoCao("tuy-chon", tu, den, nhan);
    }

    private static LocalDate ngay(String value) {
        try {
            return value.isBlank() ? null : LocalDate.parse(value);
        } catch (DateTimeParseException sai) {
            J.check(false, 400, "VALIDATION", "Ngày \"" + value + "\" không đúng. Hãy chọn lại ngày trong ô lịch.");
            return null;
        }
    }
}
