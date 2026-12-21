package vn.ubnd.doan.controller;

import com.google.gson.JsonObject;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import vn.ubnd.doan.model.People;
import vn.ubnd.doan.model.TaskBoard;
import vn.ubnd.doan.model.Views;
import vn.ubnd.doan.service.J;

/** Danh bạ chỉ dùng người và việc đã lọc quyền trong WorkspacePage. */
public record StaffDirectory(List<Group> groups, int count, int active, int open, int late, int waiting) {
    public record Group(String name, List<Map<String, Object>> members, int open, int late) {}

    public static StaffDirectory build(List<JsonObject> depts, List<JsonObject> users, List<JsonObject> tasks,
            LocalDateTime now, String query, String dept, String filter, String order) {
        String term = ListPage.normalize(query);
        var byOwner = tasks.stream()
            .filter(t -> !List.of("done", "draft").contains(J.s(t, "st")))
            .sorted(Comparator.comparing(t -> Views.parse(J.s(t, "due"), LocalTime.MAX),
                Comparator.nullsLast(Comparator.naturalOrder())))
            .collect(Collectors.groupingBy(t -> J.s(t, "owner")));
        var groups = new ArrayList<Group>();
        int count = 0, active = 0, open = 0, late = 0, waiting = 0;
        for (var d : People.departments(depts, users, tasks, now)) {
            if (!dept.isEmpty() && !dept.equals(d.get("id"))) continue;
            var rows = new ArrayList<Map<String, Object>>();
            int groupOpen = 0, groupLate = 0;
            for (var member : members(d)) {
                String text = member.get("name") + " " + member.get("title") + " " + member.getOrDefault("skills", "");
                if (!ListPage.normalize(text).contains(term)) continue;
                boolean working = "active".equals(member.get("status"));
                int overdue = (int) member.get("late");
                boolean include = switch (filter) {
                    case "late" -> overdue > 0;
                    case "high", "mid", "low" -> working && filter.equals(member.get("load"));
                    case "active", "invited", "suspended" -> filter.equals(member.get("status"));
                    case "review" -> (int) member.get("review") > 0;
                    default -> true;
                };
                if (!include) continue;
                member.put("work", byOwner.getOrDefault(member.get("id"), List.of()).stream()
                    .map(t -> TaskBoard.decorate(t, now)).toList());
                rows.add(member);
                groupOpen += (int) member.get("open");
                groupLate += overdue;
                if (working) active++;
                if ("invited".equals(member.get("status"))) waiting++;
            }
            if (rows.isEmpty()) continue;
            if ("open".equals(order) || "late".equals(order)) {
                rows.sort(Comparator.comparingInt((Map<String, Object> m) -> (int) m.get(order)).reversed());
            } else if ("name".equals(order)) {
                rows.sort(Comparator.comparing(m -> ListPage.normalize((String) m.get("name"))));
            }
            groups.add(new Group((String) d.get("name"), rows, groupOpen, groupLate));
            open += groupOpen;
            late += groupLate;
            count += rows.size();
        }
        return new StaffDirectory(groups, count, active, open, late, waiting);
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> members(Map<String, Object> dept) {
        return (List<Map<String, Object>>) dept.get("members");
    }
}
