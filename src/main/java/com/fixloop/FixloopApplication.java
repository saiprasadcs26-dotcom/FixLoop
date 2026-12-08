package com.fixloop;

import com.fixloop.ui.FixloopSwingApp;
import com.fixloop.ui.SplashWindow;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.scheduling.annotation.EnableScheduling;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;
import java.awt.GraphicsEnvironment;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@EnableScheduling
public class FixloopApplication {

    public static void main(String[] args) {
        int port = resolvePort(args);
        if (shouldAttachToRunningServer(args, port)) {
            String baseUrl = "http://localhost:" + port;
            System.out.println("FixLoop backend already running at " + baseUrl + " — launching Swing UI.");
            FixloopSwingApp.launch(baseUrl, WindowConstants.EXIT_ON_CLOSE, () -> System.exit(0));
            return;
        }

        boolean uiEnabled = isSwingEnabled(args);
        if (uiEnabled) {
            System.setProperty("awt.useSystemAAFontSettings", "on");
            System.setProperty("swing.aatext", "true");
            SplashWindow.showSplash();
        }

        try {
            new SpringApplicationBuilder(FixloopApplication.class)
                    .headless(!uiEnabled)
                    .run(args);
        } catch (Throwable ex) {
            SplashWindow.hideSplash();
            if (uiEnabled && !GraphicsEnvironment.isHeadless()) {
                Throwable root = ex;
                while (root.getCause() != null) root = root.getCause();
                String detail = root.getMessage() != null ? root.getMessage() : ex.getClass().getSimpleName();
                SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(
                        null,
                        "Could not start FixLoop.\n\n"
                                + "Verify that MySQL Server 8.0 is running and fixloop-prod/.env is configured.\n\n"
                                + "Details: " + detail,
                        "FixLoop Startup Error",
                        JOptionPane.ERROR_MESSAGE
                ));
            }
            throw ex;
        }
    }

    private static int resolvePort(String[] args) {
        for (String arg : args) {
            if (arg.startsWith("--server.port=")) {
                try {
                    return Integer.parseInt(arg.substring("--server.port=".length()));
                } catch (NumberFormatException ignored) {
                }
            }
        }
        String envPort = System.getenv("PORT");
        if (envPort != null && !envPort.isBlank()) {
            try {
                return Integer.parseInt(envPort.trim());
            } catch (NumberFormatException ignored) {
            }
        }
        return 8080;
    }

    private static boolean isSwingEnabled(String[] args) {
        if (GraphicsEnvironment.isHeadless()) return false;
        if ("false".equalsIgnoreCase(System.getenv("SWING_UI_ENABLED"))) return false;
        for (String arg : args) {
            if ("--app.swing.enabled=false".equalsIgnoreCase(arg)) return false;
        }
        return true;
    }

    private static boolean shouldAttachToRunningServer(String[] args, int port) {
        if (!isSwingEnabled(args)) return false;
        try {
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofMillis(600))
                    .build();
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create("http://localhost:" + port + "/actuator/health"))
                    .timeout(Duration.ofMillis(800))
                    .GET()
                    .build();
            HttpResponse<String> res = client.send(req, HttpResponse.BodyHandlers.ofString());
            return res.statusCode() == 200 && res.body() != null && res.body().contains("UP");
        } catch (Exception e) {
            return false;
        }
    }
}
