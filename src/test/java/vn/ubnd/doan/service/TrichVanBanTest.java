package vn.ubnd.doan.service;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;

class TrichVanBanTest {
    private static final Map<String, String> PHONG = Map.of("vhxh", "Phòng Văn hóa – Xã hội", "kt", "Phòng Kinh tế");
    private static final String CONG_VAN = """
        UBND TỈNH NGHỆ AN    CỘNG HÒA XÃ HỘI CHỦ NGHĨA VIỆT NAM
        SỞ VĂN HÓA, THỂ THAO    Độc lập - Tự do - Hạnh phúc
        VÀ DU LỊCH
        Số: 3204/SVHTTDL-QLVH    Nghệ An, ngày 15 tháng 12 năm 2026
        V/v tăng cường quản lý lễ hội và
        hoạt động văn hóa dịp Tết
        KHẨN
        Kính gửi: Ủy ban nhân dân các xã, phường
        Thực hiện Công điện số 120/CĐ-TTg ngày 01 tháng 12 năm 2026 của Thủ tướng Chính phủ về tổ chức lễ hội.
        Sở đề nghị UBND các xã, phường triển khai một số nội dung sau:
        1. Phòng Văn hóa – Xã hội rà soát các lễ hội trên địa bàn, lập danh sách kèm phương án tổ chức.
        2. Phòng Kinh tế phối hợp kiểm tra vệ sinh an toàn thực phẩm tại nơi tổ chức lễ hội.
        3. Báo cáo kết quả về Sở trước ngày 28 tháng 12 năm 2026 để tổng hợp.
        Nơi nhận:
        - Như trên;
        """;

    @Test
    void docCongVanThuong() {
        var kq = TrichVanBan.trich(DocTep.doc("cv.txt", CONG_VAN.getBytes(StandardCharsets.UTF_8)), PHONG);
        assertEquals("3204/SVHTTDL-QLVH", kq.so());
        assertEquals("2026-12-15", kq.ngay());
        assertEquals("Sở Văn hóa, Thể thao và Du lịch", kq.coQuan());
        assertEquals("Công văn", kq.loai());
        assertEquals("V/v tăng cường quản lý lễ hội và hoạt động văn hóa dịp Tết", kq.trichYeu());
        assertEquals("2026-12-28T17:00", kq.han());
        assertTrue(kq.khan());
        assertEquals(3, kq.viec().size());
        assertEquals("vhxh", kq.viec().getFirst().phong());
        assertEquals("2026-12-28", kq.viec().getLast().han());
        assertTrue(kq.chuaThay().isEmpty());
    }

    @Test
    void docTepWordCoSan() throws Exception {
        byte[] tep;
        try (var in = getClass().getResourceAsStream("/demo/files/tb-ket-luan-giao-ban.docx")) { tep = in.readAllBytes(); }
        var doan = DocTep.doc("tb.docx", tep);
        assertTrue(doan.stream().anyMatch(d -> !d.bang().isEmpty()));
        var kq = TrichVanBan.trich(doan, PHONG);
        assertEquals("Ủy ban nhân dân xã Nam Đàn", kq.coQuan());
        assertEquals("Thông báo", kq.loai());
        assertTrue(kq.trichYeu().startsWith("Thông báo kết luận của Chủ tịch"));
        // Bản dự thảo để trống số và ngày thì báo là chưa thấy
        assertTrue(kq.chuaThay().contains("số, ký hiệu"));
        assertTrue(kq.chuaThay().contains("ngày ban hành"));
    }

    @Test
    void docTepPdf() throws Exception {
        try (PDDocument pdf = new PDDocument(); var out = new ByteArrayOutputStream()) {
            PDPage trang = new PDPage();
            pdf.addPage(trang);
            try (var ve = new PDPageContentStream(pdf, trang)) {
                ve.beginText();
                ve.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                ve.newLineAtOffset(50, 700);
                ve.showText("Cong van so 12");
                ve.endText();
            }
            pdf.save(out);
            assertEquals("Cong van so 12", DocTep.doc("a.PDF", out.toByteArray()).getFirst().chu());
        }
    }

    @Test
    void tepKhongDocDuocThiBaoRo() {
        assertEquals(400, assertThrows(ApiError.class, () -> DocTep.doc("anh.png", new byte[] {1})).status());
        assertEquals(400, assertThrows(ApiError.class, () -> DocTep.doc("hong.pdf", new byte[] {1, 2, 3})).status());
        assertTrue(DocTep.doc("trong.txt", new byte[0]).isEmpty());
        assertDoesNotThrow(() -> TrichVanBan.trich(java.util.List.of(), PHONG));
    }
}
