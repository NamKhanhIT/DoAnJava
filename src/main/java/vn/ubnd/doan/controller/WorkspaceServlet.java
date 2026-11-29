package vn.ubnd.doan.controller;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import vn.ubnd.doan.model.Access;
import vn.ubnd.doan.model.Agenda;
import vn.ubnd.doan.model.Assistant;
import vn.ubnd.doan.model.People;
import vn.ubnd.doan.model.Dashboard;
import vn.ubnd.doan.model.IncomingSample;
import vn.ubnd.doan.model.Reports;
import vn.ubnd.doan.model.Nav;
import vn.ubnd.doan.model.TaskBoard;
import vn.ubnd.doan.model.Views;
import vn.ubnd.doan.service.ApiError;
import vn.ubnd.doan.service.J;
import vn.ubnd.doan.service.WorkspaceService;

@WebServlet({"", "/cong-viec", "/cong-viec/giao", "/cong-viec/chi-tiet", "/van-ban",
    "/van-ban/tiep-nhan", "/van-ban/chi-tiet", "/van-ban/soan", "/lich",
    "/lich/chi-tiet", "/thong-bao", "/bao-cao", "/bao-cao/xuat", "/tim-kiem", "/cho-duyet", "/can-bo", "/ban-giao",
    "/uy-quyen", "/ho-so", "/cai-dat", "/huong-dan", "/tro-ly", "/quan-tri", "/quan-tri/ho-tro", "/quan-tri/nhat-ky"})
