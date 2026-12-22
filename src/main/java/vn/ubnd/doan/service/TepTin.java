package vn.ubnd.doan.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

// Tải lên, kiểm tra và tải về tệp đính kèm
final class TepTin {
    private final WorkspaceService s;

    TepTin(WorkspaceService service) { s = service; }

    // Kiểm tra các tệp được gắn có thuộc đúng nơi không
    JsonArray fileMetadata(JsonObject u, JsonArray values, String contextType, String contextId) {
        JsonArray result = new JsonArray();
        for (JsonElement raw : values) {
            J.check(raw.isJsonObject(), 400, "VALIDATION", "Tệp đính kèm phải có mã tải lên.");
            String id = J.required(raw.getAsJsonObject(), "id");
            JsonObject record = null;
            for (JsonElement file : J.a(s.state(), "fileRecords"))
                if (J.s(file.getAsJsonObject(), "id").equals(id)) record = file.getAsJsonObject();
            J.check(record != null && s.tenant(u).equals(J.s(record, "tenantId"))
                && J.s(record, "contextType").equals(contextType) && J.s(record, "contextId").equals(contextId),
                400, "VALIDATION", "Tệp chưa được tải lên trong đúng ngữ cảnh.");
            result.add(publicFile(record));
        } return result;
    }

    JsonObject publicFile(JsonObject record) {
        return J.obj("id", J.s(record, "id"), "name", J.s(record, "name"), "size", J.s(record, "size"),
            "kind", J.s(record, "kind"), "mime", J.s(record, "mime"), "bytes", J.n(record, "bytes"), "stored", true);
    }

    void validateName(String name) {
        J.check(!name.isBlank() && name.length() <= 200 && !name.contains("/") && !name.contains("\\") && !name.equals(".")
            && !name.equals("..") && name.chars().noneMatch(c -> c < 32 || c == 127),
            400, "VALIDATION", "Tên tệp không hợp lệ.");
    }

    // Kiểm tra quyền xem hoặc sửa nơi gắn tệp
    private void fileContext(JsonObject u, String type, String id, boolean write) {
        if (type.equals("task")) {
            JsonObject t = s.congViec.task(u, id);
            if (write) {
                s.congViec.mutable(t);
                J.check(Set.of("draft", "todo", "doing").contains(J.s(t, "st")),
                    409, "WORKFLOW_CONFLICT", "Chỉ đính kèm tệp khi công việc đang thực hiện.");
                J.check(s.congViec.involved(u, t) || s.has(u, "edit", J.s(t, "dept")),
                    403, "FORBIDDEN", "Không được tải tệp vào công việc này.");
            }
        } else if (type.equals("document")) {
            JsonObject d = s.vanBan.document(u, id);
            if (write)
                J.check(J.s(d, "dir").equals("out") ? J.s(d, "author").equals(J.s(u, "id")) && J.s(d, "status").equals("Dự thảo")
                    : s.has(u, "docImport", s.vanBan.docDept(d)),
                    403, "FORBIDDEN", "Không được tải tệp vào văn bản này.");
        } else if (type.equals("event")) {
            JsonObject e = s.lichHop.event(u, id);
            if (write)
                J.check(!J.s(e, "status").equals("cancelled")
                    && (J.s(e, "host").equals(J.s(u, "id")) || J.s(e, "createdBy").equals(J.s(u, "id"))),
                    403, "FORBIDDEN", "Chỉ người tổ chức hoặc chủ trì được tải tài liệu sự kiện.");
        } else if (type.equals("ticket")) {
            JsonObject ticket = s.tickets.open(u, id);
            if (write)
                J.check(J.s(ticket, "by").equals(J.s(u, "id")) && J.a(ticket, "files").isEmpty()
                    && !J.s(ticket, "status").equals("closed"),
                    403, "FORBIDDEN", "Chỉ người gửi được đính kèm một ảnh.");
        } else throw new ApiError(400, "VALIDATION", "Ngữ cảnh tệp phải là task, document, event hoặc ticket.");
    }

    // Kiểm tra tên và loại tệp trước khi lưu
    void checkFile(byte[] bytes, String name) {
        validateName(name);
        try { mime(bytes, name); }
        catch (ApiError loi) {
            throw new ApiError(400, "UNSUPPORTED_FILE",
                "Tệp " + name + " không đúng định dạng. Hãy dùng Word, Excel, PowerPoint, PDF, ảnh hoặc .txt.");
        }
    }

