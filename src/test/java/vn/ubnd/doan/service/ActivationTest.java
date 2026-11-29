package vn.ubnd.doan.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.google.gson.JsonObject;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Liên kết kích hoạt dùng được 24 giờ; quá hạn có mã lỗi riêng để hiện màn "Liên kết kích hoạt đã hết hạn". */
class ActivationTest {
    private static final Path SEED = Path.of("src/main/resources/demo/seed.json");

    @TempDir
    Path data;

    private static String invite(WorkspaceService e, String email) throws Exception {
        JsonObject creator = UxClockTest.login(e, "lan.ttm@namdan.example");
        JsonObject invited = UxClockTest.command(e, creator, "inviteUser",
            J.obj("name", "Người được mời", "email", email, "dept", "vhxh")).getAsJsonObject();
        return J.s(J.o(invited, "activation"), "token");
    }

    @Test
    void activationExpiredIsDistinct() throws Exception {
        UxClockTest.MutableClock clock = new UxClockTest.MutableClock();
        try (WorkspaceService e = new WorkspaceService(data, SEED, true, clock)) {
            String token = invite(e, "het.han@namdan.example");
            clock.advance(24 * 3600);
            ApiError expired = assertThrows(ApiError.class,
                () -> e.activate(J.obj("token", token, "password", "StrongPassword123")));
            assertEquals(410, expired.status());
            assertEquals("ACTIVATION_EXPIRED", expired.code());
            ApiError invalid = assertThrows(ApiError.class,
                () -> e.activate(J.obj("token", "khong-co-that", "password", "StrongPassword123")));
            assertEquals("INVALID_ACTIVATION", invalid.code());
        }
    }

    @Test
    void invitationStatusShowsExpiry() throws Exception {
        UxClockTest.MutableClock clock = new UxClockTest.MutableClock();
        try (WorkspaceService e = new WorkspaceService(data, SEED, true, clock)) {
            String token = invite(e, "con.han@namdan.example");
            clock.advance(24 * 3600 - 60);
            assertEquals("valid", J.s(e.invitationStatus(token), "state"));
            clock.advance(60);
            JsonObject status = e.invitationStatus(token);
            assertEquals("expired", J.s(status, "state"));
            assertEquals("con.han@namdan.example", J.s(status, "email"));
            assertEquals(24 * 3600, J.n(status, "expiresEpoch") - J.n(status, "sentEpoch"));
            assertEquals("invalid", J.s(e.invitationStatus("khong-co-that"), "state"));
        }
    }
}
