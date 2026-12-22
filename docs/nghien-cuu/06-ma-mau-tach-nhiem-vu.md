# Mã mẫu: tách kết luận họp thành nhiệm vụ nháp

Bản thử cho mục 3.5 của [đề xuất](05-de-xuat-toi-uu.md). Chỉ dùng Java chuẩn, không cần thư viện hay AI. Đã chạy bằng Java 25 trên 3 mẫu của file 02; chưa đưa vào dự án.

Cách hoạt động, theo thứ tự:

1. Cắt văn bản theo số thứ tự `(1)` hoặc xuống dòng.
2. Câu mở đầu bằng "ghi nhận", "biểu dương"... thì đánh dấu không phải việc. Người dùng vẫn thấy và bật lại được.
3. Tìm tên phòng, không phân biệt dấu và chữ hoa. Phòng đứng trước chữ "phối hợp" là chủ trì, đứng sau là phối hợp.
4. Tìm ngày dạng `10/3/2027`.
5. Chỗ nào không chắc thì để trống và ghi vào `canHoi`.

Khi đưa vào dự án: dùng `ListPage.normalize` thay cho `boDau`, lấy tên phòng từ danh sách phòng của xã, bỏ hàm `main`.

Giới hạn đã biết: câu "phối hợp với A do B chủ trì" (chủ trì đứng sau) sẽ sai; tên phòng viết tắt không nhận ra; ngày thiếu năm không đọc được; hạn "trong 03 ngày làm việc" chỉ báo hỏi, chưa tự tính. Vì vậy luôn cần người xem lại.

```java
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.format.*;
import java.util.*;
import java.util.regex.*;

public class TachKetLuan {
    /** Một dòng nháp để người dùng sửa. Ô trống nghĩa là phải hỏi người. */
    record Dong(String cauGoc, boolean laViec, String chuTri, List<String> phoiHop, String han, List<String> canHoi) {}

    static final Pattern NGAY = Pattern.compile("(\\d{1,2})/(\\d{1,2})/(\\d{4})");
    static final List<String> KHONG_PHAI_VIEC = List.of("ghi nhan", "bieu duong", "de nghi cac dong chi", "cac noi dung khac");
    static final List<String> HAN_MO_HO = List.of("trong thang", "trong quy", "truoc mua", "ngay lam viec", "thuong xuyen", "som");

    static String boDau(String s) {
        return Normalizer.normalize(s.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
            .replaceAll("\\p{M}", "").replace('đ', 'd').replace('–', '-').replaceAll("\\s+", " ").trim();
    }

    /** Tách theo số thứ tự (1), 1. hoặc xuống dòng. */
    static List<String> tachCau(String vanBan) {
        List<String> kq = new ArrayList<>();
        for (String s : vanBan.split("\\R+|(?=\\(\\d+\\)\\s)")) {
            String cau = s.replaceFirst("^\\s*(\\(\\d+\\)|\\d+[.)]|[-+•])\\s+", "").trim();
            if (!cau.isEmpty()) kq.add(cau);
        }
        return kq;
    }

    static Dong docCau(String cau, List<String> tenPhong) {
        String k = boDau(cau);
        List<String> hoi = new ArrayList<>();
        for (String mau : KHONG_PHAI_VIEC) if (k.startsWith(mau)) return new Dong(cau, false, "", List.of(), "", hoi);

        // Các phòng có trong câu, theo thứ tự xuất hiện.
        TreeMap<Integer, String> thay = new TreeMap<>();
        for (String ten : tenPhong) { int i = k.indexOf(boDau(ten)); if (i >= 0) thay.put(i, ten); }
        int viTriPhoiHop = k.indexOf("phoi hop");
        List<String> truoc = new ArrayList<>(), sau = new ArrayList<>();
        thay.forEach((i, ten) -> { if (viTriPhoiHop >= 0 && i > viTriPhoiHop) sau.add(ten); else truoc.add(ten); });
        String chuTri = truoc.size() == 1 ? truoc.get(0) : "";
        if (truoc.isEmpty()) hoi.add("Chưa rõ đơn vị chủ trì");
        if (truoc.size() > 1) hoi.add("Có nhiều đơn vị, chọn một chủ trì");

        List<String> ngay = new ArrayList<>();
        Matcher m = NGAY.matcher(cau);
        while (m.find()) {
            try { ngay.add(LocalDate.of(Integer.parseInt(m.group(3)), Integer.parseInt(m.group(2)), Integer.parseInt(m.group(1))).toString()); }
            catch (java.time.DateTimeException sai) { hoi.add("Ngày không có thật: " + m.group()); }
        }
        String han = ngay.size() == 1 ? ngay.get(0) : "";
        if (ngay.size() > 1) hoi.add("Có nhiều ngày, chọn hạn");
        if (ngay.size() == 1 && k.contains("truoc ngay")) hoi.add("\"Trước ngày\" có tính ngày đó không?");
        if (ngay.isEmpty()) {
            String moHo = HAN_MO_HO.stream().filter(k::contains).findFirst().orElse("");
            hoi.add(moHo.isEmpty() ? "Chưa có hạn" : "Hạn chưa rõ ngày");
        }
        if (k.contains("lui han") || k.contains("gia han")) hoi.add("Có thể là đổi hạn việc cũ");
        if (k.startsWith("truong hop") || k.startsWith("neu ")) hoi.add("Việc có điều kiện");
        if (cau.contains(";") || cau.matches(".*\\.\\s+\\p{Lu}.*")) hoi.add("Có thể gồm nhiều việc");
        return new Dong(cau, true, chuTri, sau, han, hoi);
    }

    public static void main(String[] a) throws Exception {
        List<String> phong = List.of("Phòng Kinh tế", "Phòng Văn hóa - Xã hội", "Văn phòng", "Công an xã", "Ban Chỉ huy Quân sự xã");
        String md = java.nio.file.Files.readString(java.nio.file.Path.of(a[0]));
        int n = 0;
        for (String l : md.split("\\R")) if (l.startsWith("> ")) {
            System.out.println("== Mẫu " + ++n);
            for (String c : tachCau(l.substring(2))) { Dong d = docCau(c, phong);
                System.out.println((d.laViec() ? "VIEC " : "BO   ") + c.substring(0, Math.min(45, c.length())) + " | " + d.chuTri() + " | " + d.phoiHop() + " | " + d.han() + " | " + d.canHoi()); }
        }
    }
}
```
