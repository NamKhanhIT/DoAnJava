package vn.ubnd.doan.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

// Lịch công tác: tạo, sửa, hủy, trả lời mời
final class LichHop {
    private final WorkspaceService s;

    LichHop(WorkspaceService service) { s = service; }

    // Nút ở trang chi tiết lịch: tách và soạn kết luận, giao tất cả
    JsonObject eventActions(JsonObject session, JsonObject event) {
        s.ensureSession(session);
        JsonObject u = s.me(session);
        boolean maySplit = s.ketLuanHop.draftsConclusion(u, event) && !s.ketLuanHop.concluded(event)
            && !J.s(event, "status").equals("cancelled");
        return J.obj("maySplit", maySplit,
            "mayAssignAll", maySplit && J.s(event, "host").equals(J.s(u, "id")) && s.has(u, "assign", null));
    }

    // Lịch cá nhân (personal) chỉ người chủ trì và người tạo xem được
    boolean canSeeEvent(JsonObject u, JsonObject e) {
        return !s.admin(u) && s.tenant(u).equals(J.s(e, "tenantId"))
            && (J.s(e, "host").equals(J.s(u, "id")) || J.s(e, "createdBy").equals(J.s(u, "id"))
            || !J.s(e, "scope").equals("personal") && J.contains(J.a(e, "att"), J.s(u, "id")));
    }

    // Người nhận thông báo của một lịch
    private List<String> eventAudience(JsonObject e) {
        return J.s(e, "scope").equals("personal") ? List.of(J.s(e, "host"), J.s(e, "createdBy")) : J.strings(J.a(e, "att"));
    }

    // Lấy lịch theo mã, báo lỗi nếu không được xem
    JsonObject event(JsonObject u, String id) {
        JsonObject e = s.tenantObject(u, "events", id);
        J.check(canSeeEvent(u, e), 404, "NOT_FOUND", "Không tìm thấy lịch trong phạm vi của bạn.");
        return e;
    }

    // Không kiểm tra lại quyền xem văn bản đã gắn từ trước
    private void validateEvent(JsonObject u, JsonObject f, JsonArray attached) {
        J.required(f, "title");
        s.participant(u, J.required(f, "host"));
        J.check(J.localMinute(J.required(f, "end")).isAfter(J.localMinute(J.required(f, "start"))),
            400, "VALIDATION", "Giờ kết thúc phải sau giờ bắt đầu.");
        J.check(f.has("att") && f.get("att").isJsonArray(), 400, "VALIDATION", "Cần danh sách người tham dự.");
        for (String id : J.strings(J.a(f, "att"))) s.participant(u, id);
        if (!J.s(f, "scope").isBlank())
            J.check(Set.of("shared", "personal").contains(J.s(f, "scope")), 400, "VALIDATION", "Phạm vi sự kiện không hợp lệ.");
        for (String id : J.strings(J.a(f, "docs"))) if (!J.contains(attached, id)) s.vanBan.document(u, id);
        if (f.has("files")) J.check(f.get("files").isJsonArray(), 400, "VALIDATION", "Tệp sự kiện phải là danh sách tệp đã lưu.");
        if (f.has("requireRead"))
            J.check(f.get("requireRead").isJsonPrimitive() && f.getAsJsonPrimitive("requireRead").isBoolean(),
                400, "VALIDATION", "Tùy chọn bắt buộc đọc phải là bật/tắt.");
        J.check(!J.b(f, "requireRead") || !J.a(f, "files").isEmpty(),
            400, "VALIDATION", "Cần tải và đính kèm tài liệu trước khi bật bắt buộc đọc.");
    }

