package vn.ubnd.doan.dal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;
import vn.ubnd.doan.service.J;
import vn.ubnd.doan.service.WorkspaceService;

/**
 * Chạy trên PostgreSQL thật khi đặt UBND_TEST_DB_URL (và _USER, _PASSWORD).
 * CSDL này bị xóa sạch trước mỗi ca nên tên phải kết thúc bằng "_test".
 */
@EnabledIfEnvironmentVariable(named = "UBND_TEST_DB_URL", matches = ".+_test(\\?.*)?")
class PostgresStoreTest {
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-25T02:15:00Z"), ZoneOffset.UTC);

    @TempDir
    Path files;

    private final DBContext db = new DBContext(
        System.getenv("UBND_TEST_DB_URL"),
        System.getenv("UBND_TEST_DB_USER"),
        System.getenv("UBND_TEST_DB_PASSWORD"));

    @BeforeEach
    void recreateTables() throws Exception {
        String schema = Files.readString(Path.of("docs/database/database.sql"), StandardCharsets.UTF_8);
        try (Connection conn = db.openConnection(); Statement st = conn.createStatement()) {
            st.execute("DROP TABLE IF EXISTS communes, departments, users, documents, tasks, calendar_events, app_snapshot");
            st.execute(schema);
            st.execute(schema); // chạy lại nhiều lần vẫn an toàn
        }
    }

    @Test
    void keepsWorkspaceAcrossRestartAndMirrorsTables() throws Exception {
        assertNull(new PostgresStore(files, db).load());
        String seed = Files.readString(Path.of("src/main/resources/demo/seed.json"), StandardCharsets.UTF_8);
        JsonObject login = J.obj("email", "lan.ttm@namdan.example", "password", "DemoNamDan!2026");

        try (WorkspaceService service = WorkspaceService.withStore(new PostgresStore(files, db), seed, CLOCK, Map.of())) {
            assertTrue(J.b(service.login(login), "ok"));
        }
        String saved = new PostgresStore(files, db).load();
        JsonObject workspace = J.o(J.GSON.fromJson(saved, JsonObject.class), "workspace");

        assertEquals(J.a(workspace, "communes").size(), new CommuneDAO(db).getAllCommunes().size());
        assertEquals(J.a(workspace, "depts").size(), new CommuneDAO(db).getAllDepartments().size());
        assertEquals(J.a(workspace, "users").size(), new UserDAO(db).getAllUsers().size());
        assertEquals(J.a(workspace, "docs").size(), new DocumentDAO(db).getAllDocuments().size());
        assertEquals(J.a(workspace, "tasks").size(), new TaskDAO(db).getAllTasks().size());
        assertEquals(J.a(workspace, "events").size(), new CalendarEventDAO(db).getAllEvents().size());

        try (WorkspaceService restarted = WorkspaceService.withStore(new PostgresStore(files, db), seed, CLOCK, Map.of())) {
            assertTrue(J.b(restarted.login(login), "ok"));
        }
    }

    @Test
    void storesVietnameseAndOversizedTextWithoutFailing() throws Exception {
        PostgresStore store = new PostgresStore(files, db);
        String filler = "x".repeat(3000);
        JsonObject task = J.obj("id", "t1", "tenantId", "namdan", "title", "Đề nghị\u0000 " + "ế".repeat(491) + "\uD83D\uDE00",
            "desc", filler, "st", filler, "pr", filler, "due", filler);
        String json = snapshot(1, task);
        store.save(json);

        assertEquals(json, store.load());
        assertEquals("Đề nghị " + "ế".repeat(491), new TaskDAO(db).getTaskById("t1").getTitle());
    }

    @Test
    void failedSaveLeavesPreviousStateUntouched() throws Exception {
        PostgresStore store = new PostgresStore(files, db);
        String first = snapshot(1, J.obj("id", "t1", "tenantId", "namdan", "title", "Bản đầu"));
        store.save(first);

        JsonObject duplicate = J.obj("id", "t2", "tenantId", "namdan", "title", "Trùng mã");
        assertThrows(IOException.class, () -> store.save(snapshot(2, duplicate, duplicate.deepCopy())));

        assertEquals(first, store.load());
        assertEquals("Bản đầu", new TaskDAO(db).getTaskById("t1").getTitle());
        assertEquals(1, version());
    }

    private long version() throws Exception {
        try (Connection conn = db.openConnection();
             ResultSet rs = conn.createStatement().executeQuery("SELECT version_no FROM app_snapshot")) {
            rs.next();
            return rs.getLong(1);
        }
    }

    private static String snapshot(long version, JsonObject... tasks) {
        JsonArray list = new JsonArray();
        for (JsonObject task : tasks) list.add(task);
        return J.GSON.toJson(J.obj("version", version, "workspace", J.obj("tasks", list)));
    }
}
