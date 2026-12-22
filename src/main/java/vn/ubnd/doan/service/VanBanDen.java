package vn.ubnd.doan.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import vn.ubnd.doan.model.IncomingSample;

// Ghi sổ văn bản đến
final class VanBanDen {
    private final WorkspaceService s;

    VanBanDen(WorkspaceService service) { s = service; }

    // Ghi văn bản đến vào sổ
    JsonObject registerIncoming(JsonObject user, JsonObject fields) {
        J.allow(fields, "variant", "no", "title", "issuer", "issued", "due", "summary");
        IncomingSample sample = IncomingSample.fromKey(J.s(fields, "variant")); // null khi văn thư tự nhập, không dùng mẫu
        J.check(sample != null || J.s(fields, "variant").isBlank(), 400, "VALIDATION", "Mẫu văn bản không đúng.");
        String summary = J.s(fields, "summary").trim();
        String serial = J.required(fields, "no"), issuer = J.required(fields, "issuer");
        String issued = J.required(fields, "issued"), due = J.s(fields, "due");
        String sourceId = J.sha(serial + "|" + issuer + "|" + issued).substring(0, 20);
        JsonArray source = J.GSON.toJsonTree(List.of("CongVanDen_" + sourceId + ".pdf", "pdf", "ioffice")).getAsJsonArray();
        JsonObject prepared = importAction(user, "addImportFile", source, "").getAsJsonObject();
        String importId = J.s(prepared, "id");
        importAction(user, "runImport", J.GSON.toJsonTree(List.of(importId)).getAsJsonArray(), "");
        JsonObject verified = J.obj("so", serial, "trichyeu", J.required(fields, "title"), "coquan", issuer,
            "ngayIso", issued, "hanIso", due, "loai", "Công văn");
        JsonObject result = importAction(user, "approveImport",
            J.GSON.toJsonTree(List.of(new JsonPrimitive(importId), verified)).getAsJsonArray(), "").getAsJsonObject();
        JsonObject document = s.find("docs", J.s(J.o(result, "doc"), "id"));
        document.addProperty("source", "Văn thư tiếp nhận");
        document.addProperty("summary", summary.isBlank() && sample != null ? sample.getSummary() : summary);
        if (sample == null) document.add("files", new JsonArray()); // tệp gốc do văn thư tải lên sau khi ghi sổ
        else document.add("suggestion", J.obj("sample", sample.getKey(), "title", sample.getTask(),
            "result", sample.getResult(), "evidence", sample.getEvidence(), "due", due,
            "needsReview", due.isBlank()));
        return document;
    }

    // Phòng nhận văn bản mới
    private String importDept(JsonObject u) {
        String ownDept = J.s(u, "dept");
        if (!ownDept.isBlank() && s.has(u, "docImport", ownDept)) return ownDept;
        for (JsonElement raw : s.list("depts")) {
            JsonObject d = raw.getAsJsonObject();
            if (s.tenant(u).equals(J.s(d, "tenantId")) && s.has(u, "docImport", J.s(d, "id"))) return J.s(d, "id");
        }
        return ownDept.isBlank() ? s.vanBan.defaultDept(s.tenant(u)) : ownDept;
    }

