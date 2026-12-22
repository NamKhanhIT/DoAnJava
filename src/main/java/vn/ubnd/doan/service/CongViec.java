package vn.ubnd.doan.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

// Công việc: giao, làm, nộp, duyệt, trả lại, nhắc khẩn
final class CongViec {
    private final WorkspaceService s;
    private static final int URGE_AGAIN_MINUTES = 60;

    CongViec(WorkspaceService service) { s = service; }

    // Những nút được hiện ở trang chi tiết công việc
    JsonObject taskActions(JsonObject session, String taskId) {
        s.ensureSession(session);
        JsonObject user = s.me(session);
        JsonObject selected = task(user, taskId);
        String uid = J.s(user, "id");
        String status = J.s(selected, "st");
        boolean owner = J.s(selected, "owner").equals(uid);
        boolean assigner = J.s(selected, "assigner").equals(uid);
        boolean editable = Set.of("todo", "doing").contains(status);
        boolean canModify = involved(user, selected) || s.has(user, "edit", J.s(selected, "dept"));
        return J.obj(
            "owner", owner,
            "submit", owner && editable,
            "review", status.equals("review") && approver(user, selected),
            "move", editable && (owner || assigner || s.has(user, "edit", J.s(selected, "dept"))),
            "changeDue", !status.equals("done") && (assigner || s.has(user, "changeDue", J.s(selected, "dept"))),
            "editDraft", status.equals("draft") && assigner && s.has(user, "assign", J.s(selected, "dept")),
            "mayReject", owner && !assigner && editable && J.o(selected, "wrong").isEmpty(),
            "mayEdit", !status.equals("done") && (assigner || s.has(user, "edit", J.s(selected, "dept"))),
            "mayUrge", mayUrge(user, selected) && !s.businessNow().isBefore(urgeAgain(selected)),
            "mayUpload", editable && canModify,
            "mayComment", !status.equals("done") && canModify
        );
    }

    // Người phụ trách, người giao hoặc người phối hợp
    boolean involved(JsonObject u, JsonObject t) {
        String uid = J.s(u, "id");
        return J.s(t, "owner").equals(uid) || J.s(t, "assigner").equals(uid) || J.contains(J.a(t, "collab"), uid)
            || J.s(t, "approver").equals(uid) && s.delegates(u, J.s(t, "assigner"), "approve", J.s(t, "dept"));
    }

    // Người này có được xem việc không
    boolean canSeeTask(JsonObject u, JsonObject t) {
        return !s.admin(u) && s.tenant(u).equals(J.s(t, "tenantId"))
            && (J.s(t, "st").equals("draft") ? J.s(t, "assigner").equals(J.s(u, "id")) : involved(u, t)
            || s.has(u, "view", J.s(t, "dept")));
    }

    // Lấy việc theo mã, báo lỗi nếu không được xem
    JsonObject task(JsonObject u, String id) {
        JsonObject t = s.tenantObject(u, "tasks", id);
        J.check(canSeeTask(u, t), 404, "NOT_FOUND", "Không tìm thấy công việc trong phạm vi của bạn.");
        return t;
    }

    // Người này có được duyệt việc không
    boolean approver(JsonObject u, JsonObject t) {
        return !J.s(t, "owner").equals(J.s(u, "id"))
            && (J.s(t, "assigner").equals(J.s(u, "id")) || s.delegates(u, J.s(t, "assigner"), "approve", J.s(t, "dept")));
    }

    // Việc đã hoàn thành thì không sửa nữa
    void mutable(JsonObject t) {
        J.check(!J.s(t, "st").equals("done"),
            409, "WORKFLOW_CONFLICT", "Công việc đã hoàn thành; không thể mở lại hoặc sửa âm thầm.");
    }

