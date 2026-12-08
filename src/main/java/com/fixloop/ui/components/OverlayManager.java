package com.fixloop.ui.components;

import com.fixloop.ui.Theme;
import com.fixloop.ui.VectorIcon;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

/**
 * Manages the in-frame floating Toast pill (#toast) and the right-anchored
 * Slide-over Detail Drawer (.drawer + .drawer-backdrop) inside the main JFrame.
 */
public class OverlayManager {

    public enum ToastTone { NEUTRAL, OK, ERR }

    private final JFrame frame;
    private final JPanel backdrop;
    private final JPanel drawer;
    private final JLabel drawerTitle;
    private final JLabel drawerSubtitle;
    private final JPanel drawerBodyWrap;
    private final JScrollPane drawerScroll;
    private final ToastBanner toastBanner;
    private Timer toastTimer;
    private boolean drawerOpen = false;
    private int modalDepth = 0;

    public OverlayManager(JFrame frame) {
        this.frame = frame;
        JLayeredPane lp = frame.getLayeredPane();

        backdrop = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                g.setColor(Theme.backdropColor());
                g.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        backdrop.setOpaque(false);
        backdrop.setVisible(false);
        backdrop.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (drawerOpen) {
                    closeDrawer();
                }
            }
        });

        drawer = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setColor(Theme.surface());
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(Theme.border());
                g2.drawLine(0, 0, 0, getHeight());
                g2.dispose();
            }
        };
        drawer.setOpaque(false);
        drawer.setVisible(false);
        // Consume clicks on drawer so they don't bubble to backdrop
        drawer.addMouseListener(new MouseAdapter() {});

        JPanel drawerHead = new JPanel(new BorderLayout(12, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                g.setColor(Theme.border());
                g.drawLine(0, getHeight() - 1, getWidth(), getHeight() - 1);
            }
        };
        drawerHead.setOpaque(false);
        drawerHead.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        JPanel titles = new JPanel(new BorderLayout(0, 4));
        titles.setOpaque(false);
        drawerTitle = new JLabel();
        drawerTitle.setFont(Theme.fontSemi(16));
        drawerTitle.setForeground(Theme.text());
        drawerSubtitle = new JLabel();
        drawerSubtitle.setFont(Theme.font(13));
        drawerSubtitle.setForeground(Theme.muted());
        titles.add(drawerTitle, BorderLayout.NORTH);
        titles.add(drawerSubtitle, BorderLayout.CENTER);

        StyledButton closeBtn = StyledButton.iconBtn(VectorIcon.Kind.X, "Close panel");
        closeBtn.addActionListener(e -> closeDrawer());
        JPanel closeWrap = new JPanel(new BorderLayout());
        closeWrap.setOpaque(false);
        closeWrap.add(closeBtn, BorderLayout.NORTH);

        drawerHead.add(titles, BorderLayout.CENTER);
        drawerHead.add(closeWrap, BorderLayout.EAST);

        drawerBodyWrap = new JPanel(new BorderLayout());
        drawerBodyWrap.setOpaque(false);
        drawerBodyWrap.setBorder(BorderFactory.createEmptyBorder(20, 24, 24, 24));

        drawerScroll = new JScrollPane(drawerBodyWrap);
        drawerScroll.setOpaque(false);
        drawerScroll.getViewport().setOpaque(false);
        drawerScroll.setBorder(null);
        drawerScroll.getVerticalScrollBar().setUnitIncrement(16);

        drawer.add(drawerHead, BorderLayout.NORTH);
        drawer.add(drawerScroll, BorderLayout.CENTER);

        toastBanner = new ToastBanner();
        toastBanner.setVisible(false);

        lp.add(backdrop, JLayeredPane.MODAL_LAYER);
        lp.add(drawer, JLayeredPane.POPUP_LAYER);
        lp.add(toastBanner, JLayeredPane.DRAG_LAYER);

        frame.getRootPane().addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                layoutOverlays();
            }
        });
    }

    public void layoutOverlays() {
        int w = frame.getLayeredPane().getWidth();
        int h = frame.getLayeredPane().getHeight();
        backdrop.setBounds(0, 0, w, h);
        int dw = Math.min(460, Math.max(300, (int) (w * 0.92)));
        drawer.setBounds(w - dw, 0, dw, h);
        if (toastBanner.isVisible()) {
            Dimension td = toastBanner.getPreferredSize();
            toastBanner.setBounds((w - td.width) / 2, h - td.height - 24, td.width, td.height);
        }
    }

    public void openDrawer(String title, String subtitle, Component content) {
        drawerTitle.setText(title == null ? "" : title);
        drawerTitle.setForeground(Theme.text());
        drawerSubtitle.setText(subtitle == null ? "" : subtitle);
        drawerSubtitle.setForeground(Theme.muted());
        drawerSubtitle.setVisible(subtitle != null && !subtitle.isBlank());
        drawerBodyWrap.removeAll();
        drawerBodyWrap.add(content, BorderLayout.NORTH);
        drawerBodyWrap.revalidate();
        drawerBodyWrap.repaint();

        drawerOpen = true;
        backdrop.setVisible(true);
        drawer.setVisible(true);
        layoutOverlays();
        drawerScroll.getVerticalScrollBar().setValue(0);
    }

    public void closeDrawer() {
        drawerOpen = false;
        drawer.setVisible(false);
        if (modalDepth == 0) {
            backdrop.setVisible(false);
        }
    }

    public boolean isDrawerOpen() {
        return drawerOpen;
    }

    public void pushModalBackdrop() {
        modalDepth++;
        backdrop.setVisible(true);
        layoutOverlays();
    }

    public void popModalBackdrop() {
        modalDepth = Math.max(0, modalDepth - 1);
        if (modalDepth == 0 && !drawerOpen) {
            backdrop.setVisible(false);
        }
    }

    public void showToast(String message, ToastTone tone) {
        if (message == null || message.isBlank()) return;
        toastBanner.setMessage(message, tone);
        toastBanner.setVisible(true);
        layoutOverlays();
        toastBanner.repaint();
        if (toastTimer != null) {
            toastTimer.stop();
        }
        toastTimer = new Timer(2800, e -> toastBanner.setVisible(false));
        toastTimer.setRepeats(false);
        toastTimer.start();
    }

    private static class ToastBanner extends JComponent {
        private String msg = "";
        private ToastTone tone = ToastTone.NEUTRAL;

        void setMessage(String msg, ToastTone tone) {
            this.msg = msg;
            this.tone = tone == null ? ToastTone.NEUTRAL : tone;
            revalidate();
        }

        @Override
        public Dimension getPreferredSize() {
            FontMetrics fm = getFontMetrics(Theme.fontSemi(13.5f));
            int w = Math.min(540, fm.stringWidth(msg) + 38);
            return new Dimension(w, 40);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();

            Color bg;
            Color br;
            switch (tone) {
                case OK -> {
                    bg = Theme.isDark() ? Theme.hex("#14532D") : Theme.ok();
                    br = Theme.okBorder();
                }
                case ERR -> {
                    bg = Theme.isDark() ? Theme.hex("#7F1D1D") : Theme.bad();
                    br = Theme.badBorder();
                }
                default -> {
                    bg = Theme.hex("#141619");
                    br = Theme.hex("#2E343B");
                }
            }
            g2.setColor(Theme.shadowColor());
            g2.fill(new RoundRectangle2D.Double(0, 2, w - 1, h - 2, 18, 18));
            g2.setColor(bg);
            g2.fill(new RoundRectangle2D.Double(0, 0, w - 1, h - 2, 18, 18));
            g2.setColor(br);
            g2.draw(new RoundRectangle2D.Double(0.5, 0.5, w - 2, h - 3, 18, 18));

            g2.setFont(Theme.fontSemi(13.5f));
            g2.setColor(Color.WHITE);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(msg, (w - fm.stringWidth(msg)) / 2, (h - 2 - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }
}
