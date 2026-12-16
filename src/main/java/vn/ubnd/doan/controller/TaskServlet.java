package vn.ubnd.doan.controller;

import com.google.gson.JsonObject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import vn.ubnd.doan.model.TaskBoard;
import vn.ubnd.doan.model.Views;
import vn.ubnd.doan.service.J;

/** Phân hệ công việc: danh sách/Kanban, giao việc mới, chi tiết việc và màn chờ duyệt. */
@WebServlet({"/cong-viec", "/cong-viec/giao", "/cong-viec/chi-tiet", "/cho-duyet"})
public final class TaskServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        WorkspacePage.handle(request, response, ctx -> {
            String id = Web.text(request, "id");
            switch (request.getServletPath()) {
                case "/cong-viec/giao" -> {
                    J.check(ctx.service().may(ctx.session(), "assign", null), 403, "FORBIDDEN", "Bạn chưa có quyền giao việc.");
                    String documentId = Web.text(request, "doc");
                    if (!documentId.isBlank()) {
                        request.setAttribute("sourceDoc", Views.of(WorkspacePage.find(ctx.workspace(), "docs", documentId)));
                    }
                    request.setAttribute("assignDepts", Views.of(ctx.service().permittedDepartments(ctx.session(), "assign", false)));
                    WorkspacePage.page(request, response, "task-form", "Giao công việc", "tasks");
                }
                case "/cong-viec/chi-tiet" -> {
                    JsonObject task = WorkspacePage.find(ctx.workspace(), "tasks", id);
                    request.setAttribute("task", TaskBoard.decorate(task, ctx.time()));
                    request.setAttribute("actions", Views.of(ctx.service().taskActions(ctx.session(), id)));
                    request.setAttribute("reminder", Views.of(J.o(J.o(J.o(ctx.workspace(), "prefs"), "taskReminders"), id)));
                    request.setAttribute("dueMuted", Views.rows(J.a(J.o(ctx.workspace(), "prefs"), "types")).stream()
                        .anyMatch(type -> J.s(type, "key").equals("due") && !J.b(type, "app")));
                    String docId = J.s(task, "doc");
                    if (!docId.isBlank()) {
                        Views.rows(J.a(ctx.workspace(), "docs")).stream()
                            .filter(doc -> J.s(doc, "id").equals(docId)).findFirst()
                            .ifPresent(doc -> request.setAttribute("sourceDoc", Views.of(doc)));
                    }
                    WorkspacePage.page(request, response, "task-detail", "Chi tiết công việc", "tasks");
                }
                case "/cho-duyet" -> {
                    request.setAttribute("reviewTasks", ctx.tasks().stream()
                        .filter(task -> TaskBoard.inScope(task, "review", ctx.uid(), ctx.time()))
                        .sorted(java.util.Comparator.comparing(task -> J.s(task, "due").isBlank() ? "9999" : J.s(task, "due")))
                        .map(task -> TaskBoard.decorate(task, ctx.time())).toList());
                    request.setAttribute("myWaiting", ctx.tasks().stream()
                        .filter(task -> J.s(task, "st").equals("review") && ctx.uid().equals(J.s(task, "owner")))
                        .map(task -> TaskBoard.decorate(task, ctx.time())).toList());
                    request.setAttribute("returned", ctx.tasks().stream()
                        .filter(task -> task.has("returned") && task.get("returned").isJsonObject()
                            && ctx.uid().equals(J.s(J.o(task, "returned"), "by")) && !J.s(task, "st").equals("done"))
                        .map(task -> TaskBoard.decorate(task, ctx.time())).toList());
                    WorkspacePage.page(request, response, "approvals", "Chờ tôi duyệt", "approvals");
                }
                default -> {
                    TaskBoard.Filter filter = TaskBoard.Filter.from(request::getParameter);
                    List<Map<String, Object>> rows = TaskBoard.list(ctx.tasks(), ctx.uid(), filter, ctx.time());
                    request.setAttribute("filter", Map.of("scope", filter.scope(), "status", filter.status(),
                        "priority", filter.priority(), "query", filter.query(), "sort", filter.sort(), "view", filter.view()));
                    request.setAttribute("scopes", WorkspacePage.SCOPES);
                    request.setAttribute("tasks", rows);
                    if (filter.view().equals("board")) request.setAttribute("columns", TaskBoard.columns(rows));
                    WorkspacePage.page(request, response, "tasks", "Công việc", "tasks");
                }
            }
        });
    }
}