    // Kiểm tra các ô khi giao hoặc sửa việc
    private void validateTaskForm(JsonObject u, JsonObject f, boolean draft) {
        J.required(f, "title");
        if (!draft || !J.s(f, "owner").isBlank()) s.participant(u, J.required(f, "owner"));
        if (!draft || !J.s(f, "due").isBlank()) J.date(J.required(f, "due"), true);
        String dept = J.required(f, "dept");
        JsonObject d = s.find("depts", dept);
        J.check(d != null && s.tenant(u).equals(J.s(d, "tenantId")), 403, "FORBIDDEN", "Phòng không thuộc đơn vị của bạn.");
        for (String id : J.strings(J.a(f, "collab"))) {
            s.participant(u, id);
            J.check(!id.equals(J.s(f, "owner")),
                400, "VALIDATION", "Người phụ trách chính không đồng thời ở danh sách phối hợp.");
        }
        if (!J.s(f, "owner").isBlank())
            J.check(J.s(s.user(J.s(f, "owner")), "dept").equals(dept),
                400, "VALIDATION", "Người phụ trách phải thuộc phòng được giao.");
        s.phongBan.checkOpen(u, dept);
        if (!J.s(f, "pr").isBlank())
            J.check(Set.of("low", "med", "high", "urgent").contains(J.s(f, "pr")),
                400, "VALIDATION", "Mức ưu tiên không hợp lệ.");
        String reviewer = J.s(f, "approver");
        if (!reviewer.isBlank()) {
            JsonObject approver = s.participant(u, reviewer);
            String assigner = J.s(f, "assigner").isBlank() ? J.s(u, "id") : J.s(f, "assigner");
            J.check(reviewer.equals(assigner) || s.delegates(approver, assigner, "approve", dept),
                403, "FORBIDDEN", "Người duyệt phải là người giao hoặc người được ủy quyền duyệt còn hiệu lực.");
        }
        if (f.has("collab")) J.check(f.get("collab").isJsonArray(), 400, "VALIDATION", "Danh sách phối hợp không hợp lệ.");
    }

    // Giao việc mới hoặc lưu bản nháp
    JsonObject createTask(JsonObject u, JsonObject f, String clientId) {
        J.allow(f, "title", "desc", "pr", "draft", "owner", "dept", "due", "collab", "cl", "tags", "doc", "event", "approver",
            "files");
        JsonObject fields = f.deepCopy();
        boolean draft = J.b(f, "draft");
        if (J.s(fields, "dept").isBlank()) {
            JsonObject owner = s.user(J.s(f, "owner"));
            fields.addProperty("dept", owner == null ? J.s(u, "dept") : J.s(owner, "dept"));
        }
        validateTaskForm(u, fields, draft);
        String dept = J.s(fields, "dept");
        J.check(s.has(u, "assign", dept), 403, "FORBIDDEN", "Bạn không có quyền giao việc trong phòng này.");
        String id = s.newId("t", clientId);
        JsonArray checklist = new JsonArray(), parts = new JsonArray();
        int index = 0;
        for (String text : J.strings(J.a(fields, "cl")))
            if (!text.trim().isBlank())
                checklist.add(J.obj("id", "c" + (++index), "text", text.trim(), "done", false, "verified", null));
        for (String member : J.strings(J.a(fields, "collab")))
            parts.add(J.obj("uid", member, "part", "Phối hợp theo yêu cầu của người phụ trách chính", "done", false));
        String docId = J.s(f, "doc");
        if (!docId.isBlank()) s.vanBan.checkNotClosed(s.vanBan.document(u, docId));
        String eventId = J.s(f, "event");
        if (!eventId.isBlank()) s.lichHop.event(u, eventId);
        JsonObject t = J.obj("id", id, "code", draft ? "Bản nháp" : "CV-" + UUID.randomUUID().toString().substring(0, 8),
            "title", J.required(f, "title"), "desc", J.s(f, "desc"), "pr", J.s(f, "pr").isBlank() ? "med" : J.s(f, "pr"),
            "st", draft ? "draft" : "todo", "owner", J.s(f, "owner").isBlank() ? null : J.s(f, "owner"), "assigner", J.s(u, "id"),
            "createdBy", J.s(u, "id"), "dept", dept, "due", J.s(f, "due").isBlank() ? null : J.s(f, "due"), "created", s.now(),
            "collab", J.a(f, "collab"), "collabParts", parts, "cl", checklist,
            "files", s.tepTin.fileMetadata(u, J.a(f, "files"), "task", id), "comments", new JsonArray(),
            "history", new JsonArray(), "subs", new JsonArray(), "dueHist", new JsonArray(), "tags", J.strings(J.a(f, "tags")),
            "doc", docId.isBlank() ? null : docId, "event", eventId.isBlank() ? null : eventId,
            "approver", J.s(f, "approver").isBlank() ? J.s(u, "id") : J.s(f, "approver"), "returned", null, "progress", 0,
            "tenantId", s.tenant(u));
        s.history(t, u, "create", draft ? "Lưu bản nháp" : "Giao công việc");
        s.list("tasks").add(t);
        if (!draft && !docId.isBlank()) s.vanBan.attachTaskToDocument(docId, id);
        List<String> recipients = J.strings(J.a(t, "collab"));
        recipients.add(J.s(t, "owner"));
        if (!draft) s.thongBao.notifyUsers(u, recipients, "assign", "Bạn được giao việc: " + J.s(t, "title"), "task", id);
        return t;
    }

