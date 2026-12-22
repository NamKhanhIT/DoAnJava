package vn.ubnd.doan.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

// Tách kết luận cuộc họp hoặc văn bản thành các việc rồi giao
final class KetLuanHop {
    private final WorkspaceService s;

    KetLuanHop(WorkspaceService service) { s = service; }

    boolean concluded(JsonObject holder) { return J.s(J.o(holder, "conclusion"), "status").equals("assigned"); }

    // Được soạn kết luận của lịch: người chủ trì hoặc người tạo lịch
    boolean draftsConclusion(JsonObject u, JsonObject e) {
        return J.s(e, "host").equals(J.s(u, "id")) || J.s(e, "createdBy").equals(J.s(u, "id"));
    }

    // Lịch họp hoặc văn bản đến chứa kết luận, sau khi kiểm tra người này được soạn hoặc được giao
    private JsonObject conclusionHolder(JsonObject u, String kind, String id, boolean assigning) {
        J.check(Set.of("event", "doc").contains(kind), 400, "VALIDATION", "Nguồn kết luận không hợp lệ.");
        JsonObject holder;
        if (kind.equals("event")) {
            holder = s.lichHop.event(u, id);
            J.check(draftsConclusion(u, holder), 403, "FORBIDDEN", "Chỉ người chủ trì hoặc người tạo lịch được soạn kết luận.");
            J.check(!assigning || J.s(holder, "host").equals(J.s(u, "id")),
                403, "FORBIDDEN", "Chỉ người chủ trì cuộc họp được giao việc.");
            J.check(!J.s(holder, "status").equals("cancelled"), 409, "WORKFLOW_CONFLICT", "Lịch đã hủy.");
        } else {
            holder = s.vanBan.document(u, id);
            J.check(J.s(holder, "dir").equals("in")
                && (s.has(u, "assign", s.vanBan.docDept(holder)) || s.vanBan.leads(u, holder)),
                403, "FORBIDDEN", "Bạn không có quyền tách nhiệm vụ từ văn bản này.");
            s.vanBan.checkNotClosed(holder);
        }
        J.check(!concluded(holder), 409, "WORKFLOW_CONFLICT", "Kết luận này đã giao việc, không sửa hoặc giao lại.");
        return holder;
    }

    // Lưu bảng nháp các việc tách từ kết luận
    JsonElement saveConclusion(JsonObject u, String kind, String id, JsonObject f) {
        writeConclusion(u, conclusionHolder(u, kind, id, false), f);
        return J.obj("id", id);
    }

    // Ghi nội dung và bảng nháp
    private void writeConclusion(JsonObject u, JsonObject holder, JsonObject f) {
        J.allow(f, "text", "noticeNo", "noticeDate", "items", "split", "addRow");
        JsonObject c = J.o(holder, "conclusion");
        for (String key : List.of("text", "noticeNo", "noticeDate"))
            c.addProperty(key, (f.has(key) ? J.s(f, key) : J.s(c, key)).trim());
        String text = J.s(c, "text");
        J.check(text.length() <= 10_000 && J.s(c, "noticeNo").length() <= 100, 400, "VALIDATION", "Nội dung kết luận quá dài.");
        if (!J.s(c, "noticeDate").isBlank()) J.date(J.s(c, "noticeDate"), false);

        JsonArray items = J.a(c, "items");
        if (J.b(f, "split")) {
            J.check(!text.isBlank(), 400, "VALIDATION", "Chưa có nội dung kết luận để tách.");
            Map<String, String> names = new LinkedHashMap<>(), heads = new HashMap<>();
            for (JsonElement raw : s.list("depts")) {
                JsonObject d = raw.getAsJsonObject(), head = s.user(J.s(d, "head"));
                if (!s.tenant(u).equals(J.s(d, "tenantId")) || J.b(d, "closed")) continue;
                names.put(J.s(d, "id"), J.s(d, "name"));
                if (s.active(head) && J.s(head, "dept").equals(J.s(d, "id"))) heads.put(J.s(d, "id"), J.s(head, "id"));
            }
            items = Conclusion.split(text, names, heads);
        } else if (f.has("items")) items = Conclusion.merge(items, J.a(f, "items"));
        if (J.b(f, "addRow")) items.add(Conclusion.emptyRow());
        J.check(items.size() <= Conclusion.MAX_ROWS, 400, "VALIDATION", "Bảng nháp tối đa " + Conclusion.MAX_ROWS + " dòng.");
        for (int i = 0; i < items.size(); i++) {
            JsonObject item = items.get(i).getAsJsonObject();
            inRow(i + 1, () -> checkDraftRow(u, item));
        }
        c.add("items", items);
        c.addProperty("status", "draft");
        c.addProperty("by", J.s(u, "id"));
        c.addProperty("at", s.now());
        holder.add("conclusion", c);
    }

    // Nháp được để trống, nhưng ô đã điền thì phải đúng
    private void checkDraftRow(JsonObject u, JsonObject item) {
        J.check(J.s(item, "title").length() <= 300 && J.s(item, "product").length() <= 500,
            400, "VALIDATION", "tên việc hoặc kết quả quá dài.");
        if (!J.s(item, "dept").isBlank()) s.tenantObject(u, "depts", J.s(item, "dept"));
        if (!J.s(item, "owner").isBlank()) s.participant(u, J.s(item, "owner"));
        for (String uid : J.strings(J.a(item, "collab"))) s.participant(u, uid);
        if (!J.s(item, "due").isBlank()) J.date(J.s(item, "due"), true);
    }

    // Lỗi trong một dòng nháp phải nói rõ là dòng số mấy
    private static void inRow(int row, Runnable work) {
        try { work.run(); }
        catch (ApiError e) { throw new ApiError(e.status, e.code, "Dòng " + row + ": " + e.getMessage()); }
    }

    // Giao mọi dòng được chọn trong một lần
    JsonElement assignConclusion(JsonObject u, String kind, String id, JsonObject f) {
        JsonObject holder = conclusionHolder(u, kind, id, true);
        if (!f.isEmpty()) writeConclusion(u, holder, f);
        JsonObject c = J.o(holder, "conclusion");
        JsonArray items = J.a(c, "items");
        int count = 0;
        for (int i = 0; i < items.size(); i++) {
            JsonObject item = items.get(i).getAsJsonObject();
            if (!J.b(item, "on")) continue;
            inRow(i + 1, () -> item.addProperty("taskId",
                J.s(s.congViec.createTask(u, Conclusion.taskForm(item, c, kind, id), ""), "id")));
            count++;
        }
        J.check(count > 0, 400, "VALIDATION", "Chưa chọn việc nào để giao.");
        c.addProperty("status", "assigned");
        c.addProperty("by", J.s(u, "id"));
        c.addProperty("at", s.now());
        return J.obj("id", id, "count", count);
    }
}
