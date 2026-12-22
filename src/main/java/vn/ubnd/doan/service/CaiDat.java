package vn.ubnd.doan.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

// Hồ sơ cá nhân, cài đặt của đơn vị và danh sách xã
final class CaiDat {
    private final WorkspaceService s;

    CaiDat(WorkspaceService service) { s = service; }

    // Cài đặt thông báo riêng của một người
    JsonObject personalPrefs(JsonObject u) {
        JsonObject preferences = J.o(J.o(s.state(), "userPrefs"), J.s(u, "id"));
        if (preferences.isEmpty()) {
            preferences = J.o(s.workspace(), "prefs").deepCopy();
            J.o(s.state(), "userPrefs").add(J.s(u, "id"), preferences);
        }
        if (!preferences.has("taskReminders")) preferences.add("taskReminders", new JsonObject());
        return preferences;
    }

    // Sửa họ tên, điện thoại, chuyên môn
    JsonElement saveProfile(JsonObject u, String id, JsonObject patch) {
        J.check(id.equals(J.s(u, "id")), 403, "FORBIDDEN", "Bạn chỉ được sửa hồ sơ cá nhân.");
        J.allow(patch, "name", "phone", "skills", "cf");
        if (patch.has("name")) J.required(patch, "name");
        if (patch.has("phone")) J.check(J.s(patch, "phone").length() <= 40, 400, "VALIDATION", "Số điện thoại quá dài.");
        if (patch.has("skills")) {
            J.check(patch.get("skills").isJsonArray() && J.a(patch, "skills").size() <= 30,
                400, "VALIDATION", "Danh sách chuyên môn không hợp lệ.");
            J.strings(J.a(patch, "skills"));
        }
        if (patch.has("cf")) {
            J.check(patch.get("cf").isJsonObject() && J.o(patch, "cf").size() <= 30,
                400, "VALIDATION", "Thông tin bổ sung không hợp lệ.");
            for (var field : J.o(patch, "cf").entrySet())
                J.check(field.getValue().isJsonPrimitive() && field.getValue().getAsJsonPrimitive().isString()
                    && field.getKey().length() <= 100 && field.getValue().getAsString().length() <= 1000,
                    400, "VALIDATION", "Thông tin bổ sung phải là văn bản ngắn.");
        }
        for (var field : patch.entrySet()) u.add(field.getKey(), field.getValue().deepCopy());
        return u;
    }

    // Đổi một cài đặt thông báo của mình
    JsonElement setPref(JsonObject u, String group, String key, JsonElement value) {
        JsonObject preferences = J.o(J.o(s.state(), "userPrefs"), J.s(u, "id"));
        if (preferences.size() == 0) {
            preferences = J.o(s.workspace(), "prefs").deepCopy();
            J.o(s.state(), "userPrefs").add(J.s(u, "id"), preferences);
        }
        J.check(preferences.has(group), 400, "VALIDATION", "Nhóm tùy chọn không được hỗ trợ.");
        if (group.equals("types")) {
            JsonObject type = null;
            for (JsonElement raw : J.a(preferences, "types"))
                if (J.s(raw.getAsJsonObject(), "key").equals(key)) type = raw.getAsJsonObject();
            J.check(type != null && value.isJsonObject(), 400, "VALIDATION", "Loại thông báo không hợp lệ.");
            JsonObject patch = value.getAsJsonObject();
            J.allow(patch, "app", "push", "email", "zalo");
            for (var field : patch.entrySet()) {
                J.check(field.getValue().isJsonPrimitive() && field.getValue().getAsJsonPrimitive().isBoolean(),
                    400, "VALIDATION", "Cần giá trị bật/tắt.");
                J.check(field.getKey().equals("app"),
                    501, "INTEGRATION_NOT_CONFIGURED", "Chưa cấu hình kênh thông báo ngoài ứng dụng.");
                J.check(!J.b(type, "locked") || field.getValue().getAsBoolean(),
                    400, "VALIDATION", "Thông báo bảo mật bắt buộc không được tắt.");
                type.add(field.getKey(), field.getValue());
            }
            return preferences;
        }
        JsonObject settings = J.o(preferences, group);
        J.check(settings.has(key), 400, "VALIDATION", "Trường tùy chọn không được hỗ trợ.");
        JsonElement old = settings.get(key);
        J.check(value != null && value.isJsonPrimitive() && old.isJsonPrimitive(),
            400, "VALIDATION", "Giá trị tùy chọn không hợp lệ.");
        JsonPrimitive oldValue = old.getAsJsonPrimitive(), newValue = value.getAsJsonPrimitive();
        J.check(oldValue.isBoolean() == newValue.isBoolean() && oldValue.isString() == newValue.isString()
            && oldValue.isNumber() == newValue.isNumber(),
            400, "VALIDATION", "Sai kiểu tùy chọn.");
        if (Set.of("from", "to", "at").contains(key) && newValue.isString()) {
            try {
                LocalTime.parse(newValue.getAsString());
            } catch (Exception err) {
                throw new ApiError(400, "VALIDATION", "Giờ không hợp lệ.");
            }
        }
        if (group.equals("display") && key.equals("density"))
            J.check(Set.of("comfortable", "compact").contains(value.getAsString()), 400, "VALIDATION", "Mật độ không hợp lệ.");
        if (group.equals("display") && key.equals("pageSize"))
            J.check(Set.of(5, 10, 20, 25, 50, 100).contains(value.getAsInt()), 400, "VALIDATION", "Số dòng không hợp lệ.");
        if (group.equals("push") || group.equals("zalo"))
            J.check(value.equals(old), 501, "INTEGRATION_NOT_CONFIGURED", "Chưa cấu hình dịch vụ thông báo bên ngoài.");
        settings.add(key, value.deepCopy());
        return preferences;
    }

