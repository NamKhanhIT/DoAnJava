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

// Xác minh email nhận mã đăng nhập
class EmailCheckTest {
    private static final Path SEED = Path.of("src/main/resources/demo/seed.json");
    @TempDir Path data;
    private final UxClockTest.MutableClock clock = new UxClockTest.MutableClock();
    private WorkspaceService s;

    @BeforeEach void open() throws Exception { s = new WorkspaceService(data, SEED, true, clock); }
    @AfterEach void close() throws Exception { s.close(); }

    private static final String PASS = "DemoNamDan!2026";

    // Giữ thư lại thay vì gửi đi
    static final class FakeMail extends MailSender {
        final List<String> sent = new ArrayList<>(), htmls = new ArrayList<>();
        FakeMail() { super("k", "a@b.vn", "", ""); }
        @Override public void send(String to, String subject, String text, String html) { htmls.add(html); sent.add(to + " " + subject); }
    }

    @Test
    void loginCodeGoesToTheVerifiedAddress() throws Exception {
        JsonObject duc = login(s, "quyen.nh@namdan.example");
        FakeMail mail = new FakeMail();
        s.useMail(mail);
        rejected(403, () -> s.sendEmailCode(duc, "duc@example.com", "sai"), "phải đúng mật khẩu");
        assertFalse(s.sendEmailCode(duc, "duc@example.com", PASS).has("demoCode"));
        String code = mail.sent.get(0).replaceAll(".* (\\d{6}) là .*", "$1");
        s.confirmEmailCode(duc, code);
        JsonObject step = J.o(s.login(J.obj("email", "quyen.nh@namdan.example", "password", PASS)), "result");
        assertEquals("d***@example.com", J.s(step, "maskedEmail"));
        assertFalse(step.has("demoOtp"));
        assertTrue(mail.sent.get(1).matches("duc@example.com \\d{6} là mã đăng nhập của bạn"));
        assertTrue(mail.htmls.get(0).contains(code) && mail.htmls.get(0).contains("<img src=\"https://"), "thư có mã và logo");
        s.removeOtpEmail(duc, PASS);
        assertTrue(J.b(J.o(s.login(J.obj("email", "quyen.nh@namdan.example", "password", PASS)), "result"), "askEmail"));
    }

    // Chưa có email nhận mã: hỏi email, gửi mã thật rồi nhớ cho lần sau
    @Test
    void firstLoginAsksForARealAddress() throws Exception {
        FakeMail mail = new FakeMail();
        s.useMail(mail);
        JsonObject account = J.obj("email", "quyen.nh@namdan.example", "password", PASS);
        JsonObject step = J.o(s.login(account), "result");
        String id = J.s(step, "challengeId");
        assertFalse(step.has("demoOtp"));
        assertTrue(mail.sent.isEmpty(), "chưa có email thì chưa gửi gì");
        rejected(401, () -> s.verify(J.obj("challengeId", id, "code", "000000")), "chưa gửi mã thì không vào được");
        rejected(400, () -> s.sendLoginCode(id, "sai"), "email sai dạng");
        rejected(401, () -> s.sendLoginCode("khong-co", "quyen@example.com"), "phải qua bước mật khẩu");

        assertFalse(J.o(s.sendLoginCode(id, "Quyen@Example.com"), "result").has("demoOtp"));
        String code = mail.sent.get(0).replaceAll(".* (\\d{6}) là .*", "$1");
        assertTrue(J.b(s.verify(J.obj("challengeId", id, "code", code)), "ok"));

        JsonObject next = J.o(s.login(account), "result");
        assertFalse(next.has("askEmail"));
        assertTrue(mail.sent.get(1).startsWith("quyen@example.com "));
        rejected(409, () -> s.sendLoginCode(J.s(next, "challengeId"), "nguoi-khac@example.com"), "không đổi email ở bước đăng nhập");
    }

    @Test
    void firstLoginSendsAtMostFiveCodesAnHour() throws Exception {
        s.useMail(new FakeMail());
        String id = J.s(J.o(s.login(J.obj("email", "quyen.nh@namdan.example", "password", PASS)), "result"), "challengeId");
        for (int i = 0; i < 5; i++) s.sendLoginCode(id, "quyen@example.com");
        rejected(429, () -> s.sendLoginCode(id, "quyen@example.com"), "lần thứ 6");
    }

    @Test
    void fiveWrongCodesBlockTheRightOne() throws Exception {
        JsonObject duc = login(s, "quyen.nh@namdan.example");
        String code = J.s(s.sendEmailCode(duc, "duc@example.com", PASS), "demoCode");
        String wrong = code.equals("000000") ? "111111" : "000000";
        for (int i = 0; i < 5; i++) rejected(400, () -> s.confirmEmailCode(duc, wrong), "mã sai");
        rejected(400, () -> s.confirmEmailCode(duc, code), "sai 5 lần thì mã đúng cũng không nhận");
        String again = J.s(s.sendEmailCode(duc, "duc@example.com", PASS), "demoCode");
        clock.advance(601);
        rejected(400, () -> s.confirmEmailCode(duc, again), "quá 10 phút");
    }

    @Test
    void onlyFiveCodesAnHour() throws Exception {
        JsonObject duc = login(s, "quyen.nh@namdan.example");
        for (int i = 0; i < 5; i++) s.sendEmailCode(duc, "duc@example.com", PASS);
        rejected(429, () -> s.sendEmailCode(duc, "duc@example.com", PASS), "lần thứ 6");
        clock.advance(3601);
        s.sendEmailCode(duc, "duc@example.com", PASS);
    }
}
