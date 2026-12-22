package vn.ubnd.doan.controller;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import vn.ubnd.doan.model.Dashboard;
import vn.ubnd.doan.model.Nav;
import vn.ubnd.doan.model.TaskBoard;
import vn.ubnd.doan.model.Views;
import vn.ubnd.doan.service.ApiError;
import vn.ubnd.doan.service.J;
import vn.ubnd.doan.service.WorkspaceService;

// Dữ liệu dùng chung của các trang sau đăng nhập
final class WorkspacePage {
    static final Map<String, String> STATUSES = ordered("draft", "Bản nháp", "todo", "Chưa thực hiện",
        "doing", "Đang thực hiện", "review", "Chờ duyệt", "done", "Hoàn thành");
    static final Map<String, String> PRIORITIES = ordered(
        "urgent", "Khẩn", "high", "Cao", "med", "Trung bình", "low", "Thấp");
    static final Map<String, String> SCOPES = ordered("all", "Tất cả", "mine", "Việc của tôi",
        "assigned", "Tôi giao", "review", "Chờ tôi duyệt", "late", "Quá hạn");
    static final Map<String, String> EVENT_STATUSES = ordered(
        "scheduled", "Đã lên lịch", "changed", "Đã điều chỉnh", "cancelled", "Đã hủy");

    record Context(
        WorkspaceService service,
        JsonObject session,
        JsonObject workspace,
        JsonObject account,
        String uid,
        LocalDateTime time,
        Map<String, String> people,
        List<JsonObject> tasks,
        boolean admin,
        Set<String> quyen
    ) {}

    @FunctionalInterface
    interface Renderer {
        void render(Context ctx) throws IOException, ServletException;
    }

    private WorkspacePage() {}

    static void handle(HttpServletRequest request, HttpServletResponse response, Renderer renderer)
            throws IOException, ServletException {
        try {
            renderer.render(load(request));
        } catch (ApiError failure) {
            Web.error(request, response, failure);
        }
    }

    private static Context load(HttpServletRequest request) {
        WorkspaceService service = Web.service(request);
        JsonObject session = Web.session(request);
        JsonObject state = service.workspaceResult(session);
        JsonObject workspace = J.o(state, "workspace");
        JsonObject account = J.o(J.o(service.sessionResult(session), "result"), "user");
        String uid = J.s(account, "id");
        Map<String, String> people = names(J.a(workspace, "users"));
        LocalDateTime time = service.currentBusinessTime().truncatedTo(ChronoUnit.MINUTES);
        Map<String, Object> colors = new LinkedHashMap<>();
        for (JsonObject user : Views.rows(J.a(workspace, "users"))) {
            colors.put(J.s(user, "id"), J.n(user, "color") % 8);
        }
        List<JsonObject> tasks = Views.rows(J.a(workspace, "tasks"));
        boolean admin = J.s(account, "role").equals("admin");
        Set<String> quyen = service.permissions(session);
        String navCurrent = Nav.current(request.getServletPath(), Web.text(request, "pham-vi"), Web.text(request, "huong"));

        request.setAttribute("workspace", Views.of(workspace));
        request.setAttribute("account", Views.of(account));
        request.setAttribute("people", people);
        request.setAttribute("colors", colors);
        request.setAttribute("departments", names(J.a(workspace, "depts")));
        request.setAttribute("statuses", STATUSES);
        request.setAttribute("priorities", PRIORITIES);
        request.setAttribute("eventStatuses", EVENT_STATUSES);
        request.setAttribute("csrf", J.s(session, "csrf"));
        request.setAttribute("version", J.n(state, "version"));
        request.setAttribute("commandId", J.token());
        request.setAttribute("today", time.toLocalDate().toString());
        request.setAttribute("now", time.toString());
        request.setAttribute("soon", time.plusHours(1).toString());
        request.setAttribute("tomorrow", time.plusDays(1).toString());
        request.setAttribute("quyen", quyen);
        request.setAttribute("canImport", quyen.contains("docImport"));
        request.setAttribute("canAssign", quyen.contains("assign"));
        request.setAttribute("canExport", quyen.contains("export"));
        request.setAttribute("assistantOn", J.b(J.o(J.o(workspace, "org"), "ai"), "assistant"));
        String back = request.getServletPath();
        if (back.isEmpty()) back = "/";
        if (request.getQueryString() != null) back += "?" + request.getQueryString();
        request.setAttribute("notificationBack", back);
        var notifications = notifications(workspace);
        request.setAttribute("recentNotes", notifications.stream().limit(5).map(n -> note(n, admin)).toList());
        long unread = notifications.stream().filter(item -> !J.b(item, "read")).count();
        request.setAttribute("unread", unread);
        request.setAttribute("navCounts", TaskBoard.scopeCounts(tasks, uid, time));
        request.setAttribute("isAdmin", admin);
        request.setAttribute("navCurrent", navCurrent);
        long docsOut = Views.rows(J.a(workspace, "docs")).stream()
            .filter(doc -> J.s(doc, "dir").equals("out") && J.s(doc, "status").equals("Chờ trình duyệt")
                && J.b(service.documentActions(session, doc), "mayReview")).count();
        request.setAttribute("menu", Nav.build(workspace, account, navCurrent,
            quyen, docsOut, Dashboard.canXuLy(workspace, uid, quyen.contains("assign"), time), unread, time));
        request.setAttribute("tenant", Views.tenant(workspace, account));
        request.setAttribute("canRegrant", quyen.contains("regrant"));
        return new Context(service, session, workspace, account, uid, time, people, tasks, admin, quyen);
    }

