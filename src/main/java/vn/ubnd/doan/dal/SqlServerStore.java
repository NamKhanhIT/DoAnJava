package vn.ubnd.doan.dal;

import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import vn.ubnd.doan.model.CalendarEvent;
import vn.ubnd.doan.model.Commune;
import vn.ubnd.doan.model.Department;
import vn.ubnd.doan.model.DocumentRecord;
import vn.ubnd.doan.model.TaskRecord;
import vn.ubnd.doan.model.UserAccount;
import vn.ubnd.doan.model.Views;
import vn.ubnd.doan.service.J;

/**
 * Adapter lưu trữ SQL Server cho seam StateStore.
 * Lưu bản chụp đầy đủ vào dbo.app_snapshot và đồng thời đồng bộ nguyên tử (1 giao dịch)
 * sang 6 bảng quan hệ (communes, departments, users, documents, tasks, calendar_events) qua bộ *DAO.
 */
public final class SqlServerStore implements StateStore {
    private static final String SNAPSHOT_KEY = "primary";

    private final Path attachmentDirectory;
    private final DBContext db;
    private final CommuneDAO communeDAO;
    private final UserDAO userDAO;
    private final DocumentDAO documentDAO;
    private final TaskDAO taskDAO;
    private final CalendarEventDAO calendarEventDAO;

    public SqlServerStore(Path attachmentDirectory, DBContext db) throws IOException {
        this.attachmentDirectory = attachmentDirectory.toAbsolutePath().normalize();
        Files.createDirectories(this.attachmentDirectory);
        this.db = db;
        this.communeDAO = new CommuneDAO(db);
        this.userDAO = new UserDAO(db);
        this.documentDAO = new DocumentDAO(db);
        this.taskDAO = new TaskDAO(db);
        this.calendarEventDAO = new CalendarEventDAO(db);
    }

    @Override
    public Path directory() {
        return attachmentDirectory;
    }

    @Override
    public String load() throws IOException {
        String sql = "SELECT payload_json FROM dbo.app_snapshot WHERE snapshot_key = ?";
        try (Connection conn = db.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setNString(1, SNAPSHOT_KEY);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString("payload_json") : null;
            }
        } catch (SQLException error) {
            throw new IOException("Không đọc được dữ liệu từ SQL Server: " + error.getMessage(), error);
        }
    }

    @Override
    public void save(String json) throws IOException {
        JsonObject root = J.GSON.fromJson(json, JsonObject.class);
        long version = J.n(root, "version");
        JsonObject workspace = J.o(root, "workspace");

        List<Commune> communes = Views.rows(J.a(workspace, "communes")).stream().map(Commune::fromJson).toList();
        List<Department> departments = Views.rows(J.a(workspace, "depts")).stream().map(Department::fromJson).toList();
        List<UserAccount> users = Views.rows(J.a(workspace, "users")).stream().map(UserAccount::fromJson).toList();
        List<DocumentRecord> documents = Views.rows(J.a(workspace, "docs")).stream().map(DocumentRecord::fromJson).toList();
        List<TaskRecord> tasks = Views.rows(J.a(workspace, "tasks")).stream().map(TaskRecord::fromJson).toList();
        List<CalendarEvent> events = Views.rows(J.a(workspace, "events")).stream().map(CalendarEvent::fromJson).toList();

        try (Connection conn = db.openConnection()) {
            conn.setAutoCommit(false);
            try {
                acquireAppLock(conn);
                upsertSnapshot(conn, version, json);
                communeDAO.replaceAll(conn, communes, departments);
                userDAO.replaceAll(conn, users);
                documentDAO.replaceAll(conn, documents);
                taskDAO.replaceAll(conn, tasks);
                calendarEventDAO.replaceAll(conn, events);
                conn.commit();
            } catch (Exception failure) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackError) {
                    failure.addSuppressed(rollbackError);
                }
                if (failure instanceof SQLException sqlEx) {
                    throw sqlEx;
                }
                throw new SQLException(failure.getMessage(), failure);
            }
        } catch (SQLException error) {
            throw new IOException("Không lưu được dữ liệu vào SQL Server: " + error.getMessage(), error);
        }
    }

    private static void acquireAppLock(Connection conn) {
        try {
            String product = conn.getMetaData().getDatabaseProductName();
            if (product != null && product.toLowerCase(java.util.Locale.ROOT).contains("sql server")) {
                try (java.sql.CallableStatement cs = conn.prepareCall("{call sp_getapplock(?, ?, ?, ?, ?)}")) {
                    cs.setString(1, "ubnd_doan_snapshot");
                    cs.setString(2, "Exclusive");
                    cs.setString(3, "Transaction");
                    cs.setInt(4, 15000);
                    cs.setString(5, "dbo");
                    cs.execute();
                }
            }
        } catch (SQLException ignored) {
            // Best-effort: trên H2 hoặc tài khoản không có quyền sp_getapplock thì vẫn tiếp tục giao dịch bình thường.
        }
    }

    private static void upsertSnapshot(Connection conn, long version, String json) throws SQLException {
        String updateSql = "UPDATE dbo.app_snapshot SET version_no = ?, payload_json = ?, updated_at = SYSUTCDATETIME() WHERE snapshot_key = ?";
        try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
            ps.setLong(1, version);
            ps.setNString(2, json);
            ps.setNString(3, SNAPSHOT_KEY);
            if (ps.executeUpdate() > 0) return;
        }
        String insertSql = "INSERT INTO dbo.app_snapshot (snapshot_key, version_no, payload_json) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
            ps.setNString(1, SNAPSHOT_KEY);
            ps.setLong(2, version);
            ps.setNString(3, json);
            ps.executeUpdate();
        }
    }

    @Override
    public void close() {
        // Kết nối JDBC được đóng ngay sau từng thao tác bằng try-with-resources.
    }
}
