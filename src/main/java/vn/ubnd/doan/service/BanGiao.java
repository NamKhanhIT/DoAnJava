package vn.ubnd.doan.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

// Bàn giao việc của người nghỉ và mở lại tài khoản
final class BanGiao {
    private final WorkspaceService s;

    BanGiao(WorkspaceService service) { s = service; }

    // Có được bàn giao tài khoản này không
    boolean canHandoverTarget(JsonObject session, String targetUid) {
        s.ensureSession(session);
        JsonObject u = s.me(session);
        if (targetUid.equals(J.s(u, "id"))) return false;
        JsonObject target = s.find("users", targetUid);
        if (!s.active(target) || s.admin(target) || !s.tenant(u).equals(s.tenant(target))) return false;
        if (s.uyQuyen.isAncestorGrantor(u, targetUid)) return false;
        return s.has(u, "handover", J.s(target, "dept"));
    }

    // Mở lại tài khoản đã tạm ngưng
    JsonElement reactivate(JsonObject u, String id) {
        JsonObject target = s.tenantObject(u, "users", id);
        J.check(s.has(u, "handover", J.s(target, "dept")),
            403, "FORBIDDEN", "Bạn chưa có quyền khôi phục tài khoản trong phòng này.");
        J.check(!J.b(target, "lockedByAdmin"),
            403, "FORBIDDEN", "Tài khoản do quản trị hệ thống khóa. Hãy gửi yêu cầu hỗ trợ để mở lại.");
        J.check(J.s(target, "status").equals("suspended"), 409, "WORKFLOW_CONFLICT", "Chỉ khôi phục tài khoản đang tạm ngưng.");
        target.addProperty("status", "active");
        return new JsonPrimitive(true);
    }

