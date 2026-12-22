package vn.ubnd.doan.dal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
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
    void detectsDatabaseToggleFromEnvironment() {
        assertFalse(DBContext.isDatabaseEnabled(Map.of()));
        assertTrue(DBContext.isDatabaseEnabled(Map.of("UBND_STORAGE", "postgres")));
        assertTrue(DBContext.isDatabaseEnabled(Map.of("UBND_STORAGE", "PostgreSQL")));
        assertTrue(DBContext.isDatabaseEnabled(Map.of("UBND_DB_URL", "jdbc:postgresql://localhost:5432/quanlycongvu")));
        assertFalse(DBContext.isDatabaseEnabled(Map.of(
            "UBND_STORAGE", "json",
            "UBND_DB_URL", "jdbc:postgresql://localhost:5432/quanlycongvu")));
    }

    @Test
    void rejectsUnknownStorageInsteadOfSilentlyUsingJson() {
        assertThrows(IllegalArgumentException.class,
            () -> DBContext.isDatabaseEnabled(Map.of("UBND_STORAGE", "sqlserver")));
    }

    @Test
    void resolvesDefaultAndEnvironmentConfig() {
        DBContext local = DBContext.fromEnvironment(Map.of());
        assertEquals("jdbc:postgresql://localhost:5432/quanlycongvu", local.url());
        assertEquals("postgres", local.user());

        DBContext remote = DBContext.fromEnvironment(Map.of(
            "UBND_DB_URL", "jdbc:postgresql://127.0.0.1:5432/doan",
            "UBND_DB_USER", "doan",
            "UBND_DB_PASSWORD", "secret"));
        assertEquals("jdbc:postgresql://127.0.0.1:5432/doan", remote.url());
        assertEquals("doan", remote.user());
    }

    @Test
    void readsDbLocalPropertiesWithEnvOverridePriority() throws Exception {
        Path config = tempDir.resolve("db.local.properties");
        Files.writeString(config, """
            db.enabled=true
            db.server=127.0.0.1
            db.port=5433
            db.database=quanlycongvu_tv1
            db.user=tv1
            db.password=LocalPass!1
            """, StandardCharsets.UTF_8);

        assertTrue(DBContext.isDatabaseEnabled(Map.of(), config));
        assertFalse(DBContext.isDatabaseEnabled(Map.of("UBND_STORAGE", "json"), config));

        DBContext fromFile = DBContext.fromEnvironment(Map.of(), config);
        assertEquals("jdbc:postgresql://127.0.0.1:5433/quanlycongvu_tv1", fromFile.url());
        assertEquals("tv1", fromFile.user());

        // Biến môi trường phải ghi đè được db.local.properties
        DBContext envOverride = DBContext.fromEnvironment(
            Map.of("UBND_DB_URL", "jdbc:postgresql://override:5432/khac"), config);
        assertEquals("jdbc:postgresql://override:5432/khac", envOverride.url());
    }

    @Test
    void explainsHowToReplaceOldSqlServerConfig() throws Exception {
        Path config = tempDir.resolve("db.old.properties");
        Files.writeString(config, """
            db.enabled=true
            db.server=localhost
            db.instance=
            db.port=1433
            db.auth=windows
            """, StandardCharsets.UTF_8);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
            () -> DBContext.fromEnvironment(Map.of(), config));
        assertTrue(error.getMessage().contains("Setup-MemberDb.ps1"));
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
