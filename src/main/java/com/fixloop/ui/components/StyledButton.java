package com.fixloop.ui.components;

import com.fixloop.ui.Theme;
import com.fixloop.ui.VectorIcon;

import javax.swing.JButton;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;

/**
 * Custom-painted button matching all FixLoop CSS button variants:
 * primary, ghost, accent, subtle, amber, link, icon-btn (with bell dot), chip, and aside nav.
 */
public class StyledButton extends JButton {

    public enum Variant {
        PRIMARY, GHOST, ACCENT, SUBTLE, AMBER, DANGER, ICON, ASIDE_ICON, LINK, CHIP, NAV
    }

    private final Variant variant;
    private boolean small = false;
    private boolean active = false;
    private boolean hovered = false;
    private boolean pressed = false;
    private boolean bellDot = false;
    private String badgeText = null;
    private VectorIcon.Kind iconKind = null;
    private String baseLabel = "";

    public StyledButton(String text, Variant variant) {
        super(text);
        this.variant = variant;
        this.baseLabel = text == null ? "" : text;
        setFocusPainted(false);
        setBorderPainted(false);
        setContentAreaFilled(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        applyDefaults();

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hovered = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hovered = false;
                pressed = false;
                repaint();
            }

            @Override
            public void mousePressed(MouseEvent e) {
                if (isEnabled()) {
                    pressed = true;
                    repaint();
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                pressed = false;
                repaint();
            }
        });
    }

    public static StyledButton primary(String text) {
        return new StyledButton(text, Variant.PRIMARY);
    }

    public static StyledButton ghost(String text) {
        return new StyledButton(text, Variant.GHOST);
    }

    public static StyledButton accent(String text) {
        return new StyledButton(text, Variant.ACCENT);
    }

    public static StyledButton subtle(String text) {
        return new StyledButton(text, Variant.SUBTLE);
    }

    public static StyledButton amber(String text) {
        return new StyledButton(text, Variant.AMBER);
    }

    public static StyledButton danger(String text) {
        return new StyledButton(text, Variant.DANGER);
    }

    public static StyledButton link(String text) {
        return new StyledButton(text, Variant.LINK);
    }

    public static StyledButton iconBtn(VectorIcon.Kind kind, String tooltip) {
        StyledButton b = new StyledButton("", Variant.ICON);
        b.iconKind(kind);
        b.setToolTipText(tooltip);
        return b;
    }

    public static StyledButton asideIconBtn(VectorIcon.Kind kind, String tooltip) {
        StyledButton b = new StyledButton("", Variant.ASIDE_ICON);
        b.iconKind(kind);
        b.setToolTipText(tooltip);
        return b;
    }

    public static StyledButton chip(String label, int count, boolean active) {
        StyledButton b = new StyledButton(label, Variant.CHIP);
        b.badgeText = String.valueOf(count);
        b.active = active;
        return b;
    }

    public static StyledButton nav(String label, VectorIcon.Kind kind, int badgeCount, boolean active) {
        StyledButton b = new StyledButton(label, Variant.NAV);
        b.iconKind(kind);
        b.badgeText = badgeCount > 0 ? String.valueOf(badgeCount) : null;
        b.active = active;
        return b;
    }

    public StyledButton small() {
        this.small = true;
        applyDefaults();
        return this;
    }

    public StyledButton iconKind(VectorIcon.Kind kind) {
        this.iconKind = kind;
        return this;
    }

    public StyledButton active(boolean active) {
        this.active = active;
        repaint();
        return this;
    }

    public StyledButton bellDot(boolean bellDot) {
        this.bellDot = bellDot;
        repaint();
        return this;
    }

    public StyledButton badge(String badgeText) {
        this.badgeText = badgeText;
        revalidate();
        repaint();
        return this;
    }

    public void setLabelText(String text) {
        this.baseLabel = text == null ? "" : text;
        setText(this.baseLabel);
        revalidate();
        repaint();
    }

    private void applyDefaults() {
        switch (variant) {
            case ICON, ASIDE_ICON -> {
                setFont(Theme.fontSemi(13));
                setMargin(new Insets(0, 0, 0, 0));
                setPreferredSize(new Dimension(36, 36));
                setMinimumSize(new Dimension(36, 36));
                setMaximumSize(new Dimension(36, 36));
            }
            case LINK -> {
                setFont(Theme.fontSemi(13));
                setMargin(new Insets(4, 2, 4, 2));
            }
            case CHIP -> {
                setFont(Theme.fontSemi(12.5f));
                setMargin(new Insets(6, 12, 6, 12));
            }
            case NAV -> {
                setFont(active ? Theme.fontSemi(14) : Theme.font(14));
                setMargin(new Insets(10, 12, 10, 12));
                setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
            }
            default -> {
                setFont(Theme.fontSemi(small ? 12.5f : 13.5f));
                setMargin(small ? new Insets(6, 11, 6, 11) : new Insets(9, 16, 9, 16));
            }
        }
    }

    @Override
    public Dimension getPreferredSize() {
        if (variant == Variant.ICON || variant == Variant.ASIDE_ICON) {
            return new Dimension(36, 36);
        }
        FontMetrics fm = getFontMetrics(getFont());
        int textW = fm.stringWidth(baseLabel);
        int textH = fm.getHeight();
        Insets in = getMargin();
        int extra = 0;
        if (iconKind != null) {
            extra += (variant == Variant.NAV ? 17 : 15) + (baseLabel.isEmpty() ? 0 : 8);
        }
        if (badgeText != null) {
            if (variant == Variant.CHIP) {
                extra += 6 + getFontMetrics(Theme.fontSemi(11)).stringWidth(badgeText);
            } else if (variant == Variant.NAV) {
                extra += 26 + getFontMetrics(Theme.fontBold(11)).stringWidth(badgeText);
            }
        }
        int w = in.left + in.right + textW + extra + 4;
        int h = in.top + in.bottom + textH + 2;
        if (variant == Variant.NAV) {
            w = Math.max(w, 220);
            h = Math.max(h, 40);
        }
        return new Dimension(w, h);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();
        int yOff = pressed && isEnabled() && variant != Variant.LINK ? 1 : 0;

        Color bg = null;
        Color fg;
        Color br = null;
        int rad = switch (variant) {
            case CHIP -> h;
            case NAV -> 18;
            default -> 16;
        };

        switch (variant) {
            case PRIMARY -> {
                bg = hovered ? Theme.primaryHover() : Theme.primary();
                fg = Theme.primaryText();
            }
            case GHOST -> {
                bg = hovered ? Theme.surfaceHover() : Theme.surface();
                fg = Theme.text();
                br = Theme.borderStrong();
            }
            case ACCENT -> {
                bg = Theme.accentSoft();
                if (hovered) {
                    bg = new Color(bg.getRed(), bg.getGreen(), bg.getBlue(), Math.min(255, bg.getAlpha() + 28));
                }
                fg = Theme.accentText();
                br = Theme.accentBorder();
            }
            case SUBTLE -> {
                bg = hovered ? Theme.surfaceHover() : Theme.surface2();
                fg = hovered ? Theme.text() : Theme.text2();
                br = Theme.border();
            }
            case AMBER -> {
                bg = Theme.warnBg();
                fg = Theme.warn();
                br = Theme.warnBorder();
            }
            case DANGER -> {
                bg = Theme.badBg();
                if (hovered) {
                    bg = new Color(bg.getRed(), bg.getGreen(), bg.getBlue(), Math.min(255, bg.getAlpha() + 36));
                }
                fg = Theme.bad();
                br = Theme.badBorder();
            }
            case ICON -> {
                bg = hovered ? Theme.surfaceHover() : Theme.surface();
                fg = hovered ? Theme.text() : Theme.text2();
                br = Theme.border();
            }
            case ASIDE_ICON -> {
                bg = hovered ? Theme.asideHover() : Theme.asideSurface();
                fg = hovered ? Color.WHITE : Theme.asideText();
                br = Theme.asideBorder();
            }
            case LINK -> {
                fg = Theme.accentText();
            }
            case CHIP -> {
                if (active) {
                    bg = Theme.primary();
                    fg = Theme.primaryText();
                    br = Theme.primary();
                } else {
                    bg = hovered ? Theme.surfaceHover() : Theme.surface();
                    fg = Theme.text2();
                    br = hovered ? Theme.borderStrong() : Theme.border();
                }
            }
            case NAV -> {
                if (active) {
                    bg = Theme.asideSurface();
                    fg = Color.WHITE;
                    br = Theme.asideStrongBorder();
                } else if (hovered) {
                    bg = Theme.asideSurface();
                    fg = Color.WHITE;
                } else {
                    fg = Theme.asideText();
                }
            }
            default -> fg = Theme.text();
        }

        if (!isEnabled()) {
            g2.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, 0.55f));
        }

        if (bg != null) {
            g2.setColor(bg);
            g2.fill(new RoundRectangle2D.Double(0, yOff, w - 1, h - 1 - yOff, rad, rad));
        }
        if (br != null) {
            g2.setColor(br);
            g2.draw(new RoundRectangle2D.Double(0.5, 0.5 + yOff, w - 2, h - 2 - yOff, rad, rad));
        }

        // Icon + Text
        if (variant == Variant.ICON || variant == Variant.ASIDE_ICON) {
            if (iconKind != null) {
                int isize = 17;
                new VectorIcon(iconKind, isize, fg).paintIcon(this, g2, (w - isize) / 2, (h - isize) / 2 + yOff);
            }
            if (bellDot) {
                g2.setColor(Theme.surface());
                g2.fill(new Ellipse2D.Double(w - 13, 5 + yOff, 10, 10));
                g2.setColor(Theme.badBar());
                g2.fill(new Ellipse2D.Double(w - 11, 7 + yOff, 6, 6));
            }
            g2.dispose();
            return;
        }

        Font useFont = variant == Variant.NAV && active ? Theme.fontSemi(14) : getFont();
        g2.setFont(useFont);
        FontMetrics fm = g2.getFontMetrics();

        if (variant == Variant.NAV) {
            int cx = 12;
            if (iconKind != null) {
                new VectorIcon(iconKind, 17, fg).paintIcon(this, g2, cx, (h - 17) / 2);
                cx += 27;
            }
            g2.setColor(fg);
            int ty = (h - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString(baseLabel, cx, ty);

            if (badgeText != null) {
                Font bf = Theme.fontBold(11);
                g2.setFont(bf);
                FontMetrics bfm = g2.getFontMetrics();
                int bw = Math.max(22, bfm.stringWidth(badgeText) + 14);
                int bh = 20;
                int bx = w - bw - 10;
                int by = (h - bh) / 2;
                g2.setColor(new Color(255, 255, 255, 42));
                g2.fill(new RoundRectangle2D.Double(bx, by, bw, bh, bh, bh));
                g2.setColor(Color.WHITE);
                g2.drawString(badgeText, bx + (bw - bfm.stringWidth(badgeText)) / 2,
                        by + (bh - bfm.getHeight()) / 2 + bfm.getAscent());
            }
            g2.dispose();
            return;
        }

        int iconSize = small ? 14 : 15;
        int gap = (iconKind != null && !baseLabel.isEmpty()) ? 7 : 0;
        int contentW = (iconKind != null ? iconSize + gap : 0) + fm.stringWidth(baseLabel);
        if (variant == Variant.CHIP && badgeText != null) {
            contentW += 6 + getFontMetrics(Theme.fontSemi(11)).stringWidth(badgeText);
        }

        int startX = variant == Variant.LINK ? 2 : Math.max(8, (w - contentW) / 2);
        int ty = (h - fm.getHeight()) / 2 + fm.getAscent() + yOff;

        if (iconKind != null) {
            new VectorIcon(iconKind, iconSize, fg).paintIcon(this, g2, startX, (h - iconSize) / 2 + yOff);
            startX += iconSize + gap;
        }
        g2.setColor(fg);
        g2.drawString(baseLabel, startX, ty);

        if (variant == Variant.LINK && hovered) {
            g2.drawLine(startX, ty + 2, startX + fm.stringWidth(baseLabel), ty + 2);
        }

        if (variant == Variant.CHIP && badgeText != null) {
            int nx = startX + fm.stringWidth(baseLabel) + 6;
            Font nf = Theme.fontSemi(11);
            g2.setFont(nf);
            g2.setColor(new Color(fg.getRed(), fg.getGreen(), fg.getBlue(), 205));
            g2.drawString(badgeText, nx, ty);
        }

        g2.dispose();
    }
}
