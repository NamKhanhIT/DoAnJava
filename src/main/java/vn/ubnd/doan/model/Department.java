package vn.ubnd.doan.model;

import com.google.gson.JsonObject;
import vn.ubnd.doan.service.J;

/** Thực thể Phòng ban chuyên môn (bảng dbo.departments). */
public class Department {
    private String id;
    private String tenantId;
    private String name;

    public Department() {}

    public Department(String id, String tenantId, String name) {
        this.id = id;
        this.tenantId = tenantId;
        this.name = name;
    }

    public static Department fromJson(JsonObject row) {
        String tenantId = J.s(row, "tenantId");
        return new Department(
            J.s(row, "id"),
            tenantId.isBlank() ? "namdan" : tenantId,
            J.s(row, "name")
        );
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
}
