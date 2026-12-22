package vn.ubnd.doan.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

// Quản trị viên xin xem dữ liệu của xã, lãnh đạo xã cho phép hoặc từ chối
final class XemDuLieuXa {
    private final WorkspaceService s;
    private static final Set<String> SUPPORT_SCOPES = Set.of("Báo cáo điều hành (chỉ xem)", "Cấu hình hiển thị báo cáo",
        "Cấu hình thông báo email");

    XemDuLieuXa(WorkspaceService service) { s = service; }

    // Đổi "4 giờ" thành số 4
    private double hoursRequested(String value) {
        try {
            String n = value.replace("giờ", "").trim().replace(',', '.');
            double hours = Double.parseDouble(n);
            J.check(Double.isFinite(hours) && hours > 0 && hours <= 24,
                400, "VALIDATION", "Thời lượng hỗ trợ phải từ trên 0 đến 24 giờ.");
            return hours;
        }
        catch (NumberFormatException err) { throw new ApiError(400, "VALIDATION", "Thời lượng hỗ trợ không hợp lệ."); }
    }

    // Quản trị nền tảng xin xem một phần dữ liệu của xã để hỗ trợ
    JsonObject requestSupport(JsonObject u, JsonObject f, String clientId) {
        J.check(s.has(u, "qtHoTro", null), 403, "FORBIDDEN", "Bạn chưa có quyền xử lý hỗ trợ.");
        J.allow(f, "commune", "reason", "scopeReq", "durReq", "ticket");

        String commune = J.required(f, "commune");
        String target = s.tenantAlias(commune);
        J.check(s.find("communes", WorkspaceService.communeId(target)) != null, 404, "NOT_FOUND", "Không tìm thấy đơn vị.");

        List<String> scopes = J.strings(J.a(f, "scopeReq"));
        J.check(!scopes.isEmpty() && SUPPORT_SCOPES.containsAll(scopes),
            400, "UNSUPPORTED_SCOPE", "Phạm vi hỗ trợ không được triển khai.");
        hoursRequested(J.required(f, "durReq")); // chỉ để kiểm tra số giờ hợp lệ

        String ticketId = J.s(f, "ticket");
        if (!ticketId.isBlank()) s.tickets.checkDataRequest(u, ticketId, target);

        JsonObject request = J.obj("id", s.newId("sr", clientId), "ticket", ticketId, "commune",
            WorkspaceService.communeId(commune),
            "by", J.s(u, "name"), "requestedBy", J.s(u, "id"), "reason", J.required(f, "reason"),
            "scopeReq", scopes, "durReq", J.s(f, "durReq"), "status", "pending", "at", s.now(),
            "decidedBy", null, "decidedAt", null, "expiresAt", null, "scopeGranted", null,
            "log", new JsonArray(), "tenantId", target);
        s.list("support").add(request);
        String what = "Xin xem " + String.join(", ", scopes).toLowerCase(Locale.ROOT) + " trong " + J.s(f, "durReq");
        s.tickets.note(ticketId, u, what + ". Lý do: " + J.s(request, "reason"));
        s.thongBao.notifyUsers(u, s.holders("dataAccess", target), "support",
            "Quản trị xin xem dữ liệu: " + J.s(request, "reason"),
            ticketId.isBlank() ? "support" : "ticket", ticketId.isBlank() ? J.s(request, "id") : ticketId);
        return request;
    }

    // Lãnh đạo xã cho phép hoặc từ chối yêu cầu hỗ trợ. args
    JsonElement decideSupport(JsonObject u, JsonArray args) {
        J.check(s.has(u, "dataAccess", null), 403, "FORBIDDEN", "Bạn chưa có quyền cho quản trị xem dữ liệu.");
        JsonObject request = s.tenantObject(u, "support", J.argString(args, 0));
        J.check(!J.s(request, "requestedBy").equals(J.s(u, "id")), 403, "FORBIDDEN", "Không được tự duyệt yêu cầu hỗ trợ.");
        J.check(J.s(request, "status").equals("pending"), 409, "WORKFLOW_CONFLICT", "Yêu cầu đã được quyết định.");

        String decision = J.argString(args, 1);
        if (decision.equals("reject")) {
            request.addProperty("status", "rejected");
        } else {
            J.check(Set.of("grant", "accept", "approve").contains(decision), 400, "VALIDATION", "Quyết định không hợp lệ.");

            // Chỉ cho phép trong những phạm vi quản trị đã xin, và người duyệt phải có quyền xem.
            J.check(J.arg(args, 2).isJsonArray(), 400, "VALIDATION", "Phạm vi cấp phải là danh sách.");
            List<String> scopes = J.strings(args.get(2).getAsJsonArray());
            J.check(!scopes.isEmpty() && SUPPORT_SCOPES.containsAll(scopes),
                400, "UNSUPPORTED_SCOPE", "Phạm vi hỗ trợ không được triển khai.");
            for (String scope : scopes) {
                J.check(J.contains(J.a(request, "scopeReq"), scope) && s.has(u, "view", null),
                    403, "FORBIDDEN", "Phạm vi cấp vượt yêu cầu hoặc thẩm quyền.");
            }

            // Thời gian cho phép không dài hơn thời gian xin.
            double hours = J.arg(args, 3).getAsDouble();
            J.check(Double.isFinite(hours) && hours > 0 && hours <= hoursRequested(J.s(request, "durReq")),
                400, "VALIDATION", "Thời lượng cấp vượt yêu cầu.");
            long seconds = (long) (hours * 3600);

            // Ghi lại các phòng mà người duyệt đang được xem: quản trị chỉ thấy số liệu của các phòng này.
            List<String> departments = new ArrayList<>();
            for (JsonElement raw : s.list("depts")) {
                JsonObject department = raw.getAsJsonObject();
                if (s.tenant(u).equals(J.s(department, "tenantId")) && s.has(u, "view", J.s(department, "id")))
                    departments.add(J.s(department, "id"));
            }

            request.add("scopeDepts", J.GSON.toJsonTree(departments));
            request.addProperty("status", "granted");
            request.add("scopeGranted", J.GSON.toJsonTree(scopes));
            request.addProperty("expiresAt", s.businessNow().plusSeconds(seconds).withNano(0).toString());
            request.addProperty("expiresEpoch", s.epoch() + seconds);
        }
        request.addProperty("decidedBy", J.s(u, "id"));
        request.addProperty("decidedAt", s.now());
        J.a(request, "log").add(J.obj("at", s.now(), "by", J.s(u, "id"), "text", "Quyết định: " + decision));
        boolean granted = J.s(request, "status").equals("granted");
        tellRequester(u, request, granted
            ? "Đã cho phép xem dữ liệu đến " + vn.ubnd.doan.model.Views.dt(J.s(request, "expiresAt"))
            : "Đã từ chối cho xem dữ liệu");
        return new JsonPrimitive(true);
    }

