package vn.ubnd.doan.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import vn.ubnd.doan.model.TheThuc;

// Soạn, trình duyệt, ký và cấp số văn bản đi
final class VanBanDi {
    private final WorkspaceService s;

    VanBanDi(WorkspaceService service) { s = service; }

    // Lưu dự thảo văn bản đi
    JsonObject saveOutgoing(JsonObject u, JsonObject f, String clientId) {
        J.check(!s.admin(u) && !s.tenant(u).isBlank(), 403, "FORBIDDEN", "Tài khoản vận hành không được soạn văn bản của xã.");
        J.allow(f, "id", "title", "type", "date", "to", "summary", "content", "body", "urgency", "approver", "signer", "dept",
            "files", "tasks", "events", "kinhGui", "thamQuyen");
        J.check(J.s(f, "body").length() <= TheThuc.DAI_TOI_DA, 400, "VALIDATION", "Nội dung văn bản tối đa 20.000 ký tự.");
        J.check(J.s(f, "type").isBlank() || TheThuc.LOAI.containsKey(J.s(f, "type")),
            400, "VALIDATION", "Loại văn bản không hợp lệ.");
        J.check(J.s(f, "urgency").isBlank() || TheThuc.DO_KHAN.contains(J.s(f, "urgency")),
            400, "VALIDATION", "Độ khẩn không hợp lệ.");
        if (!f.has("approver") && f.has("signer")) f.add("approver", f.get("signer"));
        if (!f.has("signer") && f.has("approver")) f.add("signer", f.get("approver"));
        JsonObject doc;
        boolean create = J.s(f, "id").isBlank();
        String id = create ? s.newId("d", clientId) : J.s(f, "id");
        if (create)
            doc = J.obj("id", id, "dir", "out", "author", J.s(u, "id"), "dept", J.s(u, "dept"), "no", "(chưa cấp số)",
                "issuer", "{ORG}", "status", "Dự thảo", "source", "Soạn thảo", "files", new JsonArray(), "tasks", new JsonArray(),
                "events", new JsonArray(), "seenBy", List.of(J.s(u, "id")), "history", new JsonArray(), "tenantId", s.tenant(u),
                "integrationStatus", "not_configured");
        else {
            doc = s.vanBan.document(u, id);
            J.check(J.s(doc, "dir").equals("out") && J.s(doc, "author").equals(J.s(u, "id")),
                403, "FORBIDDEN", "Chỉ người soạn được sửa dự thảo của mình.");
            J.check(J.s(doc, "status").equals("Dự thảo"), 409, "WORKFLOW_CONFLICT", "Chỉ sửa văn bản ở trạng thái dự thảo.");
        }
        JsonObject candidate = doc.deepCopy();
        for (var field : f.entrySet()) candidate.add(field.getKey(), field.getValue());
        J.required(candidate, "title");
        J.date(J.required(candidate, "date"), false);
        if (!J.s(candidate, "dept").equals(J.s(u, "dept")))
            J.check(s.has(u, "assign", J.s(candidate, "dept")), 403, "FORBIDDEN", "Không được soạn thay phòng ngoài phạm vi.");
        s.tenantObject(u, "depts", J.s(candidate, "dept"));
        JsonObject reviewer = s.participant(u, J.required(candidate, "approver"));
        J.check(!J.s(reviewer, "id").equals(J.s(u, "id")) && s.has(reviewer, "approve", J.s(candidate, "dept")),
            403, "FORBIDDEN", "Phải chọn người duyệt khác người soạn và có quyền trong phòng.");
        for (String taskId : J.strings(J.a(candidate, "tasks"))) s.congViec.task(u, taskId);
        for (String eventId : J.strings(J.a(candidate, "events"))) s.lichHop.event(u, eventId);
        for (var field : f.entrySet()) {
            if (field.getKey().equals("files") || field.getKey().equals("id")) continue;
            if (field.getKey().equals("type") && J.s(f, "type").isBlank()) continue;
            doc.add(field.getKey(), field.getValue().deepCopy());
        }
        if (f.has("files")) doc.add("files", s.tepTin.fileMetadata(u, J.a(f, "files"), "document", id));
        doc.addProperty("draftBy", J.s(doc, "author"));
        doc.addProperty("deptCode", s.phongBan.code(J.s(doc, "dept")));
        if (J.s(doc, "type").isBlank()) doc.addProperty("type", "Công văn");
        if (!doc.has("summary")) doc.addProperty("summary", "");
        doc.addProperty("updatedAt", s.now());
        if (create) s.list("docs").add(doc);
        s.history(doc, u, "draft", "Lưu bản dự thảo");
        return doc;
    }

