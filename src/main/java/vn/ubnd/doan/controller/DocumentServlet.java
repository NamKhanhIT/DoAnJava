package vn.ubnd.doan.controller;

import com.google.gson.JsonObject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import vn.ubnd.doan.model.IncomingSample;
import vn.ubnd.doan.model.MauVanBan;
import vn.ubnd.doan.model.TheThuc;
import vn.ubnd.doan.model.TheThuc.Giay;
import vn.ubnd.doan.model.Views;
import vn.ubnd.doan.model.XuatWord;
import vn.ubnd.doan.service.J;

// Phân hệ văn bản: sổ văn bản đến/đi, tiếp nhận văn bản đến, chi tiết và soạn văn bản đi
@WebServlet({"/van-ban", "/van-ban/tiep-nhan", "/van-ban/chi-tiet", "/van-ban/soan", "/van-ban/giay", "/van-ban/in",
    "/van-ban/word"})
public final class DocumentServlet extends HttpServlet {
    private static final int PAGE_SIZE = 7;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        WorkspacePage.handle(request, response, ctx -> {
            String id = Web.text(request, "id");
            switch (request.getServletPath()) {
                case "/van-ban/tiep-nhan" -> {
                    J.check(ctx.service().may(ctx.session(), "docImport", null),
                        403, "FORBIDDEN", "Bạn chưa có quyền tiếp nhận văn bản.");
                    // Mặc định văn thư tự nhập (sample = null); ?mau= điền sẵn theo một mẫu.
                    request.setAttribute("sample", IncomingSample.fromKey(Web.text(request, "mau")));
                    request.setAttribute("samples", IncomingSample.values());
                    WorkspacePage.page(request, response, "incoming", "Tiếp nhận văn bản đến", "docs");
                }
                case "/van-ban/chi-tiet" -> {
                    JsonObject document = WorkspacePage.find(ctx.workspace(), "docs", id);
                    request.setAttribute("document", Views.of(document));
                    if (J.s(document, "dir").equals("out")) request.setAttribute("navCurrent", "vb-di");
                    request.setAttribute("follow", DocumentFollowUp.build(document, ctx.tasks(),
                        Views.rows(J.a(ctx.workspace(), "events")), ctx.uid(), ctx.time(),
                        Boolean.TRUE.equals(request.getAttribute("canAssign"))));
                    JsonObject actions = ctx.service().documentActions(ctx.session(), document);
                    request.setAttribute("author", J.b(actions, "author"));
                    request.setAttribute("mayReview", J.b(actions, "mayReview"));
                    request.setAttribute("mayIssue", J.b(actions, "mayIssue"));
                    request.setAttribute("mayRoute", J.b(actions, "mayRoute"));
                    request.setAttribute("mayClose", J.b(actions, "mayClose"));
                    request.setAttribute("mayUpload", J.b(actions, "mayUpload"));
                    request.setAttribute("openTasks", J.n(actions, "openTasks"));
                    ConclusionPage.prepare(request, ctx, actions, "doc", id);
                    request.setAttribute("unseen", WorkspacePage.unseen(document, ctx.uid()));
                    if (J.s(document, "dir").equals("out") && !J.s(document, "body").isBlank()) dungGiay(request, ctx, document);
                    WorkspacePage.page(request, response, "document-detail", "Chi tiết văn bản", "docs");
                }
                case "/van-ban/soan" -> {
                    J.check(!ctx.admin(), 403, "FORBIDDEN", "Tài khoản nền tảng không được soạn văn bản nghiệp vụ.");
                    if (!id.isBlank()) {
                        JsonObject draft = WorkspacePage.find(ctx.workspace(), "docs", id);
                        J.check(J.s(draft, "dir").equals("out") && J.s(draft, "author").equals(ctx.uid())
                            && J.s(draft, "status").equals("Dự thảo"), 403, "FORBIDDEN", "Chỉ người soạn được sửa bản dự thảo.");
                        request.setAttribute("draft", Views.of(draft));
                        dungGiay(request, ctx, draft);
                    } else {
                        JsonObject moi = vanBanMoi(request, ctx);
                        if (moi.has("body")) request.setAttribute("draft", Views.of(moi));
                        dungGiay(request, ctx, moi);
                    }
                    List<JsonObject> mau = cacMau(request, ctx);
                    request.setAttribute("mauVanBan", mau.stream().map(Views::map).toList());
                    request.setAttribute("mauJson", J.GSON.toJson(mau));
                    request.setAttribute("loaiVanBan", TheThuc.LOAI.keySet());
                    request.setAttribute("doKhan", TheThuc.DO_KHAN);
                    request.setAttribute("today", ctx.time().toLocalDate().toString());
                    request.setAttribute("assignDepts",
                        Views.of(ctx.service().permittedDepartments(ctx.session(), "assign", true)));
                    request.setAttribute("approverCandidates", Views.of(ctx.service().approverCandidates(ctx.session())));
                    WorkspacePage.page(request, response, "outgoing", "Soạn văn bản đi", "docs");
                }
                case "/van-ban/in", "/van-ban/word" -> {
                    JsonObject document = WorkspacePage.find(ctx.workspace(), "docs", id);
                    J.check(J.s(document, "dir").equals("out") && !J.s(document, "body").isBlank(),
                        404, "NOT_FOUND", "Văn bản này không có nội dung soạn trên trang.");
                    dungGiay(request, ctx, document);
                    if (request.getServletPath().endsWith("/word")) {
                        guiWord(response, (Giay) request.getAttribute("giay"),
                            J.s(document, "type") + " " + J.s(document, "title"));
                        return;
                    }
                    request.setAttribute("tenTep", J.s(document, "title"));
                    request.setAttribute("veTrang", "/van-ban/chi-tiet?id=" + Web.urlPart(id));
                    request.setAttribute("wordUrl", "/van-ban/word?id=" + Web.urlPart(id));
                    Web.view(request, response, "in-giay");
                }
                default -> {
                    boolean unseen = Web.text(request, "chua-doc").equals("1");
                    String direction = Web.text(request, "huong");
                    if (!direction.equals("in") && !direction.equals("out")) {
                        // Mở kho là xem văn bản đến; chỉ có từ khóa thì tìm trong cả văn bản đến và đi.
                        direction = unseen || !Web.text(request, "q").isBlank() ? "" : "in";
                    }
                    String shown = direction;
                    List<JsonObject> docs = Views.rows(J.a(ctx.workspace(), "docs")).stream()
                        .sorted(Comparator.comparing((JsonObject doc) -> J.s(doc, "date")).reversed()).toList();
                    request.setAttribute("docCounts", Map.of(
                        "in", docs.stream().filter(doc -> J.s(doc, "dir").equals("in")).count(),
                        "out", docs.stream().filter(doc -> J.s(doc, "dir").equals("out")).count(),
                        "unseen", docs.stream().filter(doc -> WorkspacePage.unseen(doc, ctx.uid())).count()));
                    ListPage<JsonObject> list = ListPage.from(request, docs.stream()
                            .filter(doc -> shown.isEmpty() || J.s(doc, "dir").equals(shown))
                            .filter(doc -> !unseen || WorkspacePage.unseen(doc, ctx.uid())).toList(),
                        doc -> String.join(" ", J.s(doc, "no"), J.s(doc, "title"), J.s(doc, "issuer"), J.s(doc, "to"),
                            J.s(doc, "summary")),
                        List.of(), PAGE_SIZE, 0);
                    request.setAttribute("list", list);
                    request.setAttribute("docTab", unseen ? "unseen" : direction);
                    request.setAttribute("docs", list.items().stream().map(doc -> {
                        Map<String, Object> row = Views.map(doc);
                        row.put("unseen", WorkspacePage.unseen(doc, ctx.uid()));
                        return row;
                    }).toList());
                    // Văn bản xem trước ở cột phải: theo ?id=, không có thì lấy dòng đầu.
                    JsonObject picked = !id.isBlank() ? WorkspacePage.find(ctx.workspace(), "docs", id)
                        : list.items().isEmpty() ? null : list.items().getFirst();
                    if (picked != null) {
                        request.setAttribute("document", Views.of(picked));
                        request.setAttribute("unseen", WorkspacePage.unseen(picked, ctx.uid()));
                    }
                    WorkspacePage.page(request, response, "documents", "Kho văn bản", "docs");
                }
            }
        });
    }

    // Dựng lại tờ giấy theo thông tin đang nhập, không lưu gì
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        if (!request.getServletPath().equals("/van-ban/giay")) {
            response.sendError(405);
            return;
        }
        WorkspacePage.handle(request, response, ctx -> {
            JsonObject vb = J.obj("author", ctx.uid());
            for (String ten : List.of("type", "title", "date", "to", "body", "dept", "approver", "urgency", "kinhGui",
                "thamQuyen"))
                vb.addProperty(ten, Web.text(request, ten));
            J.check(J.s(vb, "body").length() <= TheThuc.DAI_TOI_DA, 400, "VALIDATION", "Nội dung văn bản tối đa 20.000 ký tự.");
            dungGiay(request, ctx, vb);
            Web.view(request, response, "giay");
        });
    }

    private static void dungGiay(HttpServletRequest request, WorkspacePage.Context ctx, JsonObject vb) {
        Giay giay = TheThuc.dung(vb, Views.tenant(ctx.workspace(), ctx.account()).get("name"), J.a(ctx.workspace(), "users"));
        request.setAttribute("giay", giay);
        request.setAttribute("soat", TheThuc.kiemTra(vb, giay));
    }

    static void guiWord(HttpServletResponse response, Giay giay, String ten) throws IOException {
        byte[] tep = XuatWord.tao(giay);
        response.setContentType("application/vnd.openxmlformats-officedocument.wordprocessingml.document");
        response.setHeader("Content-Disposition",
            "attachment; filename*=UTF-8''" + java.net.URLEncoder.encode(ten.replaceAll("[\\\\/:*?\"<>|]", "-") + ".docx",
            java.nio.charset.StandardCharsets.UTF_8).replace("+", "%20"));
        response.setContentLength(tep.length);
        response.getOutputStream().write(tep);
    }

    private static List<JsonObject> cacMau(HttpServletRequest request, WorkspacePage.Context ctx) {
        Map<String, String> xa = Views.tenant(ctx.workspace(), ctx.account());
        return MauVanBan.tatCa(xa.get("name"), xa.get("province"), ctx.time().getYear());
    }

    // Văn bản mới: trống, theo mẫu (?mau=) hoặc trả lời một văn bản đến (?traLoi=)
    private static JsonObject vanBanMoi(HttpServletRequest request, WorkspacePage.Context ctx) {
        JsonObject vb = J.obj("author", ctx.uid(), "type", "Công văn", "date", ctx.time().toLocalDate().toString(),
            "dept", J.s(ctx.account(), "dept"));
        String traLoi = Web.text(request, "traLoi"), ma = traLoi.isBlank() ? Web.text(request, "mau") : "cv-traloi";
        JsonObject mau = cacMau(request, ctx).stream().filter(m -> J.s(m, "ma").equals(ma)).findFirst().orElse(null);
        if (mau == null) return vb;
        String nguon = "Văn bản số … ngày … tháng … năm … của … về …";
        vb.addProperty("title", J.s(mau, "title"));
        vb.addProperty("kinhGui", J.s(mau, "kinhGui"));
        if (!traLoi.isBlank()) {
            JsonObject den = WorkspacePage.find(ctx.workspace(), "docs", traLoi);
            nguon = J.s(den, "type") + " số " + J.s(den, "no") + " ngày " + Views.d(J.s(den, "date")) + " của " + J.s(den,
                "issuer") + " về việc " + J.s(den, "title").replaceFirst("(?iu)^(v/v|về việc)\\s+", "");
            vb.addProperty("title", "Trả lời " + J.s(den, "type") + " số " + J.s(den, "no") + " của " + J.s(den, "issuer"));
            vb.addProperty("kinhGui", J.s(den, "issuer"));
        }
        vb.addProperty("type", J.s(mau, "loai"));
        vb.addProperty("to", J.s(mau, "to"));
        vb.addProperty("thamQuyen", J.s(mau, "thamQuyen"));
        vb.addProperty("body", J.s(mau, "body").replace("{VANBAN}", nguon));
        return vb;
    }
}
