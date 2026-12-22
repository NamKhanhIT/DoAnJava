package vn.ubnd.doan.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.List;
import org.junit.jupiter.api.Test;
import vn.ubnd.doan.service.DocTep;
import vn.ubnd.doan.service.J;
import vn.ubnd.doan.service.XemWord;

// Thể thức văn bản theo Nghị định 30/2020/NĐ-CP
class TheThucTest {
    private static final JsonArray USERS = J.GSON.toJsonTree(List.of(
        J.obj("id", "u1", "name", "Nguyễn Văn An", "title", "Chủ tịch UBND xã", "role", "ct"),
        J.obj("id", "u2", "name", "Trần Văn Bình", "title", "Phó Chủ tịch UBND xã", "role", "pct"),
        J.obj("id", "u3", "name", "Lê Thị Cúc", "title", "Phó Trưởng phòng Kinh tế", "role", "pp"))).getAsJsonArray();

    private static JsonObject vb(String loai, String title, String body) {
        return J.obj("type", loai, "title", title, "body", body, "date", "2026-02-05", "no", "(chưa cấp số)", "dept", "kt", "author", "u3",
            "approver", "u2", "to", "Đảng ủy xã; lưu VT", "kinhGui", "");
    }

    private static TheThuc.Giay dung(JsonObject vb) { return TheThuc.dung(vb, "UBND xã Nam Đàn", USERS); }

    @Test
    void congVanChuaCapSoDeTrongSoVaNgay() {
        JsonObject vb = vb("Công văn", "Về việc Phối hợp làm đường", "Nội dung./.");
        vb.addProperty("kinhGui", "Sở Xây dựng; Sở Tài chính.");
        TheThuc.Giay g = dung(vb);
        assertEquals(List.of("ỦY BAN NHÂN DÂN", "XÃ NAM ĐÀN"), g.coQuan());
        assertEquals("/UBND-KT", g.so().trim());
        assertEquals("Nam Đàn, ngày      tháng      năm 2026", g.ngay());
        assertEquals("V/v phối hợp làm đường", g.trichYeu());
        assertEquals(List.of("Sở Xây dựng", "Sở Tài chính"), g.kinhGui());
        assertEquals(List.of("Như trên", "Đảng ủy xã", "Lưu: VT, KT"), g.noiNhan());
        assertEquals(List.of("TM. ỦY BAN NHÂN DÂN", "KT. CHỦ TỊCH", "PHÓ CHỦ TỊCH"), g.chucVu());
    }

    @Test
    void quyetDinhCoThamQuyenVaNhuDieu() {
        JsonObject vb = vb("Quyết định", "Về việc thành lập Tổ", "Căn cứ Luật A;\nTheo đề nghị của Trưởng phòng Kinh tế.\nQUYẾT ĐỊNH:\nĐiều 1. Thành lập Tổ.\nĐiều 2. Thi hành./.");
        vb.addProperty("thamQuyen", "CT");
        vb.addProperty("approver", "u1");
        vb.addProperty("no", "07/QĐ-UBND");
        TheThuc.Giay g = dung(vb);
        assertEquals("CHỦ TỊCH ỦY BAN NHÂN DÂN XÃ NAM ĐÀN", g.thamQuyenBanHanh());
        assertEquals("Nam Đàn, ngày 05 tháng 02 năm 2026", g.ngay());
        assertEquals("07/QĐ-UBND", g.so());
        assertEquals(List.of("CHỦ TỊCH"), g.chucVu());
        assertEquals("Như Điều 2", g.noiNhan().getFirst());
        assertEquals(List.of("cancu", "cancu", "giua", "dieu", "dieu"), g.noiDung().stream().map(TheThuc.Doan::kieu).toList());
        assertTrue(TheThuc.kiemTra(vb, g).stream().allMatch(TheThuc.KiemTra::dat));
    }

