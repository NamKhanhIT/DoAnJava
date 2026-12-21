package vn.ubnd.doan.controller;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import vn.ubnd.doan.model.Views;
import vn.ubnd.doan.service.ApiError;
import vn.ubnd.doan.service.J;

@WebServlet("/thao-tac")
public final class WorkflowServlet extends HttpServlet {
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException, ServletException {
        try {
            Form form = new Form(request);
            String action = form.text("action");
            List<?> args = arguments(form, action);
            JsonObject responseData = Web.service(request).command(Web.session(request), J.obj(
                "action", action, "args", args, "expectedVersion", form.version(), "commandId", form.text("commandId")));
            Web.success(request, action);
            JsonObject result = J.o(responseData, "result");
            String id = J.s(result, "id");
            // Lời mời (cán bộ hoặc lãnh đạo xã): hiện liên kết kích hoạt một lần để người mời tự gửi.
            if (Set.of("inviteUser", "inviteLeader", "reinviteUser").contains(action)) {
                request.setAttribute("invited", Views.of(result));
                String role = J.s(result, "role");
                boolean byAdmin = J.s(J.o(J.o(Web.service(request).sessionResult(Web.session(request)), "result"), "user"), "role").equals("admin");
                boolean leaderRole = action.equals("inviteLeader") || Set.of("ct", "pct").contains(role);
                String communeBack = !form.text("commune").isBlank() ? form.text("commune") : J.s(result, "commune");
                request.setAttribute("inviteBack", byAdmin && leaderRole && !communeBack.isBlank()
                    ? "/quan-tri/xa?id=" + Web.urlPart(communeBack) : "/can-bo");
                String expRaw = J.s(J.o(result, "activation"), "expiresAt");
                if (!expRaw.isBlank()) {
                    try {
                        java.time.LocalDateTime vn = java.time.LocalDateTime.ofInstant(
                            java.time.Instant.parse(expRaw), java.time.ZoneId.of("Asia/Ho_Chi_Minh"));
                        request.setAttribute("inviteExpiresVn", Views.dt(vn.toString()));
                    } catch (RuntimeException ignored) { }
                }
                Web.view(request, response, "invite-result");
                return;
            }
            // Chỉ nhận đường dẫn nội bộ dạng /trang?tham-so để quay lại đúng màn đang xem.
            String back = form.text("back");
            boolean safeBack = back.matches("/[a-z0-9][a-z0-9/-]{0,60}(\\?[A-Za-z0-9=&%._-]{0,1200})?");
            Web.redirect(request, response, (safeBack || back.equals("/")) ? back : destination(action, form.text("id"), id));
        } catch (ApiError failure) {
            Web.error(request, response, failure);
        } catch (Exception failure) {
            getServletContext().log("Lỗi lưu thao tác nghiệp vụ.", failure);
            Web.error(request, response, 500, "Chưa lưu được thay đổi.");
        }
    }