public final class WorkspaceServlet extends HttpServlet {
    private static final Map<String, String> STATUSES = ordered("draft", "Bản nháp", "todo", "Chưa thực hiện",
        "doing", "Đang thực hiện", "review", "Chờ duyệt", "done", "Hoàn thành");
    private static final Map<String, String> PRIORITIES = ordered(
        "urgent", "Khẩn", "high", "Cao", "med", "Trung bình", "low", "Thấp");
    private static final Map<String, String> SCOPES = ordered("all", "Tất cả", "mine", "Việc của tôi",
        "assigned", "Tôi giao", "review", "Chờ tôi duyệt", "late", "Quá hạn");
    private static final Map<String, String> EVENT_STATUSES = ordered(
        "scheduled", "Đã lên lịch", "changed", "Đã điều chỉnh", "cancelled", "Đã hủy");
    private static final Map<String, String> RESPONSES = ordered(
        "accepted", "Tham dự", "tentative", "Chưa chắc", "declined", "Từ chối");

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        WorkspaceService service = Web.service(request);
        JsonObject session = Web.session(request);
        try {
            JsonObject state = service.workspaceResult(session);
            JsonObject workspace = J.o(state, "workspace");
            JsonObject account = J.o(J.o(service.sessionResult(session), "result"), "user");
            String uid = J.s(account, "id");
            Map<String, String> people = names(J.a(workspace, "users"));
            LocalDateTime time = service.currentBusinessTime().truncatedTo(ChronoUnit.MINUTES);
            Map<String, Object> colors = new LinkedHashMap<>();
            for (JsonObject user : Views.rows(J.a(workspace, "users"))) colors.put(J.s(user, "id"), J.n(user, "color") % 8);
            List<JsonObject> tasks = Views.rows(J.a(workspace, "tasks"));
            request.setAttribute("workspace", Views.of(workspace));
            request.setAttribute("account", Views.of(account));
            request.setAttribute("people", people);
            request.setAttribute("colors", colors);
            request.setAttribute("departments", names(J.a(workspace, "depts")));
            request.setAttribute("statuses", STATUSES);
            request.setAttribute("priorities", PRIORITIES);
            request.setAttribute("eventStatuses", EVENT_STATUSES);
            request.setAttribute("responses", RESPONSES);
            request.setAttribute("csrf", J.s(session, "csrf"));
            request.setAttribute("version", J.n(state, "version"));
            request.setAttribute("commandId", J.token());
            request.setAttribute("today", time.toLocalDate().toString());
            request.setAttribute("now", time.toString());
            request.setAttribute("soon", time.plusHours(1).toString());
            request.setAttribute("tomorrow", time.plusDays(1).toString());
            request.setAttribute("canImport", service.may(session, "docImport", null));
            request.setAttribute("canAssign", service.may(session, "assign", null));
            request.setAttribute("canExport", service.may(session, "export", null));
            request.setAttribute("unread", Views.rows(J.a(workspace, "notifs")).stream()
                .filter(item -> !J.b(item, "read")).count());
            request.setAttribute("navCounts", TaskBoard.scopeCounts(tasks, uid, time));
            boolean admin = J.s(account, "role").equals("admin");
            boolean leader = !admin && List.of("ct", "pct").contains(J.s(account, "role")) && service.may(session, "regrant", null);
            request.setAttribute("isAdmin", admin);
            request.setAttribute("isLeader", leader);
            String navCurrent = Nav.current(request.getServletPath(), Web.text(request, "pham-vi"), Web.text(request, "huong"));
            request.setAttribute("navCurrent", navCurrent);
            request.setAttribute("menu", Nav.build(workspace, account, navCurrent, service.may(session, "docImport", null), leader, time));
            request.setAttribute("tenant", Views.tenant(workspace, account));
            request.setAttribute("canRegrant", !admin && service.may(session, "regrant", null));
            render(request, response, service, session, workspace, uid, time, people, tasks);
        } catch (ApiError failure) {
            Web.error(request, response, failure);
        }
    }

    private void render(HttpServletRequest request, HttpServletResponse response, WorkspaceService service,
            JsonObject session, JsonObject workspace, String uid, LocalDateTime time, Map<String, String> people,
            List<JsonObject> tasks) throws IOException, ServletException {
        String id = Web.text(request, "id");
        switch (request.getServletPath()) {
            case "/cong-viec" -> {
                TaskBoard.Filter filter = TaskBoard.Filter.from(request::getParameter);
                List<Map<String, Object>> rows = TaskBoard.list(tasks, uid, filter, time);
                request.setAttribute("filter", Map.of("scope", filter.scope(), "status", filter.status(),
                    "priority", filter.priority(), "query", filter.query(), "sort", filter.sort(), "view", filter.view()));
                request.setAttribute("scopes", SCOPES);
                request.setAttribute("tasks", rows);
                if (filter.view().equals("board")) request.setAttribute("columns", TaskBoard.columns(rows));
                page(request, response, "tasks", "Công việc", "tasks");
            }
            case "/cong-viec/giao" -> {
                J.check(service.may(session, "assign", null), 403, "FORBIDDEN", "Bạn chưa có quyền giao việc.");
                String documentId = Web.text(request, "doc");
                if (!documentId.isBlank()) request.setAttribute("sourceDoc", Views.of(find(workspace, "docs", documentId)));
                page(request, response, "task-form", "Giao công việc", "tasks");
            }
            case "/cong-viec/chi-tiet" -> {
                JsonObject task = find(workspace, "tasks", id);
                request.setAttribute("task", TaskBoard.decorate(task, time));
                request.setAttribute("actions", Views.of(service.taskActions(session, id)));
                request.setAttribute("reminder", Views.of(J.o(J.o(J.o(workspace, "prefs"), "taskReminders"), id)));
                String docId = J.s(task, "doc");
                if (!docId.isBlank()) {
                    Views.rows(J.a(workspace, "docs")).stream().filter(doc -> J.s(doc, "id").equals(docId)).findFirst()
                        .ifPresent(doc -> request.setAttribute("sourceDoc", Views.of(doc)));
                }
                page(request, response, "task-detail", "Chi tiết công việc", "tasks");
            }
            case "/van-ban" -> {
                String direction = Web.text(request, "huong");
                String query = Web.text(request, "q").toLowerCase(Locale.ROOT);
                boolean unseen = Web.text(request, "chua-doc").equals("1");
                List<JsonObject> docs = Views.rows(J.a(workspace, "docs"));
                request.setAttribute("docCounts", Map.of(
                    "all", (long) docs.size(),
                    "in", docs.stream().filter(doc -> J.s(doc, "dir").equals("in")).count(),
                    "out", docs.stream().filter(doc -> J.s(doc, "dir").equals("out")).count(),
                    "unseen", docs.stream().filter(doc -> unseen(doc, uid)).count()));
                request.setAttribute("docs", docs.stream()
                    .filter(doc -> direction.isBlank() || J.s(doc, "dir").equals(direction))
                    .filter(doc -> !unseen || unseen(doc, uid))
                    .filter(doc -> query.isBlank() || (J.s(doc, "no") + " " + J.s(doc, "title") + " "
                        + J.s(doc, "issuer") + " " + J.s(doc, "summary")).toLowerCase(Locale.ROOT).contains(query))
                    .sorted(Comparator.comparing((JsonObject doc) -> J.s(doc, "date")).reversed())
                    .map(doc -> {
                        Map<String, Object> row = Views.map(doc);
                        row.put("unseen", unseen(doc, uid));
                        return row;
                    }).toList());
                page(request, response, "documents", "Văn bản", "docs");
            }
            case "/van-ban/tiep-nhan" -> {
                J.check(service.may(session, "docImport", null), 403, "FORBIDDEN", "Bạn chưa có quyền tiếp nhận văn bản.");
                IncomingSample sample = IncomingSample.fromKey(Web.text(request, "mau"));
                request.setAttribute("sample", sample == null ? IncomingSample.DATED : sample);
                page(request, response, "incoming", "Tiếp nhận văn bản", "docs");
            }
            case "/van-ban/chi-tiet" -> {
                JsonObject document = find(workspace, "docs", id);
                request.setAttribute("document", Views.of(document));
                String dept = J.s(document, "dept");
                boolean author = uid.equals(J.s(document, "author"));
                request.setAttribute("author", author);
                request.setAttribute("mayReview", !author && service.may(session, "approve", dept));
                request.setAttribute("mayIssue", service.may(session, "docImport", dept));
                request.setAttribute("unseen", unseen(document, uid));
                page(request, response, "document-detail", "Chi tiết văn bản", "docs");
            }
            case "/van-ban/soan" -> {
                if (!id.isBlank()) {
                    JsonObject draft = find(workspace, "docs", id);
                    J.check(J.s(draft, "dir").equals("out") && J.s(draft, "author").equals(uid)
                        && J.s(draft, "status").equals("Dự thảo"), 403, "FORBIDDEN", "Chỉ người soạn được sửa bản dự thảo.");
                    request.setAttribute("draft", Views.of(draft));
                }
                page(request, response, "outgoing", "Soạn văn bản đi", "docs");
            }
            case "/lich" -> {
                Agenda.Filter filter = Agenda.Filter.from(request::getParameter, time.toLocalDate());
                request.setAttribute("cal", Agenda.view(Views.rows(J.a(workspace, "events")), tasks, filter, uid, time));
                page(request, response, "calendar", "Lịch công tác", "calendar");
            }
            case "/lich/chi-tiet" -> {
                request.setAttribute("event", Views.of(find(workspace, "events", id)));
                page(request, response, "event-detail", "Chi tiết lịch", "calendar");
            }
            case "/thong-bao" -> {
                List<Map<String, Object>> notes = Views.rows(J.a(workspace, "notifs")).stream()
                    .sorted(Comparator.comparing((JsonObject note) -> J.s(note, "at")).reversed())
                    .map(Views::map).toList();
                request.setAttribute("notes", notes);
                page(request, response, "notifications", "Thông báo", "notifs");
            }
            case "/bao-cao" -> {
                List<Map<String, Object>> rows = Reports.rows(J.a(workspace, "tasks"), people, time);
                request.setAttribute("report", rows);
                request.setAttribute("reportTotal", Reports.total(rows));
                page(request, response, "report", "Báo cáo và KPI", "report");
            }
            case "/bao-cao/xuat" -> {
                J.check(service.may(session, "export", null), 403, "FORBIDDEN", "Bạn chưa có quyền xuất báo cáo.");
                List<Map<String, Object>> rows = Reports.rows(J.a(workspace, "tasks"), people, time);
                byte[] body = ("﻿" + Reports.csv(rows, Reports.total(rows))).getBytes(StandardCharsets.UTF_8);
                response.setContentType("text/csv; charset=UTF-8");
                response.setHeader("Content-Disposition", "attachment; filename=\"bao-cao-kpi-" + time.toLocalDate() + ".csv\"");
                response.setContentLength(body.length);
                response.getOutputStream().write(body);
            }
            case "/tim-kiem" -> {
                String query = Web.text(request, "q");
                String needle = query.toLowerCase(Locale.ROOT);
                if (needle.length() >= 2) {
                    request.setAttribute("foundTasks", tasks.stream()
                        .filter(task -> (J.s(task, "title") + " " + J.s(task, "code") + " " + J.s(task, "desc"))
                            .toLowerCase(Locale.ROOT).contains(needle))
                        .limit(20).map(task -> TaskBoard.decorate(task, time)).toList());
                    request.setAttribute("foundDocs", Views.rows(J.a(workspace, "docs")).stream()
                        .filter(doc -> (J.s(doc, "no") + " " + J.s(doc, "title") + " " + J.s(doc, "issuer") + " "
                            + J.s(doc, "summary")).toLowerCase(Locale.ROOT).contains(needle))
                        .limit(20).map(Views::map).toList());
                    request.setAttribute("foundEvents", Views.rows(J.a(workspace, "events")).stream()
                        .filter(event -> (J.s(event, "title") + " " + J.s(event, "place") + " " + J.s(event, "desc"))
                            .toLowerCase(Locale.ROOT).contains(needle))
                        .limit(20).map(Views::map).toList());
                }
                request.setAttribute("query", query);
                page(request, response, "search", "Tìm kiếm", "search");
            }
            case "/cho-duyet" -> {
                request.setAttribute("reviewTasks", tasks.stream().filter(task -> TaskBoard.inScope(task, "review", uid, time))
                    .map(task -> TaskBoard.decorate(task, time)).toList());
                request.setAttribute("myWaiting", tasks.stream().filter(task -> J.s(task, "st").equals("review") && uid.equals(J.s(task, "owner")))
                    .map(task -> TaskBoard.decorate(task, time)).toList());
                request.setAttribute("returned", tasks.stream().filter(task -> task.has("returned") && task.get("returned").isJsonObject()
                        && uid.equals(J.s(J.o(task, "returned"), "by")) && !J.s(task, "st").equals("done"))
                    .map(task -> TaskBoard.decorate(task, time)).toList());
                page(request, response, "approvals", "Chờ tôi duyệt", "approvals");
            }
            case "/can-bo" -> {
                List<JsonObject> users = Views.rows(J.a(workspace, "users"));
                request.setAttribute("depts", People.departments(Views.rows(J.a(workspace, "depts")), users, tasks, time));
                request.setAttribute("userStatuses", People.STATUS);
                page(request, response, "staff", "Cán bộ và phòng ban", "staff");
            }
            case "/ban-giao" -> {
                J.check(Boolean.TRUE.equals(request.getAttribute("isLeader")), 403, "FORBIDDEN", "Chỉ lãnh đạo xã được quyết định bàn giao.");
                List<JsonObject> users = Views.rows(J.a(workspace, "users"));
                request.setAttribute("staffList", users.stream().filter(user -> J.s(user, "status").equals("active")
                    && !J.s(user, "id").equals(uid) && !J.s(user, "role").equals("admin")).map(Views::map).toList());
                String who = Web.text(request, "cb");
                if (!who.isBlank()) {
                    request.setAttribute("leaving", Views.of(find(workspace, "users", who)));
                    request.setAttribute("handoverItems", People.handover(who, users, tasks));
                }
                request.setAttribute("lastHandover", Views.of(workspace.get("handover")));
                page(request, response, "handover", "Bàn giao khi tạm ngưng", "handover");
            }
            case "/uy-quyen" -> {
                request.setAttribute("grants", Access.grants(Views.rows(J.a(workspace, "grants")), uid, time.toLocalDate()));
                request.setAttribute("perms", Access.PERMS);
                request.setAttribute("sessions", sessions(workspace));
                request.setAttribute("staffList", Views.rows(J.a(workspace, "users")).stream()
                    .filter(user -> J.s(user, "status").equals("active") && !J.s(user, "id").equals(uid)).map(Views::map).toList());
                page(request, response, "access", "Tài khoản và ủy quyền", "access");
            }
            case "/ho-so" -> {
                JsonObject me = find(workspace, "users", uid);
                request.setAttribute("me", People.member(me, tasks, time));
                request.setAttribute("myGrants", Access.grants(Views.rows(J.a(workspace, "grants")), uid, time.toLocalDate())
                    .stream().filter(grant -> "in".equals(grant.get("direction"))).toList());
                request.setAttribute("sessions", sessions(workspace));
                page(request, response, "profile", "Hồ sơ cá nhân", "profile");
            }
            case "/cai-dat" -> {
                request.setAttribute("prefs", Views.of(J.o(workspace, "prefs")));
                request.setAttribute("org", Views.of(J.o(workspace, "org")));
                request.setAttribute("supportRequests", Views.of(J.a(workspace, "support")));
                page(request, response, "settings", "Cấu hình và tùy chọn", "settings");
            }
            case "/huong-dan" -> page(request, response, "guide", "Hướng dẫn sử dụng", "guide");
            case "/tro-ly" -> {
                request.setAttribute("questions", Assistant.QUESTIONS);
                request.setAttribute("asked", Web.text(request, "hoi"));
                request.setAttribute("query", Web.text(request, "q"));
                request.setAttribute("answer", Assistant.answer(Web.text(request, "hoi"), Web.text(request, "q"), workspace, uid, time));
                page(request, response, "assistant", "Trợ lý hỏi nhanh", "assistant");
            }
            case "/quan-tri", "/quan-tri/ho-tro", "/quan-tri/nhat-ky" -> {
                J.check(Boolean.TRUE.equals(request.getAttribute("isAdmin")), 403, "FORBIDDEN", "Khu này chỉ dành cho đội vận hành nền tảng.");
                request.setAttribute("communes", Views.of(J.a(workspace, "communes")));
                request.setAttribute("supportRequests", Views.of(J.a(workspace, "support")));
                request.setAttribute("logs", Views.rows(J.a(workspace, "logs")).stream()
                    .sorted(Comparator.comparing((JsonObject log) -> J.s(log, "at")).reversed()).map(Views::map).toList());
                String path = request.getServletPath();
                request.setAttribute("adminTab", path.endsWith("ho-tro") ? "support" : path.endsWith("nhat-ky") ? "logs" : "communes");
                page(request, response, "admin", "Khu quản trị nền tảng", "admin");
            }
            default -> {
                if (Boolean.TRUE.equals(request.getAttribute("isAdmin"))) {
                    Web.redirect(request, response, "/quan-tri");
                    return;
                }
                request.setAttribute("board", Dashboard.build(workspace, uid, time));
                page(request, response, "home", "Tổng quan", "home");
            }
        }
    }

    /** Phiên đăng nhập của người xem, giờ bắt đầu đổi sang giờ Việt Nam. */
    private static List<Map<String, Object>> sessions(JsonObject workspace) {
        return Views.rows(J.a(workspace, "sessions")).stream().map(row -> {
            Map<String, Object> session = Views.map(row);
            try {
                session.put("last", java.time.Instant.parse(J.s(row, "last"))
                    .atZone(java.time.ZoneId.of("Asia/Ho_Chi_Minh")).toLocalDateTime().toString());
            } catch (RuntimeException ignored) {
                // giữ nguyên chuỗi gốc nếu không đọc được
            }
            return session;
        }).sorted(Comparator.comparing((Map<String, Object> row) -> String.valueOf(row.get("last"))).reversed()).toList();
    }

    private static boolean unseen(JsonObject doc, String uid) {
        return J.s(doc, "dir").equals("in") && !J.contains(J.a(doc, "seenBy"), uid);
    }

    private static void page(HttpServletRequest request, HttpServletResponse response, String template, String title,
            String section) throws IOException, ServletException {
        request.setAttribute("pageTitle", title);
        request.setAttribute("section", section);
        Web.view(request, response, template);
    }

    private static JsonObject find(JsonObject workspace, String collection, String id) {
        for (JsonObject row : Views.rows(J.a(workspace, collection))) {
            if (J.s(row, "id").equals(id)) return row;
        }
        J.check(false, 404, "NOT_FOUND", "Không tìm thấy hồ sơ trong phạm vi của bạn.");
        throw new AssertionError();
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
