package vn.ubnd.doan.controller;

import com.google.gson.JsonObject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import vn.ubnd.doan.model.NgayLamViec;
import vn.ubnd.doan.model.People;
import vn.ubnd.doan.model.TaskBoard;
import vn.ubnd.doan.model.Views;
import vn.ubnd.doan.service.J;

/** Phân hệ công việc: danh sách/Kanban, giao việc mới, chi tiết việc và màn chờ duyệt. */
@WebServlet({"/cong-viec", "/cong-viec/giao", "/cong-viec/chi-tiet", "/cho-duyet"})
public final class TaskServlet extends HttpServlet {
    private static final LocalTime CLOSING = LocalTime.of(17, 0);

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        WorkspacePage.handle(request, response, ctx -> {
            String id = Web.text(request, "id");
            switch (request.getServletPath()) {
                case "/cong-viec/giao" -> {
                    J.check(ctx.service().may(ctx.session(), "assign", null), 403, "FORBIDDEN", "Bạn chưa có quyền giao việc.");
                    String documentId = Web.text(request, "doc");
                    String documentDue = "";
                    if (!documentId.isBlank()) {
                        JsonObject source = WorkspacePage.find(ctx.workspace(), "docs", documentId);
                        request.setAttribute("sourceDoc", Views.of(source));
                        documentDue = J.s(source, "due");
                    }
                    var depts = ctx.service().permittedDepartments(ctx.session(), "assign", false);
                    request.setAttribute("assignDepts", Views.of(depts));
                    Set<LocalDate> holidays = NgayLamViec.ngayNghi(J.o(ctx.workspace(), "org"));
                    request.setAttribute("dueChoices", dueChoices(ctx.time(), documentDue, holidays));
                    request.setAttribute("offDays", holidays.stream().map(LocalDate::toString).toList());
                    request.setAttribute("staffLoad", staffLoad(Views.rows(depts),
                        Views.rows(J.a(ctx.workspace(), "users")), ctx.tasks(), ctx.time()));
                    WorkspacePage.page(request, response, "task-form", "Giao công việc", "tasks");
                }
                case "/cong-viec/chi-tiet" -> {
                    JsonObject task = WorkspacePage.find(ctx.workspace(), "tasks", id);
                    request.setAttribute("task", TaskBoard.decorate(task, ctx.time()));
                    request.setAttribute("actions", Views.of(ctx.service().taskActions(ctx.session(), id)));
                    request.setAttribute("reminder", Views.of(J.o(J.o(J.o(ctx.workspace(), "prefs"), "taskReminders"), id)));
                    request.setAttribute("dueMuted", Views.rows(J.a(J.o(ctx.workspace(), "prefs"), "types")).stream()
                        .anyMatch(type -> J.s(type, "key").equals("due") && !J.b(type, "app")));
                    request.setAttribute("sourceDoc", source(ctx.workspace(), "docs", J.s(task, "doc")));
                    request.setAttribute("sourceEvent", source(ctx.workspace(), "events", J.s(task, "event")));
                    WorkspacePage.page(request, response, "task-detail", "Chi tiết công việc", "tasks");
                }
                case "/cho-duyet" -> {
                    List<Map<String, Object>> reviewTasks = ctx.tasks().stream()
                        .filter(task -> TaskBoard.inScope(task, "review", ctx.uid(), ctx.time()))
                        .sorted(Comparator.comparing(task -> J.s(task, "due").isBlank() ? "9999" : J.s(task, "due")))
                        .map(task -> TaskBoard.decorate(task, ctx.time())).toList();
                    request.setAttribute("reviewTasks", reviewTasks);
                    request.setAttribute("selected", selected(reviewTasks, id));
                    // Văn bản đi chờ người này duyệt hoặc duyệt thay; ai được duyệt do service quyết định.
                    request.setAttribute("outDocs", Views.rows(J.a(ctx.workspace(), "docs")).stream()
                        .filter(doc -> J.s(doc, "dir").equals("out") && J.s(doc, "status").equals("Chờ trình duyệt"))
                        .filter(doc -> J.b(ctx.service().documentActions(ctx.session(), doc), "mayReview"))
                        .sorted(Comparator.comparing(doc -> J.s(doc, "updatedAt")))
                        .map(Views::map).toList());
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

    /** Văn bản hoặc cuộc họp sinh ra việc. Workspace đã lọc theo quyền, nên null nghĩa là không có hoặc không được xem. */
    static Map<String, Object> source(JsonObject workspace, String collection, String id) {
        return Views.rows(J.a(workspace, collection)).stream()
            .filter(row -> !id.isBlank() && J.s(row, "id").equals(id)).findFirst().map(Views::map).orElse(null);
    }

    /** Hạn gợi ý lúc 17 giờ. Bỏ gợi ý đã qua; {@code off} là true khi hạn rơi vào ngày nghỉ. */
    static List<Map<String, Object>> dueChoices(LocalDateTime now, String documentDue, Set<LocalDate> holidays) {
        LocalDate today = now.toLocalDate();
        List<Map<String, Object>> choices = new ArrayList<>();
        addChoice(choices, "Hôm nay", today.atTime(CLOSING), now, holidays);
        addChoice(choices, "Ngày mai", today.plusDays(1).atTime(CLOSING), now, holidays);
        addChoice(choices, "3 ngày làm việc", NgayLamViec.cong(today, 3, holidays).atTime(CLOSING), now, holidays);
        addChoice(choices, "5 ngày làm việc", NgayLamViec.cong(today, 5, holidays).atTime(CLOSING), now, holidays);
        LocalDateTime due = Views.parse(documentDue, CLOSING);
        if (due != null) {
            addChoice(choices, "Theo văn bản, " + DateTimeFormatter.ofPattern("dd/MM").format(due), due, now, holidays);
        }
        return choices;
    }

    private static void addChoice(List<Map<String, Object>> choices, String label, LocalDateTime due, LocalDateTime now,
            Set<LocalDate> holidays) {
        if (due.isBefore(now)) return;
        choices.add(Map.of("label", label, "value", due.toString(), "off", !NgayLamViec.laNgayLam(due.toLocalDate(), holidays)));
    }

    /** Cán bộ đang hoạt động của từng phòng được giao việc, kèm số việc đang mở và số việc trễ. */
    static List<Map<String, Object>> staffLoad(List<JsonObject> depts, List<JsonObject> users, List<JsonObject> tasks, LocalDateTime now) {
        List<JsonObject> active = users.stream().filter(user -> J.s(user, "status").equals("active")).toList();
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> dept : People.departments(depts, active, tasks, now)) {
            List<Map<String, Object>> members = new ArrayList<>();
            for (Object item : (List<?>) dept.get("members")) {
                Map<?, ?> member = (Map<?, ?>) item;
                Map<String, Object> row = new LinkedHashMap<>();
                for (String key : List.of("id", "name", "title", "dept", "open", "late")) row.put(key, member.get(key));
                members.add(row);
            }
            result.add(Map.of("id", dept.get("id"), "name", dept.get("name"), "members", members));
        }
        return result;
    }

    /** Việc đang mở ở trang duyệt: đúng mã trên địa chỉ, không thấy thì việc đầu tiên; null khi không có việc nào. */
    static Map<String, Object> selected(List<Map<String, Object>> rows, String id) {
        return rows.stream().filter(row -> id.equals(row.get("id"))).findFirst()
            .orElse(rows.isEmpty() ? null : rows.getFirst());
    }
}
