package vn.ubnd.doan.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

// Quyền xem văn bản, chuyển xử lý và kết thúc văn bản
final class VanBan {
    private final WorkspaceService s;
    private static final String CLOSED = "Đã kết thúc";

    VanBan(WorkspaceService service) { s = service; }

    // Những nút được hiện ở trang chi tiết văn bản
    JsonObject documentActions(JsonObject session, JsonObject doc) {
        s.ensureSession(session);
        JsonObject u = s.me(session);
        String uid = J.s(u, "id");
        String dept = docDept(doc);
        String approverId = J.s(doc, "approver");
        boolean author = uid.equals(J.s(doc, "author"));
        boolean mayReview = !author && !approverId.isBlank()
            && (approverId.equals(uid) || s.delegates(u, approverId, "approve", dept))
            && s.has(u, "approve", dept);
        boolean mayIssue = mayReview || s.has(u, "docImport", dept);
        boolean handles = handlesDocument(u, doc) && !closed(doc);
        boolean maySplit = handles && (s.has(u, "assign", dept) || leads(u, doc)) && !s.ketLuanHop.concluded(doc);
        boolean mayUpload = J.s(doc, "dir").equals("in") ? s.has(u, "docImport", dept) : author
            && J.s(doc, "status").equals("Dự thảo");
        return J.obj("dept", dept, "author", author, "mayReview", mayReview, "mayIssue", mayIssue,
            "mayRoute", handles, "mayClose", handles, "maySplit", maySplit, "mayAssignAll", maySplit && s.has(u, "assign", null),
            "mayUpload", mayUpload, "openTasks", openTasks(doc));
    }

    // Phòng đang giữ văn bản
    String docDept(JsonObject d) {
        if (!J.s(d, "dept").isBlank()) return J.s(d, "dept");
        JsonObject recipient = s.user(J.s(d, "recipient"));
        if (recipient != null) return J.s(recipient, "dept");
        for (JsonElement raw : s.list("tasks")) {
            JsonObject t = raw.getAsJsonObject();
            if (J.s(t, "doc").equals(J.s(d, "id")) || J.contains(J.a(d, "tasks"), J.s(t, "id"))) return J.s(t, "dept");
        }
        return defaultDept(J.s(d, "tenantId"));
    }

    // Phòng mặc định khi dữ liệu chưa ghi phòng
    String defaultDept(String tenantId) {
        String first = "";
        for (JsonElement raw : s.list("depts")) {
            String id = J.s(raw.getAsJsonObject(), "id");
            if (!tenantId.equals(J.s(raw.getAsJsonObject(), "tenantId")) || J.b(raw.getAsJsonObject(), "closed")) continue;
            if (first.isBlank()) first = id;
            boolean hasLeader = false;
            for (JsonElement person : s.list("users")) {
                JsonObject p = person.getAsJsonObject();
                if (J.s(p, "dept").equals(id) && Set.of("ct", "pct").contains(J.s(p, "role"))) hasLeader = true;
            }
            if (!hasLeader) return id;
        }
        return first;
    }

    // Người này có được xem văn bản không
    boolean canSeeDocument(JsonObject u, JsonObject d) {
        if (s.admin(u) || !s.tenant(u).equals(J.s(d, "tenantId"))) return false;
        String uid = J.s(u, "id"), approverId = J.s(d, "approver"), dept = docDept(d);
        if (J.s(d, "author").equals(uid) || J.s(d, "recipient").equals(uid) || approverId.equals(uid) || routeOf(d, uid) != null
                || (!approverId.isBlank() && s.delegates(u, approverId, "approve", dept))
                || s.has(u, "view", dept)) return true;
        for (JsonElement raw : s.list("tasks")) {
            JsonObject t = raw.getAsJsonObject();
            if ((J.s(t, "doc").equals(J.s(d, "id")) || J.contains(J.a(d, "tasks"), J.s(t, "id"))) && s.congViec.canSeeTask(u, t))
                return true;
        }
        for (JsonElement raw : s.list("events")) {
            JsonObject e = raw.getAsJsonObject();
            if (J.contains(J.a(e, "docs"), J.s(d, "id")) && s.lichHop.canSeeEvent(u, e)) return true;
        }
        return false;
    }

    // Lấy văn bản theo mã, báo lỗi nếu không được xem
    JsonObject document(JsonObject u, String id) {
        JsonObject d = s.tenantObject(u, "docs", id);
        J.check(canSeeDocument(u, d), 404, "NOT_FOUND", "Không tìm thấy văn bản trong phạm vi của bạn.");
        return d;
    }

    boolean closed(JsonObject d) { return J.s(d, "status").equals(CLOSED); }
    void checkNotClosed(JsonObject d) {
        J.check(!closed(d), 409, "WORKFLOW_CONFLICT", "Văn bản đã kết thúc, không chuyển hoặc giao việc thêm.");
    }

    // Dòng chuyển xử lý của một người trong văn bản, null nếu không được chuyển
    JsonObject routeOf(JsonObject d, String uid) {
        for (JsonElement raw : J.a(d, "routes")) if (J.s(raw.getAsJsonObject(), "to").equals(uid)) return raw.getAsJsonObject();
        return null;
    }

    // Người này có đang chủ trì văn bản không
    boolean leads(JsonObject u, JsonObject d) {
        JsonObject route = routeOf(d, J.s(u, "id"));
        return route != null && J.s(route, "role").equals("lead");
    }

