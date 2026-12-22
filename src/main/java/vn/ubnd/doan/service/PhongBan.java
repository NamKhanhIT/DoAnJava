package vn.ubnd.doan.service;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

// Tạo, sửa, ngừng dùng phòng ban của xã
final class PhongBan {
    private final WorkspaceService s;

    PhongBan(WorkspaceService service) { s = service; }

    // Có id là sửa, không có id là tạo mới. members là những người chuyển từ phòng khác về
    JsonObject save(JsonObject u, JsonObject f) {
        checkRight(u);
        J.allow(f, "id", "name", "code", "head", "members");
        String id = J.s(f, "id");
        String name = J.s(f, "name").trim();
        String code = J.s(f, "code").trim().toUpperCase(Locale.ROOT);
        J.check(!name.isBlank() && name.length() <= 120, 400, "VALIDATION", "Hãy nhập tên phòng, tối đa 120 ký tự.");
        J.check(code.matches("[\\p{L}0-9]{1,10}"), 400, "VALIDATION", "Ký hiệu gồm 1 đến 10 chữ cái hoặc chữ số, viết liền.");
        checkUnique(u, id, name, code);

        JsonObject dept;
        if (id.isBlank()) {
            dept = J.obj("id", s.newId("pb", ""), "head", null, "tenantId", s.tenant(u));
            s.list("depts").add(dept);
        } else {
            dept = find(u, id);
            J.check(!J.b(dept, "closed"), 409, "WORKFLOW_CONFLICT", "Phòng đã ngừng dùng. Hãy mở lại trước khi sửa.");
        }
        dept.addProperty("name", name);
        dept.addProperty("code", code);

        // Trưởng phòng ở phòng khác thì cũng chuyển về phòng này
        String head = J.s(f, "head");
        Set<String> members = new LinkedHashSet<>();
        for (JsonElement member : J.a(f, "members")) members.add(member.getAsString());
        if (!head.isBlank()) members.add(head);
        for (String member : members) move(u, member, dept);
        dept.addProperty("head", head.isBlank() ? null : head);
        return dept;
    }

    // Chỉ ngừng dùng khi phòng không còn người và không còn việc đang làm. Dữ liệu cũ vẫn giữ
    JsonElement close(JsonObject u, String id) {
        checkRight(u);
        JsonObject dept = find(u, id);
        J.check(!J.b(dept, "closed"), 409, "WORKFLOW_CONFLICT", "Phòng này đã ngừng dùng.");
        for (JsonElement raw : s.list("users")) {
            JsonObject user = raw.getAsJsonObject();
            boolean inDept = J.s(user, "dept").equals(id) && !J.s(user, "status").equals("cancelled");
            J.check(!inDept, 409, "WORKFLOW_CONFLICT", "Phòng còn cán bộ. Hãy chuyển cán bộ sang phòng khác trước.");
        }
        for (JsonElement raw : s.list("tasks")) {
            JsonObject task = raw.getAsJsonObject();
            boolean open = J.s(task, "dept").equals(id) && !J.s(task, "st").equals("done");
            J.check(!open,
                409, "WORKFLOW_CONFLICT", "Phòng còn công việc chưa xong. Hãy hoàn thành hoặc giao sang phòng khác trước.");
        }
        dept.addProperty("closed", true);
        dept.addProperty("head", (String) null);
        return new JsonPrimitive(true);
    }

    JsonElement reopen(JsonObject u, String id) {
        checkRight(u);
        JsonObject dept = find(u, id);
        J.check(J.b(dept, "closed"), 409, "WORKFLOW_CONFLICT", "Phòng này đang dùng.");
        dept.remove("closed");
        return new JsonPrimitive(true);
    }

    // Phòng phải thuộc xã của người dùng và chưa ngừng dùng
    void checkOpen(JsonObject u, String id) {
        J.check(!J.b(find(u, id), "closed"), 409, "WORKFLOW_CONFLICT", "Phòng này đã ngừng dùng.");
    }

    // Ký hiệu phòng ghi trên văn bản đi. Phòng cũ chưa có ký hiệu thì dùng mã phòng
    String code(String id) {
        JsonObject dept = s.find("depts", id);
        return dept == null || J.s(dept, "code").isBlank() ? id : J.s(dept, "code");
    }

    private void checkRight(JsonObject u) {
        J.check(!s.admin(u) && s.has(u, "orgSettings", null), 403, "FORBIDDEN", "Bạn chưa có quyền quản lý phòng ban.");
    }

    private JsonObject find(JsonObject u, String id) {
        JsonObject dept = s.find("depts", id);
        J.check(dept != null && !s.tenant(u).isBlank() && J.s(dept, "tenantId").equals(s.tenant(u)),
            404, "NOT_FOUND", "Không tìm thấy phòng ban.");
        return dept;
    }

    private void checkUnique(JsonObject u, String id, String name, String code) {
        for (JsonElement raw : s.list("depts")) {
            JsonObject other = raw.getAsJsonObject();
            if (!J.s(other, "tenantId").equals(s.tenant(u)) || J.s(other, "id").equals(id)) continue;
            J.check(!J.s(other, "name").equalsIgnoreCase(name), 409, "CONFLICT", "Đã có phòng mang tên này.");
            J.check(!code(J.s(other, "id")).equalsIgnoreCase(code), 409, "CONFLICT", "Đã có phòng dùng ký hiệu này.");
        }
    }

    // Chuyển một cán bộ về phòng. Việc đang làm đi theo người
    private void move(JsonObject u, String uid, JsonObject dept) {
        JsonObject user = s.user(uid);
        J.check(user != null && s.tenant(user).equals(s.tenant(u)) && s.active(user),
            400, "VALIDATION", "Cán bộ được chọn không còn làm việc tại đơn vị.");
        String from = J.s(user, "dept"), to = J.s(dept, "id");
        if (from.equals(to)) return;
        J.check(!List.of("ct", "pct").contains(J.s(user, "role")),
            400, "VALIDATION", "Không chuyển Chủ tịch, Phó Chủ tịch sang phòng khác.");
        user.addProperty("dept", to);
        JsonObject old = s.find("depts", from);
        if (old != null && J.s(old, "head").equals(uid)) old.addProperty("head", (String) null);
        for (JsonElement raw : s.list("tasks")) {
            JsonObject task = raw.getAsJsonObject();
            if (!J.s(task, "owner").equals(uid) || J.s(task, "st").equals("done")) continue;
            task.addProperty("dept", to);
            s.history(task, u, "edit", "Chuyển theo cán bộ sang " + J.s(dept, "name"));
        }
        if (!uid.equals(J.s(u, "id"))) {
            s.thongBao.notifyUsers(u, List.of(uid), "system", "Bạn được chuyển sang " + J.s(dept, "name"), "", "");
        }
    }
}
