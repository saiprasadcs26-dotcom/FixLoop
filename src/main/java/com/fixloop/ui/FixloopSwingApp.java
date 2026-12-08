package com.fixloop.ui;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

/**
 * Standalone Swing frontend launcher for FixLoop.
 * Connects to the Spring Boot backend (default http://localhost:8080 or --base-url=...).
 */
public final class FixloopSwingApp {

    private FixloopSwingApp() {
    }

    public static void main(String[] args) {
        String baseUrl = System.getProperty("fixloop.url", "http://localhost:8080");
        for (String arg : args) {
            if (arg.startsWith("--base-url=")) {
                baseUrl = arg.substring("--base-url=".length());
            } else if (arg.startsWith("http://") || arg.startsWith("https://")) {
                baseUrl = arg;
            }
        }
        launch(baseUrl, javax.swing.WindowConstants.EXIT_ON_CLOSE, null);
    }

    public static void launch(String baseUrl, int closeOp, Runnable onClosed) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");

        Thread.setDefaultUncaughtExceptionHandler((t, e) -> e.printStackTrace(System.err));

        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
            }
            try {
                FixloopFrame frame = new FixloopFrame(baseUrl);
                frame.setDefaultCloseOperation(closeOp);
                if (onClosed != null) {
                    frame.addWindowListener(new WindowAdapter() {
                        @Override
                        public void windowClosed(WindowEvent e) {
                            onClosed.run();
                        }
                    });
                }
                frame.setVisible(true);
                frame.toFront();
                SplashWindow.hideSplash();
            } catch (Throwable ex) {
                SplashWindow.hideSplash();
                ex.printStackTrace(System.err);
                JOptionPane.showMessageDialog(null,
                        "Failed to start FixLoop Swing UI: " + ex.getMessage(),
                        "FixLoop Error",
                        JOptionPane.ERROR_MESSAGE);
                if (onClosed != null) {
                    onClosed.run();
                }
            }
        });
    }
}
