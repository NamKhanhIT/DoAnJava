package vn.ubnd.doan.controller;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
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
            String id = J.s(J.o(responseData, "result"), "id");
            String back = form.text("back");
            boolean calendarBack = action.equals("respond") && back.matches("/lich\\?[A-Za-z0-9=&%._-]{0,300}");
            Web.redirect(request, response, calendarBack ? back : destination(action, form.text("id"), id));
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
            case "respond" -> List.of(id, form.text("response"));
            case "cancelEvent" -> List.of(id, form.text("reason"));
            case "saveOutgoing" -> List.of(form.outgoing());
            case "transitionOutgoing" -> List.of(id, form.text("transition"), form.text("reason"));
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
            default -> "/cong-viec/chi-tiet?id=" + Web.urlPart(id);
        };
    }

    private record Form(HttpServletRequest request) {
        String text(String field) {
            String value = Web.text(request, field);
            J.check(value.length() <= 10_000, 400, "VALIDATION", "Nội dung quá dài.");
            return value;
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
                "scope", "shared", "docs", doc.isBlank() ? List.of() : List.of(doc));
        }

        JsonObject outgoing() {
            return J.obj("id", text("id"), "title", text("title"), "type", "Công văn", "date", text("date"),
                "to", text("to"), "summary", text("summary"), "body", text("body"),
                "dept", text("dept"), "approver", text("approver"));
        }
    }
}
