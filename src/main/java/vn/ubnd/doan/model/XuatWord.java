package vn.ubnd.doan.model;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

// Ghi văn bản thành tệp Word đúng khổ giấy, lề, phông và cỡ chữ của Nghị định 30/2020/NĐ-CP
public final class XuatWord {
    private static final String NS = "xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\" xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\"";
    private static final String DAU = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>";
    // Đơn vị của Word là 1/20 điểm: 210 x 297 mm, lề trên dưới 20 mm, trái 30 mm, phải 15 mm
    private static final int RONG = 9355, TRAI = 3742, PHAI = RONG - TRAI;

    private XuatWord() {}

    public static byte[] tao(TheThuc.Giay g) throws IOException {
        ByteArrayOutputStream ra = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(ra)) {
            muc(zip, "[Content_Types].xml", DAU + "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
                + "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/><Default Extension=\"xml\" ContentType=\"application/xml\"/>"
                + "<Override PartName=\"/word/document.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml\"/>"
                + "<Override PartName=\"/word/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml\"/>"
                + "<Override PartName=\"/word/header1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.header+xml\"/></Types>");
            String quanHe = "http://schemas.openxmlformats.org/officeDocument/2006/relationships/";
            muc(zip, "_rels/.rels", DAU + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\"><Relationship Id=\"rId1\" Type=\"" + quanHe + "officeDocument\" Target=\"word/document.xml\"/></Relationships>");
            muc(zip, "word/_rels/document.xml.rels",
                DAU + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\"><Relationship Id=\"rId1\" Type=\"" + quanHe + "styles\" Target=\"styles.xml\"/>"
                + "<Relationship Id=\"rId2\" Type=\"" + quanHe + "header\" Target=\"header1.xml\"/></Relationships>");
            muc(zip, "word/styles.xml",
                DAU + "<w:styles " + NS + "><w:docDefaults><w:rPrDefault><w:rPr><w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\" w:eastAsia=\"Times New Roman\" w:cs=\"Times New Roman\"/>"
                + "<w:sz w:val=\"28\"/><w:szCs w:val=\"28\"/><w:lang w:val=\"vi-VN\"/></w:rPr></w:rPrDefault></w:docDefaults><w:style w:type=\"paragraph\" w:default=\"1\" w:styleId=\"Normal\"><w:name w:val=\"Normal\"/></w:style></w:styles>");
            // Số trang ở giữa lề trên; titlePg bên dưới làm trang đầu không hiện số
            muc(zip, "word/header1.xml",
                DAU + "<w:hdr " + NS + "><w:p><w:pPr><w:jc w:val=\"center\"/></w:pPr><w:fldSimple w:instr=\" PAGE \"><w:r><w:t>2</w:t></w:r></w:fldSimple></w:p></w:hdr>");
            muc(zip, "word/document.xml", DAU + "<w:document " + NS + "><w:body>" + than(g)
                + "<w:sectPr><w:headerReference w:type=\"default\" r:id=\"rId2\"/><w:pgSz w:w=\"11907\" w:h=\"16840\"/>"
                + "<w:pgMar w:top=\"1134\" w:right=\"851\" w:bottom=\"1134\" w:left=\"1701\" w:header=\"567\" w:footer=\"567\" w:gutter=\"0\"/><w:titlePg/></w:sectPr></w:body></w:document>");
        }
        return ra.toByteArray();
    }

    private static void muc(ZipOutputStream zip, String ten, String chu) throws IOException {
        zip.putNextEntry(new ZipEntry(ten));
        zip.write(chu.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }

    private static String than(TheThuc.Giay g) {
        StringBuilder b = new StringBuilder();
        StringBuilder trai = new StringBuilder(), phai = new StringBuilder();
        for (String dong : g.coQuan()) trai.append(doan("center", 0, 0, chu(dong, 13, true, false)));
        trai.append(ke(1000)).append(doan("center", 60, 0, chu("Số: " + g.so(), 13, false, false)));
        if (g.congVan()) trai.append(doan("center", 120, 0, chu(g.trichYeu(), 12, false, false)));
        if (!g.khan().isEmpty())
            trai.append(doan("center", 120, 0,
                "<w:r><w:rPr><w:b/><w:color w:val=\"C00000\"/><w:sz w:val=\"26\"/><w:bdr w:val=\"single\" w:sz=\"8\" w:space=\"0\" w:color=\"C00000\"/></w:rPr><w:t xml:space=\"preserve\"> " + thoat(g.khan()) + " </w:t></w:r>"));
        phai.append(doan("center", 0, 0, chu("CỘNG HÒA XÃ HỘI CHỦ NGHĨA VIỆT NAM", 12, true, false)))
            .append(doan("center", 0, 0, chu("Độc lập - Tự do - Hạnh phúc", 13, true, false))).append(ke(1750))
            .append(doan("center", 60, 0, chu(g.ngay(), 13, false, true)));
        b.append(haiCot(trai.toString(), phai.toString(), TRAI, PHAI));
        if (!g.congVan()) {
            b.append(doan("center", 240, 0, chu(g.tenLoai(), 14, true, false)))
                .append(doan("center", 0, 0, chu(g.trichYeu(), 14, true, false))).append(ke(3600));
            if (!g.thamQuyenBanHanh().isEmpty()) b.append(doan("center", 240, 60, chu(g.thamQuyenBanHanh(), 14, true, false)));
        }
        if (g.kinhGui().size() == 1)
            b.append(doan("center", 240, 120, chu("Kính gửi: " + g.kinhGui().getFirst() + ".", 14, false, false)));
        else if (!g.kinhGui().isEmpty()) {
            b.append("<w:p><w:pPr><w:spacing w:before=\"240\"/><w:ind w:left=\"1701\"/></w:pPr>")
                .append(chu("Kính gửi:", 14, false, false)).append("</w:p>");
            for (int i = 0; i < g.kinhGui().size(); i++)
                b.append("<w:p><w:pPr><w:ind w:left=\"2835\"/></w:pPr>")
                    .append(chu("- " + g.kinhGui().get(i) + (i == g.kinhGui().size() - 1 ? "." : ";"), 14, false, false))
                    .append("</w:p>");
        }
        for (int i = 0; i < g.noiDung().size(); i++) {
            TheThuc.Doan d = g.noiDung().get(i);
            b.append(d.kieu().equals("bang") ? bang(d.hang()) : noiDung(d, i == g.noiDung().size() - 1));
        }
        b.append("<w:p><w:pPr><w:keepNext/></w:pPr></w:p>").append(ky(g))
            .append("<w:p><w:pPr><w:spacing w:line=\"20\" w:lineRule=\"exact\"/></w:pPr></w:p>");
        return b.toString();
    }

    // giuLai: đoạn cuối đi cùng phần ký, để chữ ký không nằm một mình ở trang sau
    private static String noiDung(TheThuc.Doan d, boolean giuLai) {
        boolean dam = List.of("giua", "muc", "khoan").contains(d.kieu()), giua = d.kieu().equals("giua");
        StringBuilder chu = new StringBuilder();
        for (TheThuc.Chu c : d.chu()) chu.append(chu(c.chu(), 14, dam || c.dam(), d.kieu().equals("cancu") || c.nghieng()));
        return "<w:p><w:pPr>" + (giuLai || dam ? "<w:keepNext/>"
            : "") + "<w:spacing w:before=\"120\" w:line=\"276\" w:lineRule=\"auto\"/>" + (giua ? ""
            : "<w:ind w:firstLine=\"720\"/>")
            + "<w:jc w:val=\"" + (giua ? "center" : "both") + "\"/></w:pPr>" + chu + "</w:p>";
    }

    private static String ky(TheThuc.Giay g) {
        StringBuilder trai = new StringBuilder(), phai = new StringBuilder();
        if (g.bienBan()) {
            trai.append(doan("center", 0, 0, chu("THƯ KÝ", 14, true, false)))
                .append(doan("center", 1100, 0, chu(g.thuKy(), 14, true, false)));
        } else trai.append(noiNhan(g));
        for (String dong : g.chucVu()) phai.append(doan("center", 0, 0, chu(dong, 14, true, false)));
        phai.append(doan("center", 1100, 0, chu(g.nguoiKy(), 14, true, false)));
        return haiCot(trai.toString(), phai.toString(), 4600, RONG - 4600) + (g.bienBan() ? noiNhan(g) : "");
    }

    private static String noiNhan(TheThuc.Giay g) {
        StringBuilder b = new StringBuilder(doan("left", 0, 0, chu("Nơi nhận:", 12, true, true)));
        for (int i = 0; i < g.noiNhan().size(); i++)
            b.append(doan("left", 0, 0,
                chu("- " + g.noiNhan().get(i) + (i == g.noiNhan().size() - 1 ? "." : ";"), 11, false, false)));
        return b.toString();
    }

    private static String bang(List<List<String>> hang) {
        int cot = hang.stream().mapToInt(List::size).max().orElse(1);
        StringBuilder b = new StringBuilder("<w:tbl><w:tblPr><w:tblW w:w=\"5000\" w:type=\"pct\"/><w:tblBorders>");
        for (String canh : List.of("top", "left", "bottom", "right", "insideH", "insideV"))
            b.append("<w:").append(canh).append(" w:val=\"single\" w:sz=\"4\" w:space=\"0\" w:color=\"000000\"/>");
        b.append("</w:tblBorders><w:tblCellMar><w:left w:w=\"85\" w:type=\"dxa\"/><w:right w:w=\"85\" w:type=\"dxa\"/></w:tblCellMar></w:tblPr><w:tblGrid>");
        // Cột nào nhiều chữ hơn thì rộng hơn
        int[] rong = new int[cot];
        for (List<String> h : hang)
            for (int i = 0; i < h.size(); i++) rong[i] = Math.max(rong[i], Math.clamp(h.get(i).length(), 5, 24));
        int tong = java.util.Arrays.stream(rong).sum();
        for (int i = 0; i < cot; i++)
            b.append("<w:gridCol w:w=\"").append(rong[i] = Math.max(1, rong[i]) * RONG / Math.max(1, tong)).append("\"/>");
        b.append("</w:tblGrid>");
        for (int h = 0; h < hang.size(); h++) {
            // Hàng tiêu đề lặp lại ở trang sau
            b.append("<w:tr><w:trPr><w:cantSplit/>").append(h == 0 ? "<w:tblHeader/>" : "").append("</w:trPr>");
            for (int i = 0; i < cot; i++) {
                String o = i < hang.get(h).size() ? hang.get(h).get(i) : "";
                StringBuilder chu = new StringBuilder();
                for (TheThuc.Chu c : TheThuc.chu(o)) chu.append(chu(c.chu(), 12, h == 0 || c.dam(), c.nghieng()));
                b.append("<w:tc><w:tcPr><w:tcW w:w=\"").append(rong[i])
                    .append("\" w:type=\"dxa\"/><w:vAlign w:val=\"center\"/></w:tcPr>")
                    .append(doan(h == 0 || o.matches("[\\d.,%]*") ? "center" : "left", 40, 40, chu.toString())).append("</w:tc>");
            }
            b.append("</w:tr>");
        }
        return b.append("</w:tbl>").toString();
    }

    // Hai cột không kẻ viền, dùng cho phần đầu và phần ký
    private static String haiCot(String trai, String phai, int rongTrai, int rongPhai) {
        return "<w:tbl><w:tblPr><w:tblW w:w=\"" + RONG + "\" w:type=\"dxa\"/><w:tblLayout w:type=\"fixed\"/><w:tblCellMar><w:left w:w=\"0\" w:type=\"dxa\"/><w:right w:w=\"0\" w:type=\"dxa\"/></w:tblCellMar></w:tblPr>"
            + "<w:tblGrid><w:gridCol w:w=\"" + rongTrai + "\"/><w:gridCol w:w=\"" + rongPhai + "\"/></w:tblGrid><w:tr><w:trPr><w:cantSplit/></w:trPr>"
            + "<w:tc><w:tcPr><w:tcW w:w=\"" + rongTrai + "\" w:type=\"dxa\"/></w:tcPr>" + trai + "</w:tc><w:tc><w:tcPr><w:tcW w:w=\"" + rongPhai + "\" w:type=\"dxa\"/></w:tcPr>" + phai + "</w:tc></w:tr></w:tbl>";
    }

    // Đường kẻ ngang ngắn dưới tiêu ngữ, tên cơ quan và trích yếu; le là phần thụt vào mỗi bên
    private static String ke(int le) {
        return "<w:p><w:pPr><w:pBdr><w:top w:val=\"single\" w:sz=\"6\" w:space=\"1\" w:color=\"000000\"/></w:pBdr><w:spacing w:before=\"20\" w:line=\"120\" w:lineRule=\"exact\"/><w:ind w:left=\"" + le + "\" w:right=\"" + le + "\"/></w:pPr></w:p>";
    }

    private static String doan(String canh, int truoc, int sau, String chu) {
        return "<w:p><w:pPr><w:spacing w:before=\"" + truoc + "\" w:after=\"" + sau + "\"/><w:jc w:val=\"" + canh + "\"/></w:pPr>" + chu + "</w:p>";
    }

    private static String chu(String chu, int co, boolean dam, boolean nghieng) {
        return "<w:r><w:rPr>" + (dam ? "<w:b/>" : "") + (nghieng ? "<w:i/>"
            : "") + "<w:sz w:val=\"" + co * 2 + "\"/><w:szCs w:val=\"" + co * 2 + "\"/></w:rPr><w:t xml:space=\"preserve\">" + thoat(chu) + "</w:t></w:r>";
    }

    private static String thoat(String chu) {
        return chu.replaceAll("[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F]", "").replace("&", "&amp;").replace("<", "&lt;")
            .replace(">", "&gt;");
    }
}