    private static List<?> arguments(Form form, String action) {
        String id = form.text("id");
        return switch (action) {
            case "registerIncoming" -> List.of(J.obj("variant", form.text("variant"), "no", form.text("no"),
                "issuer", form.text("issuer"), "issued", form.text("issued"), "title", form.text("title"),
                "due", form.text("due")));
            case "createTask" -> List.of(form.task());
            case "updateTask" -> List.of(id, form.taskPatch(), form.text("reason"));
            case "moveTask" -> List.of(id, form.text("target"));
            case "toggleCheck", "togglePart" -> List.of(id, form.text("item"));
            case "submitResult" -> List.of(id, J.obj("note", form.text("note"),
                "files", form.values("fileId").stream().map(fileId -> J.obj("id", fileId)).toList()));
            case "returnTask" -> List.of(id, J.obj("reason", form.text("reason"), "items", form.values("items")));
            case "approve" -> List.of(id, J.obj("comment", form.text("comment")));
            case "addComment" -> List.of(id, form.text("comment"));
            case "setTaskReminder" -> List.of(id, form.reminder());
            case "markRead", "markDocSeen", "eventRead" -> List.of(id);
            case "markAllRead" -> List.of();
            case "createEvent" -> List.of(form.event());
            case "updateEvent" -> List.of(id, form.event(), form.text("reason"));
            case "respond" -> List.of(id, form.text("response"), form.text("reason"));
            case "cancelEvent" -> List.of(id, form.text("reason"));
            case "saveOutgoing" -> List.of(form.outgoing());
            case "transitionOutgoing" -> List.of(id, form.text("transition"), form.text("reason"));
            case "createGrant" -> List.of(form.grant());
            case "revokeGrant" -> List.of(id, form.text("reason"));
            case "inviteUser" -> List.of(J.obj("name", form.text("name"), "title", form.text("title"), "dept", form.text("dept"),
                "email", form.text("email"), "phone", form.text("phone"), "skills", form.list("skills")));
            case "reinviteUser", "cancelInvitation", "reactivate", "revokeSession", "revokeSupport" -> List.of(id);
            case "confirmHandover" -> List.of(form.handover());
            case "communeDecide" -> {
                String decision = form.text("decision");
                if (decision.equals("reject")) yield List.of(id, "reject");
                J.check(decision.equals("grant"), 400, "VALIDATION", "Quyết định hỗ trợ không hợp lệ.");
                yield List.of(id, "grant", form.values("scope"), Double.parseDouble(form.number("hours")));
            }
            case "saveProfile" -> List.of(form.text("uid"), J.obj("name", form.text("name"), "phone", form.text("phone"),
                "skills", form.list("skills")));
            case "setPref" -> List.of(form.text("group"), form.text("key"), form.prefValue());
            case "saveOrgSettings" -> List.of(J.obj("workFrom", form.time("workFrom"), "workTo", form.time("workTo"),
                "remindBefore", form.text("remindBefore"), "escalateLate", form.text("escalateLate").equals("true")));
            case "adminRequest" -> List.of(J.obj("commune", form.text("commune"), "reason", form.text("reason"),
                "scopeReq", form.values("scope"), "durReq", form.number("hours") + " giờ"));
            case "createCommune" -> List.of(J.obj("name", form.text("name"), "province", form.text("province")));
            case "inviteLeader" -> List.of(J.obj("commune", form.text("commune"), "name", form.text("name"),
                "email", form.text("email"), "role", form.text("role")));
            case "updateCommune" -> List.of(id, J.obj("status", form.text("status")));
            default -> {
                J.check(false, 400, "UNKNOWN_COMMAND", "Thao tác không được hỗ trợ.");
                yield List.of();
            }
        };
    }

    private static String destination(String action, String oldId, String newId) {
        String id = newId.isBlank() ? oldId : newId;
        return switch (action) {
            case "registerIncoming", "markDocSeen", "saveOutgoing", "transitionOutgoing" ->
                "/van-ban/chi-tiet?id=" + Web.urlPart(id);
            case "createEvent", "updateEvent", "eventRead", "respond", "cancelEvent" ->
                "/lich/chi-tiet?id=" + Web.urlPart(id);
            case "markRead", "markAllRead" -> "/thong-bao";
            case "createGrant", "revokeGrant", "revokeSession" -> "/uy-quyen";
            case "cancelInvitation", "reactivate" -> "/can-bo";
            case "confirmHandover" -> "/ban-giao";
            case "communeDecide", "revokeSupport", "setPref", "saveOrgSettings" -> "/cai-dat";
            case "saveProfile" -> "/ho-so";
            case "adminRequest" -> "/quan-tri/ho-tro";
            case "createCommune", "updateCommune" -> "/quan-tri";
            default -> "/cong-viec/chi-tiet?id=" + Web.urlPart(id);
        };
    }

    private record Form(HttpServletRequest request) {
        String text(String field) {
            String value = Web.text(request, field);
            J.check(value.length() <= 10_000, 400, "VALIDATION", "Nội dung quá dài.");
            return value;
        }

