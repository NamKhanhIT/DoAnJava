package vn.ubnd.doan.model;

import com.google.gson.JsonObject;
import vn.ubnd.doan.service.J;

/** Thực thể Lịch công tác (bảng dbo.calendar_events). */
public class CalendarEvent {
    private String id;
    private String tenantId;
    private String title;
    private String description;
    private String place;
    private String hostId;
    private String startTime;
    private String endTime;
    private String status;
    private String scope;

    public CalendarEvent() {}

    public CalendarEvent(String id, String tenantId, String title, String description, String place,
            String hostId, String startTime, String endTime, String status, String scope) {
        this.id = id;
        this.tenantId = tenantId;
        this.title = title;
        this.description = description;
        this.place = place;
        this.hostId = hostId;
        this.startTime = startTime;
        this.endTime = endTime;
        this.status = status;
        this.scope = scope;
    }

    public static CalendarEvent fromJson(JsonObject row) {
        return new CalendarEvent(
            J.s(row, "id"),
            J.s(row, "tenantId").isBlank() ? "namdan" : J.s(row, "tenantId"),
            J.s(row, "title"),
            J.s(row, "desc"),
            J.s(row, "place"),
            J.s(row, "host"),
            J.s(row, "start"),
            J.s(row, "end"),
            J.s(row, "status").isBlank() ? "scheduled" : J.s(row, "status"),
            J.s(row, "scope").isBlank() ? "shared" : J.s(row, "scope")
        );
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getPlace() { return place; }
    public void setPlace(String place) { this.place = place; }
    public String getHostId() { return hostId; }
    public void setHostId(String hostId) { this.hostId = hostId; }
    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }
    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getScope() { return scope; }
    public void setScope(String scope) { this.scope = scope; }

    /** Lịch riêng tư (pham_vi = personal): chỉ chủ lịch xem được. Giá trị khác coi là lịch chung. */
    public boolean isPersonal() { return "personal".equals(scope); }
}
