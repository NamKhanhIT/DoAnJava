package vn.ubnd.doan.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import vn.ubnd.doan.service.J;

// Thể thức văn bản hành chính theo Phụ lục I và III Nghị định 30/2020/NĐ-CP.
// Màn hình soạn thảo, bản in, tệp Word và báo cáo đều dựng từ lớp này nên luôn giống nhau.
public final class TheThuc {
    public static final int DAI_TOI_DA = 20_000;
    public static final List<String> DO_KHAN = List.of("Thường", "Khẩn", "Thượng khẩn", "Hỏa tốc");

    // Loại văn bản và chữ viết tắt; công văn không có tên loại nên không có chữ viết tắt
    public static final Map<String, String> LOAI = new LinkedHashMap<>();
    static {
        String[] cap = {"Công văn", "", "Báo cáo", "BC", "Kế hoạch", "KH", "Tờ trình", "TTr", "Thông báo", "TB", "Giấy mời", "GM",
            "Quyết định", "QĐ", "Phương án", "PA", "Chương trình", "CTr", "Hướng dẫn", "HD", "Chỉ thị", "CT", "Công điện", "CĐ",
            "Giấy giới thiệu", "GGT", "Biên bản", "BB"};
        for (int i = 0; i < cap.length; i += 2) LOAI.put(cap[i], cap[i + 1]);
    }

    // Một mẩu chữ liền nhau cùng kiểu
    public record Chu(String chu, boolean dam, boolean nghieng) {}

    // Một đoạn: kieu là thuong, cancu, giua, dieu, muc, khoan hoặc bang (khi đó dùng hang)
    public record Doan(String kieu, List<Chu> chu, List<List<String>> hang) {}

    // Các phần của một văn bản, xếp đúng thứ tự trên giấy
    public record Giay(String loai, List<String> coQuan, String so, String ngay, String khan, String tenLoai, String trichYeu,
                       String thamQuyenBanHanh, List<String> kinhGui, List<Doan> noiDung, List<String> noiNhan,
                       List<String> chucVu, String nguoiKy, boolean daKy, String thuKy) {
        public boolean congVan() { return loai.equals("Công văn"); }
        public boolean bienBan() { return loai.equals("Biên bản"); }
    }

    public record KiemTra(boolean dat, String ten, String ghiChu) {}

    private static final Pattern KIEU_CHU = Pattern.compile("\\*\\*(.+?)\\*\\*|(?<![\\p{L}\\d_])_([^_]+)_(?![\\p{L}\\d_])");
    private static final Pattern DIEU = Pattern.compile("^(Điều \\d+[a-zđ]?\\.)\\s*(.*)$");
    private static final Pattern MUC = Pattern.compile("^(Phần|PHẦN|Chương|CHƯƠNG|Mục|MỤC) ([IVXLC]+|\\d+)\\.?$");

    private TheThuc() {}

    // Ký hiệu: văn bản có tên loại là KH-UBND, công văn là UBND-VHXH (cơ quan, đơn vị soạn)
    public static String kyHieu(String loai, String phong) {
        String tat = LOAI.getOrDefault(loai, "");
        return tat.isEmpty() ? "UBND-" + phong.toUpperCase(Locale.ROOT) : tat + "-UBND";
    }

    // Số nhỏ hơn 10 phải thêm số 0 phía trước
    public static String haiSo(long so) { return so < 10 ? "0" + so : String.valueOf(so); }

    // Ngày trên văn bản: chỉ ngày dưới 10 và tháng 1, 2 thêm số 0
    static String ngayThang(String diaDanh, LocalDate ngay, int nam) {
        return ngay == null ? diaDanh + ", ngày      tháng      năm " + nam
            : diaDanh + ", ngày " + haiSo(ngay.getDayOfMonth()) + " tháng " + (ngay.getMonthValue() < 3 ? "0"
                : "") + ngay.getMonthValue() + " năm " + ngay.getYear();
    }

