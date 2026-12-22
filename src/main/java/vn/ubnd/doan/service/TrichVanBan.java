package vn.ubnd.doan.service;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// Tìm số, ngày, cơ quan gửi, trích yếu, hạn và nhiệm vụ trong chữ của một văn bản hành chính
public final class TrichVanBan {
    private static final Pattern SO = Pattern.compile("(?iu)\\bSố\\s*:?\\s*(\\d+\\s*/\\s*[\\p{L}\\d&]+(?:\\s?[-/–]\\s?[\\p{L}\\d&]+)*)");
    private static final Pattern NGAY_CHU = Pattern.compile("(?iu)ngày\\s+(\\d{1,2})\\s+tháng\\s+(\\d{1,2})\\s+năm\\s+(\\d{4})");
    private static final Pattern NGAY_SO = Pattern.compile("\\b(\\d{1,2})[/.-](\\d{1,2})[/.-](\\d{4})\\b");
    private static final Pattern VE_VIEC = Pattern.compile("(?iu)(?:V/v|Về việc)\\s*:?\\s*(.+)");
    private static final Pattern TU_CO_QUAN = Pattern.compile("^(BỘ|SỞ|UBND|ỦY BAN|UỶ BAN|HĐND|HỘI|ĐẢNG|TỈNH ỦY|BAN |CỤC|CHI CỤC|VĂN PHÒNG|TRUNG TÂM|CÔNG AN|THANH TRA|KHO BẠC|BẢO HIỂM|PHÒNG|CHÍNH PHỦ|THỦ TƯỚNG|TÒA ÁN|VIỆN|ĐOÀN).*");
    private static final Pattern DAU_MUC = Pattern.compile("^\\s*(\\(?\\d+[.)]|[a-zđ]\\)|[-+•–])\\s+.*");
    private static final Pattern CO_HAN = Pattern.compile("(?iu)(trước|hạn|chậm nhất|đến hết|xong|muộn nhất)");
    private static final List<String> LOAI = List.of("QUYẾT ĐỊNH", "KẾ HOẠCH", "THÔNG BÁO", "BÁO CÁO", "TỜ TRÌNH", "GIẤY MỜI",
        "CHỈ THỊ", "NGHỊ QUYẾT", "HƯỚNG DẪN", "CÔNG ĐIỆN", "CHƯƠNG TRÌNH", "PHƯƠNG ÁN", "KẾT LUẬN", "BIÊN BẢN");

    public record Viec(String ten, String han, String phong) {}
    public record KetQua(String so, String ngay, String coQuan, String loai, String trichYeu, String han, boolean khan,
        String tomTat, List<Viec> viec, List<String> chuaThay) {}

    private TrichVanBan() {}