    // Tạo lịch và báo cho người dự
    JsonObject createEvent(JsonObject u, JsonObject f, String clientId) {
        J.allow(f, "title", "desc", "host", "att", "start", "end", "place", "scope", "docs", "remind", "files", "requireRead");
        validateEvent(u, f, new JsonArray());
        String host = J.s(f, "host"), hostDept = J.s(s.user(host), "dept");
        J.check(host.equals(J.s(u, "id")) || s.has(u, "assign", hostDept),
            403, "FORBIDDEN", "Không được tổ chức lịch thay người khác ngoài phạm vi phân công.");
        for (String id : J.strings(J.a(f, "att")))
            J.check(id.equals(J.s(u, "id")) || s.has(u, "assign", J.s(s.user(id), "dept")) || host.equals(J.s(u, "id"))
                && J.s(s.user(id), "dept").equals(J.s(u, "dept")),
                403, "FORBIDDEN", "Người tham dự ngoài phạm vi tổ chức.");
        List<String> attendees = J.strings(J.a(f, "att"));
        if (!attendees.contains(host)) attendees.add(host);
        JsonObject responses = new JsonObject();
        for (String id : attendees) responses.addProperty(id, id.equals(host) ? "accepted" : "pending");
        String eventId = s.newId("e", clientId);
        JsonArray files = s.tepTin.fileMetadata(u, J.a(f, "files"), "event", eventId);
        JsonObject e = J.obj("id", eventId, "title", J.required(f, "title"), "desc", J.s(f, "desc"), "host", host,
            "createdBy", J.s(u, "id"), "att", attendees, "start", J.s(f, "start"), "end", J.s(f, "end"), "place", J.s(f, "place"),
            "scope", J.s(f, "scope").isBlank() ? "shared" : J.s(f, "scope"), "status", "scheduled", "docs", J.a(f, "docs"),
            "remind", J.s(f, "remind").isBlank() ? "30 phút trước" : J.s(f, "remind"), "resp", responses,
            "history", new JsonArray(), "tenantId", s.tenant(u), "files", files, "requireRead", J.b(f, "requireRead"),
            "readBy", new JsonArray());
        s.history(e, u, "create", "Tạo sự kiện");
        s.list("events").add(e);
        for (String docId : J.strings(J.a(e, "docs"))) {
            JsonObject doc = s.find("docs", docId);
            if (doc != null && !J.contains(J.a(doc, "events"), eventId)) J.a(doc, "events").add(eventId);
        }
        s.thongBao.notifyUsers(u, eventAudience(e), "invite", "Lời mời: " + J.s(e, "title"), "event", J.s(e, "id"));
        return e;
    }