    // Dựng văn bản đi thành các phần trên giấy
    public static Giay dung(JsonObject vb, String tenXa, JsonArray users) {
        String loai = J.s(vb, "type").isBlank() ? "Công văn" : J.s(vb, "type");
        String xa = tenXa.replaceFirst("^(UBND|Ủy ban nhân dân) ", "");
        boolean capSo = J.s(vb, "no").matches("\\d+/.*");
        boolean theoChuTich = J.s(vb, "thamQuyen").equals("CT");
        JsonObject soan = nguoi(users, J.s(vb, "author"));
        JsonObject ky = nguoi(users, J.s(J.o(vb, "signature"), "by").isBlank() ? J.s(vb, "approver")
            : J.s(J.o(vb, "signature"), "by"));
        LocalDate ngay = capSo ? Views.day(J.s(vb, "date")) : null;
        LocalDate nam = Views.day(J.s(vb, "date"));
        String phong = J.s(vb, "deptCode").isBlank() ? J.s(vb, "dept") : J.s(vb, "deptCode");
        String kyHieu = kyHieu(loai, phong);
        List<String> kinhGui = tach(J.s(vb, "kinhGui"));
        String title = J.s(vb, "title").trim().replaceFirst("\\.$", "");
        // Trích yếu ghi "Giấy mời họp…" thì bỏ chữ Giấy mời, vì tên loại đã đứng riêng một dòng
        if (title.toLowerCase(Locale.ROOT).startsWith(loai.toLowerCase(Locale.ROOT) + " ")) {
            title = title.substring(loai.length()).trim();
            title = title.substring(0, 1).toUpperCase(Locale.ROOT) + title.substring(1);
        }
        return new Giay(loai, List.of("ỦY BAN NHÂN DÂN", hoa(xa)), capSo ? J.s(vb, "no") : "       /" + kyHieu,
            loai.equals("Biên bản") ? ""
                : ngayThang(xa.replaceFirst("^(xã|phường|đặc khu) ", ""), ngay, nam == null ? LocalDate.now().getYear()
                : nam.getYear()),
            J.s(vb, "urgency").isBlank() || J.s(vb, "urgency").equals("Thường") ? "" : hoa(J.s(vb, "urgency")),
            loai.equals("Công văn") ? "" : hoa(loai), loai.equals("Công văn") ? "V/v " + trichYeuCongVan(title) : title,
            !loai.equals("Quyết định") ? "" : (theoChuTich ? "CHỦ TỊCH " : "") + "ỦY BAN NHÂN DÂN " + hoa(xa),
            kinhGui, noiDung(J.s(vb, "body"), !loai.equals("Công văn")),
            noiNhan(loai, J.s(vb, "to"), !kinhGui.isEmpty(), phong, J.s(vb, "body")),
            loai.equals("Biên bản") ? List.of("CHỦ TỌA") : chucVu(J.s(ky, "role"), J.s(ky, "title"), theoChuTich),
            J.s(ky, "name"), J.o(vb, "signature").has("by"), loai.equals("Biên bản") ? J.s(soan, "name") : "");
    }

    private static JsonObject nguoi(JsonArray users, String id) {
        return Views.rows(users).stream().filter(u -> J.s(u, "id").equals(id)).findFirst().orElseGet(JsonObject::new);
    }

    static String hoaDau(String chu) { return chu == null ? "" : chu.replace(" nhiệm vụ", ""); }

    static String hoa(String chu) { return chu.toUpperCase(Locale.forLanguageTag("vi")); }

    private static String trichYeuCongVan(String title) {
        String chu = title.replaceFirst("(?i)^(v/v|về việc)\\s+", "");
        return chu.isEmpty() ? "" : chu.substring(0, 1).toLowerCase(Locale.forLanguageTag("vi")) + chu.substring(1);
    }

