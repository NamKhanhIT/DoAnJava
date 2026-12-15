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
import java.util.Locale;
import java.util.Map;
import vn.ubnd.doan.model.IncomingSample;
import vn.ubnd.doan.model.Views;
import vn.ubnd.doan.service.J;

/** Phân hệ văn bản: sổ văn bản đến/đi, tiếp nhận văn bản đến, chi tiết và soạn văn bản đi. */
@WebServlet({"/van-ban", "/van-ban/tiep-nhan", "/van-ban/chi-tiet", "/van-ban/soan"})
public final class DocumentServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        WorkspacePage.handle(request, response, ctx -> {
            String id = Web.text(request, "id");
            switch (request.getServletPath()) {
                case "/van-ban/tiep-nhan" -> {
                    J.check(ctx.service().may(ctx.session(), "docImport", null), 403, "FORBIDDEN", "Bạn chưa có quyền tiếp nhận văn bản.");
                    IncomingSample sample = IncomingSample.fromKey(Web.text(request, "mau"));
                    request.setAttribute("sample", sample == null ? IncomingSample.DATED : sample);
                    WorkspacePage.page(request, response, "incoming", "Tiếp nhận văn bản", "docs");
                }
                case "/van-ban/chi-tiet" -> {
                    JsonObject document = WorkspacePage.find(ctx.workspace(), "docs", id);
                    request.setAttribute("document", Views.of(document));
                    if ("in".equals(J.s(document, "dir"))) {
                        request.setAttribute("follow", DocumentFollowUp.build(document, ctx.tasks(),
                            Views.rows(J.a(ctx.workspace(), "events")), ctx.uid(), ctx.time(),
                            Boolean.TRUE.equals(request.getAttribute("canAssign"))));
                    }
                    String dept = J.s(document, "dept");
                    boolean author = ctx.uid().equals(J.s(document, "author"));
                    request.setAttribute("author", author);
                    request.setAttribute("mayReview", !author && ctx.service().may(ctx.session(), "approve", dept));
                    request.setAttribute("mayIssue", ctx.service().may(ctx.session(), "docImport", dept));
                    request.setAttribute("unseen", WorkspacePage.unseen(document, ctx.uid()));
                    WorkspacePage.page(request, response, "document-detail", "Chi tiết văn bản", "docs");
                }
                case "/van-ban/soan" -> {
                    if (!id.isBlank()) {
                        JsonObject draft = WorkspacePage.find(ctx.workspace(), "docs", id);
                        J.check(J.s(draft, "dir").equals("out") && J.s(draft, "author").equals(ctx.uid())
                            && J.s(draft, "status").equals("Dự thảo"), 403, "FORBIDDEN", "Chỉ người soạn được sửa bản dự thảo.");
                        request.setAttribute("draft", Views.of(draft));
                    }
                    WorkspacePage.page(request, response, "outgoing", "Soạn văn bản đi", "docs");
                }
                default -> {
                    String direction = Web.text(request, "huong");
                    String query = Web.text(request, "q").toLowerCase(Locale.ROOT);
                    boolean unseen = Web.text(request, "chua-doc").equals("1");
                    List<JsonObject> docs = Views.rows(J.a(ctx.workspace(), "docs"));
                    request.setAttribute("docCounts", Map.of(
                        "all", (long) docs.size(),
                        "in", docs.stream().filter(doc -> J.s(doc, "dir").equals("in")).count(),
                        "out", docs.stream().filter(doc -> J.s(doc, "dir").equals("out")).count(),
                        "unseen", docs.stream().filter(doc -> WorkspacePage.unseen(doc, ctx.uid())).count()));
                    request.setAttribute("docs", docs.stream()
                        .filter(doc -> direction.isBlank() || J.s(doc, "dir").equals(direction))
                        .filter(doc -> !unseen || WorkspacePage.unseen(doc, ctx.uid()))
                        .filter(doc -> query.isBlank() || (J.s(doc, "no") + " " + J.s(doc, "title") + " "
                            + J.s(doc, "issuer") + " " + J.s(doc, "summary")).toLowerCase(Locale.ROOT).contains(query))
                        .sorted(Comparator.comparing((JsonObject doc) -> J.s(doc, "date")).reversed())
                        .map(doc -> {
                            Map<String, Object> row = Views.map(doc);
                            row.put("unseen", WorkspacePage.unseen(doc, ctx.uid()));
                            return row;
                        }).toList());
                    WorkspacePage.page(request, response, "documents", "Văn bản", "docs");
                }
            }
        });
    }
}
