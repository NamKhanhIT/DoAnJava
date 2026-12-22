package vn.ubnd.doan.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import vn.ubnd.doan.model.IncomingSample;
import vn.ubnd.doan.service.ApiError;
import vn.ubnd.doan.service.J;
import vn.ubnd.doan.service.WorkspaceService;

@WebServlet({"/tep", "/van-ban/mau"})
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
            WorkspaceService.Download file = Web.service(request).download(Web.session(request), Web.text(request, "id"));
            send(response, J.s(file.metadata(), "mime"), J.s(file.metadata(), "name"), file.bytes());
        } catch (ApiError failure) {
            Web.error(request, response, failure);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException, ServletException {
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
            Web.redirect(request, response, (type.equals("task") ? "/cong-viec" : "/van-ban") + "/chi-tiet?id=" + Web.urlPart(id));
        } catch (ApiError failure) {
            Web.error(request, response, failure);
        } catch (IllegalStateException oversized) {
            Web.error(request, response, 413, "Tệp vượt giới hạn 5 MiB.");
        } catch (Exception failure) {
            getServletContext().log("Lỗi đính kèm tệp.", failure);
            Web.error(request, response, 500, "Chưa lưu được tệp.");
        }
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