    // Quyền hạn và chức vụ người ký: thay mặt (TM.), ký thay (KT.), thừa lệnh (TL.)
    static List<String> chucVu(String vaiTro, String chucDanh, boolean theoChuTich) {
        List<String> dong = new ArrayList<>();
        if (vaiTro.equals("ct") || vaiTro.equals("pct")) {
            if (!theoChuTich) dong.add("TM. ỦY BAN NHÂN DÂN");
            if (vaiTro.equals("pct")) dong.add("KT. CHỦ TỊCH");
            dong.add(vaiTro.equals("ct") ? "CHỦ TỊCH" : "PHÓ CHỦ TỊCH");
        } else if (!chucDanh.isBlank()) {
            String ten = chucDanh.replaceFirst(" (HĐND và UBND|UBND xã).*$", "");
            dong.add("TL. CHỦ TỊCH");
            if (ten.startsWith("Phó ")) dong.add("KT. " + hoa(ten.substring(4)));
            dong.add(hoa(ten));
        }
        return dong;
    }

    // Danh sách cách nhau bằng dấu chấm phẩy hoặc xuống dòng
    static List<String> tach(String chu) {
        List<String> ra = new ArrayList<>();
        for (String muc : chu.split("[;\\n]")) {
            String gon = muc.trim().replaceFirst("^-\\s*", "").replaceFirst("\\.$", "");
            if (!gon.isEmpty()) ra.add(gon);
        }
        return ra;
    }

    // Dòng đầu là "Như trên" hoặc "Như Điều n", dòng cuối luôn là phần lưu
    static List<String> noiNhan(String loai, String to, boolean coKinhGui, String phong, String body) {
        List<String> ra = new ArrayList<>();
        if (coKinhGui || loai.equals("Giấy giới thiệu")) ra.add("Như trên");
        if (loai.equals("Quyết định")) {
            int cuoi = 0;
            for (String dong : body.split("\n")) if (DIEU.matcher(dong.trim()).matches()) cuoi++;
            if (cuoi > 0) ra.add("Như Điều " + cuoi);
        }
        for (String muc : tach(to)) if (!muc.toLowerCase(Locale.ROOT).startsWith("lưu") && !ra.contains(muc)) ra.add(muc);
        if (loai.equals("Biên bản")) ra.add("Lưu: VT, Hồ sơ");
        else ra.add("Lưu: VT" + (phong.isBlank() || phong.equals("ld") ? "" : ", " + hoa(phong)));
        return ra;
    }

    // Nội dung lưu dạng chữ thường: mỗi dòng một đoạn, **đậm**, _nghiêng_, bảng là các dòng | ô | ô |
    public static List<Doan> noiDung(String body, boolean coCanCu) {
        List<Doan> ra = new ArrayList<>();
        List<List<String>> bang = new ArrayList<>();
        boolean dauVanBan = coCanCu;
        boolean sauTieuDe = false;
        for (String goc : (body + "\n").split("\n", -1)) {
            String dong = goc.trim();
            if (dong.startsWith("|") && dong.length() > 1) {
                List<String> o = new ArrayList<>();
                for (String chu : dong.substring(1, dong.endsWith("|") ? dong.length() - 1 : dong.length()).split("\\|", -1))
                    o.add(chu.trim());
                bang.add(o);
                continue;
            }
            if (!bang.isEmpty()) {
                ra.add(new Doan("bang", List.of(), bang));
                bang = new ArrayList<>();
            }
            if (dong.isEmpty()) continue;
            String kieu = kieu(dong, dauVanBan, sauTieuDe);
            if (!kieu.equals("cancu")) dauVanBan = false;
            sauTieuDe = MUC.matcher(dong).matches();
            Matcher dieu = DIEU.matcher(dong);
            if (kieu.equals("dieu") && dieu.matches()) {
                List<Chu> chu = new ArrayList<>(List.of(new Chu(dieu.group(1) + (dieu.group(2).isEmpty() ? "" : " "), true,
                    false)));
                chu.addAll(chu(dieu.group(2)));
                ra.add(new Doan(kieu, chu, List.of()));
            } else ra.add(new Doan(kieu, chu(dong), List.of()));
        }
        return ra;
    }