    // Báo cho quản trị viên đã xin xem dữ liệu
    private void tellRequester(JsonObject u, JsonObject request, String text) {
        String ticketId = J.s(request, "ticket");
        s.tickets.note(ticketId, u, text + ".");
        s.thongBao.notifyUsers(u, List.of(J.s(request, "requestedBy")), "support", text + ": " + J.s(request, "reason"),
            ticketId.isBlank() ? "support" : "ticket", ticketId.isBlank() ? J.s(request, "id") : ticketId);
    }

    // Quản trị nền tảng đọc dữ liệu trong phạm vi lãnh đạo xã đã cho phép
    JsonElement supportAccess(JsonObject u, String id, String scope) {
        JsonObject request = s.find("support", id);
        J.check(s.has(u, "qtHoTro", null) && request != null && J.s(request, "requestedBy").equals(J.s(u, "id")),
            403, "FORBIDDEN", "Không có quyền truy cập hỗ trợ.");

        boolean granted = J.s(request, "status").equals("granted") && J.contains(J.a(request, "scopeGranted"), scope);
        boolean notExpired = !J.s(request, "expiresAt").isBlank()
            && J.date(J.s(request, "expiresAt"), false).isAfter(s.businessNow())
            && (!request.has("expiresEpoch") || J.n(request, "expiresEpoch") > s.epoch());
        J.check(SUPPORT_SCOPES.contains(scope) && granted && notExpired,
            403, "FORBIDDEN", "Quyền hỗ trợ chưa cấp, hết hạn, bị thu hồi hoặc không đúng phạm vi.");

        JsonObject grantor = s.user(J.s(request, "decidedBy"));
        J.check(s.active(grantor) && s.has(grantor, "dataAccess", null) && s.tenant(grantor).equals(J.s(request, "tenantId")),
            403, "FORBIDDEN", "Thẩm quyền cấp hỗ trợ không còn hiệu lực.");
        J.a(request, "log").add(J.obj("at", s.now(), "by", J.s(u, "id"), "scope", scope, "allowed", true,
            "text", "Đọc đúng phạm vi được cấp: " + scope));

        String target = J.s(request, "tenantId");
        if (scope.equals("Báo cáo điều hành (chỉ xem)")) {
            // Đếm việc theo trạng thái, chỉ trong các phòng người duyệt được xem.
            int total = 0, open = 0, review = 0, done = 0;
            for (JsonElement raw : s.list("tasks")) {
                JsonObject t = raw.getAsJsonObject();
                boolean inScope = target.equals(J.s(t, "tenantId")) && !J.s(t, "st").equals("draft")
                    && J.contains(J.a(request, "scopeDepts"), J.s(t, "dept")) && s.has(grantor, "view", J.s(t, "dept"));
                if (!inScope) continue;
                total++;
                if (J.s(t, "st").equals("done")) done++;
                else if (J.s(t, "st").equals("review")) review++;
                else open++;
            }
            return J.obj("scope", scope, "readOnly", true,
                "report", J.obj("assigned", total, "open", open, "review", review, "approved", done));
        }
        JsonObject org = J.o(J.o(s.state(), "orgSettings"), target);
        JsonObject configuration = scope.equals("Cấu hình hiển thị báo cáo")
            ? J.obj("clock", s.now(), "workFrom", J.s(org, "workFrom"), "workTo", J.s(org, "workTo"))
            : J.obj("delivery", "not_configured", "mode", "local-prototype");
        return J.obj("scope", scope, "readOnly", true, "configuration", configuration);
    }

    // Dừng cho xem trước hạn
    JsonElement revokeSupport(JsonObject u, String id) {
        J.check(s.has(u, "dataAccess", null), 403, "FORBIDDEN", "Bạn chưa có quyền thu hồi việc xem dữ liệu.");
        JsonObject sr = s.tenantObject(u, "support", id);
        J.check(J.s(sr, "status").equals("granted"), 409, "WORKFLOW_CONFLICT", "Chỉ thu hồi được yêu cầu hỗ trợ đang hiệu lực.");
        sr.addProperty("status", "revoked");
        J.a(sr, "log").add(J.obj("at", s.now(), "by", J.s(u, "id"), "text", "Thu hồi quyền hỗ trợ"));
        tellRequester(u, sr, "Đã thu hồi quyền xem dữ liệu");
        return new JsonPrimitive(true);
    }
}
