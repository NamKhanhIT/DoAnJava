package vn.ubnd.doan.service;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import javax.xml.parsers.DocumentBuilderFactory;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

// Đọc chữ trong tệp Word (.docx), PDF và tệp chữ thường
public final class DocTep {
    private static final int XML_TOI_DA = 20 * 1024 * 1024;
    private static final int TRANG_TOI_DA = 60;

    // Một đoạn văn; nếu là bảng thì chu rỗng và bang có các hàng
    public record Doan(String chu, boolean dam, boolean giua, List<List<String>> bang) {}

    private DocTep() {}

    public static String duoi(String ten) {
        return ten.contains(".") ? ten.substring(ten.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT) : "";
    }

    // Trả về danh sách rỗng khi tệp không có chữ, ví dụ PDF quét từ giấy
    public static List<Doan> doc(String ten, byte[] tep) {
        try {
            return switch (duoi(ten)) {
                case "docx" -> docWord(tep);
                case "pdf" -> docPdf(tep);
                case "txt", "csv" -> tachDong(new String(tep, StandardCharsets.UTF_8));
                default -> throw new ApiError(400, "UNSUPPORTED_FILE", "Chỉ đọc được nội dung tệp Word (.docx), PDF và .txt.");
            };
        } catch (ApiError loi) {
            throw loi;
        } catch (Exception loi) {
            throw new ApiError(400, "UNSUPPORTED_FILE", "Không mở được tệp này. Tệp có thể bị hỏng hoặc đặt mật khẩu.");
        }
    }

    private static List<Doan> docPdf(byte[] tep) throws IOException {
        try (PDDocument pdf = Loader.loadPDF(tep)) {
            PDFTextStripper may = new PDFTextStripper();
            may.setSortByPosition(true);
            may.setEndPage(TRANG_TOI_DA);
            return tachDong(may.getText(pdf));
        }
    }

    private static List<Doan> tachDong(String chu) {
        List<Doan> ketQua = new ArrayList<>();
        for (String dong : chu.split("\\R")) {
            if (!dong.isBlank()) ketQua.add(new Doan(dong.replace('\t', ' ').trim(), false, false, List.of()));
        }
        return ketQua;
    }

    // Tệp .docx là tệp nén, phần chữ nằm trong word/document.xml
    private static List<Doan> docWord(byte[] tep) throws Exception {
        Element goc = phan(tep, "word/document.xml");
        List<Doan> ketQua = new ArrayList<>();
        if (goc == null) return ketQua;
        for (Element con : cacCon(goc.getElementsByTagName("w:body").item(0))) {
            if (con.getTagName().equals("w:p")) themDoan(ketQua, con);
            else if (con.getTagName().equals("w:tbl")) themBang(ketQua, con);
        }
        return ketQua;
    }

    // Một phần XML trong tệp Word, null khi không có
    static Element phan(byte[] tep, String ten) throws Exception {
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(tep))) {
            for (ZipEntry muc = zip.getNextEntry(); muc != null; muc = zip.getNextEntry()) {
                if (!muc.getName().equals(ten)) continue;
                byte[] xml = zip.readNBytes(XML_TOI_DA + 1);
                J.check(xml.length <= XML_TOI_DA, 413, "UPLOAD_TOO_LARGE", "Văn bản quá dài.");
                DocumentBuilderFactory nhaMay = DocumentBuilderFactory.newInstance();
                nhaMay.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true); // chặn chèn thực thể ngoài
                return nhaMay.newDocumentBuilder().parse(new ByteArrayInputStream(xml)).getDocumentElement();
            }
        }
        return null;
    }

    private static void themDoan(List<Doan> ketQua, Element p) {
        String chu = chuCua(p);
        if (chu.isBlank()) return;
        ketQua.add(new Doan(chu, p.getElementsByTagName("w:b").getLength() > 0, canGiua(p), List.of()));
    }

    // Bảng một hàng thường là phần tiêu ngữ hoặc chữ ký, tách thành từng đoạn cho dễ đọc
    private static void themBang(List<Doan> ketQua, Element bang) {
        List<List<String>> hang = new ArrayList<>();
        NodeList cacHang = bang.getElementsByTagName("w:tr");
        for (int i = 0; i < cacHang.getLength(); i++) {
            List<String> o = new ArrayList<>();
            for (Element cot : cacCon(cacHang.item(i))) {
                if (!cot.getTagName().equals("w:tc")) continue;
                if (cacHang.getLength() <= 2) {
                    for (Element p : cacCon(cot)) if (p.getTagName().equals("w:p")) themDoan(ketQua, p);
                } else o.add(cacCon(cot).stream().filter(p -> p.getTagName().equals("w:p")).map(DocTep::chuCua)
                    .filter(c -> !c.isBlank()).reduce((a, b) -> a + "\n" + b).orElse(""));
            }
            if (!o.isEmpty()) hang.add(o);
        }
        if (!hang.isEmpty()) ketQua.add(new Doan("", false, false, hang));
    }

    private static boolean canGiua(Element p) {
        NodeList canh = p.getElementsByTagName("w:jc");
        return canh.getLength() > 0 && ((Element) canh.item(0)).getAttribute("w:val").equals("center");
    }

    private static String chuCua(Element p) {
        StringBuilder chu = new StringBuilder();
        NodeList tatCa = p.getElementsByTagName("*");
        for (int i = 0; i < tatCa.getLength(); i++) {
            String the = ((Element) tatCa.item(i)).getTagName();
            if (the.equals("w:t")) chu.append(tatCa.item(i).getTextContent());
            else if (the.equals("w:tab") && tatCa.item(i).getParentNode().getNodeName().equals("w:r")) chu.append(' ');
            else if (the.equals("w:br")) chu.append('\n');
        }
        return chu.toString().trim();
    }

    static List<Element> cacCon(Node cha) {
        List<Element> con = new ArrayList<>();
        for (Node n = cha == null ? null : cha.getFirstChild(); n != null; n = n.getNextSibling())
            if (n instanceof Element e) con.add(e);
        return con;
    }
}
