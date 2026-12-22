package vn.ubnd.doan.service;

import com.google.gson.JsonObject;
import java.io.IOException;
import java.io.Reader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Properties;

// Gửi thư qua dịch vụ email bằng HTTP
public class MailSender {
    public static final String LOCAL_CONFIG_FILE = "mail.local.properties";
    private static final String DEFAULT_URL = "https://api.brevo.com/v3/smtp/email";

    // Hộp thư chỉ hiện được ảnh có địa chỉ công khai
    private static final String DEFAULT_LOGO =
        "https://raw.githubusercontent.com/NamKhanhIT/DoAnJava/namkhanh/giaodienmoi/src/main/webapp/assets/img/logo-mail.png";

    private final String key, from, name, url, logo;

    public MailSender(String key, String from, String name, String url) { this(key, from, name, url, ""); }

    public MailSender(String key, String from, String name, String url, String logo) {
        this.key = key.trim();
        this.from = from.trim();
        this.name = name.isBlank() ? "Hành chính số" : name.trim();
        this.url = url.isBlank() ? DEFAULT_URL : url.trim();
        this.logo = logo.isBlank() ? DEFAULT_LOGO : logo.trim();
    }

    // Đọc biến môi trường trước, sau đó tới tệp mail.local.properties
    public static MailSender fromEnvironment(Map<String, String> env) throws IOException {
        Properties props = new Properties();
        String configured = env.getOrDefault("UBND_MAIL_CONFIG", "");
        Path file = Path.of(configured.isBlank() ? LOCAL_CONFIG_FILE : configured.trim());
        if (Files.isRegularFile(file)) {
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) { props.load(reader); }
        }
        return new MailSender(env.getOrDefault("UBND_MAIL_KEY", props.getProperty("mail.key", "")),
            env.getOrDefault("UBND_MAIL_FROM", props.getProperty("mail.from", "")),
            env.getOrDefault("UBND_MAIL_NAME", props.getProperty("mail.name", "")),
            env.getOrDefault("UBND_MAIL_URL", props.getProperty("mail.url", "")),
            env.getOrDefault("UBND_MAIL_LOGO", props.getProperty("mail.logo", "")));
    }

    // Đã điền khóa và địa chỉ gửi chưa
    public boolean ready() { return !key.isBlank() && !from.isBlank(); }

    String logo() { return logo; }

    // Nói rõ vì sao dịch vụ thư từ chối, để người cài đặt biết chỗ cần sửa
    static String loi(int status, String body) {
        String chu = body.toLowerCase(java.util.Locale.ROOT);
        if (chu.contains("ip address") || chu.contains("unrecognised ip"))
            return "Dịch vụ thư chặn địa chỉ mạng của máy này. Hãy cho phép địa chỉ đó trong phần bảo mật của dịch vụ.";
        if (status == 401) return "Khóa mail.key không đúng hoặc đã bị xóa.";
        if (chu.contains("sender")) return "Địa chỉ mail.from chưa được xác minh ở dịch vụ thư.";
        if (status == 402 || status == 429) return "Đã hết lượt gửi thư, hãy thử lại sau.";
        return "Dịch vụ thư trả mã " + status + ".";
    }

    public void send(String to, String subject, String text, String html) throws IOException {
        if (key.startsWith("xsmtpsib-"))
            throw new IOException("mail.key đang là khóa SMTP (xsmtpsib-). Hãy tạo khóa API (xkeysib-) rồi thay vào tệp " + LOCAL_CONFIG_FILE + ".");
        JsonObject body = J.obj("sender", Map.of("name", name, "email", from), "to", List.of(Map.of("email", to)),
            "subject", subject, "textContent", text, "htmlContent", html);
        HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(10))
            .header("api-key", key).header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(J.GSON.toJson(body))).build();
        try (HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build()) {
            HttpResponse<String> answer = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (answer.statusCode() / 100 != 2) throw new IOException(loi(answer.statusCode(), answer.body()));
        } catch (InterruptedException stopped) {
            Thread.currentThread().interrupt();
            throw new IOException("Việc gửi thư bị dừng.", stopped);
        }
    }
}
