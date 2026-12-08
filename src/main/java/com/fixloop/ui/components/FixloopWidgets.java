package com.fixloop.ui.components;

import com.fixloop.dto.RepairDiagnosisResponse;
import com.fixloop.ui.Theme;
import com.fixloop.ui.VectorIcon;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.util.List;
import java.util.function.Supplier;

/**
 * Shared layout & domain widget builders matching app.css:
 * WrapLayout, ResponsiveGridPanel, stat cards, meta-grids, diagnostic boxes,
 * recommendation callouts, empty states, and animated spinners.
 */
public final class FixloopWidgets {

    private FixloopWidgets() {
    }

    /**
     * FlowLayout subclass that wraps components across rows and reports accurate preferred height
     * inside vertical BoxLayout / JScrollPane containers.
     */
    public static class WrapLayout extends FlowLayout {
        public WrapLayout(int align, int hgap, int vgap) {
            super(align, hgap, vgap);
        }

        @Override
        public Dimension preferredLayoutSize(Container target) {
            return layoutSize(target, true);
        }

        @Override
        public Dimension minimumLayoutSize(Container target) {
            Dimension min = layoutSize(target, false);
            min.width -= (getHgap() + 1);
            return min;
        }

        private Dimension layoutSize(Container target, boolean preferred) {
            synchronized (target.getTreeLock()) {
                int targetWidth = target.getSize().width;
                Container c = target;
                while (targetWidth == 0 && c.getParent() != null) {
                    c = c.getParent();
                    targetWidth = c.getSize().width;
                }
                if (targetWidth <= 0) {
                    targetWidth = 900;
                }
                Insets insets = target.getInsets();
                int maxWidth = targetWidth - (insets.left + insets.right + getHgap() * 2);
                Dimension dim = new Dimension(0, 0);
                int rowWidth = 0;
                int rowHeight = 0;

                for (int i = 0; i < target.getComponentCount(); i++) {
                    Component m = target.getComponent(i);
                    if (!m.isVisible()) continue;
                    Dimension d = preferred ? m.getPreferredSize() : m.getMinimumSize();
                    if (rowWidth + d.width > maxWidth && rowWidth > 0) {
                        dim.width = Math.max(dim.width, rowWidth);
                        dim.height += rowHeight + getVgap();
                        rowWidth = 0;
                        rowHeight = 0;
                    }
                    if (rowWidth != 0) rowWidth += getHgap();
                    rowWidth += d.width;
                    rowHeight = Math.max(rowHeight, d.height);
                }
                dim.width = Math.max(dim.width, rowWidth);
                dim.height += rowHeight;
                dim.width += insets.left + insets.right + getHgap() * 2;
                dim.height += insets.top + insets.bottom + getVgap() * 2;
                return dim;
            }
        }
    }

    /**
     * Equal-column responsive grid matching CSS `grid-template-columns: repeat(auto-fill, minmax(minColWidth, 1fr))`
     * or fixed max columns like `.stats` (4 cols) and `.grid-2` (2 cols).
     */
    public static class ResponsiveGridPanel extends JPanel {
        private final int minColWidth;
        private final int maxCols;
        private final int hgap;
        private final int vgap;

        public ResponsiveGridPanel(int minColWidth, int maxCols, int hgap, int vgap) {
            this.minColWidth = minColWidth;
            this.maxCols = maxCols;
            this.hgap = hgap;
            this.vgap = vgap;
            setOpaque(false);
            setLayout(new Layout());
        }

        private int computeCols(int width) {
            if (width <= 0) width = 960;
            int cols = Math.max(1, (width + hgap) / (minColWidth + hgap));
            if (maxCols > 0) cols = Math.min(cols, maxCols);
            return cols;
        }

        private class Layout implements LayoutManager {
            @Override public void addLayoutComponent(String name, Component comp) {}
            @Override public void removeLayoutComponent(Component comp) {}

            @Override
            public Dimension preferredLayoutSize(Container parent) {
                int w = parent.getWidth();
                if (w <= 0 && parent.getParent() != null) w = parent.getParent().getWidth();
                if (w <= 0) w = 960;
                int cols = computeCols(w);
                int colW = Math.max(120, (w - (cols - 1) * hgap) / cols);
                int count = parent.getComponentCount();
                int rows = (int) Math.ceil(count / (double) cols);
                int totalH = 0;
                for (int r = 0; r < rows; r++) {
                    int rowH = 0;
                    for (int c = 0; c < cols; c++) {
                        int idx = r * cols + c;
                        if (idx >= count) break;
                        Component comp = parent.getComponent(idx);
                        comp.setSize(colW, Short.MAX_VALUE);
                        rowH = Math.max(rowH, comp.getPreferredSize().height);
                    }
                    totalH += rowH + (r > 0 ? vgap : 0);
                }
                return new Dimension(w, totalH);
            }

            @Override
            public Dimension minimumLayoutSize(Container parent) {
                return preferredLayoutSize(parent);
            }

