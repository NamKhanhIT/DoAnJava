package vn.ubnd.doan.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import vn.ubnd.doan.model.IncomingSample;
import vn.ubnd.doan.model.Views;
import vn.ubnd.doan.service.ApiError;
import vn.ubnd.doan.service.DocTep;
import vn.ubnd.doan.service.J;
import vn.ubnd.doan.service.TrichVanBan;
import vn.ubnd.doan.service.WorkspaceService;
import vn.ubnd.doan.service.XemWord;

@WebServlet({"/tep", "/tep/doc", "/tep/xem", "/van-ban/mau"})
@MultipartConfig(maxFileSize = 5 * 1024 * 1024, maxRequestSize = 5 * 1024 * 1024 + 128 * 1024)
public final class FilesServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException, ServletException {
        try {
            if (request.getServletPath().equals("/van-ban/mau")) {
                IncomingSample sample = IncomingSample.fromKey(Web.text(request, "sample"));
                J.check(sample != null, 404, "NOT_FOUND", "Không tìm thấy công văn.");
                String content = "NỘI DUNG CÔNG VĂN ĐẾN (bản ghi nội dung, không thay bản gốc)\n\n"
                    + sample.getReference() + " — " + sample.getTitle() + "\n\n"
                    + sample.getSummary() + "\n\nKết quả cần nộp: " + sample.getResult() + "\n";
                send(response, "text/plain; charset=UTF-8", "noi-dung-cong-van.txt", content.getBytes(StandardCharsets.UTF_8));
                return;
            }
            if (request.getServletPath().equals("/tep/xem")) {
                xem(request, response);
                return;
            }
            WorkspaceService.Download file = Web.service(request).download(Web.session(request), Web.text(request, "id"));
            send(response, J.s(file.metadata(), "mime"), J.s(file.metadata(), "name"), file.bytes());
        } catch (ApiError failure) {
            Web.error(request, response, failure);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException, ServletException {
        if (request.getServletPath().equals("/tep/doc")) {
            docThu(request, response);
            return;
        }
        if (!request.getServletPath().equals("/tep")) {
            response.sendError(405);
            return;
        }
        try {
            Part part = request.getPart("file");
            J.check(part != null && part.getSubmittedFileName() != null && part.getSize() > 0,
                400, "VALIDATION", "Chọn một tệp cần đính kèm.");
            String id = Web.text(request, "id");
            // Trang văn bản gửi contextType=document; trang công việc không gửi gì.
            String type = Web.text(request, "contextType").equals("document") ? "document" : "task";
            String version = Web.text(request, "version");
            J.check(version.matches("[0-9]{1,18}"), 400, "VALIDATION", "Thiếu phiên bản dữ liệu.");
            try (var input = part.getInputStream()) {
                String encoded = Base64.getEncoder().encodeToString(input.readAllBytes());
                Web.service(request).attachFile(Web.session(request), J.obj(
                    "contextType", type, "contextId", id, "name", part.getSubmittedFileName(),
                    "expectedVersion", version, "contentBase64", encoded));
            }
            Web.success(request, "attachTaskFile");
            Web.redirect(request, response,
                (type.equals("task") ? "/cong-viec" : "/van-ban") + "/chi-tiet?id=" + Web.urlPart(id));
        } catch (ApiError failure) {
            Web.error(request, response, failure);
        } catch (IllegalStateException oversized) {
            Web.error(request, response, 413, "Tệp vượt giới hạn 5 MiB.");
        } catch (Exception failure) {
            getServletContext().log("Lỗi đính kèm tệp.", failure);
            Web.error(request, response, 500, "Chưa lưu được tệp.");
        }
    }

    // Đọc thử một tệp vừa chọn trên máy, không lưu lại: trả về nội dung và các thông tin tìm được
    private void docThu(HttpServletRequest request, HttpServletResponse response) throws IOException {
        try {
            Part part = request.getPart("file");
            J.check(part != null && part.getSubmittedFileName() != null && part.getSize() > 0,
                400, "VALIDATION", "Chọn một tệp để đọc.");
            byte[] bytes;
            try (var input = part.getInputStream()) { bytes = input.readAllBytes(); }
            List<DocTep.Doan> doan = DocTep.doc(part.getSubmittedFileName(), bytes);
            Map<String, String> phong = new LinkedHashMap<>();
            for (JsonObject d : Views.rows(J.a(workspace(request), "depts"))) phong.put(J.s(d, "id"), J.s(d, "name"));
            json(response, 200, J.obj("ten", part.getSubmittedFileName(), "doan", doan,
                "giay", XemWord.doc(part.getSubmittedFileName(), bytes), "vb", TrichVanBan.trich(doan, phong)));
        } catch (ApiError failure) {
            json(response, failure.status(), J.obj("loi", failure.getMessage()));
        } catch (IllegalStateException oversized) {
            json(response, 413, J.obj("loi", "Tệp vượt giới hạn 5 MB."));
        } catch (Exception failure) {
            getServletContext().log("Lỗi đọc tệp.", failure);
            json(response, 500, J.obj("loi", "Chưa đọc được tệp này."));
        }
    }

    // Xem trước một tệp đã lưu (id) hoặc một văn bản trong kho (vb)
    private void xem(HttpServletRequest request, HttpServletResponse response) throws IOException {
        try {
            String vb = Web.text(request, "vb");
            if (!vb.isBlank()) {
                JsonObject d = Views.rows(J.a(workspace(request), "docs")).stream().filter(x -> J.s(x, "id").equals(vb))
                    .findFirst().orElse(null);
                J.check(d != null, 404, "NOT_FOUND", "Không tìm thấy văn bản trong phạm vi của bạn.");
                json(response, 200, J.obj("ten", J.s(d, "title"), "so", J.s(d, "no"), "coQuan", J.s(d, "issuer"), "ngay",
                    Views.d(J.s(d, "date")),
                    "noiDung", (J.s(d, "summary") + "\n" + J.s(d, "body")).trim(), "tep", J.a(d, "files")));
                return;
            }
            WorkspaceService.Download file = Web.service(request).download(Web.session(request), Web.text(request, "id"));
            String ten = J.s(file.metadata(), "name");
            json(response, 200, J.obj("ten", ten, "doan", DocTep.doc(ten, file.bytes()), "giay", XemWord.doc(ten, file.bytes())));
        } catch (ApiError failure) {
            json(response, failure.status(), J.obj("loi", failure.getMessage()));
        }
    }

    private static JsonObject workspace(HttpServletRequest request) throws IOException {
        return J.o(Web.service(request).workspaceResult(Web.session(request)), "workspace");
    }

    private static void json(HttpServletResponse response, int status, JsonObject data) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json; charset=UTF-8");
        response.getWriter().write(J.GSON.toJson(data));
    }

    private static void send(HttpServletResponse response, String type, String name, byte[] bytes) throws IOException {
        response.setContentType(type);
        // Ảnh cho xem ngay trên trang, tệp khác thì tải về
        boolean image = List.of("image/png", "image/jpeg", "image/gif", "image/webp").contains(type);
        response.setHeader("Content-Disposition",
            (image ? "inline" : "attachment") + "; filename=\"download\"; filename*=UTF-8''" + Web.urlPart(name));
        response.setContentLength(bytes.length);
        response.getOutputStream().write(bytes);
    }
}