    public static KetQua trich(List<DocTep.Doan> doan, Map<String, String> phong) {
        List<String> dong = noiDongBiNgat(doan);
        int dau = Math.min(dong.size(), 30);
        String so = "", ngay = "", loai = "", trichYeu = "";
        int hetDau = 0;             // vị trí sau phần tiêu đề
        boolean khan = false;
        for (int i = 0; i < dau; i++) {
            String d = dong.get(i);
            Matcher m = SO.matcher(d);
            if (so.isEmpty() && !d.startsWith("Căn cứ") && m.find()) so = m.group(1).replaceAll("\\s+", "").replace('–', '-');
            m = NGAY_CHU.matcher(d);
            if (ngay.isEmpty() && !d.startsWith("Căn cứ") && m.find()) ngay = iso(m.group(1), m.group(2), m.group(3));
            if (d.matches("(?u)(HỎA TỐC|HOẢ TỐC|THƯỢNG KHẨN|KHẨN)")) khan = true;
            m = VE_VIEC.matcher(d);
            if (trichYeu.isEmpty() && i < 14 && m.find()) {
                trichYeu = "V/v " + boTieuNgu(m.group(1));
                if (loai.isEmpty()) loai = "Công văn";
                hetDau = i + 1;
            } else if (trichYeu.isEmpty() && LOAI.contains(d) && i + 1 < dong.size()) {
                loai = vietThuong(d);
                trichYeu = loai + " " + dauThuong(dong.get(i + 1));
                hetDau = i + 2;
            }
        }
        List<String> than = new ArrayList<>();
        for (String d : dong.subList(hetDau, dong.size())) {
            if (d.startsWith("Nơi nhận")) break;
            if (!d.startsWith("Kính gửi") && !NGAY_CHU.matcher(d).matches()) than.add(doiNgay(d));
        }
        String han = timHan(than);
        List<Viec> viec = timViec(than, phong);
        String moDau = than.stream().filter(d -> d.length() > 50 && !d.startsWith("Căn cứ") && !DAU_MUC.matcher(d).matches())
            .findFirst().orElse("");
        StringBuilder tomTat = new StringBuilder(moDau);
        for (Viec v : viec) if (!v.ten().equals(moDau)) tomTat.append(tomTat.isEmpty() ? "" : "\n").append("- ").append(v.ten());
        String coQuan = timCoQuan(dong.subList(0, Math.min(dau, 12)));
        List<String> chuaThay = new ArrayList<>();
        if (so.isEmpty()) chuaThay.add("số, ký hiệu");
        if (ngay.isEmpty()) chuaThay.add("ngày ban hành");
        if (coQuan.isEmpty()) chuaThay.add("cơ quan gửi");
        if (trichYeu.isEmpty()) chuaThay.add("trích yếu");
        if (han.isEmpty()) chuaThay.add("hạn xử lý");
        return new KetQua(so, ngay, coQuan, loai, cat(trichYeu, 300), han, khan, cat(tomTat.toString(), 4000), viec, chuaThay);
    }

    // PDF ngắt dòng giữa câu: dòng sau bắt đầu bằng chữ thường thì nối vào dòng trước
    private static List<String> noiDongBiNgat(List<DocTep.Doan> doan) {
        List<String> dong = new ArrayList<>();
        for (DocTep.Doan d : doan) {
            List<String> chu = d.bang().isEmpty() ? List.of(d.chu().split("\\R"))
                : d.bang().stream().map(h -> String.join(", ", h)).toList();
            for (String c : chu) {
                String s = c.replaceAll("[\\s\\u00a0]+", " ").trim();
                if (s.isEmpty()) continue;
                boolean noi = !dong.isEmpty() && Character.isLowerCase(s.charAt(0)) && !DAU_MUC.matcher(s).matches();
                if (noi) dong.set(dong.size() - 1, dong.getLast() + " " + s);
                else dong.add(s);
            }
        }
        return dong;
    }

    // Cơ quan gửi là tên viết hoa cuối cùng đứng trước dòng số hiệu
    private static String timCoQuan(List<String> dong) {
        String ten = "";
        for (String d : dong) {
            String s = boTieuNgu(d);
            if (s.isEmpty() || s.equals("DỰ THẢO")) continue;
            if (SO.matcher(s).find() || s.startsWith("Số")) break;
            if (!s.equals(s.toUpperCase(Locale.ROOT)) || LOAI.contains(s) || !s.matches("(?u).*\\p{L}{2}.*")) continue;
            ten = ten.isEmpty() || TU_CO_QUAN.matcher(s).matches() ? s : ten + " " + s;
        }
        return TU_CO_QUAN.matcher(ten).matches() ? tenRieng(ten) : "";
    }

    private static String boTieuNgu(String d) {
        return d.replaceFirst("(?iu)\\s*(CỘNG H(ÒA|OÀ) XÃ HỘI|Độc lập\\s*-|ĐẢNG CỘNG SẢN VIỆT NAM).*$", "").trim();
    }