    // Bàn giao việc của người nghỉ rồi tạm ngưng tài khoản
    JsonElement handover(JsonObject u, JsonObject f) {
        J.check(s.has(u, "handover", null), 403, "FORBIDDEN", "Bạn chưa có quyền bàn giao công việc của cán bộ.");
        J.allow(f, "uid", "choices", "items", "approver", "reason");
        String uid = J.required(f, "uid");
        JsonObject outgoing = s.tenantObject(u, "users", uid);
        J.check(s.active(outgoing) && !uid.equals(J.s(u, "id")), 403, "FORBIDDEN", "Không thể bàn giao tài khoản này.");
        J.check(!s.uyQuyen.isAncestorGrantor(u, uid), 403, "FORBIDDEN", "Không thể tạm ngưng cấp trên đang ủy quyền cho bạn.");
        J.check(s.has(u, "handover", J.s(outgoing, "dept")),
            403, "FORBIDDEN", "Không thể bàn giao cán bộ ngoài phạm vi quyền được cấp.");

        // 1. Đọc lựa chọn "việc -> người nhận".
        Map<String, String> choices = handoverChoices(f);

        // 2. Tìm mọi việc đang mở mà người nghỉ phụ trách hoặc phối hợp.
        List<JsonObject> open = new ArrayList<>();
        for (JsonElement raw : s.list("tasks")) {
            JsonObject t = raw.getAsJsonObject();
            boolean sameCommune = s.tenant(u).equals(J.s(t, "tenantId"));
            boolean finished = Set.of("done", "draft").contains(J.s(t, "st"));
            boolean involved = J.s(t, "owner").equals(uid) || J.contains(J.a(t, "collab"), uid);
            if (sameCommune && !finished && involved) open.add(t);
        }

        // 3. Người nhận phải khác người nghỉ và cùng phòng
        J.check(choices.size() == open.size(), 400, "VALIDATION", "Phải chọn đầy đủ người nhận cho mọi công việc đang mở.");
        for (JsonObject t : open) {
            String targetId = choices.get(J.s(t, "id"));
            J.check(targetId != null && !targetId.isBlank(), 400, "VALIDATION", "Chưa chọn người nhận cho mọi công việc.");
            JsonObject target = s.participant(u, targetId);
            J.check(!targetId.equals(uid), 400, "VALIDATION", "Người nhận phải khác người bàn giao.");
            boolean sameDept = J.s(target, "dept").equals(J.s(t, "dept"));
            // Người giao không được nhận lại việc mình đang chờ duyệt
            String excluded = J.s(t, "st").equals("review") && J.s(t, "owner").equals(uid) ? J.s(t, "assigner") : "";
            if (!sameDept) {
                boolean hasPeerInDept = false;
                for (JsonElement raw : s.list("users")) {
                    JsonObject peer = raw.getAsJsonObject();
                    if (s.tenant(u).equals(s.tenant(peer)) && s.active(peer) && !J.s(peer, "id").equals(uid)
                            && !J.s(peer, "id").equals(excluded) && J.s(peer, "dept").equals(J.s(t, "dept"))) {
                        hasPeerInDept = true;
                        break;
                    }
                }
                J.check(!hasPeerInDept && Set.of("ct", "pct").contains(J.s(target, "role")), 400, "VALIDATION",
                    "Người nhận phải thuộc đúng phòng hoặc là lãnh đạo đơn vị khi phòng không còn người khác.");
            }
            if (J.s(t, "st").equals("review") && J.s(t, "owner").equals(uid)) {
                J.check(!targetId.equals(J.s(t, "assigner")), 400, "VALIDATION",
                    "Không thể bàn giao việc đang chờ duyệt cho chính người giao việc.");
            }
        }

        // 4. Chuyển từng việc sang người nhận.
        JsonArray items = new JsonArray();
        for (JsonObject t : open) {
            String to = choices.get(J.s(t, "id"));
            boolean wasOwner = J.s(t, "owner").equals(uid);
            if (wasOwner) t.addProperty("owner", to);
            replaceCollaborator(t, uid, to);
            s.history(t, u, "handover", "Bàn giao " + uid + " → " + to);
            items.add(J.obj("taskId", J.s(t, "id"), "kind", wasOwner ? "owner" : "collab", "choice", to));
            s.thongBao.notifyUsers(u, List.of(to), "assign", "Bạn nhận bàn giao: " + J.s(t, "title"), "task", J.s(t, "id"));
        }

        // 4b. Chuyển vai trò giao và duyệt của người nghỉ
        String myId = J.s(u, "id"), substitute = J.s(f, "approver");
        for (JsonElement raw : s.list("tasks")) {
            JsonObject t = raw.getAsJsonObject();
            if (!s.tenant(u).equals(J.s(t, "tenantId")) || J.s(t, "st").equals("done")) continue;
            if (J.s(t, "assigner").equals(uid) && !J.s(t, "st").equals("draft")) {
                String next = handoverApprover(u, uid, substitute, J.s(t, "owner"), J.s(t, "dept"), J.s(t, "title"));
                t.addProperty("assigner", next);
                if (!J.s(t, "approver").isBlank()) t.addProperty("approver", next);
                s.history(t, u, "handover", "Chuyển vai trò giao và duyệt việc " + uid + " → " + next);
            } else if (J.s(t, "approver").equals(uid) && !myId.equals(J.s(t, "owner"))) {
                t.addProperty("approver", myId);
            }
        }
        for (JsonElement raw : s.list("docs")) {
            JsonObject d = raw.getAsJsonObject();
            if (!s.tenant(u).equals(J.s(d, "tenantId")) || !J.s(d, "dir").equals("out")
                    || J.s(d, "status").startsWith("Đã ban hành")) continue;
            // Bản dự thảo của chính lãnh đạo thì tự chọn lại người duyệt khi sửa, không cần chuyển.
            if (J.s(d, "approver").equals(uid) && !(myId.equals(J.s(d, "author")) && J.s(d, "status").equals("Dự thảo"))) {
                d.addProperty("approver", handoverApprover(u, uid, substitute, J.s(d, "author"), s.vanBan.docDept(d),
                    J.s(d, "title")));
            }
        }

        // 5. Tạm ngưng tài khoản người nghỉ và đăng xuất mọi phiên của họ.
        outgoing.addProperty("status", "suspended");
        for (JsonElement raw : J.o(s.state(), "sessions").asMap().values()) {
            if (J.s(raw.getAsJsonObject(), "uid").equals(uid)) raw.getAsJsonObject().addProperty("revoked", true);
        }
        JsonObject record = J.obj("uid", uid, "reason", J.s(f, "reason"), "items", items, "status", "done",
            "approvedBy", myId, "at", s.now(), "tenantId", s.tenant(u));
        s.workspace().add("handover", record);
        if (!s.workspace().has("handovers") || !s.workspace().get("handovers").isJsonObject()) {
            s.workspace().add("handovers", new JsonObject());
        }
        J.o(s.workspace(), "handovers").add(s.tenant(u), record.deepCopy());
        return new JsonPrimitive(true);
    }