    // assets/soan-van-ban.js có cùng quy tắc này để người soạn thấy ngay khi gõ
    static String kieu(String dong, boolean dauVanBan, boolean sauTieuDe) {
        if (dauVanBan && dong.matches("^(Căn cứ|Theo đề nghị|Xét đề nghị) .*")) return "cancu";
        if (DIEU.matcher(dong).matches()) return "dieu";
        boolean inHoa = dong.equals(hoa(dong)) && dong.matches(".*\\p{L}{2}.*");
        if (MUC.matcher(dong).matches() || inHoa && (dong.endsWith(":") || sauTieuDe)) return "giua";
        if (dong.matches("^[IVXLC]+\\. .*") && inHoa) return "muc";
        if (dong.matches("^\\d+\\. .{1,120}") && !dong.matches(".*[.;:,/…]$")) return "khoan";
        return "thuong";
    }

    static List<Chu> chu(String dong) {
        List<Chu> ra = new ArrayList<>();
        Matcher khop = KIEU_CHU.matcher(dong);
        int tu = 0;
        while (khop.find()) {
            if (khop.start() > tu) ra.add(new Chu(dong.substring(tu, khop.start()), false, false));
            ra.add(khop.group(1) != null ? new Chu(khop.group(1), true, false) : new Chu(khop.group(2), false, true));
            tu = khop.end();
        }
        if (tu < dong.length()) ra.add(new Chu(dong.substring(tu), false, false));
        return ra;
    }

    // Những điều cần soát trước khi trình ký (Điều 12): chỉ nhắc, không chặn
    public static List<KiemTra> kiemTra(JsonObject vb, Giay giay) {
        String body = J.s(vb, "body").trim(), title = J.s(vb, "title").trim(), loai = giay.loai();
        List<KiemTra> ra = new ArrayList<>();
        ra.add(new KiemTra(!title.isEmpty() && title.length() <= 200, "Trích yếu", title.isEmpty() ? "Chưa có trích yếu."
            : "Trích yếu dài quá 200 chữ cái, nên viết ngắn lại."));
        if (List.of("Công văn", "Tờ trình").contains(loai))
            ra.add(new KiemTra(!giay.kinhGui().isEmpty(), "Kính gửi", loai + " cần ghi nơi nhận ở phần Kính gửi."));
        List<String> canCu = giay.noiDung().stream().filter(d -> d.kieu().equals("cancu"))
            .map(d -> d.chu().stream().map(Chu::chu).reduce("", String::concat)).toList();
        if (loai.equals("Quyết định") || !canCu.isEmpty()) {
            boolean dauDung = !canCu.isEmpty() && canCu.getLast().endsWith(".")
                && canCu.subList(0, canCu.size() - 1).stream().allMatch(c -> c.endsWith(";"));
            ra.add(new KiemTra(dauDung, "Căn cứ ban hành", canCu.isEmpty() ? loai + " cần có căn cứ ban hành."
                : "Mỗi căn cứ kết thúc bằng dấu chấm phẩy, căn cứ cuối bằng dấu chấm."));
        }
        if (loai.equals("Quyết định")) {
            int mong = 1;
            boolean lienTuc = true;
            for (String dong : body.split("\n")) {
                Matcher dieu = DIEU.matcher(dong.trim());
                if (dieu.matches()) lienTuc &= dieu.group(1).equals("Điều " + mong++ + ".");
            }
            ra.add(new KiemTra(mong > 1 && lienTuc, "Thứ tự các Điều", mong == 1 ? "Quyết định cần chia theo Điều."
                : "Số thứ tự các Điều chưa liên tục."));
        }
        ra.add(new KiemTra(!body.contains("…") && !body.contains("...")
            && !title.contains("…"), "Đã điền đủ chỗ trống", "Còn chỗ có dấu ba chấm chưa điền."));
        ra.add(new KiemTra(body.endsWith("./."), "Dấu kết thúc", "Hết nội dung cần có dấu ./."));
        ra.add(new KiemTra(giay.noiNhan().size() > 1, "Nơi nhận", "Chưa ghi nơi nhận nào ngoài phần lưu."));
        ra.add(new KiemTra(!giay.nguoiKy().isBlank(), "Người ký", "Chưa chọn người duyệt và ký."));
        return ra;
    }
}
