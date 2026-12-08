package vn.ubnd.doan.dal;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Map;

/**
 * Cấu hình và cấp kết nối JDBC tới SQL Server (theo mẫu dal/DBContext, có mở-đóng an toàn qua try-with-resources).
 *
 * Biến môi trường hỗ trợ:
 * - UBND_STORAGE=sqlserver (bật lưu SQL Server) hoặc cấu hình sẵn UBND_DB_URL
 * - UBND_DB_URL (mặc định: SQL Server localhost:1433, CSDL QuanLyCongVu, Windows Authentication)
 * - UBND_DB_USER / UBND_DB_PASSWORD (để trống nếu dùng integratedSecurity=true trên Windows)
 */
public class DBContext {
    public static final String DRIVER = "com.microsoft.sqlserver.jdbc.SQLServerDriver";
    public static final String DEFAULT_URL =
        "jdbc:sqlserver://localhost:1433;databaseName=QuanLyCongVu;"
        + "integratedSecurity=true;encrypt=true;trustServerCertificate=true";

    private final String url;
    private final String user;
    private final String password;

    public DBContext() {
        this(DEFAULT_URL, "", "");
    }

    public DBContext(String url, String user, String password) {
        this.url = (url == null || url.isBlank()) ? DEFAULT_URL : url.trim();
        this.user = user == null ? "" : user.trim();
        this.password = password == null ? "" : password;
    }

    public static boolean isSqlServerEnabled(Map<String, String> env) {
        if (env == null) return false;
        String storage = env.getOrDefault("UBND_STORAGE", "").trim().toLowerCase();
        if (storage.equals("json")) return false;
        if (storage.equals("sqlserver") || storage.equals("mssql")) return true;
        String url = env.get("UBND_DB_URL");
        return url != null && !url.isBlank();
    }

    public static DBContext fromEnvironment(Map<String, String> env) {
        if (env == null) return new DBContext();
        return new DBContext(
            env.get("UBND_DB_URL"),
            env.get("UBND_DB_USER"),
            env.get("UBND_DB_PASSWORD")
        );
    }

    public String url() {
        return url;
    }

    public boolean usesCredentials() {
        return !user.isEmpty();
    }

    /** Mở kết nối mới để caller quản lý đóng tự động bằng try-with-resources. */
    public Connection openConnection() throws SQLException {
        try {
            Class.forName(DRIVER);
        } catch (ClassNotFoundException missing) {
            throw new SQLException("Thiếu driver SQL Server JDBC (" + DRIVER + ").", missing);
        }
        return usesCredentials()
            ? DriverManager.getConnection(url, user, password)
            : DriverManager.getConnection(url);
    }

    /** Chạy nhanh trong VS Code để kiểm tra kết nối SQL Server giống mẫu Test/demo. */
    public static void main(String[] args) {
        DBContext db = DBContext.fromEnvironment(System.getenv());
        try (Connection connection = db.openConnection()) {
            if (connection != null && !connection.isClosed()) {
                System.out.println("Ket noi thanh cong: " + db.url());
            } else {
                System.out.println("Ket noi that bai");
            }
        } catch (SQLException error) {
            System.out.println("Ket noi that bai: " + error.getMessage());
            error.printStackTrace();
        }
    }
}