            @Override
            public void layoutContainer(Container parent) {
                int w = parent.getWidth();
                if (w <= 0) return;
                int cols = computeCols(w);
                int colW = Math.max(120, (w - (cols - 1) * hgap) / cols);
                int count = parent.getComponentCount();
                int rows = (int) Math.ceil(count / (double) cols);
                int y = 0;
                for (int r = 0; r < rows; r++) {
                    int rowH = 0;
                    for (int c = 0; c < cols; c++) {
                        int idx = r * cols + c;
                        if (idx >= count) break;
                        Component comp = parent.getComponent(idx);
                        comp.setSize(colW, Short.MAX_VALUE);
                        rowH = Math.max(rowH, comp.getPreferredSize().height);
                    }
                    for (int c = 0; c < cols; c++) {
                        int idx = r * cols + c;
                        if (idx >= count) break;
                        int x = c * (colW + hgap);
                        parent.getComponent(idx).setBounds(x, y, colW, rowH);
                    }
                    y += rowH + vgap;
                }
            }
        }
    }

    public static JLabel wrappingLabel(String text, float fontSize, boolean bold, Supplier<Color> colorSupplier) {
        String safe = escapeHtml(text);
        JLabel lbl = new JLabel("<html><body style='width:100%'>" + safe + "</body></html>") {
            @Override
            public Color getForeground() {
                return colorSupplier.get();
            }
        };
        lbl.setFont(bold ? Theme.fontBold(fontSize) : Theme.font(fontSize));
        lbl.setForeground(colorSupplier.get());
        return lbl;
    }

