package vn.ubnd.doan.dal;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import vn.ubnd.doan.model.TaskRecord;

/** DAO CRUD bảng tasks trên PostgreSQL. */
public final class TaskDAO {
    private static final String COLUMNS =
        "task_id, tenant_id, ma_viec, tieu_de, mo_ta, dept_id, owner_id, assigner_id, doc_id, trang_thai, uu_tien, han_hoan_thanh";

    private final DBContext db;

    public TaskDAO(DBContext db) {
        this.db = db;
    }

    public List<TaskRecord> getAllTasks() throws SQLException {
        List<TaskRecord> list = new ArrayList<>();
        String sql = "SELECT " + COLUMNS + " FROM tasks ORDER BY han_hoan_thanh, task_id";
        try (Connection conn = db.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        }
        return list;
    }

    public TaskRecord getTaskById(String id) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM tasks WHERE task_id = ?";
        try (Connection conn = db.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    public void insertTask(TaskRecord t) throws SQLException {
        String sql = "INSERT INTO tasks (" + COLUMNS + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = db.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindInsert(ps, t);
            ps.executeUpdate();
        }
    }

    public void deleteTaskById(String id) throws SQLException {
        try (Connection conn = db.openConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM tasks WHERE task_id = ?")) {
            ps.setString(1, id);
            ps.executeUpdate();
        }
    }

    void replaceAll(Connection conn, List<TaskRecord> tasks) throws SQLException {
        try (PreparedStatement clear = conn.prepareStatement("DELETE FROM tasks")) {
            clear.executeUpdate();
        }
        String sql = "INSERT INTO tasks (" + COLUMNS + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (TaskRecord t : tasks) {
                bindInsert(ps, t);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private static void bindInsert(PreparedStatement ps, TaskRecord t) throws SQLException {
        ps.setString(1, SqlText.cut(t.getId(), 64));
        ps.setString(2, SqlText.cut(t.getTenantId(), 64));
        ps.setString(3, SqlText.cut(t.getCode(), 64));
        ps.setString(4, SqlText.cut(t.getTitle(), 500));
        ps.setString(5, SqlText.cut(t.getDescription(), 2000));
        ps.setString(6, SqlText.cut(t.getDeptId(), 64));
        ps.setString(7, SqlText.cut(t.getOwnerId(), 64));
        ps.setString(8, SqlText.cut(t.getAssignerId(), 64));
        ps.setString(9, SqlText.cut(t.getDocId(), 64));
        ps.setString(10, SqlText.cut(t.getStatus(), 64));
        ps.setString(11, SqlText.cut(t.getPriority(), 64));
        ps.setString(12, SqlText.cut(t.getDueDate(), 64));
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
}
