package vn.ubnd.doan.dal;

import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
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
 * Adapter lưu trữ PostgreSQL cho seam StateStore.
 * Lưu bản chụp đầy đủ vào app_snapshot và đồng thời đồng bộ nguyên tử (1 giao dịch)
 * sang 6 bảng quan hệ (communes, departments, users, documents, tasks, calendar_events) qua bộ *DAO.
 */
public final class PostgresStore implements StateStore {
    private static final String SNAPSHOT_KEY = "primary";

    private final Path attachmentDirectory;
    private final DBContext db;
    private final CommuneDAO communeDAO;
    private final UserDAO userDAO;
    private final DocumentDAO documentDAO;
    private final TaskDAO taskDAO;
    private final CalendarEventDAO calendarEventDAO;

    public PostgresStore(Path attachmentDirectory, DBContext db) throws IOException {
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
        String sql = "SELECT payload_json FROM app_snapshot WHERE snapshot_key = ?";
        try (Connection conn = db.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, SNAPSHOT_KEY);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString("payload_json") : null;
            }
        } catch (SQLException error) {
            throw new IOException("Không đọc được dữ liệu từ PostgreSQL: " + error.getMessage(), error);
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
            throw new IOException("Không lưu được dữ liệu vào PostgreSQL: " + error.getMessage(), error);
        }
    }

    /** Chỉ một lần ghi được chạy tại một thời điểm; khóa tự nhả khi giao dịch kết thúc. */
    private static void acquireAppLock(Connection conn) throws SQLException {
        try (Statement st = conn.createStatement()) {
            st.execute("SET LOCAL lock_timeout = '15s'");
            st.execute("SELECT pg_advisory_xact_lock(hashtext('ubnd_doan_snapshot'))");
        }
    }

    private static void upsertSnapshot(Connection conn, long version, String json) throws SQLException {
        String sql = "INSERT INTO app_snapshot (snapshot_key, version_no, payload_json) VALUES (?, ?, ?) "
            + "ON CONFLICT (snapshot_key) DO UPDATE SET version_no = EXCLUDED.version_no, "
            + "payload_json = EXCLUDED.payload_json, updated_at = now()";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, SNAPSHOT_KEY);
            ps.setLong(2, version);
            ps.setString(3, json);
            ps.executeUpdate();
        }
    }

    @Override
    public void close() {
        // Kết nối JDBC được đóng ngay sau từng thao tác bằng try-with-resources.
    }
}
