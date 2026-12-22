package vn.ubnd.doan.dal;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;

/**
 * Cấu hình và cấp kết nối JDBC tới PostgreSQL (theo mẫu dal/DBContext, mở-đóng an toàn qua try-with-resources).
 *
 * Thứ tự ưu tiên đọc cấu hình:
 * 1. Biến môi trường: UBND_STORAGE, UBND_DB_URL, UBND_DB_USER, UBND_DB_PASSWORD
 * 2. Tệp cục bộ db.local.properties (không commit Git; trỏ qua UBND_DB_CONFIG / -Dubnd.db.config / thư mục gốc)
 * 3. Mặc định: localhost:5432, CSDL quanlycongvu, tài khoản postgres
 */
public class DBContext {
    public static final String DRIVER = "org.postgresql.Driver";
    public static final String LOCAL_CONFIG_FILE = "db.local.properties";
    public static final String DEFAULT_USER = "postgres";
    public static final String DEFAULT_URL = "jdbc:postgresql://localhost:5432/quanlycongvu";

    private final String url;
    private final String user;
    private final String password;

    public DBContext() {
        this(DEFAULT_URL, DEFAULT_USER, "");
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

    public static boolean isDatabaseEnabled(Map<String, String> env) {
        return isDatabaseEnabled(env, null);
    }

    /** Có dùng PostgreSQL không; false nghĩa là lưu bằng tệp JSON. */
    public static boolean isDatabaseEnabled(Map<String, String> env, Path localConfig) {
        if (env != null) {
            String storage = env.getOrDefault("UBND_STORAGE", "").trim().toLowerCase(Locale.ROOT);
            switch (storage) {
                case "json" -> { return false; }
                case "postgres", "postgresql" -> { return true; }
                case "" -> { }
                default -> throw new IllegalArgumentException("UBND_STORAGE phải là json hoặc postgres.");
            }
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
        String envPassword = env == null ? null : env.get("UBND_DB_PASSWORD");
        String url = firstNonBlank(env == null ? null : env.get("UBND_DB_URL"), props.getProperty("db.url"), null);
        String user = firstNonBlank(env == null ? null : env.get("UBND_DB_USER"), props.getProperty("db.user"), DEFAULT_USER);
        String password = envPassword != null && !envPassword.isEmpty() ? envPassword : props.getProperty("db.password", "");
        return new DBContext(url == null ? buildUrlFromProperties(props) : url, user, password);
    }

    static String buildUrlFromProperties(Properties props) {
        // Hai khóa này chỉ có trong tệp mẫu cũ của SQL Server; cổng trong tệp đó cũng không dùng được.
        if (props.containsKey("db.auth") || props.containsKey("db.instance")) {
            throw new IllegalArgumentException(
                "db.local.properties còn theo mẫu SQL Server. Chạy .\\scripts\\Setup-MemberDb.ps1 để tạo lại.");
        }
        return "jdbc:postgresql://" + firstNonBlank(props.getProperty("db.server"), null, "localhost")
            + ":" + firstNonBlank(props.getProperty("db.port"), null, "5432")
            + "/" + firstNonBlank(props.getProperty("db.database"), null, "quanlycongvu");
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

    public String user() {
        return user;
    }

    /** Mở kết nối mới để caller quản lý đóng tự động bằng try-with-resources. */
    public Connection openConnection() throws SQLException {
        try {
            Class.forName(DRIVER);
        } catch (ClassNotFoundException missing) {
            throw new SQLException("Thiếu driver PostgreSQL JDBC (" + DRIVER + ").", missing);
        }
        DriverManager.setLoginTimeout(10);
        return DriverManager.getConnection(url, user, password);
    }

    /** Chạy nhanh trong VS Code hoặc qua scripts/Setup-MemberDb.ps1 để kiểm tra kết nối PostgreSQL. */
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