    // Chuyển bước: trình, duyệt, trả lại, ký, cấp số
    JsonElement transitionOutgoing(JsonObject u, String id, String transition, String reason) {
        JsonObject d = s.vanBan.document(u, id);
        J.check(J.s(d, "dir").equals("out"), 400, "VALIDATION", "Đây không phải văn bản đi.");
        String status = J.s(d, "status"), dept = s.vanBan.docDept(d), approverId = J.s(d, "approver");
        boolean author = J.s(d, "author").equals(J.s(u, "id")), reviewer = !author
            && (approverId.equals(J.s(u, "id")) || s.delegates(u, approverId, "approve", dept)) && s.has(u, "approve", dept);
        String historyText = reason;
        switch (transition) {
            case "submit" -> {
                J.check(author, 403, "FORBIDDEN", "Chỉ người soạn được trình văn bản.");
                J.check(status.equals("Dự thảo"), 409, "WORKFLOW_CONFLICT", "Văn bản không ở trạng thái dự thảo.");
                d.addProperty("status", "Chờ trình duyệt");
                if (historyText.isBlank()) historyText = "Trình duyệt nội dung";
                List<String> approvers = new ArrayList<>();
                if (!approverId.isBlank()) approvers.add(approverId);
                for (JsonElement raw : s.list("users")) {
                    JsonObject cand = raw.getAsJsonObject();
                    if (s.tenant(u).equals(s.tenant(cand)) && s.active(cand) && s.delegates(cand, approverId, "approve", dept))
                        approvers.add(J.s(cand, "id"));
                }
                s.thongBao.notifyUsers(u, approvers, "doc", "Văn bản đi chờ duyệt: " + J.s(d, "title"), "document", id);
            }
            case "approve" -> {
                J.check(reviewer, 403, "FORBIDDEN", "Chỉ người duyệt có thẩm quyền được phê duyệt; người soạn không tự duyệt.");
                J.check(status.equals("Chờ trình duyệt"), 409, "WORKFLOW_CONFLICT", "Văn bản chưa chờ duyệt.");
                d.addProperty("status", "Đã duyệt nội dung");
                if (historyText.isBlank()) historyText = "Duyệt nội dung";
                s.thongBao.notifyUsers(u, List.of(J.s(d, "author")), "doc", "Đã duyệt nội dung văn bản đi: " + J.s(d, "title"),
                    "document", id);
            }
            case "return" -> {
                J.check(reviewer, 403, "FORBIDDEN", "Không có quyền trả lại văn bản.");
                J.check(status.equals("Chờ trình duyệt") && !reason.isBlank(),
                    400, "VALIDATION", "Cần văn bản chờ duyệt và lý do trả lại.");
                d.addProperty("status", "Dự thảo");
                s.thongBao.notifyUsers(u, List.of(J.s(d, "author")), "doc", "Trả lại dự thảo văn bản đi: " + J.s(d, "title"),
                    "document", id);
            }
            case "sign", "issue" -> {
                J.check(reviewer || s.has(u, "docImport", dept), 403, "FORBIDDEN", "Không có quyền thực hiện ký hoặc ban hành.");
                throw new ApiError(501, "INTEGRATION_NOT_CONFIGURED",
                    "Ký số chưa được thiết lập. Hãy ký, đóng dấu bản chính thức tại văn thư.");
            }
            case "sign-simulated" -> {
                J.check(reviewer, 403, "FORBIDDEN", "Không có thẩm quyền duyệt ký.");
                J.check(s.demo && status.equals("Đã duyệt nội dung"),
                    409, "WORKFLOW_CONFLICT", "Chỉ ký duyệt được văn bản đã duyệt nội dung.");
                d.addProperty("status", "Đã ký duyệt");
                d.add("signature", J.obj("simulated", true, "qualified", false, "by", J.s(u, "id"), "at", s.now()));
                d.addProperty("simulated", true);
                if (historyText.isBlank()) historyText = "Ký duyệt văn bản";
                List<String> clerks = new ArrayList<>();
                clerks.add(J.s(d, "author"));
                for (JsonElement raw : s.list("users")) {
                    JsonObject cand = raw.getAsJsonObject();
                    if (s.tenant(u).equals(s.tenant(cand)) && s.active(cand) && s.has(cand, "docImport", dept))
                        clerks.add(J.s(cand, "id"));
                }
                s.thongBao.notifyUsers(u, clerks, "doc", "Văn bản đi chờ cấp số phát hành: " + J.s(d, "title"), "document", id);
            }
            case "issue-simulated" -> {
                J.check(reviewer || s.has(u, "docImport", dept), 403, "FORBIDDEN", "Không có quyền cấp số, phát hành.");
                J.check(s.demo && status.startsWith("Đã ký"),
                    409, "WORKFLOW_CONFLICT", "Văn bản cần được ký duyệt trước khi cấp số.");
                JsonObject book = null;
                for (JsonElement raw : J.a(J.o(J.o(s.state(), "orgSettings"), s.tenant(u)), "books"))
                    if (J.s(raw.getAsJsonObject(), "id").equals("di")) book = raw.getAsJsonObject();
                J.check(book != null, 409, "CONFIGURATION", "Chưa có sổ văn bản đi.");
                d.addProperty("no", TheThuc.haiSo(J.n(book, "next")) + "/" + TheThuc.kyHieu(J.s(d, "type").isBlank() ? "Công văn"
                    : J.s(d, "type"), s.phongBan.code(J.s(d, "dept"))));
                d.addProperty("deptCode", s.phongBan.code(J.s(d, "dept")));
                d.addProperty("date", s.businessNow().toLocalDate().toString());
                book.addProperty("next", J.n(book, "next") + 1);
                d.addProperty("status", "Đã ban hành");
                d.addProperty("simulated", true);
                d.addProperty("issuedAt", s.now());
                if (historyText.isBlank()) historyText = "Cấp số và phát hành";
                s.thongBao.notifyUsers(u, List.of(J.s(d, "author"), approverId), "doc", "Đã ban hành văn bản đi: " + J.s(d, "no"),
                    "document", id);
            }
            default -> throw new ApiError(400, "UNKNOWN_TRANSITION", "Chuyển bước văn bản không được hỗ trợ.");
        }
        d.addProperty("updatedAt", s.now());
        s.history(d, u, transition, historyText);
        return d;
    }
}
