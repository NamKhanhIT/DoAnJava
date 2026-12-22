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
import vn.ubnd.doan.model.Views;
import vn.ubnd.doan.service.J;

/** Phân hệ văn bản: sổ văn bản đến/đi, tiếp nhận văn bản đến, chi tiết và soạn văn bản đi. */
@WebServlet({"/van-ban", "/van-ban/tiep-nhan", "/van-ban/chi-tiet", "/van-ban/soan"})
public final class DocumentServlet extends HttpServlet {
    private static final int PAGE_SIZE = 7;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        WorkspacePage.handle(request, response, ctx -> {
            String id = Web.text(request, "id");
            switch (request.getServletPath()) {
                case "/van-ban/tiep-nhan" -> {
                    J.check(ctx.service().may(ctx.session(), "docImport", null), 403, "FORBIDDEN", "Bạn chưa có quyền tiếp nhận văn bản.");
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
                    WorkspacePage.page(request, response, "document-detail", "Chi tiết văn bản", "docs");
                }
                case "/van-ban/soan" -> {
                    J.check(!ctx.admin(), 403, "FORBIDDEN", "Tài khoản nền tảng không được soạn văn bản nghiệp vụ.");
                    if (!id.isBlank()) {
                        JsonObject draft = WorkspacePage.find(ctx.workspace(), "docs", id);
                        J.check(J.s(draft, "dir").equals("out") && J.s(draft, "author").equals(ctx.uid())
                            && J.s(draft, "status").equals("Dự thảo"), 403, "FORBIDDEN", "Chỉ người soạn được sửa bản dự thảo.");
                        request.setAttribute("draft", Views.of(draft));
                    }
                    request.setAttribute("assignDepts", Views.of(ctx.service().permittedDepartments(ctx.session(), "assign", true)));
                    request.setAttribute("approverCandidates", Views.of(ctx.service().approverCandidates(ctx.session())));
                    WorkspacePage.page(request, response, "outgoing", "Soạn văn bản đi", "docs");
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
                        doc -> String.join(" ", J.s(doc, "no"), J.s(doc, "title"), J.s(doc, "issuer"), J.s(doc, "to"), J.s(doc, "summary")),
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
}
