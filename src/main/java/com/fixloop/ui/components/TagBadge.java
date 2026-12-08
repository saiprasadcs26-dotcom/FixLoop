package com.fixloop.ui.components;

import com.fixloop.ui.Theme;
import com.fixloop.ui.VectorIcon;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;
import java.util.function.Supplier;

/**
 * Badges, avatars, category icon boxes, lifecycle progress bars, logo lockup,
 * and the 6-node horizontal repair timeline stepper.
 */
public final class TagBadge extends JComponent {

    public enum Tone { OK, WARN, BAD, NEUTRAL, DARK_PILL }

    private final String text;
    private final Tone tone;
    private final boolean uppercase;

    public TagBadge(String text, Tone tone) {
        this(text, tone, false);
    }

    public TagBadge(String text, Tone tone, boolean uppercase) {
        this.text = text == null ? "" : text;
        this.tone = tone;
        this.uppercase = uppercase;
        setOpaque(false);
    }

    @Override
    public Dimension getPreferredSize() {
        Font f = uppercase ? Theme.fontSemi(11) : Theme.fontSemi(12);
        FontMetrics fm = getFontMetrics(f);
        return new Dimension(fm.stringWidth(text) + 20, uppercase ? 23 : 24);
    }

    @Override
    public Dimension getMaximumSize() {
        return getPreferredSize();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();

        Color bg;
        Color fg;
        Color br;
        switch (tone) {
            case OK -> { bg = Theme.okBg(); fg = Theme.ok(); br = Theme.okBorder(); }
            case WARN -> { bg = Theme.warnBg(); fg = Theme.warn(); br = Theme.warnBorder(); }
            case BAD -> { bg = Theme.badBg(); fg = Theme.bad(); br = Theme.badBorder(); }
            case DARK_PILL -> {
                bg = new Color(255, 255, 255, 20);
                fg = Theme.hex("#E2E8F0");
                br = new Color(255, 255, 255, 36);
            }
            default -> { bg = Theme.surface2(); fg = Theme.text2(); br = Theme.border(); }
        }
        g2.setColor(bg);
        g2.fill(new RoundRectangle2D.Double(0, 0, w - 1, h - 1, h, h));
        g2.setColor(br);
        g2.draw(new RoundRectangle2D.Double(0.5, 0.5, w - 2, h - 2, h, h));

        Font f = uppercase ? Theme.fontSemi(11) : Theme.fontSemi(12);
        g2.setFont(f);
        g2.setColor(fg);
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(text, (w - fm.stringWidth(text)) / 2, (h - fm.getHeight()) / 2 + fm.getAscent());
        g2.dispose();
    }

