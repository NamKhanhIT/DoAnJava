package vn.ubnd.doan.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.List;
import java.util.Map;
import java.util.Set;

// Yêu cầu hỗ trợ và góp ý của xã gửi tới quản trị
final class Tickets {
    static final Set<String> SUPPORT_TYPES = Set.of("account", "error", "guide", "data", "other");
    static final Set<String> FEEDBACK_TYPES = Set.of("idea", "bug", "complaint");
    // Số giờ phải trả lời lần đầu theo mức độ
    static final Map<String, Integer> REPLY_HOURS = Map.of("high", 4, "med", 24, "low", 72);
    private static final int MAX_TEXT = 5000;

    private final WorkspaceService s;

    Tickets(WorkspaceService service) { s = service; }

    private static boolean support(JsonObject ticket) { return J.s(ticket, "kind").equals("support"); }
    private static String adminPerm(JsonObject ticket) { return support(ticket) ? "qtHoTro" : "qtGopY"; }

    boolean canSee(JsonObject u, JsonObject ticket) {
        if (s.admin(u)) return s.has(u, adminPerm(ticket), null);
        if (J.s(ticket, "by").equals(J.s(u, "id"))) return true;
        return support(ticket) && s.tenant(u).equals(J.s(ticket, "tenantId")) && s.has(u, "dataAccess", null);
    }

    // Lấy phiếu nếu người này được xem
    JsonObject open(JsonObject u, String id) {
        JsonObject ticket = s.find("tickets", id);
        J.check(ticket != null && canSee(u, ticket), 404, "NOT_FOUND", "Không tìm thấy yêu cầu trong phạm vi của bạn.");
        return ticket;
    }

    JsonObject create(JsonObject u, JsonObject f) {
        J.check(!s.admin(u), 403, "FORBIDDEN", "Chỉ cán bộ đơn vị gửi được yêu cầu.");
        J.allow(f, "kind", "type", "level", "title", "body");
        String kind = J.required(f, "kind"), type = J.required(f, "type"), level = J.s(f, "level");
        boolean support = kind.equals("support");
        J.check(support || kind.equals("feedback"), 400, "VALIDATION", "Loại phiếu không hợp lệ.");
        J.check((support ? SUPPORT_TYPES : FEEDBACK_TYPES).contains(type), 400, "VALIDATION", "Hãy chọn loại phù hợp.");
        J.check(!support || REPLY_HOURS.containsKey(level), 400, "VALIDATION", "Hãy chọn mức độ.");
        String title = J.required(f, "title"), body = text(J.required(f, "body"));
        J.check(title.length() <= 200, 400, "VALIDATION", "Tiêu đề tối đa 200 ký tự.");

        int number = 1;
        for (JsonElement raw : s.list("tickets")) if (J.s(raw.getAsJsonObject(), "kind").equals(kind)) number++;
        JsonObject ticket = J.obj("id", s.newId("tk", ""), "code", String.format("%s-%04d", support ? "HT" : "GY", number),
            "kind", kind, "type", type, "level", support ? level : "", "title", title, "body", body,
            "by", J.s(u, "id"), "byName", J.s(u, "name"), "byTitle", J.s(u, "title"), "tenantId", s.tenant(u),
            "commune", WorkspaceService.communeId(s.tenant(u)), "status", "new", "at", s.now(), "updatedAt", s.now(),
            "replyDue", support ? s.businessNow().plusHours(REPLY_HOURS.get(level)).withNano(0).toString()
                : "", "firstReplyAt", "",
            "handler", "", "handlerName", "", "stars", 0, "comment", "", "messages", new JsonArray(), "files", new JsonArray());
        s.list("tickets").add(ticket);
        tell(u, ticket, s.holders(adminPerm(ticket), ""), support ? "Yêu cầu hỗ trợ mới: " : "Góp ý mới: ");
        return ticket;
    }