    // Người duyệt thay người nghỉ
    private String handoverApprover(JsonObject u, String uid, String substitute, String worker, String dept, String title) {
        if (!J.s(u, "id").equals(worker)) return J.s(u, "id");
        J.check(!substitute.isBlank(), 400, "VALIDATION", "Hãy chọn người duyệt thay cho phần việc của chính bạn: " + title);
        JsonObject target = s.participant(u, substitute);
        J.check(!substitute.equals(uid) && !substitute.equals(worker) && s.has(target, "approve", dept), 400, "VALIDATION",
            "Người duyệt thay phải khác bạn, khác người bàn giao và có quyền duyệt trong phòng: " + title);
        return substitute;
    }

    // Đọc danh sách việc và người nhận bàn giao
    private Map<String, String> handoverChoices(JsonObject f) {
        Map<String, String> choices = new LinkedHashMap<>();
        JsonElement raw = f.has("choices") ? f.get("choices") : f.get("items");
        J.check(raw != null && (raw.isJsonObject() || raw.isJsonArray()),
            400, "VALIDATION", "Cần chọn người nhận cho từng phần việc.");
        if (raw.isJsonObject()) {
            for (var entry : raw.getAsJsonObject().entrySet()) {
                J.check(entry.getValue().isJsonPrimitive(), 400, "VALIDATION", "Người nhận bàn giao không hợp lệ.");
                choices.put(entry.getKey(), entry.getValue().getAsString());
            }
        } else {
            for (JsonElement element : raw.getAsJsonArray()) {
                JsonObject item = element.getAsJsonObject();
                String taskId = J.required(item, "taskId");
                String target = J.s(item, "to").isBlank() ? J.required(item, "choice") : J.s(item, "to");
                J.check(!choices.containsKey(taskId), 400, "VALIDATION", "Bàn giao bị trùng công việc.");
                choices.put(taskId, target);
            }
        }
        return choices;
    }

    // Thay người nghỉ trong danh sách phối hợp
    private void replaceCollaborator(JsonObject task, String uid, String to) {
        LinkedHashSet<String> collaborators = new LinkedHashSet<>();
        for (String member : J.strings(J.a(task, "collab"))) {
            String replacement = member.equals(uid) ? to : member;
            if (!replacement.equals(J.s(task, "owner")))
                collaborators.add(replacement); // người phụ trách không đồng thời là người phối hợp
        }
        task.add("collab", J.GSON.toJsonTree(collaborators));

        JsonArray parts = new JsonArray();
        Set<String> seen = new HashSet<>();
        for (JsonElement raw : J.a(task, "collabParts")) {
            JsonObject part = raw.getAsJsonObject();
            if (J.s(part, "uid").equals(uid)) part.addProperty("uid", to);
            if (collaborators.contains(J.s(part, "uid")) && seen.add(J.s(part, "uid"))) parts.add(part);
        }
        task.add("collabParts", parts);
    }
}
