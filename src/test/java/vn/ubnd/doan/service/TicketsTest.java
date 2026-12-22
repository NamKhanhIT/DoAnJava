package vn.ubnd.doan.service;

import static org.junit.jupiter.api.Assertions.*;
import static vn.ubnd.doan.service.UxClockTest.command;
import static vn.ubnd.doan.service.UxClockTest.login;
import static vn.ubnd.doan.service.UxClockTest.rejected;

import com.google.gson.*;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

// Yêu cầu hỗ trợ và góp ý
class TicketsTest {
    private static final Path SEED = Path.of("src/main/resources/demo/seed.json");
    @TempDir Path data;
    private final UxClockTest.MutableClock clock = new UxClockTest.MutableClock();
    private WorkspaceService s;

    @BeforeEach void open() throws Exception { s = new WorkspaceService(data, SEED, true, clock); }
    @AfterEach void close() throws Exception { s.close(); }

    private String send(JsonObject who, String kind, String type) throws Exception {
        return J.s(command(s, who, "createTicket", J.obj("kind", kind, "type", type, "level", "high", "title", "Không mở được tệp", "body", "Bấm vào thì báo lỗi")).getAsJsonObject(), "id");
    }
    private JsonObject ticket(JsonObject who, String id) {
        for (JsonElement raw : J.a(J.o(s.workspaceResult(who), "workspace"), "tickets")) if (J.s(raw.getAsJsonObject(), "id").equals(id)) return raw.getAsJsonObject();
        return null;
    }
    private long notes(JsonObject who, String id) {
        return J.a(J.o(s.workspaceResult(who), "workspace"), "notifs").asList().stream().filter(n -> J.s(J.o(n.getAsJsonObject(), "target"), "id").equals(id)).count();
    }

    private void attach(JsonObject who, String id, byte[] image) throws Exception {
        s.attachFile(who, J.obj("contextType", "ticket", "contextId", id, "name", "loi.png", "contentBase64", Base64.getEncoder().encodeToString(image)));
    }

    @Test
    void supportGoesBackAndForthUntilRated() throws Exception {
        JsonObject duc = login(s, "quyen.nh@namdan.example"), admin = login(s, "hanhchinhso@pmcv.com");
        String id = send(duc, "support", "error");
        assertEquals("2026-10-29T12:30", J.s(ticket(duc, id), "replyDue").substring(0, 16));
        assertEquals(1, notes(admin, id));
        rejected(400, () -> command(s, admin, "replyTicket", id, J.obj("text", "", "status", "waiting")), "chờ trả lời phải có nội dung");
        command(s, admin, "replyTicket", id, J.obj("text", "Tệp tên gì?", "status", "waiting"));
        assertEquals("ad1", J.s(ticket(admin, id), "handler"));
        assertEquals(1, notes(duc, id));
        rejected(409, () -> command(s, duc, "rateTicket", id, 5, ""), "chưa xử lý xong thì chưa chấm");
        command(s, duc, "replyTicket", id, J.obj("text", "Tệp bản scan"));
        assertEquals("doing", J.s(ticket(duc, id), "status"));
        command(s, admin, "replyTicket", id, J.obj("text", "Đã sửa", "status", "solved"));
        command(s, duc, "rateTicket", id, 4, "Nhanh");
        assertEquals("closed", J.s(ticket(admin, id), "status"));
        assertEquals(4, J.n(ticket(admin, id), "stars"));
        rejected(409, () -> command(s, duc, "replyTicket", id, J.obj("text", "Nữa")), "đã đóng");
    }

    @Test
    void onlyTheRightPeopleSeeATicket() throws Exception {
        JsonObject duc = login(s, "quyen.nh@namdan.example"), tam = login(s, "truc.ptt@namdan.example"), hoa = login(s, "khanh.nn@namdan.example");
        String help = send(duc, "support", "error"), idea = send(duc, "feedback", "complaint");
        assertNull(ticket(tam, help));
        assertNotNull(ticket(hoa, help), "người có quyền cho xem dữ liệu thấy yêu cầu của cả xã");
        assertNull(ticket(hoa, idea), "phản ánh chỉ người gửi và quản trị thấy");
        rejected(404, () -> command(s, tam, "replyTicket", help, J.obj("text", "Chen vào")), "người ngoài");
        rejected(403, () -> command(s, hoa, "replyTicket", help, J.obj("text", "", "status", "closed")), "chỉ người gửi được đóng");
    }

    @Test
    void feedbackAdminCannotReachSupport() throws Exception {
        JsonObject root = login(s, "hanhchinhso@pmcv.com"), duc = login(s, "quyen.nh@namdan.example");
        JsonObject gopY = NewPermissionsTest.secondAdmin(s, root, "hai@dev.example");
        command(s, root, "createGrant", J.obj("to", NewPermissionsTest.id(s, gopY), "title", "Góp ý", "perms", List.of("qtGopY"), "dept", "*", "start", "2026-10-29", "end", "2026-11-30", "regrant", false, "reason", "Phân công"));
        String help = send(duc, "support", "error"), idea = send(duc, "feedback", "idea");
        byte[] png = {(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10, 0, 0, 0, 0, 0, 0, 0, 0};
        attach(duc, help, png);
        String file = J.s(J.a(ticket(duc, help), "files").get(0).getAsJsonObject(), "id");
        assertNull(ticket(gopY, help));
        assertNotNull(ticket(gopY, idea));
        rejected(404, () -> s.download(gopY, file), "không tải được ảnh của phiếu hỗ trợ");
        assertNotNull(s.download(root, file));
        rejected(404, () -> command(s, gopY, "replyTicket", help, J.obj("text", "Thử")), "không trả lời được");
        rejected(400, () -> command(s, root, "assignTicket", help, NewPermissionsTest.id(s, gopY)), "không giao cho người thiếu quyền");
        rejected(403, () -> attach(duc, help, png), "chỉ một ảnh");
    }

    @Test
    void dataAccessIsAskedInsideTheTicketAndEndsWithIt() throws Exception {
        JsonObject duc = login(s, "quyen.nh@namdan.example"), hoa = login(s, "khanh.nn@namdan.example"), admin = login(s, "hanhchinhso@pmcv.com");
        String id = send(duc, "support", "data");
        String request = J.s(command(s, admin, "adminRequest", J.obj("commune", "nd", "reason", "Kiểm tra số liệu", "scopeReq", List.of("Báo cáo điều hành (chỉ xem)"), "durReq", "2 giờ", "ticket", id)).getAsJsonObject(), "id");
        rejected(403, () -> command(s, duc, "communeDecide", request, "grant", List.of("Báo cáo điều hành (chỉ xem)"), 1), "người gửi chưa có quyền cho xem");
        command(s, hoa, "communeDecide", request, "grant", List.of("Báo cáo điều hành (chỉ xem)"), 1);
        assertNotNull(s.readSupportData(admin, request, "Báo cáo điều hành (chỉ xem)"));
        command(s, duc, "replyTicket", id, J.obj("text", "", "status", "closed"));
        rejected(403, () -> s.readSupportData(admin, request, "Báo cáo điều hành (chỉ xem)"), "đóng phiếu là hết quyền xem");
    }
}