    // Trả lời, đổi trạng thái hoặc cả hai
    JsonObject reply(JsonObject u, String id, JsonObject f) {
        J.allow(f, "text", "status");
        JsonObject ticket = open(u, id);
        J.check(!J.s(ticket, "status").equals("closed"), 409, "WORKFLOW_CONFLICT", "Yêu cầu đã đóng nên không trả lời được.");
        String text = text(J.s(f, "text").trim()), next = J.s(f, "status");
        if (s.admin(u)) replyAsAdmin(u, ticket, text, next);
        else replyAsOfficer(u, ticket, text, next);
        return ticket;
    }

    private void replyAsAdmin(JsonObject u, JsonObject ticket, String text, String next) {
        if (next.equals(J.s(ticket, "status"))) next = "";
        J.check(!text.isBlank() || !next.isBlank(), 400, "VALIDATION", "Hãy ghi nội dung trả lời hoặc đổi trạng thái.");
        J.check(next.isBlank() || next.equals("doing") || next.equals("solved") || next.equals("closed")
            || next.equals("waiting") && support(ticket),
            400, "VALIDATION", "Trạng thái không hợp lệ.");
        J.check(!text.isBlank() || next.isBlank() || next.equals("doing"),
            400, "VALIDATION", "Hãy ghi nội dung để người gửi biết kết quả.");
        if (next.isBlank() && J.s(ticket, "status").equals("new")) next = "doing";
        if (J.s(ticket, "handler").isBlank()) setHandler(ticket, u);
        if (!text.isBlank() && J.s(ticket, "firstReplyAt").isBlank()) ticket.addProperty("firstReplyAt", s.now());
        message(ticket, u, text, next);
        tell(u, ticket, List.of(J.s(ticket, "by")), next.equals("solved") ? "Đã xử lý xong: " : next.equals("closed")
            ? "Đã đóng: "
            : next.equals("waiting") ? "Quản trị cần bạn trả lời: " : text.isBlank() ? "Quản trị đang xử lý: "
                : "Quản trị đã trả lời: ");
    }

    private void replyAsOfficer(JsonObject u, JsonObject ticket, String text, String next) {
        boolean sender = J.s(ticket, "by").equals(J.s(u, "id"));
        J.check(next.isBlank() || next.equals("closed") && sender, 403, "FORBIDDEN", "Chỉ người gửi được đóng yêu cầu.");
        J.check(!text.isBlank() || !next.isBlank(), 400, "VALIDATION", "Hãy ghi nội dung trả lời.");
        if (next.isBlank() && Set.of("waiting", "solved").contains(J.s(ticket, "status"))) next = "doing";
        message(ticket, u, text, next);
        tell(u, ticket, adminSide(ticket), next.equals("closed") ? "Người gửi đã đóng: " : "Xã đã trả lời: ");
    }

    JsonObject assign(JsonObject u, String id, String handlerId) {
        JsonObject ticket = open(u, id), handler = s.user(handlerId);
        J.check(s.admin(u), 403, "FORBIDDEN", "Chỉ quản trị viên chuyển được người xử lý.");
        J.check(!J.s(ticket, "status").equals("closed"), 409, "WORKFLOW_CONFLICT", "Yêu cầu đã đóng.");
        J.check(handler != null && s.has(handler, adminPerm(ticket), null),
            400, "VALIDATION", "Người này chưa có quyền xử lý loại yêu cầu này.");
        J.check(!J.s(ticket, "handler").equals(handlerId), 409, "WORKFLOW_CONFLICT", "Người này đang xử lý yêu cầu.");
        setHandler(ticket, handler);
        note(id, u, "Chuyển cho " + J.s(handler, "name") + " xử lý.");
        tell(u, ticket, List.of(handlerId), "Bạn được giao xử lý: ");
        return ticket;
    }