    // Sửa việc: nội dung, hạn, người làm
    JsonElement updateTask(JsonObject u, String id, JsonObject patch, String reason) {
        J.allow(patch, "title", "desc", "pr", "due", "dept", "owner", "collab", "approver");
        JsonObject t = task(u, id);
        mutable(t);
        String dept = J.s(t, "dept");
        boolean assigner = J.s(t, "assigner").equals(J.s(u, "id"));
        // form gửi đủ các ô, chỉ xét ô thật sự đổi
        patch.entrySet().removeIf(field -> field.getValue().equals(t.get(field.getKey())));
        J.check(assigner || s.has(u, "edit", dept) || s.has(u, "changeDue", dept) || s.has(u, "changeAssignee", dept),
            403, "FORBIDDEN", "Bạn không có quyền sửa công việc này.");
        for (String key : patch.keySet()) {
            String permission = key.equals("due") ? "changeDue" : Set.of("dept", "owner", "collab", "approver").contains(key)
                ? "changeAssignee" : "edit";
            J.check(assigner || s.has(u, permission, dept), 403, "FORBIDDEN", "Bạn không có quyền sửa trường này.");
        }
        if (patch.has("dept")) {
            J.check(s.has(u, "assign", J.s(patch, "dept")), 403, "FORBIDDEN", "Bạn không có quyền giao việc trong phòng mới.");
            if (!patch.has("approver"))
                patch.add("approver", t.get("assigner")); // người duyệt cũ có thể không có quyền ở phòng mới
        }
        JsonObject candidate = t.deepCopy();
        for (var field : patch.entrySet()) candidate.add(field.getKey(), field.getValue().deepCopy());
        validateTaskForm(u, candidate, J.s(t, "st").equals("draft"));
        boolean dueChanged = patch.has("due") && !J.s(patch, "due").equals(J.s(t, "due"));
        if (dueChanged) {
            if (!J.s(t, "due").isBlank()) {
                J.check(!reason.trim().isBlank(), 400, "VALIDATION", "Phải nhập lý do đổi hạn.");
                J.a(t, "dueHist").add(J.obj("at", s.now(), "by", J.s(u, "id"), "from", t.get("due"), "to", patch.get("due"),
                    "reason", reason));
            }
        }
        if (patch.has("owner") && J.s(t, "st").equals("review") && !J.s(patch, "owner").equals(J.s(t, "owner")))
            throw new ApiError(409, "WORKFLOW_CONFLICT", "Hãy trả lại kết quả trước khi thay người đang chờ duyệt.");
        boolean assigneeChanged = patch.has("owner") && !J.s(patch, "owner").equals(J.s(t, "owner")) || patch.has("collab");
        for (var field : patch.entrySet()) t.add(field.getKey(), field.getValue().deepCopy());
        if (patch.has("collab")) {
            JsonArray parts = new JsonArray();
            for (String member : J.strings(J.a(t, "collab"))) {
                JsonObject previous = null;
                for (JsonElement raw : J.a(t, "collabParts"))
                    if (J.s(raw.getAsJsonObject(), "uid").equals(member)) previous = raw.getAsJsonObject();
                parts.add(previous == null ? J.obj("uid", member, "part", "Phối hợp theo yêu cầu", "done", false) : previous);
            }
            t.add("collabParts", parts);
        }
        // người giao đã xem lại báo "giao chưa đúng"
        boolean answered = !J.o(t, "wrong").isEmpty() && !J.s(t, "owner").equals(J.s(u, "id"));
        if (answered) t.add("wrong", JsonNull.INSTANCE);
        if (!J.s(t, "st").equals("draft") && (dueChanged || assigneeChanged || answered)) {
            List<String> recips = new ArrayList<>(J.strings(J.a(t, "collab")));
            recips.add(J.s(t, "owner"));
            String msg = dueChanged ? "Cập nhật hạn xử lý: " + J.s(t, "title") : assigneeChanged
                ? "Cập nhật phân công: " + J.s(t, "title") : "Người giao đã xem lại việc: " + J.s(t, "title");
            s.thongBao.notifyUsers(u, recips, "assign", msg, "task", id);
        }
        s.history(t, u, "edit", reason.isBlank() ? "Cập nhật thông tin công việc" : reason);
        return new JsonPrimitive(true);
    }