    // Sửa lịch, đổi giờ thì phải mời lại
    JsonElement updateEvent(JsonObject u, String id, JsonObject patch, String reason) {
        J.allow(patch, "title", "desc", "host", "att", "start", "end", "place", "scope", "docs", "remind", "files",
            "requireRead");
        JsonObject e = event(u, id);
        J.check(J.s(e, "host").equals(J.s(u, "id")) || J.s(e, "createdBy").equals(J.s(u, "id")),
            403, "FORBIDDEN", "Chỉ người tổ chức được sửa lịch.");
        J.check(!J.s(e, "status").equals("cancelled"), 409, "WORKFLOW_CONFLICT", "Lịch đã hủy.");
        String previousStart = J.s(e, "start");
        JsonObject candidate = e.deepCopy(); for (var field : patch.entrySet()) {
            if (field.getKey().equals("scope") && J.s(patch, "scope").isBlank()) continue;
            candidate.add(field.getKey(), field.getValue());
        }
        validateEvent(u, candidate, J.a(e, "docs"));
        boolean timeChanged = !previousStart.equals(J.s(candidate, "start")) || !J.s(e, "end").equals(J.s(candidate, "end"));
        if (timeChanged) J.check(!reason.trim().isBlank(), 400, "VALIDATION", "Cần lý do thay đổi giờ.");
        for (String member : J.strings(J.a(candidate, "att")))
            if (!J.contains(J.a(e, "att"), member))
                J.check(s.has(u, "assign", J.s(s.user(member), "dept")) || J.s(s.user(member), "dept").equals(J.s(u, "dept")),
                    403, "FORBIDDEN", "Người tham dự mới nằm ngoài phạm vi.");
        if (!J.s(candidate, "host").equals(J.s(e, "host")))
            J.check(s.has(u, "assign", J.s(s.user(J.s(candidate, "host")), "dept")),
                403, "FORBIDDEN", "Không được đổi người chủ trì ngoài phạm vi.");
        if (patch.has("files")) candidate.add("files", s.tepTin.fileMetadata(u, J.a(patch, "files"), "event", id));
        boolean materialChanged = false;
        for (String field : List.of("title", "desc", "host", "att", "start", "end", "place", "scope", "docs", "files",
            "requireRead"))
            if (!Objects.equals(e.get(field), candidate.get(field))) materialChanged = true;
        JsonArray previousAtt = J.a(e, "att").deepCopy();
        for (var field : patch.entrySet()) {
            if (field.getKey().equals("scope") && J.s(patch, "scope").isBlank()) continue;
            e.add(field.getKey(), field.getValue().deepCopy());
        }
        if (patch.has("files")) e.add("files", candidate.get("files").deepCopy());
        if (materialChanged) e.add("readBy", new JsonArray());
        for (String docId : J.strings(J.a(e, "docs"))) {
            JsonObject doc = s.find("docs", docId);
            if (doc != null && !J.contains(J.a(doc, "events"), id)) J.a(doc, "events").add(id);
        }
        List<String> attendees = J.strings(J.a(e, "att"));
        if (!attendees.contains(J.s(e, "host"))) attendees.add(J.s(e, "host"));
        e.add("att", J.GSON.toJsonTree(attendees));
        JsonObject responses = new JsonObject();
        for (String member : attendees)
            responses.addProperty(member, member.equals(J.s(e, "host")) ? "accepted" : timeChanged
                || !J.contains(previousAtt, member) ? "pending" : J.s(J.o(e, "resp"), member));
        e.add("resp", responses);
        // lý do chỉ giữ khi vẫn đang từ chối
        J.o(e, "respNote").keySet().removeIf(member -> !J.s(responses, member).equals("declined"));
        if (timeChanged) {
            e.addProperty("status", "changed");
            if (!e.has("origStart")) e.addProperty("origStart", previousStart);
        }
        s.history(e, u, "edit", reason.isBlank() ? "Cập nhật lịch" : reason);
        s.thongBao.notifyUsers(u, eventAudience(e), "invite", "Cập nhật lịch: " + J.s(e, "title"), "event", id);
        return new JsonPrimitive(true);
    }

    // Hủy lịch hoặc trả lời lời mời
    JsonElement eventAction(JsonObject u, String action, String id, String value, String reason) {
        JsonObject e = event(u, id);
        J.check(!J.s(e, "status").equals("cancelled"), 409, "WORKFLOW_CONFLICT", "Sự kiện đã hủy.");
        if (action.equals("cancelEvent")) {
            J.check(J.s(e, "host").equals(J.s(u, "id")) || J.s(e, "createdBy").equals(J.s(u, "id")),
                403, "FORBIDDEN", "Chỉ người tổ chức được hủy lịch.");
            J.check(!value.trim().isBlank(), 400, "VALIDATION", "Cần lý do hủy lịch.");
            e.addProperty("status", "cancelled");
            s.thongBao.notifyUsers(u, eventAudience(e), "invite", "Đã hủy lịch: " + J.s(e, "title"), "event", id);
        } else {
            J.check(!J.s(e, "host").equals(J.s(u, "id")), 400, "VALIDATION", "Người chủ trì mặc định tham dự sự kiện của mình.");
            J.check(J.contains(J.a(e, "att"), J.s(u, "id")), 403, "FORBIDDEN", "Bạn không ở danh sách tham dự.");
            J.check(Set.of("accepted", "declined").contains(value), 400, "VALIDATION", "Phản hồi không hợp lệ.");
            String oldResponse = J.s(J.o(e, "resp"), J.s(u, "id")), oldNote = J.s(J.o(e, "respNote"), J.s(u, "id"));
            J.o(e, "resp").addProperty(J.s(u, "id"), value);
            // Từ chối phải có lý do, chỉ người chủ trì và người tạo xem được
            String note = reason == null ? "" : reason.trim();
            if (!e.has("respNote")) e.add("respNote", new JsonObject());
            if (value.equals("declined")) {
                J.check(!note.isBlank() && note.length() <= 500, 400, "VALIDATION", "Cần nhập lý do từ chối (tối đa 500 ký tự).");
                J.o(e, "respNote").addProperty(J.s(u, "id"), note);
            } else J.o(e, "respNote").remove(J.s(u, "id"));
            boolean changed = !oldResponse.equals(value) || !oldNote.equals(J.s(J.o(e, "respNote"), J.s(u, "id")));
            if (changed) s.thongBao.notifyUsers(u, List.of(J.s(e, "host"), J.s(e, "createdBy")), "invite",
                J.s(u, "name") + (value.equals("declined") ? " từ chối: " : " tham dự: ") + J.s(e, "title"), "event", id);
        }
        s.history(e, u, action, value);
        return new JsonPrimitive(true);
    }