    // Lưu cài đặt chung của đơn vị
    JsonElement saveOrgSettings(JsonObject u, JsonObject patch) {
        J.check(s.has(u, "orgSettings", null), 403, "FORBIDDEN", "Bạn chưa có quyền sửa cài đặt của đơn vị.");
        J.allow(patch, "workFrom", "workTo", "lunch", "workDays", "holidays", "books", "dueDefault", "remindBefore",
            "escalateLate", "requireReturnReason", "allowSelfApprove", "ai", "integ");
        J.check(!patch.has("allowSelfApprove") || !J.b(patch, "allowSelfApprove"),
            400, "VALIDATION", "Không cho phép tự duyệt công việc.");
        J.check(!patch.has("requireReturnReason") || J.b(patch, "requireReturnReason"),
            400, "VALIDATION", "Trả lại kết quả bắt buộc có lý do.");
        JsonObject current = J.o(J.o(s.state(), "orgSettings"), s.tenant(u));
        for (var field : patch.entrySet()) {
            JsonElement old = current.get(field.getKey()), value = field.getValue();
            J.check(old != null && !value.isJsonNull() && old.isJsonObject() == value.isJsonObject()
                && old.isJsonArray() == value.isJsonArray() && old.isJsonPrimitive() == value.isJsonPrimitive(),
                400, "VALIDATION", "Sai kiểu cấu hình tổ chức.");
            if (old.isJsonPrimitive())
                J.check(old.getAsJsonPrimitive().isBoolean() == value.getAsJsonPrimitive().isBoolean()
                    && old.getAsJsonPrimitive().isString() == value.getAsJsonPrimitive().isString(),
                    400, "VALIDATION", "Sai kiểu cấu hình.");
        }
        for (String key : List.of("workFrom", "workTo")) if (patch.has(key)) {
            try {
                LocalTime.parse(J.s(patch, key));
            } catch (Exception err) {
                throw new ApiError(400, "VALIDATION", "Giờ làm việc không hợp lệ.");
            }
        }
        LocalTime nextFrom = LocalTime.parse(patch.has("workFrom") ? J.s(patch, "workFrom") : J.s(current, "workFrom"));
        LocalTime nextTo = LocalTime.parse(patch.has("workTo") ? J.s(patch, "workTo") : J.s(current, "workTo"));
        J.check(nextTo.isAfter(nextFrom), 400, "VALIDATION", "Giờ kết thúc làm việc phải sau giờ bắt đầu.");
        if (patch.has("ai")) {
            JsonObject ai = J.o(patch, "ai");
            J.allow(ai, "read", "summary", "assign", "draft", "risk", "assistant", "weekly", "noClassified", "keep", "host");
            J.check(!ai.has("noClassified") || J.b(ai, "noClassified"),
                400, "VALIDATION", "Tài liệu mật không được gửi cho trợ lý.");
        }
        if (patch.has("integ")) {
            JsonObject integration = J.o(patch, "integ");
            J.allow(integration, "ioffice", "sign", "zalo", "email", "sms");
            for (var field : integration.entrySet())
                J.check(Set.of("Chưa kết nối").contains(field.getValue().getAsString()),
                    400, "VALIDATION", "Chưa có kết nối nào được thiết lập.");
        }
        if (patch.has("dueDefault")) {
            J.allow(J.o(patch, "dueDefault"), "urgent", "high", "med", "low");
            for (JsonElement value : J.o(patch, "dueDefault").asMap().values())
                J.check(value.getAsInt() > 0 && value.getAsInt() < 366, 400, "VALIDATION", "Số ngày mặc định không hợp lệ.");
        }
        if (patch.has("books")) {
            J.check(J.a(patch, "books").size() == J.a(current, "books").size(), 400, "VALIDATION", "Cần giữ đủ sổ văn bản.");
            for (JsonElement raw : J.a(patch, "books")) {
                JsonObject b = raw.getAsJsonObject();
                J.allow(b, "id", "name", "next", "pattern");
                J.required(b, "name");
                JsonObject old = null;
                for (JsonElement previous : J.a(current, "books"))
                    if (J.s(previous.getAsJsonObject(), "id").equals(J.s(b, "id"))) old = previous.getAsJsonObject();
                J.check(old != null && J.n(b, "next") >= J.n(old, "next"), 400, "VALIDATION", "Không được lùi số sổ văn bản.");
            }
        }
        for (var field : patch.entrySet()) {
            if (field.getValue().isJsonObject()) {
                JsonObject destination = J.o(current, field.getKey());
                for (var nested : field.getValue().getAsJsonObject().entrySet())
                    destination.add(nested.getKey(), nested.getValue().deepCopy());
            } else current.add(field.getKey(), field.getValue().deepCopy());
        }
        return current;
    }