    // "Giao chưa đúng": người phụ trách báo lại người giao kèm lý do khi chưa nộp kết quả
    JsonElement rejectTask(JsonObject u, String id, String reason) {
        JsonObject t = task(u, id);
        J.check(J.s(t, "owner").equals(J.s(u, "id")), 403, "FORBIDDEN", "Chỉ người phụ trách được báo giao chưa đúng.");
        J.check(Set.of("todo", "doing").contains(J.s(t, "st")),
            409, "WORKFLOW_CONFLICT", "Chỉ báo giao chưa đúng khi việc chưa nộp kết quả.");
        J.check(J.o(t, "wrong").isEmpty(), 409, "WORKFLOW_CONFLICT", "Bạn đã báo rồi, hãy đợi người giao xem lại.");
        J.check(!reason.isBlank() && reason.length() <= 2000,
            400, "VALIDATION", "Cần ghi lý do giao chưa đúng (tối đa 2000 ký tự).");
        t.add("wrong", J.obj("by", J.s(u, "id"), "at", s.now(), "reason", reason.trim()));
        s.history(t, u, "reject", "Báo giao chưa đúng: " + reason.trim());
        s.thongBao.notifyUsers(u, List.of(J.s(t, "assigner")), "assign", "Báo giao chưa đúng: " + J.s(t, "title"), "task", id);
        return J.obj("id", id);
    }

    // Đổi trạng thái việc
    JsonElement moveTask(JsonObject u, String id, String target) {
        JsonObject t = task(u, id);
        mutable(t);
        String from = J.s(t, "st");
        J.check(Set.of("todo", "doing").contains(target)
            && (Set.of("todo", "doing").contains(from) || from.equals("draft") && target.equals("todo")),
            409, "WORKFLOW_CONFLICT", "Chuyển trạng thái không hợp lệ; cần dùng quy trình nộp và duyệt kết quả.");
        J.check(J.s(t, "owner").equals(J.s(u, "id")) || J.s(t, "assigner").equals(J.s(u, "id"))
            || s.has(u, "edit", J.s(t, "dept")),
            403, "FORBIDDEN", "Bạn không được đổi trạng thái công việc.");
        if (from.equals("draft")) {
            J.check(J.s(t, "assigner").equals(J.s(u, "id")) && s.has(u, "assign", J.s(t, "dept")),
                403, "FORBIDDEN", "Bạn không được phát hành bản nháp.");
            validateTaskForm(u, t, false);
            if (J.s(t, "code").isBlank() || J.s(t, "code").equals("Bản nháp")) {
                t.addProperty("code", "CV-" + UUID.randomUUID().toString().substring(0, 8));
            }
            String docId = J.s(t, "doc");
            if (!docId.isBlank()) s.vanBan.attachTaskToDocument(docId, id);
            List<String> recipients = new ArrayList<>(J.strings(J.a(t, "collab")));
            recipients.add(J.s(t, "owner"));
            s.thongBao.notifyUsers(u, recipients, "assign", "Bạn được giao việc: " + J.s(t, "title"), "task", id);
        }
        J.check(!from.equals(target), 409, "WORKFLOW_CONFLICT", "Công việc đã ở trạng thái này.");
        t.addProperty("st", target);
        String label = from.equals("draft") ? "Giao việc từ bản nháp"
            : (target.equals("doing") ? "Bắt đầu thực hiện" : "Đưa về chưa thực hiện");
        s.history(t, u, "status", label);
        return J.obj("ok", true, "via", "status");
    }

