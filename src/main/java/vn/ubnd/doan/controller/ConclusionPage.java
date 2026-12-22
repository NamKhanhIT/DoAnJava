package vn.ubnd.doan.controller;

import com.google.gson.JsonObject;
import jakarta.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import vn.ubnd.doan.model.TaskBoard;
import vn.ubnd.doan.model.Views;
import vn.ubnd.doan.service.J;

/** Dữ liệu cho khối kết luận và bảng nháp, dùng chung ở trang chi tiết lịch và chi tiết văn bản. */
final class ConclusionPage {
    /** Lỗi khi giao, giữ qua một lần chuyển trang để hiện cạnh bảng nháp vừa lưu. */
    static final String ERROR = "conclusionError";

    private ConclusionPage() {}

    /** link là trường nối trong công việc: "event" hoặc "doc". */
    static void prepare(HttpServletRequest request, WorkspacePage.Context ctx, JsonObject actions, String link, String id) {
        request.setAttribute("maySplit", J.b(actions, "maySplit"));
        request.setAttribute("mayAssignAll", J.b(actions, "mayAssignAll"));
        request.setAttribute("assignDepts", Views.of(ctx.service().permittedDepartments(ctx.session(), "assign", false)));

        Map<String, List<Map<String, Object>>> staff = new LinkedHashMap<>();
        for (JsonObject user : Views.rows(J.a(ctx.workspace(), "users"))) {
            if (J.s(user, "status").equals("active")) staff.computeIfAbsent(J.s(user, "dept"), dept -> new ArrayList<>()).add(Views.map(user));
        }
        request.setAttribute("staffByDept", staff);

        // Chỉ gồm những việc người xem được phép xem; người chủ trì đã giao nên thấy đủ.
        List<JsonObject> tasks = ctx.tasks().stream()
            .filter(t -> J.s(t, link).equals(id) && !J.s(t, "st").equals("draft")).toList();
        long done = tasks.stream().filter(t -> J.s(t, "st").equals("done")).count();
        long late = tasks.stream().filter(t -> TaskBoard.inScope(t, "late", ctx.uid(), ctx.time())).count();
        request.setAttribute("conclusionTasks", tasks.stream().map(t -> TaskBoard.decorate(t, ctx.time())).toList());
        request.setAttribute("conclusionProgress", Map.of("total", tasks.size(), "done", done, "late", late));

        var browser = request.getSession(false);
        if (browser == null) return;
        request.setAttribute(ERROR, browser.getAttribute(ERROR));
        browser.removeAttribute(ERROR);
    }
}
