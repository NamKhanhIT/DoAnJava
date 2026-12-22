package vn.ubnd.doan.controller;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Set;
import vn.ubnd.doan.model.Views;
import vn.ubnd.doan.service.ApiError;
import vn.ubnd.doan.service.J;

@WebServlet("/thao-tac")
@MultipartConfig(maxFileSize = 5 * 1024 * 1024, maxRequestSize = 25 * 1024 * 1024)
public final class WorkflowServlet extends HttpServlet {
    // Thao tác được gửi kèm tệp và nơi giữ tệp
    private static final Map<String, String> KEM_TEP = Map.of("createTask", "task", "createEvent", "event",
        "updateEvent", "event", "registerIncoming", "document");

    private record Tep(String ten, byte[] noiDung) {}

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException, ServletException {
        try {
            Form form = new Form(request);
            String action = form.text("action");
            if (action.equals("assignConclusion")) {
                assignConclusion(request, response, form);
                return;
            }
            List<?> args = arguments(form, action);
            List<Tep> tep = KEM_TEP.containsKey(action) ? docTep(request) : List.of();
            // Tạo mới và lưu dự thảo của mình thì người khác vừa sửa việc khác không ảnh hưởng, nên thử lại với phiên bản mới
            boolean thuLai = action.equals("saveOutgoing") || KEM_TEP.containsKey(action) && !action.equals("updateEvent");
            JsonObject responseData = luu(request, action, args, form.text("commandId"), thuLai ? "" : form.version());
            Web.success(request, action);
            JsonObject result = J.o(responseData, "result");
            String id = J.s(result, "id");
            // Nút "Lưu và trình duyệt" ở trang soạn văn bản đi
            if (action.equals("saveOutgoing") && form.text("trinh").equals("1")) {
                luu(request, "transitionOutgoing", List.of(id, "submit", ""), form.text("commandId") + "-trinh", "");
                Web.message(request, "Đã lưu và trình duyệt.");
            }
            for (Tep t : tep) {
                Web.service(request).attachFile(Web.session(request), J.obj("contextType", KEM_TEP.get(action), "contextId", id,
                    "name", t.ten(), "contentBase64", Base64.getEncoder().encodeToString(t.noiDung())));
            }
            // Lời mời (cán bộ hoặc lãnh đạo xã): hiện liên kết kích hoạt một lần để người mời tự gửi.
            if (Set.of("inviteUser", "inviteLeader", "inviteAdmin", "reinviteUser").contains(action)) {
                request.setAttribute("invited", Views.of(result));
                String role = J.s(result, "role");
                boolean byAdmin = J.s(J.o(J.o(Web.service(request).sessionResult(Web.session(request)), "result"), "user"),
                    "role").equals("admin");
                boolean leaderRole = action.equals("inviteLeader") || Set.of("ct", "pct").contains(role);
                String communeBack = !form.text("commune").isBlank() ? form.text("commune") : J.s(result, "commune");
                request.setAttribute("inviteBack", byAdmin && leaderRole && !communeBack.isBlank()
                    ? "/quan-tri/xa?id=" + Web.urlPart(communeBack) : byAdmin ? "/quan-tri/tai-khoan" : "/can-bo");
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
            Web.redirect(request, response, (safeBack || back.equals("/")) ? back
                : destination(action, form.text("kind"), form.text("id"), id));
        } catch (ApiError failure) {
            Web.error(request, response, failure);
        } catch (IllegalStateException oversized) {
            Web.error(request, response, 413, "Mỗi tệp tối đa 5 MB, tất cả tối đa 25 MB.");
        } catch (Exception failure) {
            getServletContext().log("Lỗi lưu thao tác nghiệp vụ.", failure);
            Web.error(request, response, 500, "Chưa lưu được thay đổi.");
        }
    }

    // phienBan trống: lấy phiên bản mới nhất và thử lại khi trùng lúc với người khác
    private static JsonObject luu(HttpServletRequest request, String action, List<?> args, String commandId,
        String phienBan) throws Exception {
        for (int lan = 1; ; lan++) {
            String version = phienBan.isEmpty() ? J.s(Web.service(request).workspaceResult(Web.session(request)), "version")
                : phienBan;
            try {
                return Web.service(request).command(Web.session(request), J.obj(
                    "action", action, "args", args, "expectedVersion", version, "commandId", commandId));
            } catch (ApiError failure) {
                if (!phienBan.isEmpty() || lan == 3 || !failure.code().equals("VERSION_CONFLICT")) throw failure;
            }
        }
    }

    // Đọc và kiểm tra mọi tệp trước khi lưu, để tệp sai không để lại việc hay lịch dở dang
    private static List<Tep> docTep(HttpServletRequest request) throws IOException, ServletException {
        List<Tep> tep = new ArrayList<>();
        if (!String.valueOf(request.getContentType()).startsWith("multipart/")) return tep;
        for (Part part : request.getParts()) {
            if (!part.getName().equals("files") || part.getSize() == 0) continue;
            try (var input = part.getInputStream()) {
                Tep t = new Tep(String.valueOf(part.getSubmittedFileName()), input.readAllBytes());
                Web.service(request).checkFile(t.noiDung(), t.ten());
                tep.add(t);
            }
        }
        J.check(tep.size() <= 10, 400, "VALIDATION", "Mỗi lần gửi kèm tối đa 10 tệp.");
        return tep;
    }

    // Lưu nháp trước rồi mới giao
    private static void assignConclusion(HttpServletRequest request, HttpServletResponse response, Form form) throws Exception {
        String kind = form.text("kind"), id = form.text("id"), commandId = form.text("commandId");
        JsonObject saved = Web.service(request).command(Web.session(request), J.obj("action", "saveConclusion",
            "args", List.of(kind, id, form.conclusion()), "expectedVersion", form.version(), "commandId", commandId + "-luu"));
        try {
            JsonObject done = Web.service(request).command(Web.session(request), J.obj("action", "assignConclusion",
                "args", List.of(kind, id), "expectedVersion", J.n(saved, "version"), "commandId", commandId));
            Web.message(request, "Đã giao " + J.n(J.o(done, "result"), "count") + " công việc.");
        } catch (ApiError failure) {
            request.getSession().setAttribute(ConclusionPage.ERROR, failure.getMessage());
        }
        Web.redirect(request, response, destination("assignConclusion", kind, id, id));
    }

    private static List<?> arguments(Form form, String action) {
        String id = form.text("id");
        return switch (action) {
            case "registerIncoming" -> List.of(J.obj("variant", form.text("variant"), "no", form.text("no"),
                "issuer", form.text("issuer"), "issued", form.text("issued"), "title", form.text("title"),
                "due", form.text("due"), "summary", form.text("summary")));
            case "saveConclusion" -> List.of(form.text("kind"), id, form.conclusion());
            case "routeDocument" -> List.of(id, J.obj("lead", form.text("lead"), "collab", form.values("collab"),
                "inform", form.values("inform"), "note", form.text("note")));
            case "closeDocument" -> List.of(id, J.obj("result", form.text("result")));
            case "rejectTask" -> List.of(id, form.text("reason"));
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
            case "markAllRead", "logoutOthers" -> List.of();
            case "urgeTask" -> List.of(id, form.text("note"));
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
            case "saveDept" -> List.of(J.obj("id", id, "name", form.text("name"), "code", form.text("code"),
                "head", form.text("head"), "members", form.values("members")));
            case "inviteAdmin" -> List.of(J.obj("name", form.text("name"), "email", form.text("email"), "title",
                form.text("title")));
            case "replyTicket" -> List.of(id, J.obj("text", form.text("text"), "status", form.text("status")));
            case "assignTicket" -> List.of(id, form.text("handler"));
            case "rateTicket" -> List.of(id, Integer.parseInt(form.number("stars").split("\\.")[0]), form.text("comment"));
            case "setOrgSwitch" -> List.of(form.text("key"), form.text("value").equals("true"));
            case "reinviteUser", "cancelInvitation", "reactivate", "revokeSession", "revokeSupport",
                "lockUser", "unlockUser", "logoutUser", "closeDept", "openDept" -> List.of(id);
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
            case "saveOrgSettings" -> List.of(J.obj("workFrom", form.time("workFrom"), "workTo", form.time("workTo")));
            case "adminRequest" -> List.of(J.obj("commune", form.text("commune"), "reason", form.text("reason"),
                "scopeReq", form.values("scope"), "durReq", form.number("hours") + " giờ",
                "ticket", form.text("ticket")));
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

    private static String destination(String action, String kind, String oldId, String newId) {
        String id = newId.isBlank() ? oldId : newId;
        return switch (action) {
            case "saveConclusion", "assignConclusion" ->
                (kind.equals("doc") ? "/van-ban" : "/lich") + "/chi-tiet?id=" + Web.urlPart(id) + "#ket-luan";
            case "registerIncoming", "markDocSeen", "saveOutgoing", "transitionOutgoing", "routeDocument", "closeDocument" ->
                "/van-ban/chi-tiet?id=" + Web.urlPart(id);
            case "createEvent", "updateEvent", "eventRead", "respond", "cancelEvent" ->
                "/lich/chi-tiet?id=" + Web.urlPart(id);
            case "markRead", "markAllRead" -> "/thong-bao";
            case "createGrant", "revokeGrant", "revokeSession", "logoutOthers" -> "/uy-quyen";
            case "cancelInvitation", "reactivate" -> "/can-bo";
            case "saveDept", "closeDept", "openDept" -> "/phong-ban";
            case "confirmHandover" -> "/ban-giao";
            case "communeDecide", "revokeSupport" -> "/ho-tro";
            case "saveOrgSettings", "setOrgSwitch" -> "/cai-dat";
            case "setPref" -> "/ho-so?muc=thong-bao";
            case "replyTicket", "assignTicket", "rateTicket" -> "/ho-tro/chi-tiet?id=" + Web.urlPart(id);
            case "lockUser", "unlockUser", "logoutUser" -> "/quan-tri/tai-khoan";
            case "saveProfile" -> "/ho-so";
            case "adminRequest" -> "/quan-tri/ho-tro";
            case "createCommune", "updateCommune" -> "/quan-tri/xa";
            default -> "/cong-viec/chi-tiet?id=" + Web.urlPart(id);
        };
    }

    private record Form(HttpServletRequest request) {
        String text(String field) {
            String value = Web.text(request, field);
            J.check(value.length() <= (field.equals("body") ? 20_000 : 10_000), 400, "VALIDATION", "Nội dung quá dài.");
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
                "pr", text("priority"), "cl", checklist, "doc", text("doc"), "event", text("event"), "draft", text("save")
                    .equals("draft"));
        }

        boolean sent(String field) { return request.getParameter(field) != null; }

        // Chỉ sửa những ô có trên form
        JsonObject taskPatch() {
            JsonObject patch = new JsonObject();
            for (String field : List.of("title", "desc", "dept", "owner", "due")) {
                if (sent(field)) patch.addProperty(field, text(field));
            }
            if (sent("priority")) patch.addProperty("pr", text("priority"));
            if (sent("collab")) patch.add("collab", J.GSON.toJsonTree(values("collab")));
            return patch;
        }

        // Đọc các dòng của bảng nháp trên form
        JsonObject conclusion() {
            JsonObject form = J.obj("split", text("split").equals("1"), "addRow", text("addRow").equals("1"));
            for (String field : List.of("text", "noticeNo", "noticeDate")) if (sent(field)) form.addProperty(field, text(field));
            if (text("rowCount").isBlank()) return form;
            J.check(text("rowCount").matches("[0-9]{1,2}"), 400, "VALIDATION", "Số dòng nháp không hợp lệ.");
            JsonArray rows = new JsonArray();
            for (int i = 0; i < Integer.parseInt(text("rowCount")); i++) {
                rows.add(J.obj("on", !text("on_" + i).isBlank(), "title", text("title_" + i), "dept", text("dept_" + i),
                    "owner", text("owner_" + i), "collab", values("collab_" + i), "due", text("due_" + i), "product", text("product_" + i)));
            }
            form.add("items", rows);
            return form;
        }

        JsonObject reminder() {
            if (!text("enabled").equals("true")) return J.obj("enabled", false);
            String raw = text("interval");
            J.check(raw.matches("\\d{1,5}"), 400, "VALIDATION", "Nhập chu kỳ nhắc bằng số phút.");
            return J.obj("enabled", true, "startAt", text("start"), "intervalMinutes", Integer.parseInt(raw));
        }

        JsonObject event() {
            JsonObject event = J.obj("title", text("title"), "desc", text("description"), "place", text("place"),
                "host", text("host"), "att", values("att"), "start", text("start"), "end", text("end"),
                "scope", text("scope").equals("personal") ? "personal" : "shared");
            // Ô doc nhận nhiều văn bản. Form không có ô này thì giữ nguyên; muốn bỏ hết thì gửi doc trống.
            if (sent("doc")) event.add("docs", J.GSON.toJsonTree(values("doc")));
            return event;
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
                "dept", text("dept"), "approver", text("approver"), "urgency", text("urgency"),
                "kinhGui", text("kinhGui"), "thamQuyen", text("thamQuyen"));
        }
    }
}