    // Đánh dấu một đầu việc đã xong
    JsonElement toggleTask(JsonObject u, String action, String id, String item) {
        JsonObject t = task(u, id);
        mutable(t);
        J.check(Set.of("todo", "doing").contains(J.s(t, "st")),
            409, "WORKFLOW_CONFLICT", "Chỉ cập nhật khi công việc đang thực hiện.");
        boolean found = false;
        String itemLabel = item;
        if (action.equals("toggleCheck")) {
            J.check(J.s(t, "owner").equals(J.s(u, "id")), 403, "FORBIDDEN", "Chỉ người phụ trách chính cập nhật checklist.");
            for (JsonElement raw : J.a(t, "cl")) {
                JsonObject c = raw.getAsJsonObject();
                if (J.s(c, "id").equals(item)) {
                    c.addProperty("done", !J.b(c, "done"));
                    found = true;
                    itemLabel = J.s(c, "text");
                }
            }
            int done = 0;
            for (JsonElement raw : J.a(t, "cl")) if (J.b(raw.getAsJsonObject(), "done")) done++;
            t.addProperty("progress", J.a(t, "cl").isEmpty() ? 0 : done * 100 / J.a(t, "cl").size());
        } else {
            J.check(J.s(t, "owner").equals(J.s(u, "id")) || J.s(u, "id").equals(item),
                403, "FORBIDDEN", "Chỉ cập nhật phần phối hợp của mình.");
            for (JsonElement raw : J.a(t, "collabParts")) {
                JsonObject p = raw.getAsJsonObject();
                if (J.s(p, "uid").equals(item)) {
                    boolean nextDone = !J.b(p, "done");
                    p.addProperty("done", nextDone);
                    found = true;
                    JsonObject member = s.user(item);
                    itemLabel = member == null ? item : J.s(member, "name");
                    if (nextDone && !J.s(t, "owner").equals(J.s(u, "id"))) {
                        s.thongBao.notifyUsers(u, List.of(J.s(t, "owner")), "assign",
                            itemLabel + " đã xong phần phối hợp: " + J.s(t, "title"), "task", id);
                    }
                }
            }
        }
        J.check(found, 404, "NOT_FOUND", "Không tìm thấy mục công việc.");
        s.history(t, u, "check", "Cập nhật mục: " + itemLabel);
        return new JsonPrimitive(true);
    }

