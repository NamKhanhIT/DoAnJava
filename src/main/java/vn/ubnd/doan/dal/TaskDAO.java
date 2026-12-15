package vn.ubnd.doan.dal;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import vn.ubnd.doan.model.TaskRecord;

/** DAO CRUD bảng dbo.tasks trên SQL Server. */
public final class TaskDAO {
    private static final String COLUMNS =
        "task_id, tenant_id, ma_viec, tieu_de, mo_ta, dept_id, owner_id, assigner_id, doc_id, trang_thai, uu_tien, han_hoan_thanh";

    private final DBContext db;

    public TaskDAO(DBContext db) {
        this.db = db;
    }

    public List<TaskRecord> getAllTasks() throws SQLException {
        List<TaskRecord> list = new ArrayList<>();
        String sql = "SELECT " + COLUMNS + " FROM dbo.tasks ORDER BY han_hoan_thanh, task_id";
        try (Connection conn = db.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        }
        return list;
    }

    public TaskRecord getTaskById(String id) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM dbo.tasks WHERE task_id = ?";
        try (Connection conn = db.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setNString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    public void insertTask(TaskRecord t) throws SQLException {
        String sql = "INSERT INTO dbo.tasks (" + COLUMNS + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = db.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindInsert(ps, t);
            ps.executeUpdate();
        }
    }

    public void deleteTaskById(String id) throws SQLException {
        try (Connection conn = db.openConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM dbo.tasks WHERE task_id = ?")) {
            ps.setNString(1, id);
            ps.executeUpdate();
        }
    }

    void replaceAll(Connection conn, List<TaskRecord> tasks) throws SQLException {
        try (PreparedStatement clear = conn.prepareStatement("DELETE FROM dbo.tasks")) {
            clear.executeUpdate();
        }
        String sql = "INSERT INTO dbo.tasks (" + COLUMNS + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (TaskRecord t : tasks) {
                bindInsert(ps, t);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private static void bindInsert(PreparedStatement ps, TaskRecord t) throws SQLException {
        ps.setNString(1, trim(t.getId(), 64));
        ps.setNString(2, trim(t.getTenantId(), 64));
        ps.setNString(3, trim(t.getCode(), 64));
        ps.setNString(4, trim(t.getTitle(), 500));
        ps.setNString(5, trim(t.getDescription(), 2000));
        ps.setNString(6, trim(t.getDeptId(), 64));
        ps.setNString(7, trim(t.getOwnerId(), 64));
        ps.setNString(8, trim(t.getAssignerId(), 64));
        ps.setNString(9, trim(t.getDocId(), 64));
        ps.setNString(10, trim(t.getStatus(), 64));
        ps.setNString(11, trim(t.getPriority(), 64));
        ps.setNString(12, trim(t.getDueDate(), 64));
    }

    private static TaskRecord map(ResultSet rs) throws SQLException {
        return new TaskRecord(
            rs.getString("task_id"),
            rs.getString("tenant_id"),
            rs.getString("ma_viec"),
            rs.getString("tieu_de"),
            rs.getString("mo_ta"),
            rs.getString("dept_id"),
            rs.getString("owner_id"),
            rs.getString("assigner_id"),
            rs.getString("doc_id"),
            rs.getString("trang_thai"),
            rs.getString("uu_tien"),
            rs.getString("han_hoan_thanh")
        );
    }

    private static String trim(String value, int max) {
        if (value == null) return "";
        return value.length() <= max ? value : value.substring(0, max);
    }
}
