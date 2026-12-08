package vn.ubnd.doan.model;

import com.google.gson.JsonObject;
import vn.ubnd.doan.service.J;

/** Thực thể Văn bản đến và văn bản đi (bảng dbo.documents). */
public class DocumentRecord {
    private String id;
    private String tenantId;
    private String direction;
    private String docNo;
    private String title;
    private String issuer;
    private String issuedDate;
    private String dueDate;
    private String deptId;
    private String authorId;
    private String approverId;
    private String status;
    private String summary;

    public DocumentRecord() {}

    public DocumentRecord(String id, String tenantId, String direction, String docNo, String title,
            String issuer, String issuedDate, String dueDate, String deptId, String authorId,
            String approverId, String status, String summary) {
        this.id = id;
        this.tenantId = tenantId;
        this.direction = direction;
        this.docNo = docNo;
        this.title = title;
        this.issuer = issuer;
        this.issuedDate = issuedDate;
        this.dueDate = dueDate;
        this.deptId = deptId;
        this.authorId = authorId;
        this.approverId = approverId;
        this.status = status;
        this.summary = summary;
    }

    public static DocumentRecord fromJson(JsonObject row) {
        return new DocumentRecord(
            J.s(row, "id"),
            J.s(row, "tenantId").isBlank() ? "namdan" : J.s(row, "tenantId"),
            J.s(row, "dir").isBlank() ? "in" : J.s(row, "dir"),
            J.s(row, "no"),
            J.s(row, "title"),
            J.s(row, "issuer"),
            J.s(row, "date"),
            J.s(row, "due"),
            J.s(row, "dept"),
            J.s(row, "author"),
            J.s(row, "approver"),
            J.s(row, "status"),
            J.s(row, "summary")
        );
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getDirection() { return direction; }
    public void setDirection(String direction) { this.direction = direction; }
    public String getDocNo() { return docNo; }
    public void setDocNo(String docNo) { this.docNo = docNo; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getIssuer() { return issuer; }
    public void setIssuer(String issuer) { this.issuer = issuer; }
    public String getIssuedDate() { return issuedDate; }
    public void setIssuedDate(String issuedDate) { this.issuedDate = issuedDate; }
    public String getDueDate() { return dueDate; }
    public void setDueDate(String dueDate) { this.dueDate = dueDate; }
    public String getDeptId() { return deptId; }
    public void setDeptId(String deptId) { this.deptId = deptId; }
    public String getAuthorId() { return authorId; }
    public void setAuthorId(String authorId) { this.authorId = authorId; }
    public String getApproverId() { return approverId; }
    public void setApproverId(String approverId) { this.approverId = approverId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
}