    // Nộp kết quả, duyệt hoặc trả lại
    JsonElement reviewTask(JsonObject u, String action, String id, JsonObject data) {
        JsonObject t = task(u, id);
        mutable(t);
        if (action.equals("submitResult")) {
            J.allow(data, "note", "text", "files");
            J.check(J.s(t, "owner").equals(J.s(u, "id")), 403, "FORBIDDEN", "Chỉ người phụ trách chính được nộp kết quả.");
            J.check(Set.of("todo", "doing").contains(J.s(t, "st")),
                409, "WORKFLOW_CONFLICT", "Công việc không ở trạng thái được nộp kết quả.");
            JsonArray files = s.tepTin.fileMetadata(u, J.a(data, "files"), "task", id);
            String note = J.s(data, "note").isBlank() ? J.s(data, "text") : J.s(data, "note");
            J.check(!note.isBlank() || !files.isEmpty(), 400, "VALIDATION", "Cần mô tả hoặc đính kèm kết quả.");
            for (JsonElement c : J.a(t, "cl"))
                J.check(J.b(c.getAsJsonObject(), "done"), 409, "WORKFLOW_CONFLICT", "Cần hoàn thành checklist trước khi nộp.");
            J.a(t, "subs").add(J.obj("n", J.a(t, "subs").size() + 1, "by", J.s(u, "id"), "at", s.now(), "note", note,
                "files", files, "review", null));
            Set<String> existingFiles = new HashSet<>();
            for (JsonElement existing : J.a(t, "files")) existingFiles.add(J.s(existing.getAsJsonObject(), "id"));
            for (JsonElement file : files) {
                if (existingFiles.add(J.s(file.getAsJsonObject(), "id"))) J.a(t, "files").add(file);
            }
            for (JsonElement c : J.a(t, "cl")) c.getAsJsonObject().add("verified", JsonNull.INSTANCE);
            t.addProperty("st", "review");
            t.add("returned", JsonNull.INSTANCE);
            t.add("wrong", JsonNull.INSTANCE);
            List<String> reviewers = new ArrayList<>();
            reviewers.add(J.s(t, "assigner"));
            if (!J.s(t, "approver").isBlank()) reviewers.add(J.s(t, "approver"));
            for (JsonElement raw : s.list("users")) {
                JsonObject cand = raw.getAsJsonObject();
                if (s.tenant(u).equals(s.tenant(cand)) && s.active(cand)
                    && s.delegates(cand, J.s(t, "assigner"), "approve", J.s(t, "dept"))) {
                    reviewers.add(J.s(cand, "id"));
                }
            }
            s.thongBao.notifyUsers(u, reviewers, "review", "Chờ duyệt: " + J.s(t, "title"), "task", id);
        } else {
            J.check(approver(u, t),
                403, "FORBIDDEN", "Người thực hiện không được tự duyệt; cần người giao hoặc ủy quyền hợp lệ.");
            J.check(J.s(t, "st").equals("review") && !J.a(t, "subs").isEmpty(),
                409, "WORKFLOW_CONFLICT", "Công việc chưa có kết quả chờ duyệt.");
            J.allow(data, "comment", "verified", "reason", "items");
            String reason = action.equals("returnTask") ? J.required(data, "reason") : J.s(data, "comment");
            JsonArray selected = J.a(data, "items");
            for (String check : J.strings(selected)) {
                boolean exists = false;
                for (JsonElement c : J.a(t, "cl")) if (J.s(c.getAsJsonObject(), "id").equals(check)) exists = true;
                J.check(exists, 400, "VALIDATION", "Mục cần bổ sung không hợp lệ.");
            }
            JsonObject submission = J.a(t, "subs").get(J.a(t, "subs").size() - 1).getAsJsonObject();
            submission.add("review", J.obj("by", J.s(u, "id"), "at", s.now(),
                "result", action.equals("approve") ? "approved" : "returned", "reason", reason, "items", selected));
            List<String> recips = new ArrayList<>();
            recips.add(J.s(t, "owner"));
            if (action.equals("approve")) {
                t.addProperty("st", "done");
                t.addProperty("completedAt", s.now());
                t.addProperty("progress", 100);
                t.add("returned", JsonNull.INSTANCE);
                for (JsonElement raw : J.a(t, "cl")) {
                    JsonObject c = raw.getAsJsonObject();
                    c.addProperty("verified", !J.o(data, "verified").has(J.s(c, "id"))
                        || J.b(J.o(data, "verified"), J.s(c, "id")));
                }
            } else {
                t.addProperty("st", "doing");
                t.add("returned", J.obj("at", s.now(), "by", J.s(u, "id"), "reason", reason, "items", selected,
                    "subN", J.n(submission, "n"), "seen", false));
                for (JsonElement raw : J.a(t, "cl")) if (J.contains(selected, J.s(raw.getAsJsonObject(), "id"))) {
                    raw.getAsJsonObject().addProperty("done", false);
                    raw.getAsJsonObject().addProperty("verified", false);
                }
                int done = 0;
                for (JsonElement raw : J.a(t, "cl")) if (J.b(raw.getAsJsonObject(), "done")) done++;
                t.addProperty("progress", J.a(t, "cl").isEmpty() ? 0 : done * 100 / J.a(t, "cl").size());
                recips.addAll(J.strings(J.a(t, "collab")));
            }
            s.thongBao.notifyUsers(u, recips, "review", action.equals("approve") ? "Đã duyệt hoàn thành"
                : "Yêu cầu bổ sung kết quả", "task", id);
        }
        s.history(t, u, action, action.equals("submitResult") ? "Nộp kết quả" : action.equals("approve") ? "Duyệt hoàn thành"
            : "Trả lại bổ sung");
        return new JsonPrimitive(true);
    }

    // Việc quá hạn, chưa nộp, do mình giao hoặc mình được ủy quyền giao thì nhắc khẩn được
    private boolean mayUrge(JsonObject u, JsonObject t) {
        String owner = J.s(t, "owner");
        return Set.of("todo", "doing").contains(J.s(t, "st")) && !owner.isBlank() && !owner.equals(J.s(u, "id"))
            && vn.ubnd.doan.model.TaskBoard.dueState(t, s.businessNow()).equals("late")
            && (J.s(t, "assigner").equals(J.s(u, "id")) || s.delegates(u, J.s(t, "assigner"), "assign", J.s(t, "dept")));
    }