    // Bật hoặc tắt một công tắc của xã
    JsonElement setOrgSwitch(JsonObject u, String key, boolean on) {
        J.check(s.has(u, "orgSettings", null), 403, "FORBIDDEN", "Bạn chưa có quyền sửa cài đặt của đơn vị.");
        JsonObject org = J.o(J.o(s.state(), "orgSettings"), s.tenant(u));
        switch (key) {
            case "remindOn", "escalateLate", "remindDocs" -> org.addProperty(key, on);
            case "assistant" -> J.o(org, "ai").addProperty(key, on);
            default -> throw new ApiError(400, "VALIDATION", "Công tắc không được hỗ trợ.");
        }
        return new JsonPrimitive(on);
    }

    // Nhắc hạn chung của xã có đang bật mục này không
    boolean orgReminds(String tenantId, String key) {
        JsonObject org = J.o(J.o(s.state(), "orgSettings"), tenantId);
        return J.b(org, "remindOn") && J.b(org, key);
    }

    // Thêm xã hoặc sửa thông tin xã
    JsonElement commune(JsonObject u, String action, JsonArray args, String clientId) {
        J.check(s.has(u, "qtDonVi", null), 403, "FORBIDDEN", "Bạn chưa có quyền quản lý đơn vị.");
        boolean creating = action.equals("createCommune");
        JsonObject form = J.argObj(args, creating ? 0 : 1);
        J.allow(form, "name", "province", "status", "short", "display", "code", "address", "abbr", "plan");

        JsonObject commune;
        if (creating) {
            // Xã mới luôn bắt đầu ở trạng thái "Đang chuẩn bị", chưa có tài khoản nào.
            commune = J.obj("id", s.newId("xa", clientId), "name", J.required(form, "name"), "status", "preparing",
                "accounts", 0, "leaders", 0, "since", "—", "storage", "0 GB", "backup", "—", "backupOk", null,
                "version", "—", "plan", "Đang chuẩn bị, chưa tạo tài khoản");
            s.list("communes").add(commune);
        } else {
            commune = s.find("communes", J.argString(args, 0));
            J.check(commune != null, 404, "NOT_FOUND", "Không tìm thấy đơn vị.");
        }

        if (form.has("status")) {
            J.check(Set.of("active", "preparing", "paused").contains(J.s(form, "status")),
                400, "VALIDATION", "Trạng thái dịch vụ không hợp lệ.");
        }
        // Chép từng trường đã kiểm tra vào bản ghi xã.
        for (var field : form.entrySet()) {
            JsonElement value = field.getValue();
            boolean shortText = value.isJsonPrimitive() && value.getAsJsonPrimitive().isString()
                && value.getAsString().length() <= 1000;
            J.check(shortText, 400, "VALIDATION", "Thông tin đơn vị phải là văn bản ngắn.");
            commune.add(field.getKey(), value);
        }
        return commune;
    }
}
