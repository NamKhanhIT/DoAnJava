package vn.ubnd.doan.dal;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import vn.ubnd.doan.model.CalendarEvent;

/** DAO CRUD bảng calendar_events trên PostgreSQL. */
public final class CalendarEventDAO {
    private static final String COLUMNS =
        "event_id, tenant_id, tieu_de, mo_ta, dia_diem, host_id, bat_dau, ket_thuc, trang_thai, pham_vi";

    private final DBContext db;

    public CalendarEventDAO(DBContext db) {
        this.db = db;
    }

    public List<CalendarEvent> getAllEvents() throws SQLException {
        List<CalendarEvent> list = new ArrayList<>();
        String sql = "SELECT " + COLUMNS + " FROM calendar_events ORDER BY bat_dau, event_id";
        try (Connection conn = db.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        }
        return list;
    }

    public CalendarEvent getEventById(String id) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM calendar_events WHERE event_id = ?";
        try (Connection conn = db.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    void replaceAll(Connection conn, List<CalendarEvent> events) throws SQLException {
        try (PreparedStatement clear = conn.prepareStatement("DELETE FROM calendar_events")) {
            clear.executeUpdate();
        }
        String sql = "INSERT INTO calendar_events (" + COLUMNS + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (CalendarEvent e : events) {
                // Cắt theo đúng độ dài cột trong database.sql: một chuỗi quá dài sẽ làm hỏng cả lô ghi.
                ps.setString(1, SqlText.cut(e.getId(), 64));
                ps.setString(2, SqlText.cut(e.getTenantId(), 64));
                ps.setString(3, SqlText.cut(e.getTitle(), 500));
                ps.setString(4, SqlText.cut(e.getDescription(), 2000));
                ps.setString(5, SqlText.cut(e.getPlace(), 255));
                ps.setString(6, SqlText.cut(e.getHostId(), 64));
                ps.setString(7, SqlText.cut(e.getStartTime(), 32));
                ps.setString(8, SqlText.cut(e.getEndTime(), 32));
                ps.setString(9, SqlText.cut(orDefault(e.getStatus(), "scheduled"), 32));
                ps.setString(10, e.isPersonal() ? "personal" : "shared");
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private static CalendarEvent map(ResultSet rs) throws SQLException {
        return new CalendarEvent(
            rs.getString("event_id"),
            rs.getString("tenant_id"),
            rs.getString("tieu_de"),
            rs.getString("mo_ta"),
            rs.getString("dia_diem"),
            rs.getString("host_id"),
            rs.getString("bat_dau"),
            rs.getString("ket_thuc"),
            rs.getString("trang_thai"),
            rs.getString("pham_vi")
        );
    }

    private static String orDefault(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }
}