    @Test
    void nhanRaKieuDoanVaBang() {
        List<TheThuc.Doan> d = TheThuc.noiDung("I. MỤC ĐÍCH\n1. Yêu cầu\n1. Làm xong trước hạn.\nmột **đậm** và _nghiêng_, tên_tệp_cũ\n| A | B |\n| 1 | 2 |\nCăn cứ sau không nghiêng", true);
        assertEquals(List.of("muc", "khoan", "thuong", "thuong", "bang", "thuong"), d.stream().map(TheThuc.Doan::kieu).toList());
        assertEquals(List.of(List.of("A", "B"), List.of("1", "2")), d.get(4).hang());
        assertEquals(List.of(new TheThuc.Chu("một ", false, false), new TheThuc.Chu("đậm", true, false), new TheThuc.Chu(" và ", false, false),
            new TheThuc.Chu("nghiêng", false, true), new TheThuc.Chu(", tên_tệp_cũ", false, false)), d.get(3).chu());
    }

    @Test
    void kyHieuVaSo() {
        assertEquals("Họp giao ban", dung(vb("Giấy mời", "Giấy mời họp giao ban", "Nội dung./.")).trichYeu());
        assertEquals("KH-UBND", TheThuc.kyHieu("Kế hoạch", "kt"));
        assertEquals("CTr-UBND", TheThuc.kyHieu("Chương trình", "kt"));
        assertEquals("UBND-VHXH", TheThuc.kyHieu("Công văn", "vhxh"));
        assertEquals("09", TheThuc.haiSo(9));
        assertEquals("10", TheThuc.haiSo(10));
        assertEquals(List.of("TL. CHỦ TỊCH", "KT. TRƯỞNG PHÒNG KINH TẾ", "PHÓ TRƯỞNG PHÒNG KINH TẾ"), TheThuc.chucVu("pp", "Phó Trưởng phòng Kinh tế", false));
    }

    @Test
    void moiLoaiVanBanDeuCoMauDungTheThuc() {
        List<JsonObject> mau = MauVanBan.tatCa("UBND xã Nam Đàn", "Nghệ An", 2026);
        for (String loai : TheThuc.LOAI.keySet()) assertTrue(mau.stream().anyMatch(m -> J.s(m, "loai").equals(loai)), loai);
        for (JsonObject m : mau) {
            assertTrue(TheThuc.LOAI.containsKey(J.s(m, "loai")), J.s(m, "ma"));
            assertTrue(J.s(m, "body").endsWith("./."), J.s(m, "ma"));
            assertFalse(J.s(m, "body").replace("{VANBAN}", "").contains("{"), J.s(m, "ma"));
            JsonObject vb = vb(J.s(m, "loai"), J.s(m, "title"), J.s(m, "body"));
            // Mẫu chỉ còn thiếu phần cần điền, kính gửi và nơi nhận
            for (TheThuc.KiemTra k : TheThuc.kiemTra(vb, dung(vb)))
                assertTrue(k.dat() || List.of("Đã điền đủ chỗ trống", "Kính gửi").contains(k.ten()), J.s(m, "ma") + ": " + k.ghiChu());
        }
    }

    @Test
    void tepWordDocLaiDuocVaDungLe() throws Exception {
        JsonObject vb = vb("Báo cáo", "Kết quả <tháng 10> & kế hoạch", "I. KẾT QUẢ\n| TT | Việc |\n| 1 | Làm đường |\nHết./.");
        byte[] tep = XuatWord.tao(dung(vb));
        String chu = DocTep.doc("a.docx", tep).stream().map(d -> d.chu() + d.bang()).reduce("", String::concat);
        for (String can : List.of("CỘNG HÒA XÃ HỘI CHỦ NGHĨA VIỆT NAM", "BÁO CÁO", "Kết quả <tháng 10> & kế hoạch", "Làm đường", "Trần Văn Bình", "Lưu: VT, KT")) assertTrue(chu.contains(can), can);
        JsonObject xem = XemWord.doc("a.docx", tep);
        assertEquals("[20,15,20,30]", J.a(xem, "le").toString());
        assertFalse(J.b(J.a(xem, "khoi").get(0).getAsJsonObject(), "vien"));
    }
}
