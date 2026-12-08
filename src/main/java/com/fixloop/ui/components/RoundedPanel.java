package com.fixloop.ui.components;

import com.fixloop.ui.Theme;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.util.function.Supplier;

/**
 * Custom-painted JPanel supporting rounded corners, subtle elevation shadow,
 * dashed borders, left accent stripes, and optional radial glow backgrounds.
 */
public class RoundedPanel extends JPanel {

    private int radius = 12;
    private Supplier<Color> bgSupplier = Theme::surface;
    private Supplier<Color> borderSupplier = Theme::border;
    private Supplier<Color> leftStripeSupplier;
    private boolean shadow = false;
    private boolean dashed = false;
    private boolean radialShowcaseGlow = false;
    private int borderWidth = 1;

    public RoundedPanel() {
        setOpaque(false);
    }

    public RoundedPanel(LayoutManager layout) {
        super(layout);
        setOpaque(false);
    }

    public RoundedPanel radius(int radius) {
        this.radius = radius;
        return this;
    }

    public RoundedPanel bg(Supplier<Color> bgSupplier) {
        this.bgSupplier = bgSupplier;
        return this;
    }

    public RoundedPanel border(Supplier<Color> borderSupplier) {
        this.borderSupplier = borderSupplier;
        return this;
    }

    public RoundedPanel borderWidth(int width) {
        this.borderWidth = width;
        return this;
    }

    public RoundedPanel leftStripe(Supplier<Color> stripeSupplier) {
        this.leftStripeSupplier = stripeSupplier;
        return this;
    }

    public RoundedPanel shadow(boolean shadow) {
        this.shadow = shadow;
        return this;
    }

    public RoundedPanel dashed(boolean dashed) {
        this.dashed = dashed;
        return this;
    }

    public RoundedPanel showcaseGlow(boolean glow) {
        this.radialShowcaseGlow = glow;
        return this;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();
        int pad = shadow ? 3 : 0;
        double rx = pad;
        double ry = pad;
        double rw = Math.max(0, w - pad * 2.0 - 1);
        double rh = Math.max(0, h - pad * 2.0 - 1);
        double arc = radius * 2.0;

        if (shadow && rw > 2 && rh > 2) {
            Color sc = Theme.shadowColor();
            g2.setColor(new Color(sc.getRed(), sc.getGreen(), sc.getBlue(), Math.max(8, sc.getAlpha() / 2)));
            g2.fill(new RoundRectangle2D.Double(rx, ry + 2, rw, rh + 1, arc, arc));
            g2.setColor(sc);
            g2.fill(new RoundRectangle2D.Double(rx, ry + 1, rw, rh, arc, arc));
        }

        RoundRectangle2D shape = new RoundRectangle2D.Double(rx, ry, rw, rh, arc, arc);
        Color bg = bgSupplier != null ? bgSupplier.get() : null;
        if (bg != null) {
            g2.setColor(bg);
            g2.fill(shape);
        }

        if (radialShowcaseGlow) {
            g2.setClip(shape);
            float rad = Math.max(w * 0.65f, 320f);
            RadialGradientPaint rgp = new RadialGradientPaint(
                    new Point2D.Float(w * 0.15f, h * 0.18f),
                    rad,
                    new float[]{0f, 0.7f, 1f},
                    new Color[]{
                            new Color(30, 58, 95, 110),
                            new Color(30, 58, 95, 30),
                            new Color(17, 19, 21, 0)
                    }
            );
            g2.setPaint(rgp);
            g2.fillRect(0, 0, w, h);
            g2.setClip(null);
        }

        Color br = borderSupplier != null ? borderSupplier.get() : null;
        if (br != null && borderWidth > 0) {
            g2.setColor(br);
            if (dashed) {
                g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                        10f, new float[]{5f, 5f}, 0f));
            } else {
                g2.setStroke(new BasicStroke(borderWidth));
            }
            g2.draw(shape);
        }

        if (leftStripeSupplier != null) {
            g2.setClip(shape);
            g2.setColor(leftStripeSupplier.get());
            g2.fillRect((int) rx, (int) ry, 4, (int) rh + 1);
            g2.setClip(null);
        }

        g2.dispose();
        super.paintComponent(g);
    }
}