    public static String escapeHtml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("\n", "<br>");
    }

    public static RoundedPanel statCard(String label, String value, VectorIcon.Kind iconKind, String tone, String sub) {
        RoundedPanel card = new RoundedPanel(new BorderLayout(12, 0))
                .radius(12).bg(Theme::surface).border(Theme::border).shadow(true);
        card.setBorder(BorderFactory.createEmptyBorder(17, 19, 17, 19));

        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));

        JLabel lbl = new JLabel(label.toUpperCase());
        lbl.setFont(Theme.fontSemi(11.5f));
        lbl.setForeground(Theme.muted());
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel val = new JLabel(value);
        val.setFont(Theme.fontBold(27));
        val.setForeground(Theme.text());
        val.setAlignmentX(Component.LEFT_ALIGNMENT);

        left.add(lbl);
        left.add(Box.createVerticalStrut(6));
        left.add(val);
        if (sub != null && !sub.isBlank()) {
            left.add(Box.createVerticalStrut(4));
            JLabel subLbl = new JLabel(sub);
            subLbl.setFont(Theme.font(12));
            subLbl.setForeground(Theme.muted());
            subLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
            left.add(subLbl);
        }

        Supplier<Color> bg = switch (tone) {
            case "ok" -> Theme::okBg;
            case "warn" -> Theme::warnBg;
            case "accent" -> Theme::accentSoft;
            default -> Theme::surface2;
        };
        Supplier<Color> br = switch (tone) {
            case "ok" -> Theme::okBorder;
            case "warn" -> Theme::warnBorder;
            case "accent" -> Theme::accentBorder;
            default -> Theme::border;
        };
        Supplier<Color> fg = switch (tone) {
            case "ok" -> Theme::ok;
            case "warn" -> Theme::warn;
            case "accent" -> Theme::accentText;
            default -> Theme::text2;
        };

        TagBadge.IconTile tile = new TagBadge.IconTile(iconKind, 38, bg, br, fg);
        JPanel east = new JPanel(new BorderLayout());
        east.setOpaque(false);
        east.add(tile, BorderLayout.NORTH);

        card.add(left, BorderLayout.CENTER);
        card.add(east, BorderLayout.EAST);
        return card;
    }

    public static JPanel metaGrid(String[][] pairs) {
        JPanel grid = new JPanel(new GridLayout(1, pairs.length, 8, 8));
        grid.setOpaque(false);
        for (String[] pair : pairs) {
            RoundedPanel cell = new RoundedPanel(new BorderLayout(0, 2))
                    .radius(8).bg(Theme::surface2).border(Theme::border);
            cell.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
            JLabel k = new JLabel(pair[0].toUpperCase());
            k.setFont(Theme.fontSemi(11));
            k.setForeground(Theme.muted());
            JLabel v = new JLabel(pair[1]);
            v.setFont(Theme.fontBold(13.5f));
            v.setForeground(Theme.text());
            cell.add(k, BorderLayout.NORTH);
            cell.add(v, BorderLayout.CENTER);
            grid.add(cell);
        }
        return grid;
    }

    public static RoundedPanel recommendationBox(boolean repair, List<String> reasons) {
        RoundedPanel box = new RoundedPanel(new BorderLayout(0, 4))
                .radius(8)
                .bg(repair ? Theme::okBg : Theme::badBg)
                .border(null)
                .leftStripe(repair ? Theme::okBar : Theme::badBar);
        box.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));

        String title = repair ? "Recommendation: Repair" : "Recommendation: Replace";
        String body = reasons == null ? "" : String.join(" ", reasons);
        JLabel lbl = new JLabel("<html><b>" + escapeHtml(title) + "</b><br>" + escapeHtml(body) + "</html>");
        lbl.setFont(Theme.font(13.5f));
        lbl.setForeground(repair ? Theme.ok() : Theme.bad());
        box.add(lbl, BorderLayout.CENTER);
        return box;
    }

    public static RoundedPanel diagBox(RepairDiagnosisResponse d) {
        RoundedPanel box = new RoundedPanel();
        box.radius(8).bg(Theme::accentSoft).border(Theme::accentBorder).leftStripe(Theme::accent);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 14));

        JPanel head = new JPanel(new BorderLayout(8, 0));
        head.setOpaque(false);
        head.setAlignmentX(Component.LEFT_ALIGNMENT);
        JPanel titleLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        titleLeft.setOpaque(false);
        titleLeft.add(new JLabel(new VectorIcon(VectorIcon.Kind.ACTIVITY, 16, Theme::text)));
        JLabel titleLbl = new JLabel("Diagnostic Summary");
        titleLbl.setFont(Theme.fontBold(14));
        titleLbl.setForeground(Theme.text());
        titleLeft.add(titleLbl);

        TagBadge.Tone sevTone = ("CRITICAL".equals(d.severity()) || "HIGH".equals(d.severity()))
                ? TagBadge.Tone.BAD
                : "LOW".equals(d.severity()) ? TagBadge.Tone.OK : TagBadge.Tone.WARN;
        head.add(titleLeft, BorderLayout.WEST);
        head.add(new TagBadge(d.severity(), sevTone), BorderLayout.EAST);
        box.add(head);

        box.add(Box.createVerticalStrut(6));
        JLabel cause = new JLabel("<html>" + escapeHtml(d.likelyCause()) + "</html>");
        cause.setFont(Theme.font(14));
        cause.setForeground(Theme.text());
        cause.setAlignmentX(Component.LEFT_ALIGNMENT);
        box.add(cause);

        box.add(Box.createVerticalStrut(10));
        JPanel meta = metaGrid(new String[][]{
                {"Est. Cost Range", Theme.money(d.estimatedCostMin()) + " – " + Theme.money(d.estimatedCostMax())},
                {"Suggested Skill", d.recommendedSkill() == null ? "—" : d.recommendedSkill()}
        });
        meta.setAlignmentX(Component.LEFT_ALIGNMENT);
        box.add(meta);

        if (d.warrantyAdvice() != null && !d.warrantyAdvice().isBlank()) {
            box.add(Box.createVerticalStrut(10));
            JLabel adv = new JLabel("<html>" + escapeHtml(d.warrantyAdvice()) + "</html>");
            adv.setFont(Theme.font(13));
            adv.setForeground(Theme.text2());
            adv.setAlignmentX(Component.LEFT_ALIGNMENT);
            box.add(adv);
        }

        if (d.diyChecks() != null && !d.diyChecks().isEmpty()) {
            box.add(Box.createVerticalStrut(10));
            JLabel chkHead = new JLabel("Recommended checks first:");
            chkHead.setFont(Theme.fontBold(13));
            chkHead.setForeground(Theme.text());
            chkHead.setAlignmentX(Component.LEFT_ALIGNMENT);
            box.add(chkHead);

            StringBuilder ul = new StringBuilder("<html><ul style='margin:4px 0 0 16px;padding:0'>");
            for (String c : d.diyChecks()) {
                ul.append("<li>").append(escapeHtml(c)).append("</li>");
            }
            ul.append("</ul></html>");
            JLabel checks = new JLabel(ul.toString());
            checks.setFont(Theme.font(13));
            checks.setForeground(Theme.text());
            checks.setAlignmentX(Component.LEFT_ALIGNMENT);
            box.add(checks);
        }

        return box;
    }

    public static RoundedPanel emptyState(String message) {
        RoundedPanel box = new RoundedPanel(new BorderLayout())
                .radius(12).bg(Theme::surface).border(Theme::borderStrong).dashed(true);
        box.setBorder(BorderFactory.createEmptyBorder(44, 24, 44, 24));
        JLabel lbl = new JLabel("<html><center>" + escapeHtml(message) + "</center></html>", JLabel.CENTER);
        lbl.setFont(Theme.font(14.5f));
        lbl.setForeground(Theme.muted());
        box.add(lbl, BorderLayout.CENTER);
        return box;
    }

    public static class SpinnerIndicator extends JComponent {
        private int angle = 0;
        private final Timer timer;

        public SpinnerIndicator() {
            setOpaque(false);
            timer = new Timer(30, e -> {
                angle = (angle + 12) % 360;
                repaint();
            });
        }

        public void start() {
            timer.start();
        }

        public void stop() {
            timer.stop();
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(18, 18);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(Theme.accentBorder());
            g2.drawOval(2, 2, 14, 14);
            g2.setColor(Theme.accent());
            g2.draw(new Arc2D.Double(2, 2, 14, 14, -angle, 100, Arc2D.OPEN));
            g2.dispose();
        }
    }
}