    // Nhập nhiều tệp: thêm, đọc, thử lại, duyệt
    JsonElement importAction(JsonObject u, String action, JsonArray args, String clientId) {
        J.check(s.has(u, "docImport", null), 403, "FORBIDDEN", "Bạn không có quyền nhập và kiểm tra văn bản.");
        if (action.equals("addImportFile")) {
            String name = J.argString(args, 0), kind = J.argString(args, 1), from = J.optionalString(args, 2);
            J.check(Set.of("pdf", "word", "image").contains(kind),
                400, "CLASSIFIED_OR_UNSUPPORTED", "Không hỗ trợ loại tệp này; tài liệu mật không được nhập.");
            s.tepTin.validateName(name);
            J.check(from.isBlank() || Set.of("upload", "ioffice").contains(from), 400, "VALIDATION", "Nguồn nhập không hợp lệ.");
            J.check(s.demo, 501, "INTEGRATION_NOT_CONFIGURED", "Chưa thiết lập việc đọc tệp tự động.");
            String identity = J.sha(s.tenant(u) + ":" + (from.isBlank() ? "upload" : from) + ":" + name.toLowerCase(Locale.ROOT));
            String duplicate = "";
            for (JsonElement raw : s.list("imports")) {
                JsonObject old = raw.getAsJsonObject();
                if (s.tenant(u).equals(J.s(old, "tenantId")) && identity.equals(J.s(old, "sourceIdentity"))
                    && J.s(old, "status").equals("done"))
                    duplicate = J.s(old, "docId");
            }
            JsonObject im = J.obj("id", s.newId("i", clientId), "file", name, "kind", kind, "size", "Bản giấy",
                "status", duplicate.isBlank() ? "queued" : "dup", "progress", 0, "by", J.s(u, "id"), "dept", importDept(u),
                "at", s.now(), "from", from.isBlank() ? "upload" : from, "dupOf", duplicate.isBlank() ? null : duplicate,
                "lines", new JsonArray(), "head", new JsonObject(), "fields", new JsonObject(), "sugTasks", new JsonArray(),
                "sugEvents", new JsonArray(), "simulated", true, "stored", false, "sourceIdentity", identity,
                "tenantId", s.tenant(u), "integrationStatus", "not_configured");
            s.list("imports").add(im);
            return im;
        }
        JsonObject im = s.tenantObject(u, "imports", J.argString(args, 0));
        String dept = J.s(im, "dept").isBlank() ? s.vanBan.defaultDept(s.tenant(u)) : J.s(im, "dept");
        J.check(s.has(u, "docImport", dept), 403, "FORBIDDEN", "Bản nhập nằm ngoài phạm vi văn thư của bạn.");
        if (action.equals("runImport") || action.equals("retryImport")) {
            J.check(s.demo, 501, "INTEGRATION_NOT_CONFIGURED", "Chưa thiết lập việc đọc tệp tự động.");
            J.check(!Set.of("done", "dup").contains(J.s(im, "status")),
                409, "WORKFLOW_CONFLICT", "Văn bản này đã có trong sổ đến.");
            im.addProperty("simulated", true);
            im.addProperty("status", "ready");
            im.addProperty("progress", 100);
            im.add("error", JsonNull.INSTANCE);
            im.addProperty("notice", "Nội dung chưa được đọc tự động. Cần nhập và kiểm tra trước khi duyệt.");
            return im;
        }
        J.check(J.s(im, "status").equals("ready") && J.s(im, "dupOf").isBlank(),
            409, "IMPORT_CONFLICT", "Bản nhập chưa sẵn sàng, bị trùng hoặc đã được duyệt.");
        JsonObject f = J.argObj(args, 1);
        J.allow(f, "so", "trichyeu", "coquan", "ngayIso", "hanIso", "loai", "recipient", "classification", "sugTasks",
            "sugEvents");
        J.check(!f.has("classification") || Set.of("public", "normal", "Thường", "Không mật").contains(J.s(f, "classification")),
            400, "CLASSIFIED_DOCUMENT", "Tài liệu mật không được nhập vào sổ này.");
        String no = J.required(f, "so"), title = J.required(f, "trichyeu"), issuer = J.required(f,
            "coquan"), issued = J.required(f, "ngayIso");
        LocalDateTime issuedDate = J.date(issued, false);
        if (!J.s(f, "hanIso").isBlank()) {
            LocalDateTime dueDate = J.date(J.s(f, "hanIso"), true);
            J.check(!dueDate.toLocalDate().isBefore(issuedDate.toLocalDate()),
                400, "VALIDATION", "Hạn xử lý không được trước ngày ban hành.");
        }
        if (!J.s(f, "recipient").isBlank()) {
            s.participant(u, J.s(f, "recipient"));
            J.check(s.has(u, "docImport", J.s(s.user(J.s(f, "recipient")), "dept")),
                403, "FORBIDDEN", "Người nhận ngoài phạm vi văn thư được cấp.");
        }
        String identity = J.sha(s.tenant(u) + ":" + no.trim().toLowerCase(Locale.ROOT) + ":" + issuer.trim().toLowerCase(Locale.ROOT) + ":" + issued);
        for (JsonElement raw : s.list("docs")) {
            JsonObject doc = raw.getAsJsonObject();
            if (s.tenant(u).equals(J.s(doc, "tenantId")))
                J.check(!identity.equals(J.s(doc, "sourceIdentity"))
                    && !(no.equalsIgnoreCase(J.s(doc, "no")) && issued.equals(J.s(doc, "date"))),
                    409, "DUPLICATE_IMPORT", "Văn bản nguồn đã được nhập.");
        }
        JsonObject org = J.o(J.o(s.state(), "orgSettings"), s.tenant(u)), book = null;
        for (JsonElement raw : J.a(org, "books"))
            if (J.s(raw.getAsJsonObject(), "id").equals("den")) book = raw.getAsJsonObject();
        J.check(book != null, 409, "CONFIGURATION", "Chưa có sổ văn bản đến.");
        JsonObject doc = J.obj("id", s.newId("d", clientId), "dir", "in", "inNo", J.n(book, "next"), "book", J.s(book, "name"),
            "seenBy", List.of(J.s(u, "id")), "no", no, "title", title, "issuer", issuer, "date", issued, "received", s.now(),
            "due", J.s(f, "hanIso").isBlank() ? null : J.s(f, "hanIso"),
            "type", J.s(f, "loai").isBlank() ? "Công văn" : J.s(f, "loai"), "urgency", "Thường", "source", "Văn thư nhập sổ",
            "status", "Chờ xử lý", "importedAt", s.now(), "updatedAt", s.now(),
            "files", List.of(J.obj("name", J.s(im, "file"), "size", J.s(im, "size"), "kind", J.s(im, "kind"), "stored", false,
                "simulated", true)),
            "tasks", new JsonArray(), "events", new JsonArray(),
            "recipient", J.s(f, "recipient").isBlank() ? null : J.s(f, "recipient"), "dept", dept,
            "summary", "Văn thư đã nhập và kiểm tra thông tin ghi sổ.", "sourceIdentity", identity, "simulated", true,
            "tenantId", s.tenant(u));
        s.list("docs").add(doc);
        book.addProperty("next", J.n(book, "next") + 1);
        JsonObject made = J.obj("tasks", new JsonArray(), "events", new JsonArray());
        List<String> docWatchers = new ArrayList<>();
        if (!J.s(f, "recipient").isBlank()) docWatchers.add(J.s(f, "recipient"));
        for (JsonElement raw : s.list("users")) {
            JsonObject candidate = raw.getAsJsonObject();
            if (s.tenant(u).equals(s.tenant(candidate)) && s.active(candidate) && !s.admin(candidate)
                && s.has(candidate, "assign", dept)) {
                docWatchers.add(J.s(candidate, "id"));
            }
        }
        s.thongBao.notifyUsers(u, docWatchers, "doc", "Văn bản đến mới: " + title, "document", J.s(doc, "id"));
        JsonArray suggestedTasks = f.has("sugTasks") ? J.a(f, "sugTasks") : J.a(im, "sugTasks");
        for (JsonElement raw : suggestedTasks) {
            JsonObject suggestion = raw.getAsJsonObject();
            if (!J.b(suggestion, "on")) continue;
            JsonObject taskFields = J.obj("title", J.s(suggestion, "title"), "owner", J.s(suggestion, "owner"),
                "due", J.s(suggestion, "due"), "collab", J.a(suggestion, "collab"),
                "pr", J.s(suggestion, "pr").isBlank() ? "med" : J.s(suggestion, "pr"), "doc", J.s(doc, "id"));
            JsonObject t = s.congViec.createTask(u, taskFields, "");
            J.a(made, "tasks").add(J.s(t, "id"));
        }
        JsonArray suggestedEvents = f.has("sugEvents") ? J.a(f, "sugEvents") : J.a(im, "sugEvents");
        for (JsonElement raw : suggestedEvents) {
            JsonObject suggestion = raw.getAsJsonObject();
            if (!J.b(suggestion, "on")) continue;
            JsonObject e = s.lichHop.createEvent(u, J.obj("title", J.s(suggestion, "title"),
                "host", J.s(f, "recipient").isBlank() ? J.s(u, "id") : J.s(f, "recipient"), "att", List.of(J.s(u, "id")),
                "start", J.s(suggestion, "start"), "end", J.s(suggestion, "end"), "place", J.s(suggestion, "place"),
                "docs", List.of(J.s(doc, "id"))), "");
            J.a(doc, "events").add(J.s(e, "id"));
            J.a(made, "events").add(J.s(e, "id"));
        }
        im.addProperty("status", "done");
        im.addProperty("docId", J.s(doc, "id"));
        im.add("made", made);
        return J.obj("doc", doc, "made", made);
    }
}
