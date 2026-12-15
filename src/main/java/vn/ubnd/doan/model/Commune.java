package vn.ubnd.doan.model;

import com.google.gson.JsonObject;
import vn.ubnd.doan.service.J;

/** Thực thể Đơn vị hành chính (bảng dbo.communes). */
public class Commune {
    private String id;
    private String name;
    private String shortName;
    private String province;
    private String status;

    public Commune() {}

    public Commune(String id, String name, String shortName, String province, String status) {
        this.id = id;
        this.name = name;
        this.shortName = shortName;
        this.province = province;
        this.status = status;
    }

    public static Commune fromJson(JsonObject row) {
        String status = J.s(row, "status");
        return new Commune(
            J.s(row, "id"),
            J.s(row, "name"),
            J.s(row, "short"),
            J.s(row, "province"),
            status.isBlank() ? "active" : status
        );
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getShortName() { return shortName; }
    public void setShortName(String shortName) { this.shortName = shortName; }
    public String getProvince() { return province; }
    public void setProvince(String province) { this.province = province; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