    // Người được chuyển và kết thúc văn bản đến
    private boolean handlesDocument(JsonObject u, JsonObject d) {
        String dept = docDept(d);
        return J.s(d, "dir").equals("in") && (s.has(u, "docImport", dept) || s.has(u, "assign", dept) || leads(u, d));
    }

    // Các việc đã giao từ văn bản; bản nháp chưa giao cho ai nên không tính
    List<JsonObject> assignedTasks(JsonObject d) {
        List<JsonObject> found = new ArrayList<>();
        for (JsonElement raw : s.list("tasks")) {
            JsonObject t = raw.getAsJsonObject();
            boolean linked = J.s(t, "doc").equals(J.s(d, "id")) || J.contains(J.a(d, "tasks"), J.s(t, "id"));
            if (linked && !J.s(t, "st").equals("draft")) found.add(t);
        }
        return found;
    }

    private long openTasks(JsonObject d) { return assignedTasks(d).stream().filter(t -> !J.s(t, "st").equals("done")).count(); }

    // Gắn việc vừa giao vào văn bản nguồn
    void attachTaskToDocument(String docId, String taskId) {
        JsonObject d = s.find("docs", docId);
        if (d == null) return;
        checkNotClosed(d);
        if (!J.contains(J.a(d, "tasks"), taskId)) J.a(d, "tasks").add(taskId);
        if (J.s(d, "dir").equals("in")) {
            d.addProperty("status", "Đã giao việc");
            d.addProperty("updatedAt", s.now());
        }
    }

    // Chuyển văn bản cho người chủ trì, phối hợp và để biết
    JsonElement routeDocument(JsonObject u, String id, JsonObject f) {
        J.allow(f, "lead", "collab", "inform", "note");
        JsonObject d = document(u, id);
        J.check(handlesDocument(u, d), 403, "FORBIDDEN", "Bạn không có quyền chuyển văn bản này.");
        checkNotClosed(d);
        String lead = J.s(f, "lead"), note = J.s(f, "note").trim();
        J.check(!lead.isBlank(), 400, "VALIDATION", "Phải chọn một người chủ trì xử lý.");
        J.check(note.length() <= 2000, 400, "VALIDATION", "Ý kiến chuyển văn bản quá dài.");

        // 1. Gom người nhận theo vai trò, mỗi người chỉ có một vai trò.
        Map<String, String> roles = new LinkedHashMap<>();
        roles.put(lead, "lead");
        for (String role : List.of("collab", "inform")) {
            for (String to : J.strings(J.a(f, role))) {
                J.check(roles.put(to, role) == null, 400, "VALIDATION", "Mỗi người chỉ nhận một vai trò trong văn bản.");
            }
        }
        for (String to : roles.keySet()) s.participant(u, to);

        // 2. Cất danh sách cũ vào lịch sử rồi thay bằng danh sách mới.
        String at = s.now(), uid = J.s(u, "id");
        if (!J.a(d, "routes").isEmpty()) {
            if (!d.has("routeHistory")) d.add("routeHistory", new JsonArray());
            J.a(d, "routeHistory").add(J.obj("at", at, "by", uid, "routes", J.a(d, "routes")));
        }
        JsonArray routes = new JsonArray(), seenBy = new JsonArray();
        roles.forEach((to, role) -> routes.add(J.obj("to", to, "role", role, "note", note, "by", uid, "at", at,
            "seenAt", to.equals(uid) ? at : null)));
        for (String seen : J.strings(J.a(d, "seenBy")))
            if (seen.equals(uid) || !roles.containsKey(seen)) seenBy.add(seen); // người nhận phải mở lại
        d.add("routes", routes);
        d.add("seenBy", seenBy);
        d.addProperty("updatedAt", at);

        // 3. Báo từng người theo vai trò.
        Map<String, String> titles = Map.of("lead", "Bạn chủ trì xử lý văn bản: ", "collab", "Bạn phối hợp xử lý văn bản: ",
            "inform", "Văn bản chuyển để biết: ");
        roles.forEach((to, role) -> s.thongBao.notifyUsers(u, List.of(to), "doc", titles.get(role) + J.s(d, "title"), "document",
            id));
        return J.obj("id", id);
    }

    // Kết thúc văn bản đến
    JsonElement closeDocument(JsonObject u, String id, JsonObject f) {
        J.allow(f, "result");
        JsonObject d = document(u, id);
        J.check(handlesDocument(u, d), 403, "FORBIDDEN", "Bạn không có quyền kết thúc văn bản này.");
        J.check(!closed(d), 409, "WORKFLOW_CONFLICT", "Văn bản đã kết thúc.");
        String result = J.s(f, "result").trim();
        J.check(!result.isBlank() && result.length() <= 4000, 400, "VALIDATION", "Cần ghi kết quả xử lý (tối đa 4000 ký tự).");
        long open = openTasks(d);
        J.check(open == 0,
            409, "WORKFLOW_CONFLICT", "Văn bản còn " + open + " công việc chưa hoàn thành nên chưa kết thúc được.");
        d.addProperty("status", CLOSED);
        d.addProperty("updatedAt", s.now());
        d.add("closed", J.obj("by", J.s(u, "id"), "at", s.now(), "result", result));
        return J.obj("id", id);
    }
}
