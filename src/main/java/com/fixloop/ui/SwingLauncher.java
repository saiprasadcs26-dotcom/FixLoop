package com.fixloop.ui;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.web.servlet.context.ServletWebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import javax.swing.WindowConstants;
import java.awt.GraphicsEnvironment;

/**
 * Automatically launches the FixLoop Swing desktop window once Spring Boot is ready,
 * unless running headless (e.g. tests or Docker) or app.swing.enabled=false.
 */
@Component
public class SwingLauncher {

    private static final Logger log = LoggerFactory.getLogger(SwingLauncher.class);

    @Value("${app.swing.enabled:true}")
    private boolean swingEnabled;

    @EventListener(ApplicationReadyEvent.class)
    public void onReady(ApplicationReadyEvent event) {
        if (!swingEnabled || GraphicsEnvironment.isHeadless()) {
            SplashWindow.hideSplash();
            return;
        }
        ConfigurableApplicationContext ctx = event.getApplicationContext();
        int port = 8080;
        if (ctx instanceof ServletWebServerApplicationContext webCtx && webCtx.getWebServer() != null) {
            port = webCtx.getWebServer().getPort();
        }
        String baseUrl = "http://localhost:" + port;
        log.info("Launching FixLoop Swing UI against {}", baseUrl);
        FixloopSwingApp.launch(baseUrl, WindowConstants.DISPOSE_ON_CLOSE, () -> {
            Thread shutdown = new Thread(() -> {
                int code = SpringApplication.exit(ctx, () -> 0);
                System.exit(code);
            }, "fixloop-swing-shutdown");
            shutdown.setDaemon(false);
            shutdown.start();
        });
    }
}
