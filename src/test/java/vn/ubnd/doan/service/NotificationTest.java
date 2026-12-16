package vn.ubnd.doan.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Thông báo trong ứng dụng có đến đúng người không: lời mời họp, hủy lịch, giao việc, nộp và duyệt kết quả.
 * Chạy trên WorkspaceService thật với dữ liệu mẫu và lưu ra thư mục tạm (giống khi chạy Tomcat không có SQL Server).
 */
class NotificationTest {
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-10-29T01:30:00Z"), ZoneOffset.UTC);   // 08:30 giờ VN
    private static final Path SEED = Path.of("src/main/resources/demo/seed.json");

    @TempDir Path data;

    private static JsonObject login(WorkspaceService service, String email) throws Exception {
        JsonObject challenge = J.o(service.login(J.obj("email", email, "password", "DemoNamDan!2026", "remember", false)), "result");
        JsonObject verified = service.verify(J.obj("challengeId", J.s(challenge, "challengeId"), "code", J.s(challenge, "demoOtp")));
        return service.authenticate("ubnd_session=" + J.s(verified, "cookie"));
    }

    private static JsonElement command(WorkspaceService service, JsonObject session, String action, Object... args) throws Exception {
        return service.command(session, J.obj("action", action, "args", J.GSON.toJsonTree(args), "commandId", UUID.randomUUID().toString(),
            "expectedVersion", J.n(service.workspaceResult(session), "version"))).get("result");
    }

    /** Thông báo người này nhìn thấy, chỉ những cái trỏ tới đối tượng {@code targetId}. */
    private static List<JsonObject> inbox(WorkspaceService service, JsonObject session, String targetId) {
        return J.a(J.o(service.workspaceResult(session), "result"), "notifs").asList().stream()
            .map(JsonElement::getAsJsonObject)
            .filter(n -> J.s(J.o(n, "target"), "id").equals(targetId))
            .toList();
    }

    private static String createMeeting(WorkspaceService service, JsonObject organiser) throws Exception {
        JsonObject event = command(service, organiser, "createEvent", J.obj("title", "Họp giao ban tuần", "host", "u2",
            "att", List.of("u5", "u7"), "start", "2026-10-30T09:00", "end", "2026-10-30T10:00", "place", "Phòng họp")).getAsJsonObject();
        return J.s(event, "id");
    }

    @Test
    void invitationReachesEveryAttendeeButNotTheOrganiser() throws Exception {
        try (WorkspaceService service = new WorkspaceService(data, SEED, true, CLOCK)) {
            JsonObject lan = login(service, "lan.ttm@namdan.example");
            JsonObject duc = login(service, "duc.hm@namdan.example");
            JsonObject tam = login(service, "tam.ntt@namdan.example");
            String id = createMeeting(service, lan);

            for (JsonObject attendee : List.of(duc, tam)) {
                List<JsonObject> got = inbox(service, attendee, id);
                assertEquals(1, got.size());
                assertEquals("invite", J.s(got.get(0), "type"));
                assertEquals("Lời mời: Họp giao ban tuần", J.s(got.get(0), "title"));
                assertEquals(false, J.b(got.get(0), "read"));
            }
            assertTrue(inbox(service, lan, id).isEmpty(), "người tổ chức không tự nhận lời mời của mình");
        }
    }

    @Test
    void decliningNeedsAReasonThatOnlyTheOrganiserSees() throws Exception {
        try (WorkspaceService service = new WorkspaceService(data, SEED, true, CLOCK)) {
            JsonObject lan = login(service, "lan.ttm@namdan.example");
            JsonObject duc = login(service, "duc.hm@namdan.example");
            JsonObject tam = login(service, "tam.ntt@namdan.example");
            String id = createMeeting(service, lan);

            ApiError noReason = assertThrows(ApiError.class, () -> command(service, duc, "respond", id, "declined", "  "));
            assertEquals(400, noReason.status());
            command(service, duc, "respond", id, "declined", "Trùng lịch tiếp công dân");
            command(service, tam, "respond", id, "accepted");

            // Người chủ trì nhận thông báo cả hai phản hồi và đọc được lý do.
            List<String> titles = inbox(service, lan, id).stream().map(n -> J.s(n, "title")).toList();
            assertTrue(titles.contains("Hoàng Minh Đức từ chối: Họp giao ban tuần"), titles.toString());
            assertTrue(titles.contains("Ngô Thị Thanh Tâm tham dự: Họp giao ban tuần"), titles.toString());
            assertEquals("Trùng lịch tiếp công dân", J.s(J.o(event(service, lan, id), "respNote"), "u5"));
            // Người được mời khác không thấy lý do của Đức; Đức thấy lý do của chính mình.
            assertTrue(J.o(event(service, tam, id), "respNote").size() == 0);
            assertEquals("Trùng lịch tiếp công dân", J.s(J.o(event(service, duc, id), "respNote"), "u5"));
        }
    }

