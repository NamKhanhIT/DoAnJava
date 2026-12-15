package vn.ubnd.doan.dal;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Map;
import java.util.Properties;

/**
 * Cấu hình và cấp kết nối JDBC tới SQL Server (theo mẫu dal/DBContext, mở-đóng an toàn qua try-with-resources).
 *
 * Thứ tự ưu tiên đọc cấu hình:
 * 1. Biến môi trường: UBND_STORAGE, UBND_DB_URL, UBND_DB_USER, UBND_DB_PASSWORD
 * 2. Tệp cục bộ db.local.properties (không commit Git; trỏ qua UBND_DB_CONFIG / -Dubnd.db.config / thư mục gốc)
 * 3. Mặc định: SQL Server localhost:1433, CSDL QuanLyCongVu, Windows Authentication
 */
public class DBContext {
    public static final String DRIVER = "com.microsoft.sqlserver.jdbc.SQLServerDriver";
    public static final String LOCAL_CONFIG_FILE = "db.local.properties";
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

    /** Tìm tệp db.local.properties nếu tồn tại (ưu tiên UBND_DB_CONFIG -> system property ubnd.db.config -> CWD). */
    public static Path resolveLocalConfig(Map<String, String> env) {
        String configured = env == null ? null : env.get("UBND_DB_CONFIG");
        if (configured == null || configured.isBlank()) {
            configured = System.getProperty("ubnd.db.config");
        }
        Path candidate = (configured != null && !configured.isBlank())
            ? Path.of(configured.trim())
            : Path.of(LOCAL_CONFIG_FILE);
        return Files.isRegularFile(candidate) ? candidate.toAbsolutePath().normalize() : null;
    }

    public static boolean isSqlServerEnabled(Map<String, String> env) {
        return isSqlServerEnabled(env, null);
    }

    public static boolean isSqlServerEnabled(Map<String, String> env, Path localConfig) {
        if (env != null) {
            String storage = env.getOrDefault("UBND_STORAGE", "").trim().toLowerCase();
            if (storage.equals("json")) return false;
            if (storage.equals("sqlserver") || storage.equals("mssql")) return true;
            String url = env.get("UBND_DB_URL");
            if (url != null && !url.isBlank()) return true;
        }
        Properties props = loadProperties(localConfig);
        return "true".equalsIgnoreCase(props.getProperty("db.enabled", "").trim());
    }

    public static DBContext fromEnvironment(Map<String, String> env) {
        return fromEnvironment(env, null);
    }

    public static DBContext fromEnvironment(Map<String, String> env, Path localConfig) {
        Properties props = loadProperties(localConfig);
        String envUrl = env == null ? null : env.get("UBND_DB_URL");
        String envUser = env == null ? null : env.get("UBND_DB_USER");
        String envPassword = env == null ? null : env.get("UBND_DB_PASSWORD");

        String resolvedUrl = firstNonBlank(envUrl, props.getProperty("db.url"), null);
        boolean integrated = resolvedUrl != null && resolvedUrl.toLowerCase(java.util.Locale.ROOT).contains("integratedsecurity=true");
        String user = integrated && (envUser == null || envUser.isBlank()) ? "" : firstNonBlank(envUser, props.getProperty("db.user"), "");
        String password = integrated && (envPassword == null || envPassword.isEmpty())
            ? ""
            : ((envPassword != null && !envPassword.isEmpty())
                ? envPassword
                : props.getProperty("db.password", ""));
        if (resolvedUrl == null) {
            resolvedUrl = hasStructuredKeys(props)
                ? buildUrlFromProperties(props, user)
                : DEFAULT_URL;
        }
        return new DBContext(resolvedUrl, user, password);
    }

    static String buildUrlFromProperties(Properties props, String resolvedUser) {
        String server = firstNonBlank(props.getProperty("db.server"), null, "localhost");
        String instance = props.getProperty("db.instance", "").trim();
        String port = props.getProperty("db.port", "").trim();
        String database = firstNonBlank(props.getProperty("db.database"), null, "QuanLyCongVu");
        String auth = props.getProperty("db.auth", "").trim().toLowerCase();

        boolean windowsAuth = auth.isEmpty()
            ? (resolvedUser == null || resolvedUser.isBlank())
            : (auth.equals("windows") || auth.equals("integrated"));

        StringBuilder jdbc = new StringBuilder("jdbc:sqlserver://").append(server);
        if (!port.isEmpty()) {
            jdbc.append(':').append(port);
        } else if (!instance.isEmpty()) {
            jdbc.append(";instanceName=").append(instance);
        } else {
            jdbc.append(":1433");
        }
        jdbc.append(";databaseName=").append(database);
        if (windowsAuth) {
            jdbc.append(";integratedSecurity=true");
        }
        jdbc.append(";encrypt=true;trustServerCertificate=true");
        return jdbc.toString();
    }

    private static boolean hasStructuredKeys(Properties props) {
        return !props.getProperty("db.server", "").isBlank()
            || !props.getProperty("db.instance", "").isBlank()
            || !props.getProperty("db.port", "").isBlank()
            || !props.getProperty("db.database", "").isBlank()
            || !props.getProperty("db.auth", "").isBlank();
    }

    private static Properties loadProperties(Path file) {
        Properties props = new Properties();
        if (file == null || !Files.isRegularFile(file)) return props;
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            props.load(reader);
        } catch (IOException ignored) {
            return new Properties();
        }
        return props;
    }

    private static String firstNonBlank(String primary, String secondary, String fallback) {
        if (primary != null && !primary.isBlank()) return primary.trim();
        if (secondary != null && !secondary.isBlank()) return secondary.trim();
        return fallback;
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
        DriverManager.setLoginTimeout(10);
        return usesCredentials()
            ? DriverManager.getConnection(url, user, password)
            : DriverManager.getConnection(url);
    }

    /** Chạy nhanh trong VS Code hoặc qua scripts/Setup-MemberDb.ps1 để kiểm tra kết nối SQL Server. */
    public static void main(String[] args) {
        Map<String, String> env = System.getenv();
        Path localConfig = resolveLocalConfig(env);
        DBContext db = DBContext.fromEnvironment(env, localConfig);
        if (localConfig != null) {
            System.out.println("Dang doc cau hinh tu: " + localConfig);
        }
        try (Connection connection = db.openConnection()) {
            if (connection != null && !connection.isClosed()) {
                System.out.println("Ket noi thanh cong: " + db.url());
            } else {
                System.out.println("Ket noi that bai");
                System.exit(1);
            }
        } catch (SQLException error) {
            System.out.println("Ket noi that bai: " + error.getMessage());
            error.printStackTrace();
            System.exit(1);
        }
    }
}