    // "SỞ VĂN HÓA, THỂ THAO VÀ DU LỊCH" thành "Sở Văn hóa, Thể thao và Du lịch"
    private static String tenRieng(String hoa) {
        String[] tu = hoa.toLowerCase(Locale.ROOT).split(" ");
        boolean diaDanh = false, hoaTiep = true;
        for (int i = 0; i < tu.length; i++) {
            boolean capHanhChinh = List.of("tỉnh", "xã", "phường").contains(tu[i]) || tu[i].equals("phố") && i > 0
                && tu[i - 1].equals("thành");
            if (tu[i].equals("ubnd") || tu[i].equals("hđnd")) tu[i] = tu[i].toUpperCase(Locale.ROOT);
            else if ((hoaTiep || diaDanh) && !tu[i].equals("và") && !(capHanhChinh && i > 0)) tu[i] = vietHoaDau(tu[i]);
            hoaTiep = i == 0 && List.of("Sở", "Bộ", "Phòng", "Ban", "Cục").contains(tu[i]) || tu[i].endsWith(",")
                || tu[i].equals("và");
            if (capHanhChinh) diaDanh = true;
        }
        return String.join(" ", tu);
    }

    private static String timHan(List<String> than) {
        for (String d : than) {
            for (String cau : d.split("(?<=[.;])\\s+")) {
                Matcher m = NGAY_SO.matcher(cau);
                Matcher tu = CO_HAN.matcher(cau);
                if (!tu.find()) continue;
                while (m.find()) {
                    String ngay = m.start() > tu.start() ? iso(m.group(1), m.group(2), m.group(3)) : "";
                    if (!ngay.isEmpty()) return ngay + "T17:00";
                }
            }
        }
        return "";
    }

    // Việc là các ý có đánh số hoặc gạch đầu dòng; không có thì lấy câu "đề nghị", "yêu cầu"
    private static List<Viec> timViec(List<String> than, Map<String, String> phong) {
        List<String> y = than.stream().filter(d -> d.length() > 25 && DAU_MUC.matcher(d).matches()).toList();
        if (y.isEmpty())
            y = than.stream().filter(d -> d.toLowerCase(Locale.ROOT).matches("(?u).*(đề nghị|yêu cầu|giao ).*")
                && !d.startsWith("Căn cứ")).toList();
        List<Viec> viec = new ArrayList<>();
        for (TachKetLuan.Dong d : TachKetLuan.tach(String.join("\n", y), phong)) {
            if (d.laViec() && viec.size() < 20) viec.add(new Viec(d.cauGoc(), d.han(), d.phong()));
        }
        return viec;
    }

    // Đưa "ngày 5 tháng 8 năm 2026" về "ngày 05/08/2026" để tìm hạn một kiểu
    private static String doiNgay(String d) {
        return NGAY_CHU.matcher(d).replaceAll(m -> {
            String ngay = iso(m.group(1), m.group(2), m.group(3));
            return ngay.isEmpty() ? Matcher.quoteReplacement(m.group())
                : "ngày " + ngay.substring(8) + "/" + ngay.substring(5, 7) + "/" + ngay.substring(0, 4);
        });
    }

    private static String iso(String ngay, String thang, String nam) {
        try {
            return LocalDate.of(Integer.parseInt(nam), Integer.parseInt(thang), Integer.parseInt(ngay)).toString();
        } catch (DateTimeException sai) {
            return "";
        }
    }

    private static String vietThuong(String s) { return vietHoaDau(s.toLowerCase(Locale.ROOT)); }
    private static String vietHoaDau(String s) {
        return s.isEmpty() ? s : s.substring(0, 1).toUpperCase(Locale.ROOT) + s.substring(1);
    }

    // Chỉ hạ chữ đầu khi từ đó không viết hoa toàn bộ (UBND, HĐND)
    private static String dauThuong(String s) {
        return s.length() > 1 && Character.isLowerCase(s.charAt(1)) ? s.substring(0, 1).toLowerCase(Locale.ROOT) + s.substring(1)
            : s;
    }

    private static String cat(String s, int dai) { return s.length() <= dai ? s : s.substring(0, dai); }
}
