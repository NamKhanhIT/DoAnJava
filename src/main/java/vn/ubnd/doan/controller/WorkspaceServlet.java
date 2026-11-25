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
import vn.ubnd.doan.model.Agenda;
import vn.ubnd.doan.model.Dashboard;
import vn.ubnd.doan.model.IncomingSample;
import vn.ubnd.doan.model.Reports;
import vn.ubnd.doan.model.TaskBoard;
import vn.ubnd.doan.model.Views;
import vn.ubnd.doan.service.ApiError;
import vn.ubnd.doan.service.J;
import vn.ubnd.doan.service.WorkspaceService;

@WebServlet({"", "/cong-viec", "/cong-viec/giao", "/cong-viec/chi-tiet", "/van-ban",
    "/van-ban/tiep-nhan", "/van-ban/chi-tiet", "/van-ban/soan", "/lich",
    "/lich/chi-tiet", "/thong-bao", "/bao-cao", "/bao-cao/xuat", "/tim-kiem"})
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
                List<JsonObject> events = Views.rows(J.a(workspace, "events"));
                request.setAttribute("week", Agenda.week(events, Agenda.anchor(Web.text(request, "tuan"), time.toLocalDate()),
                    time.toLocalDate(), uid));
                request.setAttribute("upcoming", events.stream()
                    .filter(event -> J.s(event, "start").compareTo(time.toString()) >= 0)
                    .sorted(Comparator.comparing(event -> J.s(event, "start")))
                    .limit(6).map(Views::map).toList());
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
            default -> {
                request.setAttribute("board", Dashboard.build(workspace, uid, time));
                page(request, response, "home", "Tổng quan", "home");
            }
        }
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
