package vn.ubnd.doan.model;

import com.google.gson.JsonObject;
import vn.ubnd.doan.service.J;

/** Thực thể Công việc (bảng dbo.tasks). */
public class TaskRecord {
    private String id;
    private String tenantId;
    private String code;
    private String title;
    private String description;
    private String deptId;
    private String ownerId;
    private String assignerId;
    private String docId;
    private String status;
    private String priority;
    private String dueDate;

    public TaskRecord() {}

    public TaskRecord(String id, String tenantId, String code, String title, String description,
            String deptId, String ownerId, String assignerId, String docId,
            String status, String priority, String dueDate) {
        this.id = id;
        this.tenantId = tenantId;
        this.code = code;
        this.title = title;
        this.description = description;
        this.deptId = deptId;
        this.ownerId = ownerId;
        this.assignerId = assignerId;
        this.docId = docId;
        this.status = status;
        this.priority = priority;
        this.dueDate = dueDate;
    }

    public static TaskRecord fromJson(JsonObject row) {
        return new TaskRecord(
            J.s(row, "id"),
            J.s(row, "tenantId").isBlank() ? "namdan" : J.s(row, "tenantId"),
            J.s(row, "code"),
            J.s(row, "title"),
            J.s(row, "desc"),
            J.s(row, "dept"),
            J.s(row, "owner"),
            J.s(row, "assigner"),
            J.s(row, "doc"),
            J.s(row, "st").isBlank() ? "todo" : J.s(row, "st"),
            J.s(row, "pr").isBlank() ? "med" : J.s(row, "pr"),
            J.s(row, "due")
        );
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getDeptId() { return deptId; }
    public void setDeptId(String deptId) { this.deptId = deptId; }
    public String getOwnerId() { return ownerId; }
    public void setOwnerId(String ownerId) { this.ownerId = ownerId; }
    public String getAssignerId() { return assignerId; }
    public void setAssignerId(String assignerId) { this.assignerId = assignerId; }
    public String getDocId() { return docId; }
    public void setDocId(String docId) { this.docId = docId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }
    public String getDueDate() { return dueDate; }
    public void setDueDate(String dueDate) { this.dueDate = dueDate; }
}