    // Xác nhận đã đọc lịch
    JsonElement eventRead(JsonObject u, String id) {
        JsonObject e = event(u, id);
        J.check(J.contains(J.a(e, "att"), J.s(u, "id")) || J.s(e, "host").equals(J.s(u, "id")),
            403, "FORBIDDEN", "Chỉ người tham dự hoặc chủ trì được xác nhận đã đọc.");
        J.check(J.b(e, "requireRead") && !J.s(e, "status").equals("cancelled"),
            409, "INVALID_TRANSITION", "Sự kiện không yêu cầu xác nhận đọc hoặc đã bị hủy.");
        if (!J.contains(J.a(e, "readBy"), J.s(u, "id"))) {
            J.a(e, "readBy").add(J.s(u, "id"));
            s.history(e, u, "eventRead", "Xác nhận đã đọc tài liệu sự kiện");
        }
        return new JsonPrimitive(true);
    }

    private String eventSignature(JsonObject row) {
        return J.required(row, "title").toLowerCase(Locale.ROOT) + "\u001f" + J.localMinute(J.required(row,
            "start")) + "\u001f" + J.localMinute(J.required(row, "end")) + "\u001f" + J.required(row, "host");
    }

    // Nhập nhiều lịch một lúc, bỏ qua lịch trùng
    JsonElement importEvents(JsonObject u, JsonElement rawRows) {
        J.check(rawRows.isJsonArray() && rawRows.getAsJsonArray().size() >= 1 && rawRows.getAsJsonArray().size() <= 200,
            400, "VALIDATION", "Cần nhập từ 1 đến 200 sự kiện mỗi lần.");
        Set<String> signatures = new HashSet<>();
        for (JsonElement raw : s.list("events")) {
            JsonObject existing = raw.getAsJsonObject();
            if (s.tenant(u).equals(J.s(existing, "tenantId"))) signatures.add(eventSignature(existing));
        }
        for (JsonElement raw : rawRows.getAsJsonArray()) {
            J.check(raw.isJsonObject(), 400, "VALIDATION", "Mỗi dòng lịch phải là một đối tượng.");
            JsonObject row = raw.getAsJsonObject();
            J.allow(row, "title", "desc", "host", "att", "start", "end", "place", "scope", "docs", "remind", "files",
                "requireRead");
            validateEvent(u, row, new JsonArray());
            J.check(signatures.add(eventSignature(row)),
                409, "DUPLICATE_EVENT", "Có sự kiện trùng tiêu đề, thời gian và chủ trì trong đơn vị hoặc trong lô nhập.");
        }
        JsonArray events = new JsonArray();
        for (JsonElement raw : rawRows.getAsJsonArray()) events.add(createEvent(u, raw.getAsJsonObject(), ""));
        return J.obj("events", events, "imported", events.size());
    }
}