    // Giờ sớm nhất được nhắc tiếp
    private static LocalDateTime urgeAgain(JsonObject t) {
        String at = J.s(J.o(t, "urged"), "at");
        return at.isBlank() ? LocalDateTime.MIN : LocalDateTime.parse(at).plusMinutes(URGE_AGAIN_MINUTES);
    }

    // Đưa việc lên đầu danh sách của người phụ trách và báo ngay, kể cả trong giờ yên lặng
    JsonElement urgeTask(JsonObject u, String id, String note) {
        JsonObject t = task(u, id), last = J.o(t, "urged");
        J.check(mayUrge(u, t),
            403, "FORBIDDEN", "Chỉ người giao được nhắc khẩn, và chỉ với việc đã quá hạn mà chưa nộp kết quả.");
        J.check(note.length() <= 500, 400, "VALIDATION", "Lời nhắc tối đa 500 ký tự.");
        LocalDateTime now = s.businessNow().withSecond(0).withNano(0);
        LocalDateTime again = urgeAgain(t);
        J.check(!now.isBefore(again),
            409, "TOO_SOON", "Bạn vừa nhắc khẩn việc này. Có thể nhắc lại từ " + vn.ubnd.doan.model.Views.hm(again) + ".");
        t.add("urged", J.obj("by", J.s(u, "id"), "at", now.toString(), "note", note.trim(), "count", J.n(last, "count") + 1));
        t.addProperty("pr", "urgent");
        Set<String> people = new LinkedHashSet<>(List.of(J.s(t, "owner")));
        people.addAll(J.strings(J.a(t, "collab")));
        people.remove(J.s(u, "id"));
        for (String uid : people)
            s.list("notifs").add(J.obj("id", "n_" + UUID.randomUUID(), "to", uid, "type", "urge", "title",
                "Nhắc khẩn: " + J.s(t, "title"),
            "body", note.isBlank() ? J.s(u, "name") + " yêu cầu làm ngay việc này." : note.trim(), "at", s.now(), "read", false,
            "tenantId", s.tenant(u), "target", J.obj("kind", "task", "id", id)));
        s.history(t, u, "urgeTask", note.isBlank() ? "Nhắc khẩn" : "Nhắc khẩn: " + note.trim());
        return new JsonPrimitive(true);
    }

    // Trao đổi, thêm tệp, xác nhận đã xem lý do trả lại
    JsonElement taskAccessory(JsonObject u, String action, JsonArray args) {
        JsonObject t = task(u, J.argString(args, 0));
        if (action.equals("seenReturn")) {
            J.check(J.s(t, "owner").equals(J.s(u, "id")), 403, "FORBIDDEN", "Chỉ người phụ trách được xác nhận đã đọc.");
            if (t.has("returned") && t.get("returned").isJsonObject()) J.o(t, "returned").addProperty("seen", true);
        }
        else {
            mutable(t);
            J.check(involved(u, t) || s.has(u, "edit", J.s(t, "dept")), 403, "FORBIDDEN", "Bạn không có quyền bổ sung nội dung.");
            if (action.equals("addComment")) {
                String text = J.argString(args, 1).trim();
                J.check(!text.isBlank() && text.length() <= 10000, 400, "VALIDATION", "Nội dung bình luận không hợp lệ.");
                J.a(t, "comments").add(J.obj("by", J.s(u, "id"), "at", s.now(), "text", text));
                List<String> recips = new ArrayList<>(J.strings(J.a(t, "collab")));
                recips.add(J.s(t, "owner"));
                recips.add(J.s(t, "assigner"));
                if (!J.s(t, "approver").isBlank()) recips.add(J.s(t, "approver"));
                s.thongBao.notifyUsers(u, recips, "review", "Ý kiến mới ở việc: " + J.s(t, "title"), "task", J.s(t, "id"));
            } else {
                JsonArray files = new JsonArray();
                files.add(J.argObj(args, 1));
                JsonArray verified = s.tepTin.fileMetadata(u, files, "task", J.s(t, "id"));
                Set<String> existingFiles = new HashSet<>();
                for (JsonElement existing : J.a(t, "files")) existingFiles.add(J.s(existing.getAsJsonObject(), "id"));
                for (JsonElement file : verified) {
                    if (existingFiles.add(J.s(file.getAsJsonObject(), "id"))) J.a(t, "files").add(file);
                }
            }
        } return new JsonPrimitive(true);
    }
}
