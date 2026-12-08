package com.fixloop.ui.components;

import com.fixloop.ui.Theme;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Custom Java2D chart components matching the Admin Analytics charts:
 * DonutChartPanel, ColumnChartPanel, and CategoryBarsPanel.
 */
public final class ChartsPanel {

    private static final Color[] PALETTE = {
            Theme.hex("#1E3A5F"),
            Theme.hex("#2E6F4E"),
            Theme.hex("#B45309"),
            Theme.hex("#475569"),
            Theme.hex("#0F766E"),
            Theme.hex("#64748B"),
            Theme.hex("#991B1B")
    };

    private ChartsPanel() {
    }

    public static JPanel donutChart(Map<String, Long> data, Map<String, String> labelMap) {
        List<Map.Entry<String, Long>> entries = new ArrayList<>();
        long total = 0;
        if (data != null) {
            for (Map.Entry<String, Long> e : data.entrySet()) {
                if (e.getValue() != null && e.getValue() > 0) {
                    entries.add(e);
                    total += e.getValue();
                }
            }
        }

        if (total == 0) {
            JPanel empty = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 6));
            empty.setOpaque(false);
            JLabel lbl = new JLabel("No repair status data yet.");
            lbl.setFont(Theme.font(14));
            lbl.setForeground(Theme.muted());
            empty.add(lbl);
            return empty;
        }

        long finalTotal = total;
        JPanel wrap = new JPanel(new BorderLayout(22, 0));
        wrap.setOpaque(false);

        JComponent ring = new JComponent() {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(156, 156);
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

                double cx = getWidth() / 2.0;
                double cy = getHeight() / 2.0;
                double r = 56.0;
                double startAngle = 90.0;

                g2.setStroke(new BasicStroke(18f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
                for (int i = 0; i < entries.size(); i++) {
                    long v = entries.get(i).getValue();
                    double extent = -(v / (double) finalTotal) * 360.0;
                    g2.setColor(PALETTE[i % PALETTE.length]);
                    g2.draw(new Arc2D.Double(cx - r, cy - r, r * 2, r * 2, startAngle, extent, Arc2D.OPEN));
                    startAngle += extent;
                }

                g2.setFont(Theme.fontBold(21));
                g2.setColor(Theme.text());
                String totalStr = String.valueOf(finalTotal);
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(totalStr, (float) (cx - fm.stringWidth(totalStr) / 2.0), (float) (cy - 2));

                g2.setFont(Theme.font(11));
                g2.setColor(Theme.muted());
                FontMetrics fm2 = g2.getFontMetrics();
                g2.drawString("Total", (float) (cx - fm2.stringWidth("Total") / 2.0), (float) (cy + 16));
                g2.dispose();
            }
        };

        JPanel legend = new JPanel();
        legend.setOpaque(false);
        legend.setLayout(new BoxLayout(legend, BoxLayout.Y_AXIS));
        legend.add(Box.createVerticalGlue());
        for (int i = 0; i < entries.size(); i++) {
            Map.Entry<String, Long> e = entries.get(i);
            Color c = PALETTE[i % PALETTE.length];
            String lblText = labelMap != null ? labelMap.getOrDefault(e.getKey(), e.getKey()) : e.getKey();

            JPanel row = new JPanel(new BorderLayout(8, 0));
            row.setOpaque(false);
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));

            JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
            left.setOpaque(false);
            JComponent swatch = new JComponent() {
                @Override
                public Dimension getPreferredSize() {
                    return new Dimension(10, 10);
                }

                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(c);
                    g2.fill(new RoundRectangle2D.Double(0, 0, 10, 10, 4, 4));
                    g2.dispose();
                }
            };
            JLabel nameLbl = new JLabel(lblText);
            nameLbl.setFont(Theme.font(13));
            nameLbl.setForeground(Theme.text2());
            left.add(swatch);
            left.add(nameLbl);

            JLabel valLbl = new JLabel(String.valueOf(e.getValue()));
            valLbl.setFont(Theme.fontBold(13));
            valLbl.setForeground(Theme.text());

            row.add(left, BorderLayout.WEST);
            row.add(valLbl, BorderLayout.EAST);
            legend.add(row);
            if (i < entries.size() - 1) {
                legend.add(Box.createVerticalStrut(4));
            }
        }
        legend.add(Box.createVerticalGlue());

        wrap.add(ring, BorderLayout.WEST);
        wrap.add(legend, BorderLayout.CENTER);
        return wrap;
    }

    public static JPanel columnChart(Map<String, Long> data) {
        if (data == null || data.isEmpty()) {
            JPanel empty = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 6));
            empty.setOpaque(false);
            JLabel lbl = new JLabel("No monthly data yet.");
            lbl.setFont(Theme.font(14));
            lbl.setForeground(Theme.muted());
            empty.add(lbl);
            return empty;
        }

        List<Map.Entry<String, Long>> entries = new ArrayList<>(data.entrySet());
        long maxVal = 1;
        for (Map.Entry<String, Long> e : entries) {
            if (e.getValue() != null && e.getValue() > maxVal) {
                maxVal = e.getValue();
            }
        }
        long finalMax = maxVal;

        JComponent chart = new JComponent() {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(360, 190);
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

                int w = getWidth();
                int h = getHeight();
                double padL = 16;
                double padB = 26;
                double padT = 22;
                double chartH = Math.max(20, h - padB - padT);
                double slot = (w - padL * 2) / entries.size();
                double barW = Math.min(34, slot * 0.56);

                g2.setStroke(new BasicStroke(1f));
                g2.setColor(Theme.border());
                for (double f : new double[]{0.0, 0.5, 1.0}) {
                    double y = padT + chartH * (1.0 - f);
                    g2.draw(new Line2D.Double(padL, y, w - padL, y));
                }

                for (int i = 0; i < entries.size(); i++) {
                    String k = entries.get(i).getKey();
                    long v = entries.get(i).getValue() == null ? 0 : entries.get(i).getValue();
                    double bh = Math.max(v > 0 ? 6 : 2, (v / (double) finalMax) * chartH);
                    double x = padL + i * slot + (slot - barW) / 2.0;
                    double y = padT + chartH - bh;
                    double cx = x + barW / 2.0;

                    GradientPaint gp = new GradientPaint(
                            (float) x, (float) y, Theme.hex("#1E3A5F"),
                            (float) x, (float) (y + bh), Theme.hex("#334E68")
                    );
                    g2.setPaint(gp);
                    g2.fill(new RoundRectangle2D.Double(x, y, barW, bh, 8, 8));

                    g2.setFont(Theme.fontBold(11));
                    g2.setColor(Theme.text());
                    String valStr = String.valueOf(v);
                    FontMetrics vfm = g2.getFontMetrics();
                    g2.drawString(valStr, (float) (cx - vfm.stringWidth(valStr) / 2.0), (float) (y - 6));

                    String monthLbl = k.length() > 5 ? k.substring(5) : k;
                    g2.setFont(Theme.font(11));
                    g2.setColor(Theme.muted());
                    FontMetrics lfm = g2.getFontMetrics();
                    g2.drawString(monthLbl, (float) (cx - lfm.stringWidth(monthLbl) / 2.0), (float) (h - 7));
                }
                g2.dispose();
            }
        };

        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.add(chart, BorderLayout.CENTER);
        return p;
    }

    public static JPanel categoryBars(Map<String, Long> data) {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setOpaque(false);
        if (data == null || data.isEmpty()) {
            JLabel lbl = new JLabel("No data recorded yet.");
            lbl.setFont(Theme.font(14));
            lbl.setForeground(Theme.muted());
            panel.add(lbl);
            return panel;
        }

        long maxVal = 1;
        for (Long v : data.values()) {
            if (v != null && v > maxVal) maxVal = v;
        }

        GridBagConstraints gc = new GridBagConstraints();
        gc.gridy = 0;
        gc.insets = new Insets(5, 0, 5, 12);
        gc.anchor = GridBagConstraints.WEST;

        for (Map.Entry<String, Long> e : data.entrySet()) {
            long v = e.getValue() == null ? 0 : e.getValue();
            double ratio = v / (double) maxVal;

            gc.gridx = 0;
            gc.weightx = 0;
            gc.fill = GridBagConstraints.NONE;
            JLabel nameLbl = new JLabel(e.getKey());
            nameLbl.setFont(Theme.font(13.5f));
            nameLbl.setForeground(Theme.text2());
            nameLbl.setPreferredSize(new Dimension(115, 20));
            panel.add(nameLbl, gc);

            gc.gridx = 1;
            gc.weightx = 1.0;
            gc.fill = GridBagConstraints.HORIZONTAL;
            panel.add(new TagBadge.LifecycleBar(ratio, Theme::accent, 8), gc);

            gc.gridx = 2;
            gc.weightx = 0;
            gc.insets = new Insets(5, 0, 5, 0);
            gc.fill = GridBagConstraints.NONE;
            JLabel countLbl = new JLabel(String.valueOf(v));
            countLbl.setFont(Theme.fontBold(13.5f));
            countLbl.setForeground(Theme.text());
            countLbl.setPreferredSize(new Dimension(36, 20));
            countLbl.setHorizontalAlignment(JLabel.RIGHT);
            panel.add(countLbl, gc);

            gc.insets = new Insets(5, 0, 5, 12);
            gc.gridy++;
        }
        return panel;
    }
}
