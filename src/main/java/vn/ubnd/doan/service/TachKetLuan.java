package vn.ubnd.doan.service;

import java.text.Normalizer;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Tách kết luận họp (hoặc nội dung văn bản đến) thành các dòng nháp bằng luật đơn giản, không dùng AI.
 * Chỗ nào không chắc thì để trống và ghi vào canHoi, người dùng luôn phải xem lại.
 */
final class TachKetLuan {
    /** Một dòng nháp. phong và phoiHop là mã phòng; han dạng yyyy-MM-dd; ô trống nghĩa là phải hỏi người. */
    record Dong(String cauGoc, boolean laViec, String phong, List<String> phoiHop, String han, List<String> canHoi) {}

    private static final Pattern NGAY = Pattern.compile("\\b(\\d{1,2})[/-](\\d{1,2})[/-](\\d{4})\\b");
    private static final List<String> KHONG_PHAI_VIEC = List.of("ghi nhan", "bieu duong", "de nghi cac dong chi", "cac noi dung khac");
    private static final List<String> HAN_MO_HO = List.of("trong thang", "trong quy", "truoc mua", "ngay lam viec", "thuong xuyen", "som");
    /** Đơn vị xã nào cũng có nhưng thường không nằm trong danh sách phòng, nên chưa giao việc trực tiếp được. */
    private static final List<String> DON_VI_NGOAI = List.of("Công an xã", "Ban Chỉ huy Quân sự", "Trạm Y tế");

    private TachKetLuan() {}

    /** phong: mã phòng -> tên phòng, lấy từ dữ liệu của xã. */
    static List<Dong> tach(String vanBan, Map<String, String> phong) {
        return tachCau(vanBan).stream().map(cau -> docCau(cau, phong)).toList();
    }

    static String boDau(String s) {
        return Normalizer.normalize(s.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
            .replaceAll("\\p{M}", "").replace('đ', 'd').replace('–', '-').replaceAll("\\s+", " ").trim();
    }

    /** Cắt theo số thứ tự (1) hoặc xuống dòng, rồi bỏ số thứ tự và gạch đầu dòng. */
    private static List<String> tachCau(String vanBan) {
        List<String> ketQua = new ArrayList<>();
        for (String s : vanBan.split("\\R+|(?=\\(\\d+\\)\\s)")) {
            String cau = s.replaceFirst("^\\s*(\\(\\d+\\)|\\d+[.)]|[a-zđ]\\)|[-+•])\\s+", "").trim();
            if (!cau.isEmpty()) ketQua.add(cau);
        }
        return ketQua;
    }

    private static Dong docCau(String cau, Map<String, String> phong) {
        String k = boDau(cau);
        List<String> hoi = new ArrayList<>();
        for (String mau : KHONG_PHAI_VIEC) if (k.startsWith(mau)) return new Dong(cau, false, "", List.of(), "", hoi);

        // 1. Đơn vị đứng trước chữ "phối hợp" là chủ trì, đứng sau là phối hợp.
        int viTriPhoiHop = k.indexOf("phoi hop");
        List<String> chuTri = new ArrayList<>(), phoiHop = new ArrayList<>();
        for (var thay : timPhong(k, phong).entrySet()) {
            (viTriPhoiHop >= 0 && thay.getKey() > viTriPhoiHop ? phoiHop : chuTri).add(thay.getValue());
        }
        int soChuTri = chuTri.size();
        for (String ten : DON_VI_NGOAI) {
            int viTri = k.indexOf(boDau(ten));
            boolean daCoPhong = phong.values().stream().anyMatch(p -> boDau(p).contains(boDau(ten)));
            if (viTri < 0 || daCoPhong) continue;
            if (viTriPhoiHop >= 0 && viTri > viTriPhoiHop) hoi.add("Đơn vị phối hợp chưa có tài khoản: " + ten);
            else soChuTri++;
        }
        if (soChuTri == 0) hoi.add("Đơn vị: chưa rõ ai chủ trì");
        if (soChuTri > 1) hoi.add("Đơn vị: có nhiều đơn vị, chọn một chủ trì");
        if (soChuTri == 1 && chuTri.isEmpty()) hoi.add("Đơn vị: chủ trì chưa có tài khoản, chọn phòng theo dõi");

        // 2. Hạn: chỉ điền khi câu có đúng một ngày và không lẫn hạn của việc khác.
        List<String> ngay = new ArrayList<>();
        Matcher m = NGAY.matcher(cau);
        while (m.find()) {
            try {
                ngay.add(LocalDate.of(Integer.parseInt(m.group(3)), Integer.parseInt(m.group(2)), Integer.parseInt(m.group(1))).toString());
            } catch (DateTimeException sai) {
                hoi.add("Hạn: ngày không có thật " + m.group());
            }
        }
        boolean nhieuViec = cau.contains(";") || cau.matches(".*\\.\\s+\\p{Lu}.*");
        boolean hanMoHo = HAN_MO_HO.stream().anyMatch(k::contains);
        String han = ngay.size() == 1 && !(nhieuViec && hanMoHo) ? ngay.get(0) : "";
        if (!han.isEmpty() && k.contains("truoc ngay")) hoi.add("Hạn: \"Trước ngày\" có tính ngày đó không?");
        if (han.isEmpty()) hoi.add(ngay.size() > 1 ? "Hạn: có nhiều ngày, chọn một" : hanMoHo ? "Hạn: chưa rõ ngày" : "Hạn: chưa có");

        // 3. Những câu dễ hiểu nhầm.
        if (k.contains("lui han") || k.contains("gia han")) hoi.add("Có thể là đổi hạn việc cũ");
        if (k.startsWith("truong hop") || k.startsWith("neu ")) hoi.add("Việc có điều kiện");
        if (nhieuViec) hoi.add("Có thể gồm nhiều việc");
        return new Dong(cau, true, soChuTri == 1 && !chuTri.isEmpty() ? chuTri.get(0) : "", phoiHop, han, hoi);
    }

    /** Các phòng có trong câu: vị trí -> mã phòng. Hai tên cùng chỗ thì tên dài hơn thắng. */
    private static TreeMap<Integer, String> timPhong(String k, Map<String, String> phong) {
        TreeMap<Integer, String> thay = new TreeMap<>();
        phong.entrySet().stream().sorted(Comparator.comparingInt(p -> p.getValue().length())).forEach(p -> {
            String ten = boDau(p.getValue());
            int viTri = k.indexOf(ten);
            // Văn bản hay gọi tắt "Văn phòng HĐND và UBND" là "Văn phòng".
            if (viTri < 0 && ten.startsWith("van phong ")) viTri = k.indexOf("van phong");
            if (viTri >= 0) thay.put(viTri, p.getKey());
        });
        return thay;
    }
}
