package vn.ubnd.doan.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import vn.ubnd.doan.model.Views;

/**
 * Bảng nháp của một kết luận họp hoặc văn bản đến, dùng chung cho cả hai.
 * Mỗi dòng: {source, on, title, dept, owner, collab[], due, product, ask[], taskId}.
 */
final class Conclusion {
    static final int MAX_ROWS = 50;

    private Conclusion() {}

    /** Tách nội dung thành các dòng nháp. depts: mã phòng -> tên; heads: mã phòng -> trưởng phòng để gợi ý người phụ trách. */
    static JsonArray split(String text, Map<String, String> depts, Map<String, String> heads) {
        JsonArray items = new JsonArray();
        for (TachKetLuan.Dong d : TachKetLuan.tach(text, depts)) {
            String title = d.cauGoc().length() <= 300 ? d.cauGoc() : d.cauGoc().substring(0, 300);
            List<String> collab = d.phoiHop().stream().map(dept -> heads.getOrDefault(dept, "")).filter(uid -> !uid.isBlank()).distinct().toList();
            items.add(J.obj("source", d.cauGoc(), "on", d.laViec(), "title", title, "dept", d.phong(),
                "owner", heads.getOrDefault(d.phong(), ""), "collab", collab, "due", d.han(), "product", "", "ask", d.canHoi(), "taskId", null));
        }
        return items;
    }

    static JsonObject emptyRow() {
        return J.obj("source", "", "on", true, "title", "", "dept", "", "owner", "", "collab", List.of(), "due", "", "product", "",
            "ask", List.of(), "taskId", null);
    }

    /** Ghép các ô người dùng vừa sửa vào nháp đã lưu. Câu gốc và điểm cần hỏi luôn lấy từ nháp, không lấy từ form. */
    static JsonArray merge(JsonArray saved, JsonArray rows) {
        J.check(rows.size() >= saved.size(), 400, "VALIDATION", "Bảng nháp thiếu dòng. Hãy tải lại trang; dòng không giao thì bỏ chọn.");
        JsonArray items = new JsonArray();
        for (int i = 0; i < rows.size(); i++) {
            J.check(rows.get(i).isJsonObject(), 400, "VALIDATION", "Dòng nháp không hợp lệ.");
            JsonObject row = rows.get(i).getAsJsonObject();
            J.allow(row, "source", "on", "title", "dept", "owner", "collab", "due", "product");
            JsonObject item = i < saved.size() ? saved.get(i).getAsJsonObject().deepCopy() : emptyRow();
            if (changed(item, row, "dept")) removeAsk(item, "Đơn vị:");
            if (changed(item, row, "due")) removeAsk(item, "Hạn:");
            item.addProperty("on", J.b(row, "on"));
            for (String key : List.of("title", "dept", "owner", "due", "product")) item.addProperty(key, J.s(row, key).trim());
            item.add("collab", J.a(row, "collab").deepCopy());
            if (!blank(item)) items.add(item);
        }
        return items;
    }

    private static boolean changed(JsonObject item, JsonObject row, String key) {
        return !J.s(row, key).isBlank() && !J.s(row, key).equals(J.s(item, key));
    }

    /** Người dùng đã trả lời thì bỏ câu hỏi tương ứng. */
    private static void removeAsk(JsonObject item, String prefix) {
        List<String> left = new ArrayList<>();
        for (JsonElement ask : J.a(item, "ask")) if (!ask.getAsString().startsWith(prefix)) left.add(ask.getAsString());
        item.add("ask", J.GSON.toJsonTree(left));
    }

    /** Dòng tự thêm mà chưa nhập gì. */
    private static boolean blank(JsonObject item) {
        return (J.s(item, "source") + J.s(item, "title") + J.s(item, "dept") + J.s(item, "owner") + J.s(item, "due") + J.s(item, "product")).isBlank();
    }

    /** Đổi một dòng nháp thành dữ liệu giao việc; thiếu ô bắt buộc thì báo rõ ô nào. */
    static JsonObject taskForm(JsonObject item, JsonObject conclusion, String link, String linkId) {
        need(item, "title", "thiếu tên việc.");
        need(item, "dept", "chưa chọn phòng chủ trì.");
        need(item, "owner", "chưa chọn người phụ trách.");
        need(item, "due", "chưa có hạn.");
        need(item, "product", "chưa ghi kết quả phải nộp.");
        String desc = J.s(item, "source").isBlank() ? "" : "Căn cứ: " + J.s(item, "source");
        if (!J.s(conclusion, "noticeNo").isBlank()) {
            desc += "\nThông báo kết luận số " + J.s(conclusion, "noticeNo")
                + (J.s(conclusion, "noticeDate").isBlank() ? "" : " ngày " + Views.d(J.s(conclusion, "noticeDate"))) + ".";
        }
        return J.obj("title", J.s(item, "title"), "desc", desc.trim(), "dept", J.s(item, "dept"), "owner", J.s(item, "owner"),
            "collab", J.a(item, "collab"), "due", J.s(item, "due"), "cl", List.of(J.s(item, "product")), link, linkId);
    }

    private static void need(JsonObject item, String key, String message) {
        J.check(!J.s(item, key).isBlank(), 400, "VALIDATION", message);
    }
}