    // Người gửi chấm điểm, chấm xong thì đóng
    JsonObject rate(JsonObject u, String id, int stars, String comment) {
        JsonObject ticket = open(u, id);
        J.check(J.s(ticket, "by").equals(J.s(u, "id")), 403, "FORBIDDEN", "Chỉ người gửi được chấm điểm.");
        J.check(J.s(ticket, "status").equals("solved"), 409, "WORKFLOW_CONFLICT", "Chỉ chấm điểm khi yêu cầu đã xử lý xong.");
        J.check(stars >= 1 && stars <= 5, 400, "VALIDATION", "Hãy chọn từ 1 đến 5 điểm.");
        ticket.addProperty("stars", stars);
        ticket.addProperty("comment", text(comment.trim()));
        message(ticket, u, "", "closed");
        tell(u, ticket, adminSide(ticket), "Người gửi chấm " + stars + "/5 điểm: ");
        return ticket;
    }

    // Yêu cầu xem dữ liệu phải thuộc phiếu hỗ trợ còn mở của đúng xã
    void checkDataRequest(JsonObject u, String id, String tenantId) {
        JsonObject ticket = open(u, id);
        J.check(support(ticket) && J.s(ticket, "tenantId").equals(tenantId) && !J.s(ticket, "status").equals("closed"),
            409, "WORKFLOW_CONFLICT", "Chỉ xin xem dữ liệu trong yêu cầu hỗ trợ còn mở của đơn vị.");
    }

    // Ghi một dòng sự kiện vào phiếu
    void note(String id, JsonObject u, String text) {
        JsonObject ticket = id.isBlank() ? null : s.find("tickets", id);
        if (ticket == null) return;
        addMessage(ticket, u, text, "", true);
    }

    private void message(JsonObject ticket, JsonObject u, String text, String next) {
        addMessage(ticket, u, text, next, false);
        if (next.isBlank()) return;
        ticket.addProperty("status", next);
        if (next.equals("closed")) endDataAccess(J.s(ticket, "id"), u);
    }

    private void addMessage(JsonObject ticket, JsonObject u, String text, String next, boolean event) {
        J.a(ticket, "messages").add(J.obj("at", s.now(), "by", J.s(u, "id"), "byName", J.s(u, "name"),
            "admin", s.admin(u), "text", text, "status", next, "event", event));
        ticket.addProperty("updatedAt", s.now());
    }

    // Đóng phiếu thì quyền xem dữ liệu kèm theo cũng hết
    private void endDataAccess(String ticketId, JsonObject u) {
        for (JsonElement raw : s.list("support")) {
            JsonObject request = raw.getAsJsonObject();
            if (!J.s(request, "ticket").equals(ticketId) || !Set.of("pending", "granted").contains(J.s(request, "status")))
                continue;
            request.addProperty("status", "revoked");
            J.a(request, "log").add(J.obj("at", s.now(), "by", J.s(u, "id"), "text", "Hết hiệu lực vì yêu cầu hỗ trợ đã đóng"));
        }
    }

    private void setHandler(JsonObject ticket, JsonObject admin) {
        ticket.addProperty("handler", J.s(admin, "id"));
        ticket.addProperty("handlerName", J.s(admin, "name"));
    }

    // Người đang xử lý, chưa có thì mọi quản trị viên có quyền
    private List<String> adminSide(JsonObject ticket) {
        String handler = J.s(ticket, "handler");
        return handler.isBlank() || !s.active(s.user(handler)) ? s.holders(adminPerm(ticket), "") : List.of(handler);
    }

    private void tell(JsonObject u, JsonObject ticket, List<String> to, String prefix) {
        s.thongBao.notifyUsers(u, to, "support", prefix + J.s(ticket, "title"), "ticket", J.s(ticket, "id"));
    }

    private static String text(String value) {
        J.check(value.length() <= MAX_TEXT, 400, "VALIDATION", "Nội dung tối đa " + MAX_TEXT + " ký tự.");
        return value;
    }
}