    // Kiểm tra ảnh trước khi gửi phiếu
    void checkImage(byte[] bytes, String name) {
        validateName(name);
        J.check(mime(bytes, name).startsWith("image/"),
            400, "UNSUPPORTED_FILE", "Chỉ đính kèm được ảnh PNG, JPG, GIF hoặc WEBP.");
    }

    // Nhận loại tệp theo nội dung và đuôi tệp
    String mime(byte[] bytes, String name) {
        String extension = name.contains(".") ? name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT) : "";
        String start = new String(Arrays.copyOf(bytes, Math.min(bytes.length, 12)), StandardCharsets.ISO_8859_1);
        if (extension.equals("pdf") && start.startsWith("%PDF-")) return "application/pdf";
        if (extension.equals("png") && bytes.length >= 8
            && HexFormat.of().formatHex(Arrays.copyOf(bytes, 8)).equals("89504e470d0a1a0a"))
            return "image/png";
        if (Set.of("jpg", "jpeg").contains(extension) && bytes.length >= 3 && (bytes[0] & 255) == 255 && (bytes[1] & 255) == 216
            && (bytes[2] & 255) == 255)
            return "image/jpeg";
        if (extension.equals("gif") && (start.startsWith("GIF89a") || start.startsWith("GIF87a"))) return "image/gif";
        if (extension.equals("webp") && start.startsWith("RIFF") && start.endsWith("WEBP")) return "image/webp";
        if (start.startsWith("PK\u0003\u0004")) return switch (extension) {
            case "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            case "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
            case "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation";
            default -> throw new ApiError(400, "UNSUPPORTED_FILE", "Định dạng tệp không được hỗ trợ.");
        };
        if (bytes.length >= 8 && HexFormat.of().formatHex(Arrays.copyOf(bytes, 8)).equals("d0cf11e0a1b11ae1")
            && Set.of("doc", "xls", "ppt").contains(extension))
            return extension.equals("doc") ? "application/msword" : extension.equals("xls") ? "application/vnd.ms-excel"
                : "application/vnd.ms-powerpoint";
        if (Set.of("txt", "csv").contains(extension)) {
            try {
                StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes));
                for (byte b : bytes)
                    J.check(b == 9 || b == 10 || b == 13 || (b & 255) >= 32,
                        400, "UNSUPPORTED_FILE", "Tệp văn bản có dữ liệu nhị phân.");
                return extension.equals("txt") ? "text/plain; charset=utf-8" : "text/csv; charset=utf-8";
            }
            catch (java.nio.charset.CharacterCodingException err) {
                throw new ApiError(400, "UNSUPPORTED_FILE", "Văn bản phải dùng UTF-8.");
            }
        }
        throw new ApiError(400, "UNSUPPORTED_FILE", "Định dạng hoặc nội dung tệp không hợp lệ.");
    }

    // Tải một tệp lên
    JsonObject upload(JsonObject session, JsonObject input) throws Exception {
        return storeFile(session, input, false);
    }

    // Tải tệp rồi gắn luôn vào công việc hoặc văn bản
    void attachFile(JsonObject session, JsonObject input) throws Exception {
        storeFile(session, input, true);
    }

    // Ghi tệp vào thư mục dữ liệu rồi lưu thông tin
    private JsonObject storeFile(JsonObject session, JsonObject input, boolean attach) throws Exception {
        s.ensureSession(session);
        J.allow(input, "contextType", "contextId", "name", "contentBase64", "classification", "expectedVersion");
        JsonObject u = s.me(session);
        String type = J.required(input, "contextType"), contextId = J.required(input, "contextId"), name = J.required(input,
            "name");
        fileContext(u, type, contextId, true);
        validateName(name);
        J.check(!input.has("classification")
            || Set.of("public", "normal", "Thường", "Không mật").contains(J.s(input, "classification")),
            400, "CLASSIFIED_DOCUMENT", "Không tải tài liệu mật lên đây.");
        if (input.has("expectedVersion"))
            J.check(J.n(input, "expectedVersion") == s.version(), 409, "VERSION_CONFLICT", "Dữ liệu đã thay đổi; hãy tải lại.");
        String encoded = J.s(input, "contentBase64");
        J.check(!encoded.isBlank(), 400, "VALIDATION", "Cần nội dung tệp Base64.");
        J.check(encoded.length() <= 7_000_000, 413, "UPLOAD_TOO_LARGE", "Tệp vượt giới hạn 5 MiB.");
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(encoded);
        } catch (IllegalArgumentException err) {
            throw new ApiError(400, "VALIDATION", "Dữ liệu tệp không phải Base64 hợp lệ.");
        }
        J.check(bytes.length > 0 && bytes.length <= 5 * 1024 * 1024,
            bytes.length == 0 ? 400 : 413, "UPLOAD_TOO_LARGE", "Tệp phải có nội dung và không vượt 5 MiB.");
        String mime = mime(bytes, name), id = "f_" + UUID.randomUUID();
        Path folder = s.directory.resolve("files"), file = folder.resolve(id + ".blob"), temporary = folder.resolve(id + ".tmp");
        Files.createDirectories(folder);
        JsonObject backup = s.state().deepCopy();
        try {
            try (FileChannel channel = FileChannel.open(temporary, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)) {
                ByteBuffer buffer = ByteBuffer.wrap(bytes);
                while (buffer.hasRemaining()) channel.write(buffer);
                channel.force(true);
            }
            Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE);
            String kind = mime.equals("application/pdf") ? "pdf" : mime.startsWith("image/") ? "image" : mime.contains("sheet")
                || mime.contains("excel") ? "xls" : "doc";
            JsonObject record = J.obj("id", id, "name", name, "size", bytes.length + " B", "bytes", bytes.length, "kind", kind,
                "mime", mime, "contextType", type, "contextId", contextId, "tenantId", s.tenant(u), "by", J.s(u, "id"),
                "at", s.now());
            J.a(s.state(), "fileRecords").add(record);
            if (attach) {
                J.check(Set.of("task", "document", "event", "ticket").contains(type),
                    400, "VALIDATION", "Chỉ đính kèm tệp vào công việc, văn bản, lịch hoặc yêu cầu hỗ trợ.");
                if (type.equals("ticket")) checkImage(bytes, name);
                JsonObject holder = switch (type) {
                    case "task" -> s.congViec.task(u, contextId);
                    case "document" -> s.vanBan.document(u, contextId);
                    case "event" -> s.lichHop.event(u, contextId);
                    default -> s.tickets.open(u, contextId);
                };
                J.a(holder, "files").add(publicFile(record));
                if (!type.equals("ticket")) s.history(holder, u, "file", "Đính kèm " + name);
            }
            s.state().addProperty("version", s.version() + 1);
            s.audit(u, "upload", id, s.tenant(u));
            s.save();
            return J.obj("ok", true, "result", publicFile(record), "workspace", s.filtered(session), "version", s.version());
    } catch (Exception err) {
        s.restore(backup);
        Files.deleteIfExists(temporary);
        Files.deleteIfExists(file);
        throw err;
    }
    }

    // Đọc tệp để tải về
    WorkspaceService.Download download(JsonObject session, String id) throws IOException {
        s.ensureSession(session);
        JsonObject u = s.me(session), record = null;
        J.check(id.matches("f_[a-f0-9-]{36}"), 404, "NOT_FOUND", "Không tìm thấy tệp.");
        for (JsonElement raw : J.a(s.state(), "fileRecords"))
            if (J.s(raw.getAsJsonObject(), "id").equals(id)) record = raw.getAsJsonObject();
        // quản trị được mở ảnh của phiếu mình xử lý
        boolean ofTicket = record != null && J.s(record, "contextType").equals("ticket");
        J.check(record != null && (ofTicket || !s.tenant(u).isBlank() && s.tenant(u).equals(J.s(record, "tenantId"))),
            404, "NOT_FOUND", "Không tìm thấy tệp trong phạm vi của bạn.");
        fileContext(u, J.s(record, "contextType"), J.s(record, "contextId"), false);
        Path file = s.directory.resolve("files").resolve(id + ".blob");
        J.check(Files.isRegularFile(file), 404, "NOT_FOUND", "Tệp chưa có dữ liệu lưu trữ.");
        return new WorkspaceService.Download(publicFile(record), Files.readAllBytes(file));
    }
}
