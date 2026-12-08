package com.fixloop.ui;

import javax.swing.Icon;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.GeneralPath;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.function.Supplier;

/**
 * Crisp Java2D vector icon set reproducing every Lucide SVG icon and the FixLoop logo mark
 * from the original web frontend.
 */
public final class VectorIcon implements Icon {

    public enum Kind {
        BOX, WRENCH, BELL, USER, USERS, CHART, ACTIVITY, FILE_SCAN,
        SEARCH, PLUS, LOGOUT, SUN, MOON, EYE, EYE_OFF, SHIELD, CLOCK,
        STAR, MAIL, LOCK, KEY, UPLOAD, REFRESH, X, LAPTOP, PHONE,
        WIND, TV, CPU, CHECK, LOGO_MARK
    }

    private final Kind kind;
    private final int size;
    private final Supplier<Color> colorSupplier;

    public VectorIcon(Kind kind, int size, Color color) {
        this(kind, size, () -> color);
    }

    public VectorIcon(Kind kind, int size, Supplier<Color> colorSupplier) {
        this.kind = kind;
        this.size = size;
        this.colorSupplier = colorSupplier;
    }

    @Override
    public int getIconWidth() {
        return size;
    }

    @Override
    public int getIconHeight() {
        return size;
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g2.translate(x, y);

        if (kind == Kind.LOGO_MARK) {
            paintLogoMark(g2, size);
            g2.dispose();
            return;
        }

        double s = size / 24.0;
        g2.scale(s, s);
        Color col = colorSupplier != null ? colorSupplier.get() : (c != null ? c.getForeground() : Color.BLACK);
        g2.setColor(col);
        g2.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

        switch (kind) {
            case BOX -> {
                GeneralPath p = new GeneralPath();
                p.moveTo(21, 8);
                p.lineTo(12, 3);
                p.lineTo(3, 8);
                p.lineTo(3, 16);
                p.lineTo(12, 21);
                p.lineTo(21, 16);
                p.closePath();
                g2.draw(p);
                g2.draw(new Line2D.Double(3.3, 7, 12, 12));
                g2.draw(new Line2D.Double(12, 12, 20.7, 7));
                g2.draw(new Line2D.Double(12, 21, 12, 12));
            }
            case WRENCH -> {
                GeneralPath p = new GeneralPath();
                p.moveTo(14.7, 6.3);
                p.lineTo(17.7, 9.3);
                p.lineTo(21.5, 5.5);
                p.curveTo(22.5, 9.5, 19.5, 14.2, 14.5, 13.5);
                p.lineTo(6.8, 21.2);
                p.curveTo(5.6, 22.4, 3.6, 22.4, 2.8, 21.2);
                p.curveTo(1.6, 20.4, 1.6, 18.4, 2.8, 17.2);
                p.lineTo(10.5, 9.5);
                p.curveTo(9.8, 4.5, 14.5, 1.5, 18.5, 2.5);
                p.closePath();
                g2.draw(p);
            }
            case BELL -> {
                GeneralPath p = new GeneralPath();
                p.moveTo(6, 8);
                p.curveTo(6, 4.7, 8.7, 2, 12, 2);
                p.curveTo(15.3, 2, 18, 4.7, 18, 8);
                p.curveTo(18, 15, 21, 17, 21, 17);
                p.lineTo(3, 17);
                p.curveTo(3, 17, 6, 15, 6, 8);
                g2.draw(p);
                g2.draw(new Arc2D.Double(10, 18, 4, 4, 190, 160, Arc2D.OPEN));
            }
            case USER -> {
                g2.draw(new Ellipse2D.Double(8, 3, 8, 8));
                GeneralPath p = new GeneralPath();
                p.moveTo(19, 21);
                p.lineTo(19, 19);
                p.curveTo(19, 16.8, 17.2, 15, 15, 15);
                p.lineTo(9, 15);
                p.curveTo(6.8, 15, 5, 16.8, 5, 19);
                p.lineTo(5, 21);
                g2.draw(p);
            }
            case USERS -> {
                g2.draw(new Ellipse2D.Double(5, 3, 8, 8));
                GeneralPath p = new GeneralPath();
                p.moveTo(16, 21);
                p.lineTo(16, 19);
                p.curveTo(16, 16.8, 14.2, 15, 12, 15);
                p.lineTo(6, 15);
                p.curveTo(3.8, 15, 2, 16.8, 2, 19);
                p.lineTo(2, 21);
                g2.draw(p);
                g2.draw(new Arc2D.Double(13, 3.2, 6, 7.6, -70, 140, Arc2D.OPEN));
                GeneralPath p2 = new GeneralPath();
                p2.moveTo(22, 21);
                p2.lineTo(22, 19);
                p2.curveTo(22, 17.2, 20.8, 15.6, 19, 15.1);
                g2.draw(p2);
            }
            case CHART -> {
                GeneralPath p = new GeneralPath();
                p.moveTo(3, 3);
                p.lineTo(3, 21);
                p.lineTo(21, 21);
                g2.draw(p);
                g2.draw(new Line2D.Double(18, 17, 18, 9));
                g2.draw(new Line2D.Double(13, 17, 13, 5));
                g2.draw(new Line2D.Double(8, 17, 8, 14));
            }
            case ACTIVITY -> {
                GeneralPath p = new GeneralPath();
                p.moveTo(2, 12);
                p.lineTo(5, 12);
                p.lineTo(8.5, 4);
                p.lineTo(14.5, 20);
                p.lineTo(18, 12);
                p.lineTo(22, 12);
                g2.draw(p);
            }
            case FILE_SCAN -> {
                GeneralPath p = new GeneralPath();
                p.moveTo(14.5, 2);
                p.lineTo(6, 2);
                p.curveTo(4.9, 2, 4, 2.9, 4, 4);
                p.lineTo(4, 20);
                p.curveTo(4, 21.1, 4.9, 22, 6, 22);
                p.lineTo(18, 22);
                p.curveTo(19.1, 22, 20, 21.1, 20, 20);
                p.lineTo(20, 7.5);
                p.closePath();
                g2.draw(p);
                GeneralPath fold = new GeneralPath();
                fold.moveTo(14, 2);
                fold.lineTo(14, 8);
                fold.lineTo(20, 8);
                g2.draw(fold);
                g2.draw(new Line2D.Double(8, 13, 16, 13));
                g2.draw(new Line2D.Double(8, 17, 16, 17));
            }
            case SEARCH -> {
                g2.draw(new Ellipse2D.Double(3, 3, 16, 16));
                g2.draw(new Line2D.Double(21, 21, 16.7, 16.7));
            }
            case PLUS -> {
                g2.draw(new Line2D.Double(5, 12, 19, 12));
                g2.draw(new Line2D.Double(12, 5, 12, 19));
            }
            case LOGOUT -> {
                GeneralPath p = new GeneralPath();
                p.moveTo(9, 21);
                p.lineTo(5, 21);
                p.curveTo(3.9, 21, 3, 20.1, 3, 19);
                p.lineTo(3, 5);
                p.curveTo(3, 3.9, 3.9, 3, 5, 3);
                p.lineTo(9, 3);
                g2.draw(p);
                GeneralPath arrow = new GeneralPath();
                arrow.moveTo(16, 17);
                arrow.lineTo(21, 12);
                arrow.lineTo(16, 7);
                g2.draw(arrow);
                g2.draw(new Line2D.Double(21, 12, 9, 12));
            }
            case SUN -> {
                g2.draw(new Ellipse2D.Double(8, 8, 8, 8));
                g2.draw(new Line2D.Double(12, 2, 12, 4));
                g2.draw(new Line2D.Double(12, 20, 12, 22));
                g2.draw(new Line2D.Double(4.93, 4.93, 6.34, 6.34));
                g2.draw(new Line2D.Double(17.66, 17.66, 19.07, 19.07));
                g2.draw(new Line2D.Double(2, 12, 4, 12));
                g2.draw(new Line2D.Double(20, 12, 22, 12));
                g2.draw(new Line2D.Double(6.34, 17.66, 4.93, 19.07));
                g2.draw(new Line2D.Double(19.07, 4.93, 17.66, 6.34));
            }
            case MOON -> {
                GeneralPath p = new GeneralPath();
                p.moveTo(12, 3);
                p.curveTo(10.5, 6.2, 11.4, 10, 14.2, 12.1);
                p.curveTo(16.2, 13.6, 18.8, 13.6, 21, 12.6);
                p.curveTo(20.4, 17.9, 15.8, 21.6, 10.5, 21);
                p.curveTo(5.6, 20.4, 2.2, 16, 3, 11);
                p.curveTo(3.6, 6.9, 7.2, 3.6, 12, 3);
                p.closePath();
                g2.draw(p);
            }
            case EYE -> {
                GeneralPath p = new GeneralPath();
                p.moveTo(2, 12);
                p.curveTo(5, 6, 8.5, 5, 12, 5);
                p.curveTo(15.5, 5, 19, 6, 22, 12);
                p.curveTo(19, 18, 15.5, 19, 12, 19);
                p.curveTo(8.5, 19, 5, 18, 2, 12);
                p.closePath();
                g2.draw(p);
                g2.draw(new Ellipse2D.Double(9, 9, 6, 6));
            }
            case EYE_OFF -> {
                GeneralPath p = new GeneralPath();
                p.moveTo(2, 12);
                p.curveTo(5, 6, 8.5, 5, 12, 5);
                p.curveTo(15.5, 5, 19, 6, 22, 12);
                p.curveTo(19, 18, 15.5, 19, 12, 19);
                p.curveTo(8.5, 19, 5, 18, 2, 12);
                g2.draw(p);
                g2.draw(new Line2D.Double(3, 3, 21, 21));
            }
            case SHIELD -> {
                GeneralPath p = new GeneralPath();
                p.moveTo(12, 2);
                p.lineTo(20, 5.5);
                p.lineTo(20, 12.5);
                p.curveTo(20, 17.5, 16.5, 20.5, 12, 22);
                p.curveTo(7.5, 20.5, 4, 17.5, 4, 12.5);
                p.lineTo(4, 5.5);
                p.closePath();
                g2.draw(p);
                GeneralPath chk = new GeneralPath();
                chk.moveTo(9, 12);
                chk.lineTo(11, 14);
                chk.lineTo(15, 10);
                g2.draw(chk);
            }
            case CLOCK -> {
                g2.draw(new Ellipse2D.Double(2, 2, 20, 20));
                g2.draw(new Line2D.Double(12, 6, 12, 12));
                g2.draw(new Line2D.Double(12, 12, 16, 14));
            }
            case STAR -> {
                GeneralPath p = new GeneralPath();
                p.moveTo(12, 2);
                p.lineTo(15.09, 8.26);
                p.lineTo(22, 9.27);
                p.lineTo(17, 14.14);
                p.lineTo(18.18, 21.02);
                p.lineTo(12, 17.77);
                p.lineTo(5.82, 21.02);
                p.lineTo(7, 14.14);
                p.lineTo(2, 9.27);
                p.lineTo(8.91, 8.26);
                p.closePath();
                g2.draw(p);
            }
            case MAIL -> {
                g2.draw(new RoundRectangle2D.Double(2, 4, 20, 16, 4, 4));
                GeneralPath p = new GeneralPath();
                p.moveTo(2, 7);
                p.lineTo(12, 13);
                p.lineTo(22, 7);
                g2.draw(p);
            }
            case LOCK -> {
                g2.draw(new RoundRectangle2D.Double(3, 11, 18, 11, 4, 4));
                g2.draw(new Arc2D.Double(7, 4, 10, 14, 0, 180, Arc2D.OPEN));
            }
            case KEY -> {
                g2.draw(new Ellipse2D.Double(2, 10, 11, 11));
                g2.draw(new Line2D.Double(11.4, 11.6, 21, 2));
                g2.draw(new Line2D.Double(16, 7, 19, 10));
                g2.draw(new Line2D.Double(18.5, 4.5, 21.5, 7.5));
            }
            case UPLOAD -> {
                GeneralPath base = new GeneralPath();
                base.moveTo(21, 15);
                base.lineTo(21, 19);
                base.curveTo(21, 20.1, 20.1, 21, 19, 21);
                base.lineTo(5, 21);
                base.curveTo(3.9, 21, 3, 20.1, 3, 19);
                base.lineTo(3, 15);
                g2.draw(base);
                GeneralPath arrow = new GeneralPath();
                arrow.moveTo(17, 8);
                arrow.lineTo(12, 3);
                arrow.lineTo(7, 8);
                g2.draw(arrow);
                g2.draw(new Line2D.Double(12, 3, 12, 15));
            }
            case REFRESH -> {
                g2.draw(new Arc2D.Double(3, 3, 18, 18, 20, 140, Arc2D.OPEN));
                g2.draw(new Arc2D.Double(3, 3, 18, 18, 200, 140, Arc2D.OPEN));
                GeneralPath a1 = new GeneralPath();
                a1.moveTo(3, 3);
                a1.lineTo(3, 8);
                a1.lineTo(8, 8);
                g2.draw(a1);
                GeneralPath a2 = new GeneralPath();
                a2.moveTo(21, 21);
                a2.lineTo(21, 16);
                a2.lineTo(16, 16);
                g2.draw(a2);
            }
            case X -> {
                g2.draw(new Line2D.Double(18, 6, 6, 18));
                g2.draw(new Line2D.Double(6, 6, 18, 18));
            }
            case LAPTOP -> {
                GeneralPath top = new GeneralPath();
                top.moveTo(4, 16);
                top.lineTo(4, 7);
                top.curveTo(4, 5.9, 4.9, 5, 6, 5);
                top.lineTo(18, 5);
                top.curveTo(19.1, 5, 20, 5.9, 20, 7);
                top.lineTo(20, 16);
                g2.draw(top);
                GeneralPath base = new GeneralPath();
                base.moveTo(4, 16);
                base.lineTo(20, 16);
                base.lineTo(21.5, 19);
                base.lineTo(2.5, 19);
                base.closePath();
                g2.draw(base);
            }
            case PHONE -> {
                g2.draw(new RoundRectangle2D.Double(5, 2, 14, 20, 4, 4));
                g2.draw(new Line2D.Double(12, 18, 12.01, 18));
            }
            case WIND -> {
                g2.draw(new Line2D.Double(2, 12, 19, 12));
                g2.draw(new Arc2D.Double(15.5, 7, 5, 5, -90, 240, Arc2D.OPEN));
                g2.draw(new Line2D.Double(2, 8, 11, 8));
                g2.draw(new Arc2D.Double(8, 4, 4, 4, -90, 240, Arc2D.OPEN));
                g2.draw(new Line2D.Double(2, 16, 13, 16));
                g2.draw(new Arc2D.Double(11, 16, 4, 4, 90, -240, Arc2D.OPEN));
            }
            case TV -> {
                g2.draw(new RoundRectangle2D.Double(2, 7, 20, 15, 4, 4));
                GeneralPath ant = new GeneralPath();
                ant.moveTo(17, 2);
                ant.lineTo(12, 7);
                ant.lineTo(7, 2);
                g2.draw(ant);
            }
            case CPU -> {
                g2.draw(new RoundRectangle2D.Double(4, 4, 16, 16, 3, 3));
                g2.draw(new RoundRectangle2D.Double(9, 9, 6, 6, 1.5, 1.5));
                g2.draw(new Line2D.Double(9, 2, 9, 4));
                g2.draw(new Line2D.Double(15, 2, 15, 4));
                g2.draw(new Line2D.Double(9, 20, 9, 22));
                g2.draw(new Line2D.Double(15, 20, 15, 22));
                g2.draw(new Line2D.Double(2, 9, 4, 9));
                g2.draw(new Line2D.Double(2, 15, 4, 15));
                g2.draw(new Line2D.Double(20, 9, 22, 9));
                g2.draw(new Line2D.Double(20, 15, 22, 15));
            }
            case CHECK -> {
                GeneralPath chk = new GeneralPath();
                chk.moveTo(5, 12.5);
                chk.lineTo(10, 17.5);
                chk.lineTo(19, 7.5);
                g2.draw(chk);
            }
            default -> {
            }
        }
        g2.dispose();
    }

    private static void paintLogoMark(Graphics2D g2, int s) {
        double arc = s * (8.0 / 28.0) * 2.0;
        g2.setColor(Theme.accentLogoBg());
        g2.fill(new RoundRectangle2D.Double(0, 0, s, s, arc, arc));

        double inset = s * (7.0 / 28.0);
        double d = s - inset * 2.0;
        float strokeW = Math.max(1.8f, (float) (s * (2.2 / 28.0)));
        g2.setColor(Color.WHITE);
        g2.setStroke(new BasicStroke(strokeW, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(new Arc2D.Double(inset, inset, d, d, 35, 290, Arc2D.OPEN));
    }

    public static Image createAppIconImage() {
        int s = 64;
        BufferedImage img = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        paintLogoMark(g2, s);
        g2.dispose();
        return img;
    }
}