    public static JPanel logoLockup(boolean whiteText, int fontSize) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        p.setOpaque(false);
        JLabel mark = new JLabel(new VectorIcon(VectorIcon.Kind.LOGO_MARK, 28, Color.WHITE));
        JLabel txt = new JLabel("FixLoop");
        txt.setFont(Theme.fontBold(fontSize));
        txt.setForeground(whiteText ? Color.WHITE : Theme.text());
        p.add(mark);
        p.add(txt);
        return p;
    }

    public static class AvatarBadge extends JComponent {
        private final String initials;
        private final int size;

        public AvatarBadge(String initials, int size) {
            this.initials = initials;
            this.size = size;
            setOpaque(false);
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(size, size);
        }

        @Override
        public Dimension getMinimumSize() {
            return getPreferredSize();
        }

        @Override
        public Dimension getMaximumSize() {
            return getPreferredSize();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setColor(Theme.accentLogoBg());
            g2.fill(new RoundRectangle2D.Double(0, 0, size, size, 16, 16));
            g2.setFont(Theme.fontBold(12.5f));
            g2.setColor(Color.WHITE);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(initials, (size - fm.stringWidth(initials)) / 2,
                    (size - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }

    public static class IconTile extends JComponent {
        private final VectorIcon.Kind kind;
        private final int boxSize;
        private final Supplier<Color> bg;
        private final Supplier<Color> br;
        private final Supplier<Color> fg;
        private final boolean darkTile;

        public IconTile(VectorIcon.Kind kind, int boxSize, Supplier<Color> bg, Supplier<Color> br, Supplier<Color> fg) {
            this(kind, boxSize, bg, br, fg, false);
        }

        public IconTile(VectorIcon.Kind kind, int boxSize, Supplier<Color> bg, Supplier<Color> br, Supplier<Color> fg, boolean darkTile) {
            this.kind = kind;
            this.boxSize = boxSize;
            this.bg = bg;
            this.br = br;
            this.fg = fg;
            this.darkTile = darkTile;
            setOpaque(darkTile);
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(boxSize, boxSize);
        }

        @Override
        public Dimension getMinimumSize() {
            return getPreferredSize();
        }

        @Override
        public Dimension getMaximumSize() {
            return getPreferredSize();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            double arc = boxSize >= 36 ? 18 : 16;
            g2.setColor(bg.get());
            g2.fill(new RoundRectangle2D.Double(0, 0, boxSize - 1, boxSize - 1, arc, arc));
            g2.setColor(br.get());
            g2.draw(new RoundRectangle2D.Double(0.5, 0.5, boxSize - 2, boxSize - 2, arc, arc));
            int isize = boxSize >= 36 ? 17 : 16;
            new VectorIcon(kind, isize, fg.get()).paintIcon(this, g2, (boxSize - isize) / 2, (boxSize - isize) / 2);
            g2.dispose();
        }
    }

    public static class LifecycleBar extends JComponent {
        private final double ratio;
        private final Supplier<Color> fillSupplier;
        private final int barHeight;

        public LifecycleBar(double ratio, Supplier<Color> fillSupplier, int barHeight) {
            this.ratio = Math.max(0, Math.min(1, ratio));
            this.fillSupplier = fillSupplier;
            this.barHeight = barHeight;
            setOpaque(false);
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(120, barHeight);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = barHeight;
            int y = (getHeight() - h) / 2;
            g2.setColor(Theme.border());
            g2.fill(new RoundRectangle2D.Double(0, y, w, h, h, h));
            if (ratio > 0) {
                double fw = Math.max(h, w * ratio);
                g2.setColor(fillSupplier.get());
                g2.fill(new RoundRectangle2D.Double(0, y, Math.min(w, fw), h, h, h));
            }
            g2.dispose();
        }
    }

    public static class TimelineStepper extends JComponent {
        private final String status;

        public TimelineStepper(String status) {
            this.status = status;
            setOpaque(false);
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(360, "CANCELLED".equals(status) ? 22 : 46);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            if ("CANCELLED".equals(status)) {
                g2.setFont(Theme.font(12));
                g2.setColor(Theme.muted());
                g2.drawString("Workflow cancelled", 0, 15);
                g2.dispose();
                return;
            }

            List<String> steps = Theme.REPAIR_STEPS;
            int idx = steps.indexOf(status);
            int n = steps.size();
            double slot = getWidth() / (double) n;
            double dotY = 14;
            double r = 10;

            // Connectors
            for (int k = 1; k < n; k++) {
                double x1 = (k - 0.5) * slot;
                double x2 = (k + 0.5) * slot;
                boolean activeLine = (k <= idx) || "COMPLETED".equals(status);
                g2.setColor(activeLine ? Theme.accent() : Theme.border());
                g2.setStroke(new BasicStroke(2f));
                g2.draw(new Line2D.Double(x1, dotY, x2, dotY));
            }

            // Nodes
            for (int k = 0; k < n; k++) {
                double cx = (k + 0.5) * slot;
                boolean isDone = k < idx || "COMPLETED".equals(status);
                boolean isCur = !isDone && k == idx;

                if (isCur) {
                    g2.setColor(Theme.ring());
                    g2.fill(new Ellipse2D.Double(cx - r - 4, dotY - r - 4, (r + 4) * 2, (r + 4) * 2));
                }

                if (isDone) {
                    g2.setColor(Theme.accent());
                    g2.fill(new Ellipse2D.Double(cx - r, dotY - r, r * 2, r * 2));
                    g2.setColor(Theme.isDark() ? Theme.hex("#111315") : Color.WHITE);
                    g2.setFont(Theme.fontBold(10));
                    String chk = "✓";
                    FontMetrics fm = g2.getFontMetrics();
                    g2.drawString(chk, (float) (cx - fm.stringWidth(chk) / 2.0),
                            (float) (dotY - fm.getHeight() / 2.0 + fm.getAscent()));
                } else if (isCur) {
                    g2.setColor(Theme.surface());
                    g2.fill(new Ellipse2D.Double(cx - r, dotY - r, r * 2, r * 2));
                    g2.setColor(Theme.accent());
                    g2.setStroke(new BasicStroke(2f));
                    g2.draw(new Ellipse2D.Double(cx - r, dotY - r, r * 2, r * 2));
                    g2.setColor(Theme.accentText());
                    g2.setFont(Theme.fontBold(10));
                    String num = String.valueOf(k + 1);
                    FontMetrics fm = g2.getFontMetrics();
                    g2.drawString(num, (float) (cx - fm.stringWidth(num) / 2.0),
                            (float) (dotY - fm.getHeight() / 2.0 + fm.getAscent()));
                } else {
                    g2.setColor(Theme.surface());
                    g2.fill(new Ellipse2D.Double(cx - r, dotY - r, r * 2, r * 2));
                    g2.setColor(Theme.borderStrong());
                    g2.setStroke(new BasicStroke(2f));
                    g2.draw(new Ellipse2D.Double(cx - r, dotY - r, r * 2, r * 2));
                    g2.setColor(Theme.muted());
                    g2.setFont(Theme.fontBold(10));
                    String num = String.valueOf(k + 1);
                    FontMetrics fm = g2.getFontMetrics();
                    g2.drawString(num, (float) (cx - fm.stringWidth(num) / 2.0),
                            (float) (dotY - fm.getHeight() / 2.0 + fm.getAscent()));
                }

                String lbl = Theme.stepShort(steps.get(k));
                g2.setFont((isDone || isCur) ? Theme.fontSemi(11) : Theme.font(11));
                g2.setColor((isDone || isCur) ? Theme.text2() : Theme.muted());
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(lbl, (float) (cx - fm.stringWidth(lbl) / 2.0), 40f);
            }
            g2.dispose();
        }
    }
}
