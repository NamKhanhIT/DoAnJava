package vn.ubnd.doan.dal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import vn.ubnd.doan.service.J;
import vn.ubnd.doan.service.WorkspaceService;

/** Kiểm tra cấu hình DBContext và tính thay thế được của seam StateStore. */
class DBContextTest {
    private static final Path SEED = Path.of("src/main/resources/demo/seed.json");
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-25T02:15:00Z"), ZoneOffset.UTC);

    @TempDir
    Path tempDir;

    @Test
    void detectsSqlServerToggleFromEnvironment() {
        assertFalse(DBContext.isSqlServerEnabled(Map.of()));
        assertTrue(DBContext.isSqlServerEnabled(Map.of("UBND_STORAGE", "sqlserver")));
        assertTrue(DBContext.isSqlServerEnabled(Map.of("UBND_STORAGE", "mssql")));
        assertTrue(DBContext.isSqlServerEnabled(Map.of("UBND_DB_URL", "jdbc:sqlserver://localhost:1433;databaseName=QuanLyCongVu")));
        assertFalse(DBContext.isSqlServerEnabled(Map.of(
            "UBND_STORAGE", "json",
            "UBND_DB_URL", "jdbc:sqlserver://localhost:1433;databaseName=QuanLyCongVu")));
    }

    @Test
    void resolvesDefaultAndCredentialedDbConfig() {
        DBContext local = DBContext.fromEnvironment(Map.of());
        assertEquals(DBContext.DEFAULT_URL, local.url());
        assertFalse(local.usesCredentials());

        DBContext remote = DBContext.fromEnvironment(Map.of(
            "UBND_DB_URL", "jdbc:sqlserver://db.internal:1433;databaseName=QuanLyCongVu;encrypt=true",
            "UBND_DB_USER", "doan_app",
            "UBND_DB_PASSWORD", "secret"));
        assertEquals("jdbc:sqlserver://db.internal:1433;databaseName=QuanLyCongVu;encrypt=true", remote.url());
        assertTrue(remote.usesCredentials());
    }

    @Test
    void readsDbLocalPropertiesWithEnvOverridePriority() throws Exception {
        Path config = tempDir.resolve("db.local.properties");
        Files.writeString(config, """
            db.enabled=true
            db.server=127.0.0.1
            db.port=1434
            db.database=QuanLyCongVu_TV1
            db.auth=sql
            db.user=sa
            db.password=LocalPass!1
            """, StandardCharsets.UTF_8);

        assertTrue(DBContext.isSqlServerEnabled(Map.of(), config));
        assertFalse(DBContext.isSqlServerEnabled(Map.of("UBND_STORAGE", "json"), config));

        DBContext fromFile = DBContext.fromEnvironment(Map.of(), config);
        assertEquals(
            "jdbc:sqlserver://127.0.0.1:1434;databaseName=QuanLyCongVu_TV1;encrypt=true;trustServerCertificate=true",
            fromFile.url());
        assertTrue(fromFile.usesCredentials());

        // Biến môi trường phải ghi đè được db.local.properties
        DBContext envOverride = DBContext.fromEnvironment(
            Map.of("UBND_DB_URL", "jdbc:sqlserver://override:1433;databaseName=OverrideDb"),
            config);
        assertEquals("jdbc:sqlserver://override:1433;databaseName=OverrideDb", envOverride.url());
    }

    @Test
    void buildsNamedInstanceWindowsAuthUrlFromLocalProperties() throws Exception {
        Path config = tempDir.resolve("db.express.properties");
        Files.writeString(config, """
            db.enabled=false
            db.server=localhost
            db.instance=SQLEXPRESS
            db.port=
            db.database=QuanLyCongVu
            db.auth=windows
            """, StandardCharsets.UTF_8);

        assertFalse(DBContext.isSqlServerEnabled(Map.of(), config));
        assertTrue(DBContext.isSqlServerEnabled(Map.of("UBND_STORAGE", "sqlserver"), config));

        DBContext express = DBContext.fromEnvironment(Map.of(), config);
        assertEquals(
            "jdbc:sqlserver://localhost;instanceName=SQLEXPRESS;databaseName=QuanLyCongVu;integratedSecurity=true;encrypt=true;trustServerCertificate=true",
            express.url());
        assertFalse(express.usesCredentials());
    }

    @Test
    void workspaceServiceWorksThroughAlternateInMemoryStoreAdapter() throws Exception {
        String seed = Files.readString(SEED, StandardCharsets.UTF_8);
        InMemoryStore memoryStore = new InMemoryStore(tempDir);

        try (WorkspaceService service = WorkspaceService.withStore(memoryStore, seed, CLOCK, Map.of())) {
            assertTrue(memoryStore.saves.get() >= 1);
            assertNotNull(memoryStore.payload);
            JsonObject login = service.login(J.obj("email", "lan.ttm@namdan.example", "password", "DemoNamDan!2026"));
            assertTrue(J.b(login, "ok"));
        }
        // Không ghi state.json ra ổ đĩa khi chạy bằng in-memory adapter
        assertFalse(Files.exists(tempDir.resolve("state.json")));
    }

    private static final class InMemoryStore implements StateStore {
        private final Path dir;
        private final AtomicInteger saves = new AtomicInteger();
        private String payload;

        InMemoryStore(Path dir) { this.dir = dir; }
        @Override public Path directory() { return dir; }
        @Override public String load() { return payload; }
        @Override public void save(String json) { payload = json; saves.incrementAndGet(); }
        @Override public void close() {}
    }
}
