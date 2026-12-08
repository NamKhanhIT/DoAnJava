package vn.ubnd.doan.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import vn.ubnd.doan.service.J;

/** Kiểm tra ánh xạ dữ liệu mẫu sang các thực thể POJO trong vn.ubnd.doan.model. */
class EntityMappingTest {
    private static final Path SEED = Path.of("src/main/resources/demo/seed.json");

    @Test
    void mapsAllCoreEntitiesFromSeedWithoutLoss() throws Exception {
        JsonObject seed = J.GSON.fromJson(Files.readString(SEED, StandardCharsets.UTF_8), JsonObject.class);

        List<Commune> communes = Views.rows(J.a(seed, "communes")).stream().map(Commune::fromJson).toList();
        List<Department> depts = Views.rows(J.a(seed, "depts")).stream().map(Department::fromJson).toList();
        List<UserAccount> users = Views.rows(J.a(seed, "users")).stream().map(UserAccount::fromJson).toList();
        List<DocumentRecord> docs = Views.rows(J.a(seed, "docs")).stream().map(DocumentRecord::fromJson).toList();
        List<TaskRecord> tasks = Views.rows(J.a(seed, "tasks")).stream().map(TaskRecord::fromJson).toList();
        List<CalendarEvent> events = Views.rows(J.a(seed, "events")).stream().map(CalendarEvent::fromJson).toList();

        assertFalse(communes.isEmpty());
        assertEquals("nd", communes.get(0).getId());
        assertFalse(depts.isEmpty());
        assertEquals("ld", depts.get(0).getId());
        assertTrue(users.size() >= 8);
        assertEquals("hoa.nv@namdan.example", users.get(0).getEmail());
        assertFalse(docs.isEmpty());
        assertEquals("in", docs.get(0).getDirection());
        assertFalse(tasks.isEmpty());
        assertEquals("CV-2610-021", tasks.get(0).getCode());
        assertFalse(events.isEmpty());
        assertEquals("scheduled", events.get(0).getStatus());
    }
}