    @Test
    void personalEventStaysHiddenFromItsAttendees() throws Exception {
        try (WorkspaceService service = new WorkspaceService(data, SEED, true, CLOCK)) {
            JsonObject lan = login(service, "lan.ttm@namdan.example");
            JsonObject duc = login(service, "duc.hm@namdan.example");
            JsonObject form = J.obj("title", "Việc riêng", "host", "u2", "att", List.of("u5"), "start", "2026-10-30T09:00",
                "end", "2026-10-30T10:00", "place", "", "scope", "personal");
            String id = J.s(command(service, lan, "createEvent", form).getAsJsonObject(), "id");
            form.addProperty("title", "Việc riêng (sửa)");
            command(service, lan, "updateEvent", id, form, "");
            ApiError hidden = assertThrows(ApiError.class, () -> command(service, duc, "respond", id, "accepted"));
            assertEquals(404, hidden.status());
            command(service, lan, "cancelEvent", id, "Không cần nữa");

            assertTrue(inbox(service, duc, id).isEmpty(), "không thông báo nào lộ tiêu đề lịch cá nhân");
            assertTrue(J.a(J.o(service.workspaceResult(duc), "result"), "events").asList().stream()
                .noneMatch(e -> J.s(e.getAsJsonObject(), "id").equals(id)));
        }
    }

    @Test
    void repeatedResponseNotifiesOnceAndNewTimeClearsTheOldReason() throws Exception {
        try (WorkspaceService service = new WorkspaceService(data, SEED, true, CLOCK)) {
            JsonObject lan = login(service, "lan.ttm@namdan.example");
            JsonObject duc = login(service, "duc.hm@namdan.example");
            String id = createMeeting(service, lan);
            command(service, duc, "respond", id, "accepted");
            command(service, duc, "respond", id, "accepted");
            assertEquals(1, inbox(service, lan, id).size());
            command(service, duc, "respond", id, "declined", "Bận họp huyện");
            command(service, duc, "respond", id, "declined", "Đi công tác");
            assertEquals(3, inbox(service, lan, id).size(), "đổi lý do vẫn báo cho chủ trì");
            assertEquals(400, assertThrows(ApiError.class, () -> command(service, duc, "respond", id, "tentative")).status());

            command(service, lan, "updateEvent", id, J.obj("start", "2026-10-30T14:00", "end", "2026-10-30T15:00"), "Đổi giờ");
            assertEquals("pending", J.s(J.o(event(service, duc, id), "resp"), "u5"));
            assertTrue(J.o(event(service, duc, id), "respNote").size() == 0, "lý do cũ không còn điền sẵn");
        }
    }

    @Test
    void decliningOneMeetingDoesNotTouchTheOtherMeetings() throws Exception {
        try (WorkspaceService service = new WorkspaceService(data, SEED, true, CLOCK)) {
            JsonObject lan = login(service, "lan.ttm@namdan.example");
            JsonObject duc = login(service, "duc.hm@namdan.example");
            String first = createMeeting(service, lan);
            String second = createMeeting(service, lan);
            command(service, duc, "respond", first, "declined", "Đi công tác xã khác");
            assertEquals("declined", J.s(J.o(event(service, lan, first), "resp"), "u5"));
            assertEquals("pending", J.s(J.o(event(service, lan, second), "resp"), "u5"), "cuộc họp kia giữ nguyên Chưa phản hồi");
            assertTrue(J.o(event(service, lan, second), "respNote").size() == 0, "không có lý do ở cuộc họp kia");
        }
    }