    static List<JsonObject> notifications(JsonObject workspace) {
        return Views.rows(J.a(workspace, "notifs")).stream()
            .sorted(Comparator.comparing((JsonObject note) -> J.s(note, "at")).reversed()).toList();
    }

    // Thông báo kèm trang mở ra khi bấm vào
    static Map<String, Object> note(JsonObject note, boolean admin) {
        Map<String, Object> row = Views.map(note);
        String id = Web.urlPart(J.s(J.o(note, "target"), "id"));
        row.put("link", switch (J.s(J.o(note, "target"), "kind")) {
            case "task" -> "/cong-viec/chi-tiet?id=" + id;
            case "event" -> "/lich/chi-tiet?id=" + id;
            case "doc", "document" -> "/van-ban/chi-tiet?id=" + id;
            case "ticket" -> "/ho-tro/chi-tiet?id=" + id;
            case "support" -> admin ? "/quan-tri/ho-tro" : "/ho-tro";
            case "access" -> admin ? "/ho-so?muc=quyen" : "/uy-quyen";
            case "email" -> "/ho-so?muc=bao-mat";
            case "mine" -> "/cong-viec?pham-vi=mine";
            default -> "";
        });
        return row;
    }

    static void page(HttpServletRequest request, HttpServletResponse response, String template, String title,
            String section) throws IOException, ServletException {
        request.setAttribute("pageTitle", title);
        request.setAttribute("section", section);
        Web.view(request, response, template);
    }

    static JsonObject find(JsonObject workspace, String collection, String id) {
        for (JsonObject row : Views.rows(J.a(workspace, collection))) {
            if (J.s(row, "id").equals(id)) return row;
        }
        J.check(false, 404, "NOT_FOUND", "Không tìm thấy hồ sơ trong phạm vi của bạn.");
        throw new AssertionError();
    }

    static boolean unseen(JsonObject doc, String uid) {
        return J.s(doc, "dir").equals("in") && !J.contains(J.a(doc, "seenBy"), uid);
    }

    // Phiên đăng nhập của người xem, giờ bắt đầu đổi sang giờ Việt Nam
    static List<Map<String, Object>> sessions(JsonObject workspace) {
        return Views.rows(J.a(workspace, "sessions")).stream().map(row -> {
            Map<String, Object> session = Views.map(row);
            try {
                session.put("last", Instant.parse(J.s(row, "last"))
                    .atZone(ZoneId.of("Asia/Ho_Chi_Minh")).toLocalDateTime().toString());
            } catch (RuntimeException ignored) {
                // giữ nguyên chuỗi gốc nếu không đọc được
            }
            return session;
        }).sorted(Comparator.comparing((Map<String, Object> row) -> String.valueOf(row.get("last"))).reversed()).toList();
    }

    private static Map<String, String> names(JsonArray list) {
        Map<String, String> result = new LinkedHashMap<>();
        for (JsonObject row : Views.rows(list)) result.put(J.s(row, "id"), J.s(row, "name"));
        return result;
    }

    private static Map<String, String> ordered(String... pairs) {
        Map<String, String> result = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) result.put(pairs[i], pairs[i + 1]);
        return result;
    }
}
