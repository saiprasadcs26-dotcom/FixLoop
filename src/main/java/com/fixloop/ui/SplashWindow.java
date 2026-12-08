package com.fixloop.ui;

import com.fixloop.ui.components.RoundedPanel;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JWindow;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

/**
 * Native-style desktop splash screen displayed immediately on launch while
 * Spring Boot initializes the local backend and database connection.
 */
public final class SplashWindow extends JWindow {

    private static volatile SplashWindow instance;
    private final JLabel statusLabel;
    private final Timer animTimer;
    private float phase = 0f;

    private SplashWindow() {
        setBackground(new Color(0, 0, 0, 0));

        RoundedPanel card = new RoundedPanel(new BorderLayout())
                .radius(16)
                .bg(Theme::asideBg)
                .border(() -> new Color(255, 255, 255, 36))
                .showcaseGlow(true);
        card.setBorder(BorderFactory.createEmptyBorder(30, 34, 28, 34));
        card.setPreferredSize(new Dimension(410, 224));

        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));

        JLabel mark = new JLabel(new VectorIcon(VectorIcon.Kind.LOGO_MARK, 42, Color.WHITE));
        mark.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel title = new JLabel("FixLoop");
        title.setFont(Theme.fontBold(24));
        title.setForeground(Color.WHITE);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel sub = new JLabel("Warranty & Repair Operations");
        sub.setFont(Theme.font(13));
        sub.setForeground(Theme.asideMuted());
        sub.setAlignmentX(Component.CENTER_ALIGNMENT);

        center.add(mark);
        center.add(Box.createVerticalStrut(12));
        center.add(title);
        center.add(Box.createVerticalStrut(4));
        center.add(sub);

        JPanel bottom = new JPanel();
        bottom.setOpaque(false);
        bottom.setLayout(new BoxLayout(bottom, BoxLayout.Y_AXIS));

        JComponent progressBar = new JComponent() {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(260, 4);
            }

            @Override
            public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, 4);
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();
                g2.setColor(new Color(255, 255, 255, 28));
                g2.fill(new RoundRectangle2D.Double(0, 0, w, h, h, h));

                double barW = w * 0.34;
                double pos = (w + barW) * ((Math.sin(phase) + 1.0) / 2.0) - barW;
                g2.setClip(new RoundRectangle2D.Double(0, 0, w, h, h, h));
                g2.setColor(Theme.hex("#93B4D8"));
                g2.fill(new RoundRectangle2D.Double(pos, 0, barW, h, h, h));
                g2.dispose();
            }
        };
        progressBar.setAlignmentX(Component.CENTER_ALIGNMENT);

        statusLabel = new JLabel("Starting FixLoop…");
        statusLabel.setFont(Theme.font(12));
        statusLabel.setForeground(Theme.asideMuted());
        statusLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        bottom.add(progressBar);
        bottom.add(Box.createVerticalStrut(10));
        bottom.add(statusLabel);

        card.add(center, BorderLayout.CENTER);
        card.add(bottom, BorderLayout.SOUTH);

        setContentPane(card);
        pack();
        setLocationRelativeTo(null);

        animTimer = new Timer(24, e -> {
            phase += 0.08f;
            progressBar.repaint();
        });
    }

    public static void showSplash() {
        if (java.awt.GraphicsEnvironment.isHeadless()) return;
        SwingUtilities.invokeLater(() -> {
            if (instance == null) {
                instance = new SplashWindow();
            }
            instance.animTimer.start();
            instance.setVisible(true);
            instance.toFront();
        });
    }

    public static void hideSplash() {
        SwingUtilities.invokeLater(() -> {
            if (instance != null) {
                instance.animTimer.stop();
                instance.setVisible(false);
                instance.dispose();
                instance = null;
            }
        });
    }
}
