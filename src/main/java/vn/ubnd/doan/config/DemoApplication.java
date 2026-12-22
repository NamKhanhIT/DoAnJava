package vn.ubnd.doan.config;

import com.google.gson.JsonObject;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import vn.ubnd.doan.dal.DBContext;
import vn.ubnd.doan.dal.JsonFileStore;
import vn.ubnd.doan.dal.PostgresStore;
import vn.ubnd.doan.dal.StateStore;
import vn.ubnd.doan.service.J;
import vn.ubnd.doan.service.MailSender;
import vn.ubnd.doan.service.WorkspaceService;

@WebListener
public final class DemoApplication implements ServletContextListener {
    private WorkspaceService service;
    private ScheduledExecutorService scheduler;
    private volatile java.util.concurrent.ExecutorService bienDich;

    public static WorkspaceService service(ServletContext context) {
        return (WorkspaceService) context.getAttribute(WorkspaceService.class.getName());
    }

    @Override
    public void contextInitialized(ServletContextEvent event) {
        ServletContext context = event.getServletContext();
        try {
            String profile = System.getenv().getOrDefault("UBND_DEMO_PROFILE", "local");
            Map<String, String> accounts = switch (profile) {
                case "local" -> Map.of();
                case "vps" -> teamAccounts();
                default -> throw new IllegalArgumentException("UBND_DEMO_PROFILE phải là local hoặc vps.");
            };
            String data = System.getenv("UBND_DATA_DIR");
            if (profile.equals("vps") && (data == null || data.isBlank())) {
                throw new IllegalArgumentException("Cần cấu hình UBND_DATA_DIR khi chạy trên VPS.");
            }
            String baseProp = System.getProperty("catalina.base");
            Path catalinaBase = Path.of(baseProp == null || baseProp.isBlank() ? "." : baseProp).toAbsolutePath().normalize();
            Path directory = data == null || data.isBlank()
                ? catalinaBase.resolve("data") : Path.of(data).toAbsolutePath().normalize();
            if (directory.startsWith(catalinaBase.resolve("webapps"))) {
                throw new IllegalArgumentException("Kho dữ liệu phải nằm ngoài webapps.");
            }
            try (InputStream stream = getClass().getResourceAsStream("/demo/seed.json")) {
                if (stream == null) throw new IOException("Thiếu dữ liệu mẫu trong WAR.");
                String seed = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
                Map<String, String> env = System.getenv();
                Path localDbConfig = profile.equals("local") ? DBContext.resolveLocalConfig(env) : null;
                StateStore store = DBContext.isDatabaseEnabled(env, localDbConfig)
                    ? new PostgresStore(directory, DBContext.fromEnvironment(env, localDbConfig))
                    : new JsonFileStore(directory);
                service = WorkspaceService.withStore(store, seed, Clock.systemUTC(), accounts);
                service.useMail(MailSender.fromEnvironment(env));
            }
            context.setAttribute(WorkspaceService.class.getName(), service);
            context.setAttribute("phienBanTep", Long.toString(System.currentTimeMillis() / 1000, 36));
            scheduler = Executors.newSingleThreadScheduledExecutor(job -> {
                Thread thread = new Thread(job, "doan-reminder");
                thread.setDaemon(true);
                return thread;
            });
            scheduler.scheduleAtFixedRate(() -> {
                try {
                    service.processReminders();
                    service.processAutomaticAlerts();
                    service.processDigests();
                } catch (Exception failure) {
                    context.log("Không thể cập nhật nhắc việc.", failure);
                }
            }, 0, 30, TimeUnit.SECONDS);
            scheduler.schedule(() -> { bienDich = BienDichTrang.chayNen(context); }, 1, TimeUnit.SECONDS);
        } catch (Exception failure) {
            close(context);
            throw new IllegalStateException("Không khởi tạo được dữ liệu demo.", failure);
        }
    }

    private static Map<String, String> teamAccounts() throws IOException {
        String configured = System.getenv("UBND_TEAM_ACCOUNTS");
        if (configured == null || configured.isBlank()) {
            throw new IllegalArgumentException("Cần đường dẫn UBND_TEAM_ACCOUNTS tới tệp tài khoản thử.");
        }
        Path path = Path.of(configured);
        if (!path.isAbsolute() || Files.size(path) > 65_536) {
            throw new IllegalArgumentException("Tệp tài khoản thử cần đường dẫn tuyệt đối và tối đa 64 KiB.");
        }
        JsonObject credentials = J.GSON.fromJson(Files.readString(path, StandardCharsets.UTF_8), JsonObject.class);
        Map<String, String> accounts = new LinkedHashMap<>();
        if (credentials != null) {
            for (var entry : credentials.entrySet()) {
                if (!entry.getValue().isJsonPrimitive() || !entry.getValue().getAsJsonPrimitive().isString()) {
                    throw new IllegalArgumentException("Mỗi mã tài khoản cần một mật khẩu dạng văn bản.");
                }
                accounts.put(entry.getKey(), entry.getValue().getAsString());
            }
        }
        if (accounts.isEmpty()) throw new IllegalArgumentException("Chưa có tài khoản thử đã cấp.");
        return accounts;
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        close(event.getServletContext());
    }

    private void close(ServletContext context) {
        if (scheduler != null) scheduler.shutdownNow();
        if (bienDich != null) bienDich.shutdownNow();
        if (service != null) {
            try {
                service.close();
            } catch (IOException failure) {
                context.log("Không đóng được kho dữ liệu.", failure);
            }
        }
    }
}
