package vn.ubnd.doan.model;

import com.google.gson.JsonObject;
import vn.ubnd.doan.service.J;

/** Thực thể Cán bộ / Tài khoản sử dụng (bảng dbo.users). */
public class UserAccount {
    private String id;
    private String tenantId;
    private String deptId;
    private String name;
    private String title;
    private String role;
    private String email;
    private String phone;
    private String status;
    private int color;

    public UserAccount() {}

    public UserAccount(String id, String tenantId, String deptId, String name, String title,
            String role, String email, String phone, String status, int color) {
        this.id = id;
        this.tenantId = tenantId;
        this.deptId = deptId;
        this.name = name;
        this.title = title;
        this.role = role;
        this.email = email;
        this.phone = phone;
        this.status = status;
        this.color = color;
    }

    public static UserAccount fromJson(JsonObject row) {
        String tenant = J.s(row, "tenantId");
        if (tenant.isBlank()) tenant = J.s(row, "commune");
        return new UserAccount(
            J.s(row, "id"),
            tenant,
            J.s(row, "dept"),
            J.s(row, "name"),
            J.s(row, "title"),
            J.s(row, "role"),
            J.s(row, "email"),
            J.s(row, "phone"),
            J.s(row, "status").isBlank() ? "active" : J.s(row, "status"),
            (int) J.n(row, "color")
        );
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getDeptId() { return deptId; }
    public void setDeptId(String deptId) { this.deptId = deptId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public int getColor() { return color; }
    public void setColor(int color) { this.color = color; }
}