    private static JsonObject event(WorkspaceService service, JsonObject session, String id) {
        return J.a(J.o(service.workspaceResult(session), "result"), "events").asList().stream()
            .map(JsonElement::getAsJsonObject).filter(e -> J.s(e, "id").equals(id)).findFirst().orElseThrow();
    }

    @Test
    void cancellingAMeetingTellsTheAttendees() throws Exception {
        try (WorkspaceService service = new WorkspaceService(data, SEED, true, CLOCK)) {
            JsonObject lan = login(service, "lan.ttm@namdan.example");
            JsonObject duc = login(service, "duc.hm@namdan.example");
            String id = createMeeting(service, lan);
            command(service, lan, "cancelEvent", id, "Lãnh đạo đi công tác");

            List<String> titles = inbox(service, duc, id).stream().map(n -> J.s(n, "title")).toList();
            assertEquals(List.of("Lời mời: Họp giao ban tuần", "Đã hủy lịch: Họp giao ban tuần"), titles);
        }
    }

    @Test
    void assigningSubmittingAndApprovingNotifyTheOtherSide() throws Exception {
        try (WorkspaceService service = new WorkspaceService(data, SEED, true, CLOCK)) {
            JsonObject lan = login(service, "lan.ttm@namdan.example");
            JsonObject duc = login(service, "duc.hm@namdan.example");
            String id = J.s(command(service, lan, "createTask", J.obj("title", "Báo cáo văn hóa quý IV", "owner", "u5",
                "dept", "vhxh", "due", "2026-11-05T17:00")).getAsJsonObject(), "id");
            assertEquals(List.of("Bạn được giao việc: Báo cáo văn hóa quý IV"), titles(service, duc, id));

            command(service, duc, "submitResult", id, J.obj("text", "Đã gửi báo cáo"));
            assertEquals(List.of("Chờ duyệt: Báo cáo văn hóa quý IV"), titles(service, lan, id));   // người giao việc

            command(service, lan, "approve", id, J.obj());
            assertEquals(List.of("Bạn được giao việc: Báo cáo văn hóa quý IV", "Đã duyệt hoàn thành"), titles(service, duc, id));
        }
    }

    private static List<String> titles(WorkspaceService service, JsonObject session, String id) {
        return inbox(service, session, id).stream().map(n -> J.s(n, "title")).toList();
    }

    @Test
    void notificationIsPrivateToItsRecipient() throws Exception {
        try (WorkspaceService service = new WorkspaceService(data, SEED, true, CLOCK)) {
            JsonObject lan = login(service, "lan.ttm@namdan.example");
            JsonObject duc = login(service, "duc.hm@namdan.example");
            JsonObject huy = login(service, "huy.lq@namdan.example");   // không được mời
            String id = createMeeting(service, lan);

            assertTrue(inbox(service, huy, id).isEmpty(), "người không được mời không thấy thông báo");
            String ducNotice = J.s(inbox(service, duc, id).get(0), "id");
            ApiError err = assertThrows(ApiError.class, () -> command(service, huy, "markRead", ducNotice));
            assertEquals(404, err.status);   // không đánh dấu hộ thông báo của người khác
        }
    }

    @Test
    void readStateIsSavedAndSurvivesARestart() throws Exception {
        String id;
        try (WorkspaceService service = new WorkspaceService(data, SEED, true, CLOCK)) {
            JsonObject lan = login(service, "lan.ttm@namdan.example");
            JsonObject duc = login(service, "duc.hm@namdan.example");
            id = createMeeting(service, lan);
            command(service, duc, "markRead", J.s(inbox(service, duc, id).get(0), "id"));
        }
        try (WorkspaceService service = new WorkspaceService(data, SEED, true, CLOCK)) {   // mở lại từ dữ liệu đã lưu
            JsonObject duc = login(service, "duc.hm@namdan.example");
            List<JsonObject> got = inbox(service, duc, id);
            assertEquals(1, got.size());
            assertEquals(true, J.b(got.get(0), "read"));
        }
    }
}
