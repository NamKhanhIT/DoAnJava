package vn.ubnd.doan.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.HashMap;
import java.util.Map;
import org.w3c.dom.Element;

// Đọc tệp Word kèm cách trình bày (lề, căn chỉnh, cỡ chữ, đậm, nghiêng, bảng) để xem trước giống trên giấy
public final class XemWord {
    private final Map<String, Element> kieu = new HashMap<>();
    private double coMacDinh = 14;

    private XemWord() {}

    // Trả về null khi không phải tệp .docx
    public static JsonObject doc(String ten, byte[] tep) {
        if (!DocTep.duoi(ten).equals("docx")) return null;
        try {
            Element than = DocTep.phan(tep, "word/document.xml"), cacKieu = DocTep.phan(tep, "word/styles.xml");
            if (than == null) return null;
            XemWord w = new XemWord();
            if (cacKieu != null) w.docKieu(cacKieu);
            Element body = con(than, "w:body");
            return J.obj("le", le(con(body, "w:sectPr")), "khoi", w.khoi(body));
        } catch (ApiError loi) {
            throw loi;
        } catch (Exception loi) {
            return null; // tệp lạ thì vẫn còn bản chỉ có chữ của DocTep
        }
    }

    private void docKieu(Element goc) {
        for (Element k : DocTep.cacCon(goc)) if (k.getTagName().equals("w:style")) kieu.put(k.getAttribute("w:styleId"), k);
        coMacDinh = co(con(con(con(goc, "w:docDefaults"), "w:rPrDefault"), "w:rPr"), 10);
        for (Element k : kieu.values())
            if (k.getAttribute("w:default").equals("1") && k.getAttribute("w:type").equals("paragraph"))
                coMacDinh = co(con(k, "w:rPr"), coMacDinh);
    }

    // Lề giấy tính bằng mm: trên, phải, dưới, trái
    private static JsonArray le(Element trang) {
        Element m = con(trang, "w:pgMar");
        JsonArray ra = new JsonArray();
        for (String canh : new String[] {"top", "right", "bottom", "left"})
            ra.add(Math.round(Math.abs(so(m, "w:" + canh, canh.equals("left") ? 1701 : 1134)) * 25.4 / 1440));
        return ra;
    }

    private JsonArray khoi(Element cha) {
        JsonArray ra = new JsonArray();
        for (Element c : DocTep.cacCon(cha)) {
            if (c.getTagName().equals("w:p")) ra.add(doan(c));
            else if (c.getTagName().equals("w:tbl")) ra.add(bang(c));
            else if (c.getTagName().equals("w:sdt")) khoi(con(c, "w:sdtContent")).forEach(ra::add);
        }
        return ra;
    }

    private JsonObject doan(Element p) {
        Element pPr = con(p, "w:pPr"), k = kieu.get(gia(con(pPr, "w:pStyle")));
        Element kP = con(k, "w:pPr"), kR = con(k, "w:rPr");
        String canh = gia(con(pPr, "w:jc"));
        if (canh.isEmpty()) canh = gia(con(kP, "w:jc"));
        Element thut = con(pPr, "w:ind"), cach = con(pPr, "w:spacing");
        JsonArray chu = new JsonArray();
        gom(p, kR, chu);
        boolean ke = con(con(pPr, "w:pBdr"), "w:top") != null || con(con(pPr, "w:pBdr"), "w:bottom") != null;
        return J.obj("canh", canh, "dau", diem(thut, "w:firstLine") - diem(thut, "w:hanging"), "trai", diem(thut, "w:left"),
            "phai", diem(thut, "w:right"),
            "truoc", diem(cach, "w:before"), "sau", diem(cach, "w:after"), "ke", ke, "chu", chu);
    }

    private void gom(Element cha, Element kieuDoan, JsonArray ra) {
        for (Element r : DocTep.cacCon(cha)) {
            if (java.util.Set.of("w:hyperlink", "w:ins", "w:smartTag", "w:fldSimple").contains(r.getTagName()))
                gom(r, kieuDoan, ra);
            if (!r.getTagName().equals("w:r")) continue;
            StringBuilder chu = new StringBuilder();
            for (Element c : DocTep.cacCon(r)) switch (c.getTagName()) {
                case "w:t" -> chu.append(c.getTextContent());
                case "w:tab" -> chu.append('\t');
                case "w:br", "w:cr" -> chu.append('\n');
                default -> { }
            }
            if (chu.isEmpty()) continue;
            Element rPr = con(r, "w:rPr");
            ra.add(J.obj("chu", chu.toString(), "dam", bat(rPr, kieuDoan, "w:b"), "nghieng", bat(rPr, kieuDoan, "w:i"), "gach",
                bat(rPr, kieuDoan, "w:u"),
                "hoa", bat(rPr, kieuDoan, "w:caps"), "co", co(rPr, co(kieuDoan, coMacDinh))));
        }
    }

    private JsonObject bang(Element bang) {
        JsonArray hang = new JsonArray(), rong = new JsonArray();
        for (Element c : DocTep.cacCon(con(bang, "w:tblGrid"))) rong.add(so(c, "w:w", 0));
        for (Element tr : DocTep.cacCon(bang)) {
            if (!tr.getTagName().equals("w:tr")) continue;
            JsonArray o = new JsonArray();
            for (Element tc : DocTep.cacCon(tr)) if (tc.getTagName().equals("w:tc"))
                o.add(J.obj("gop", Math.max(1, so(con(con(tc, "w:tcPr"), "w:gridSpan"), "w:val", 1)), "khoi", khoi(tc)));
            hang.add(o);
        }
        return J.obj("bang", hang, "rong", rong, "vien", coVien(bang));
    }

    // Bảng dàn trang (phần tiêu ngữ, phần ký) không có viền
    private boolean coVien(Element bang) {
        Element pr = con(bang, "w:tblPr"), vien = con(pr, "w:tblBorders");
        if (vien == null) vien = con(con(kieu.get(gia(con(pr, "w:tblStyle"))), "w:tblPr"), "w:tblBorders");
        if (vien == null) return bang.getElementsByTagName("w:tcBorders").getLength() > 0;
        for (Element canh : DocTep.cacCon(vien)) if (!gia(canh).equals("nil") && !gia(canh).equals("none")) return true;
        return false;
    }

    private static Element con(Element cha, String ten) {
        if (cha != null) for (Element c : DocTep.cacCon(cha)) if (c.getTagName().equals(ten)) return c;
        return null;
    }

    private static String gia(Element e) { return e == null ? "" : e.getAttribute("w:val"); }

    private static boolean bat(Element rieng, Element chung, String ten) {
        Element e = con(rieng, ten) != null ? con(rieng, ten) : con(chung, ten);
        return e != null && !java.util.Set.of("0", "false", "none", "off").contains(gia(e));
    }

    private static double co(Element rPr, double macDinh) { return so(con(rPr, "w:sz"), "w:val", (int) (macDinh * 2)) / 2.0; }

    private static long diem(Element e, String ten) { return so(e, ten, 0) / 20; }

    private static int so(Element e, String ten, int macDinh) {
        try {
            return e == null || e.getAttribute(ten).isBlank() ? macDinh : (int) Double.parseDouble(e.getAttribute(ten));
        } catch (NumberFormatException sai) {
            return macDinh;
        }
    }
}