        String time(String field) {
            String hour = text(field + "Hour");
            String minute = text(field + "Minute");
            if (hour.isEmpty() && minute.isEmpty()) return text(field);
            J.check(hour.matches("[01][0-9]|2[0-3]") && minute.matches("[0-5][0-9]"),
                400, "VALIDATION", "Giờ hoặc phút không hợp lệ.");
            return hour + ":" + minute;
        }

        String version() {
            String value = text("version");
            J.check(value.matches("[0-9]{1,18}"), 400, "VALIDATION", "Thiếu phiên bản dữ liệu.");
            return value;
        }

        List<String> values(String field) {
            String[] values = request.getParameterValues(field);
            if (values == null) return List.of();
            J.check(values.length <= 50, 400, "VALIDATION", "Danh sách vượt số mục cho phép.");
            return Arrays.stream(values).map(String::trim).filter(value -> !value.isBlank()).distinct().toList();
        }

        JsonObject task() {
            List<String> checklist = text("checklist").lines().map(String::trim)
                .filter(value -> !value.isBlank()).distinct().toList();
            return J.obj("title", text("title"), "desc", text("description"), "dept", text("dept"),
                "owner", text("owner"), "collab", values("collab"), "due", text("due"),
                "pr", text("priority"), "cl", checklist, "doc", text("doc"), "draft", text("save").equals("draft"));
        }

        JsonObject taskPatch() {
            JsonObject patch = J.obj("due", text("due"));
            if (request.getParameter("owner") != null) patch.addProperty("owner", text("owner"));
            return patch;
        }

        JsonObject reminder() {
            if (!text("enabled").equals("true")) return J.obj("enabled", false);
            String raw = text("interval");
            J.check(raw.matches("\\d{1,5}"), 400, "VALIDATION", "Nhập chu kỳ nhắc bằng số phút.");
            return J.obj("enabled", true, "startAt", text("start"), "intervalMinutes", Integer.parseInt(raw));
        }

        JsonObject event() {
            String doc = text("doc");
            return J.obj("title", text("title"), "desc", text("description"), "place", text("place"),
                "host", text("host"), "att", values("att"), "start", text("start"), "end", text("end"),
                "scope", text("scope").equals("personal") ? "personal" : "shared", "docs", doc.isBlank() ? List.of() : List.of(doc));
        }

        String number(String field) {
            String value = text(field);
            J.check(value.matches("[0-9]{1,3}(\\.[0-9]{1,2})?"), 400, "VALIDATION", "Nhập số hợp lệ.");
            return value;
        }

        List<String> list(String field) {
            return Arrays.stream(text(field).split("[,;\\n]")).map(String::trim).filter(value -> !value.isBlank())
                .distinct().limit(30).toList();
        }

        JsonObject grant() {
            return J.obj("to", text("to"), "title", text("title"), "perms", values("perms"), "dept", text("dept"),
                "start", text("start"), "end", text("end"), "regrant", text("regrant").equals("true"), "reason", text("reason"));
        }

        JsonObject handover() {
            JsonObject choices = new JsonObject();
            for (String taskId : values("task")) choices.addProperty(taskId, text("to-" + taskId));
            return J.obj("uid", text("uid"), "choices", choices, "approver", text("approver"), "reason", text("reason"));
        }

        JsonElement prefValue() {
            String raw = text("value");
            return switch (text("kind")) {
                case "text" -> new JsonPrimitive(time("value"));
                case "bool" -> new JsonPrimitive(raw.equals("true"));
                case "int" -> new JsonPrimitive(Integer.parseInt(number("value").split("\\.")[0]));
                case "channel" -> J.obj(text("channel"), raw.equals("true"));
                default -> new JsonPrimitive(raw);
            };
        }

        JsonObject outgoing() {
            return J.obj("id", text("id"), "title", text("title"), "type", text("type"), "date", text("date"),
                "to", text("to"), "summary", text("summary"), "body", text("body"),
                "dept", text("dept"), "approver", text("approver"));
        }
    }
}
