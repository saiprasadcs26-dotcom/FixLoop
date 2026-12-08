package com.fixloop.ui.components;

import com.fixloop.ui.Theme;
import com.fixloop.ui.VectorIcon;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListCellRenderer;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicComboPopup;
import javax.swing.plaf.basic.ComboPopup;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.List;
import java.util.function.Consumer;

/**
 * Styled form inputs matching app.css: rounded text fields with leading icons and focus rings,
 * password fields with embedded Show/Hide button, strength meters, pill tabs, text areas, and combos.
 */
public final class StyledInputs {

    private StyledInputs() {
    }

    public static class IconTextField extends JPanel {
        private final JTextField field;
        private final VectorIcon.Kind leadingIcon;
        private boolean focused = false;

        public IconTextField(String placeholder, VectorIcon.Kind leadingIcon) {
            this.leadingIcon = leadingIcon;
            setOpaque(false);
            setLayout(new BorderLayout());
            int leftPad = leadingIcon != null ? 38 : 12;
            setBorder(BorderFactory.createEmptyBorder(3, leftPad, 3, 10));

            field = new JTextField() {
                @Override
                protected void paintComponent(Graphics g) {
                    super.paintComponent(g);
                    if (getText().isEmpty() && placeholder != null && !placeholder.isEmpty()) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                        g2.setColor(Theme.placeholder());
                        g2.setFont(getFont());
                        FontMetrics fm = g2.getFontMetrics();
                        int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                        g2.drawString(placeholder, 0, y);
                        g2.dispose();
                    }
                }
            };
            field.setOpaque(false);
            field.setBorder(BorderFactory.createEmptyBorder(6, 0, 6, 0));
            field.setFont(Theme.font(14));
            field.setForeground(Theme.text());
            field.setCaretColor(Theme.text());
            field.addFocusListener(new FocusAdapter() {
                @Override
                public void focusGained(FocusEvent e) {
                    focused = true;
                    repaint();
                }

                @Override
                public void focusLost(FocusEvent e) {
                    focused = false;
                    repaint();
                }
            });
            add(field, BorderLayout.CENTER);
        }

        public JTextField field() {
            return field;
        }

        public String getText() {
            return field.getText();
        }

        public void setText(String text) {
            field.setText(text == null ? "" : text);
        }

        public boolean isInputFocused() {
            return field.hasFocus();
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension d = super.getPreferredSize();
            return new Dimension(Math.max(d.width, 180), Math.max(d.height, 40));
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
        }

        @Override
        protected void paintComponent(Graphics g) {
            field.setForeground(Theme.text());
            field.setCaretColor(Theme.text());
            paintFieldFrame(g, getWidth(), getHeight(), focused, leadingIcon);
            super.paintComponent(g);
        }
    }

    public static class IconPasswordField extends JPanel {
        private final JPasswordField field;
        private final VectorIcon.Kind leadingIcon;
        private final ToggleEyeBtn toggleBtn;
        private boolean focused = false;
        private boolean shown = false;

        public IconPasswordField(String placeholder, VectorIcon.Kind leadingIcon) {
            this.leadingIcon = leadingIcon;
            setOpaque(false);
            setLayout(new BorderLayout(6, 0));
            int leftPad = leadingIcon != null ? 38 : 12;
            setBorder(BorderFactory.createEmptyBorder(3, leftPad, 3, 6));

            field = new JPasswordField() {
                @Override
                protected void paintComponent(Graphics g) {
                    super.paintComponent(g);
                    if (getPassword().length == 0 && placeholder != null && !placeholder.isEmpty()) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                        g2.setColor(Theme.placeholder());
                        g2.setFont(getFont());
                        FontMetrics fm = g2.getFontMetrics();
                        int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                        g2.drawString(placeholder, 0, y);
                        g2.dispose();
                    }
                }
            };
            field.setOpaque(false);
            field.setBorder(BorderFactory.createEmptyBorder(6, 0, 6, 0));
            field.setFont(Theme.font(14));
            field.setForeground(Theme.text());
            field.setCaretColor(Theme.text());
            final char defaultEcho = field.getEchoChar();
            field.addFocusListener(new FocusAdapter() {
                @Override
                public void focusGained(FocusEvent e) {
                    focused = true;
                    repaint();
                }

                @Override
                public void focusLost(FocusEvent e) {
                    focused = false;
                    repaint();
                }
            });

            toggleBtn = new ToggleEyeBtn();
            toggleBtn.addActionListener(e -> {
                shown = !shown;
                field.setEchoChar(shown ? (char) 0 : defaultEcho);
                toggleBtn.setShown(shown);
            });

            JPanel eastWrap = new JPanel(new BorderLayout());
            eastWrap.setOpaque(false);
            eastWrap.setBorder(BorderFactory.createEmptyBorder(3, 0, 3, 0));
            eastWrap.add(toggleBtn, BorderLayout.CENTER);

            add(field, BorderLayout.CENTER);
            add(eastWrap, BorderLayout.EAST);
        }

        public JPasswordField field() {
            return field;
        }

        public String getPasswordText() {
            return new String(field.getPassword());
        }

        public void clear() {
            field.setText("");
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension d = super.getPreferredSize();
            return new Dimension(Math.max(d.width, 180), Math.max(d.height, 40));
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
        }

        @Override
        protected void paintComponent(Graphics g) {
            field.setForeground(Theme.text());
            field.setCaretColor(Theme.text());
            paintFieldFrame(g, getWidth(), getHeight(), focused, leadingIcon);
            super.paintComponent(g);
        }
    }

    private static class ToggleEyeBtn extends javax.swing.JButton {
        private boolean shown = false;
        private boolean hovered = false;

        ToggleEyeBtn() {
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(68, 26));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    repaint();
                }
            });
        }

        void setShown(boolean shown) {
            this.shown = shown;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            g2.setColor(hovered ? Theme.surfaceHover() : Theme.surface2());
            g2.fill(new RoundRectangle2D.Double(0, 0, w - 1, h - 1, 12, 12));
            g2.setColor(Theme.border());
            g2.draw(new RoundRectangle2D.Double(0.5, 0.5, w - 2, h - 2, 12, 12));

            Color fg = hovered ? Theme.text() : Theme.text2();
            new VectorIcon(shown ? VectorIcon.Kind.EYE_OFF : VectorIcon.Kind.EYE, 14, fg)
                    .paintIcon(this, g2, 8, (h - 14) / 2);
            g2.setFont(Theme.fontSemi(12));
            g2.setColor(fg);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(shown ? "Hide" : "Show", 26, (h - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }

    public static class StyledTextAreaPanel extends JPanel {
        private final JTextArea area;
        private boolean focused = false;

        public StyledTextAreaPanel(String initial, String placeholder, int rows) {
            setOpaque(false);
            setLayout(new BorderLayout());
            setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
            area = new JTextArea(initial == null ? "" : initial, rows, 20) {
                @Override
                protected void paintComponent(Graphics g) {
                    super.paintComponent(g);
                    if (getText().isEmpty() && placeholder != null && !placeholder.isEmpty()) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                        g2.setColor(Theme.placeholder());
                        g2.setFont(getFont());
                        g2.drawString(placeholder, 2, g2.getFontMetrics().getAscent() + 2);
                        g2.dispose();
                    }
                }
            };
            area.setOpaque(false);
            area.setLineWrap(true);
            area.setWrapStyleWord(true);
            area.setFont(Theme.font(14));
            area.setForeground(Theme.text());
            area.setCaretColor(Theme.text());
            area.addFocusListener(new FocusAdapter() {
                @Override
                public void focusGained(FocusEvent e) {
                    focused = true;
                    repaint();
                }

                @Override
                public void focusLost(FocusEvent e) {
                    focused = false;
                    repaint();
                }
            });

            JScrollPane sp = new JScrollPane(area);
            sp.setOpaque(false);
            sp.getViewport().setOpaque(false);
            sp.setBorder(null);
            add(sp, BorderLayout.CENTER);
        }

        public String getText() {
            return area.getText();
        }

        public JTextArea area() {
            return area;
        }

        @Override
        protected void paintComponent(Graphics g) {
            area.setForeground(Theme.text());
            area.setCaretColor(Theme.text());
            paintFieldFrame(g, getWidth(), getHeight(), focused, null);
            super.paintComponent(g);
        }
    }

    public static <T> JComboBox<T> combo(T[] items) {
        JComboBox<T> cb = new JComboBox<>(items) {
            @Override
            public Color getBackground() {
                return Theme.isDark() ? Theme.surface2() : Theme.surface();
            }

            @Override
            public Color getForeground() {
                return Theme.text();
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();
                Color bg = Theme.isDark() ? Theme.surface2() : Theme.surface();
                g2.setColor(bg);
                g2.fill(new RoundRectangle2D.Double(0, 0, w - 1, h - 1, 14, 14));
                g2.setColor(hasFocus() ? Theme.accent() : Theme.borderStrong());
                g2.setStroke(new BasicStroke(1f));
                g2.draw(new RoundRectangle2D.Double(0.5, 0.5, w - 2, h - 2, 14, 14));
                g2.dispose();
                super.paintComponent(g);
            }
        };
        cb.setOpaque(false);
        cb.setFont(Theme.font(13.5f));
        cb.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        cb.setBorder(BorderFactory.createEmptyBorder(2, 10, 2, 4));
        cb.setUI(new BasicComboBoxUI() {
            @Override
            protected JButton createArrowButton() {
                JButton arrow = new JButton() {
                    @Override
                    protected void paintComponent(Graphics g) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        g2.setColor(Theme.muted());
                        g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                        int cx = getWidth() / 2;
                        int cy = getHeight() / 2;
                        g2.drawLine(cx - 4, cy - 2, cx, cy + 2);
                        g2.drawLine(cx, cy + 2, cx + 4, cy - 2);
                        g2.dispose();
                    }
                };
                arrow.setOpaque(false);
                arrow.setContentAreaFilled(false);
                arrow.setBorderPainted(false);
                arrow.setFocusPainted(false);
                arrow.setPreferredSize(new Dimension(24, 24));
                return arrow;
            }

            @Override
            protected ComboPopup createPopup() {
                BasicComboPopup popup = new BasicComboPopup(comboBox) {
                    @Override
                    protected void configurePopup() {
                        super.configurePopup();
                        setBorder(BorderFactory.createLineBorder(Theme.borderStrong(), 1));
                        setBackground(Theme.surface());
                    }
                };
                popup.getAccessibleContext().setAccessibleParent(comboBox);
                return popup;
            }

            @Override
            public void paintCurrentValueBackground(Graphics g, java.awt.Rectangle bounds, boolean hasFocus) {
                // Background is painted cleanly by the rounded JComboBox itself.
            }

            @Override
            public void paintCurrentValue(Graphics g, java.awt.Rectangle bounds, boolean hasFocus) {
                ListCellRenderer<Object> renderer = comboBox.getRenderer();
                Component c = renderer.getListCellRendererComponent(
                        listBox, comboBox.getSelectedItem(), -1, false, false);
                c.setFont(comboBox.getFont());
                if (c instanceof JComponent jc) {
                    jc.setOpaque(false);
                }
                currentValuePane.paintComponent(g, c, comboBox, bounds.x, bounds.y, bounds.width, bounds.height, false);
            }
        });
        cb.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                JLabel lbl = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                lbl.setFont(Theme.font(13.5f));
                if (index == -1) {
                    lbl.setOpaque(false);
                    String txt = value == null ? "" : value.toString();
                    lbl.setForeground(txt.startsWith("Choose ") ? Theme.muted() : Theme.text());
                    lbl.setBorder(BorderFactory.createEmptyBorder(2, 2, 2, 4));
                } else {
                    lbl.setOpaque(true);
                    lbl.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
                    if (isSelected) {
                        lbl.setBackground(Theme.accentSoft());
                        lbl.setForeground(Theme.accentText());
                    } else {
                        lbl.setBackground(Theme.surface());
                        lbl.setForeground(Theme.text());
                    }
                }
                return lbl;
            }
        });
        return cb;
    }

    public static class PasswordStrengthBar extends JPanel {
        private int score = 0;
        private boolean empty = true;
        private final JLabel txtLabel = new JLabel("") {
            @Override
            public Color getForeground() {
                return Theme.muted();
            }
        };

        public PasswordStrengthBar(JPasswordField source) {
            setOpaque(false);
            setLayout(new BorderLayout(8, 0));
            JPanel track = new JPanel() {
                @Override
                public Dimension getPreferredSize() {
                    return new Dimension(100, 6);
                }

                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    int w = getWidth();
                    int h = 4;
                    int y = (getHeight() - h) / 2;
                    g2.setColor(Theme.border());
                    g2.fill(new RoundRectangle2D.Double(0, y, w, h, h, h));
                    if (!empty) {
                        double pct = Math.min(1.0, Math.max(0.20, score * 0.25));
                        Color fill = score <= 1 ? Theme.badBar() : score == 2 ? Theme.warnBar() : Theme.okBar();
                        g2.setColor(fill);
                        g2.fill(new RoundRectangle2D.Double(0, y, w * pct, h, h, h));
                    }
                    g2.dispose();
                }
            };
            track.setOpaque(false);
            txtLabel.setFont(Theme.font(12));
            txtLabel.setForeground(Theme.muted());
            txtLabel.setPreferredSize(new Dimension(48, 16));
            add(track, BorderLayout.CENTER);
            add(txtLabel, BorderLayout.EAST);

            source.getDocument().addDocumentListener(new DocumentListener() {
                private void update() {
                    String v = new String(source.getPassword());
                    empty = v.isEmpty();
                    int s = 0;
                    if (v.length() >= 6) s++;
                    if (v.length() >= 10) s++;
                    if (v.matches(".*[A-Z].*") && v.matches(".*[0-9].*")) s++;
                    if (v.matches(".*[^A-Za-z0-9].*")) s++;
                    score = s;
                    txtLabel.setText(empty ? "" : s <= 1 ? "Weak" : s == 2 ? "Fair" : "Strong");
                    repaint();
                }

                @Override public void insertUpdate(DocumentEvent e) { update(); }
                @Override public void removeUpdate(DocumentEvent e) { update(); }
                @Override public void changedUpdate(DocumentEvent e) { update(); }
            });
        }
    }

    public static class PillTabBar extends RoundedPanel {
        private final List<TabItem> items;
        private String activeKey;

        public record TabItem(String key, String label) {}

        public PillTabBar(List<TabItem> items, String initialKey, Consumer<String> onSelect) {
            super(new GridLayout(1, items.size(), 4, 0));
            this.items = items;
            this.activeKey = initialKey;
            radius(10).bg(Theme::surface2).border(Theme::border);
            setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
            rebuild(onSelect);
        }

        public void setActiveKey(String key) {
            this.activeKey = key;
            for (Component c : getComponents()) {
                if (c instanceof PillBtn b) {
                    b.setActive(b.key.equals(key));
                }
            }
            repaint();
        }

        private void rebuild(Consumer<String> onSelect) {
            removeAll();
            for (TabItem it : items) {
                PillBtn b = new PillBtn(it.key(), it.label(), it.key().equals(activeKey));
                b.addActionListener(e -> {
                    setActiveKey(it.key());
                    onSelect.accept(it.key());
                });
                add(b);
            }
        }

        private static class PillBtn extends javax.swing.JButton {
            final String key;
            private boolean active;
            private boolean hovered;

            PillBtn(String key, String label, boolean active) {
                super(label);
                this.key = key;
                this.active = active;
                setFocusPainted(false);
                setBorderPainted(false);
                setContentAreaFilled(false);
                setOpaque(false);
                setFont(Theme.fontSemi(13));
                setMargin(new Insets(8, 6, 8, 6));
                setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                addMouseListener(new MouseAdapter() {
                    @Override public void mouseEntered(MouseEvent e) { hovered = true; repaint(); }
                    @Override public void mouseExited(MouseEvent e) { hovered = false; repaint(); }
                });
            }

            void setActive(boolean active) {
                this.active = active;
                repaint();
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();
                if (active) {
                    g2.setColor(Theme.shadowColor());
                    g2.fill(new RoundRectangle2D.Double(0, 1, w - 1, h - 1, 14, 14));
                    g2.setColor(Theme.surface());
                    g2.fill(new RoundRectangle2D.Double(0, 0, w - 1, h - 2, 14, 14));
                }
                g2.setFont(getFont());
                g2.setColor(active || hovered ? Theme.text() : Theme.muted());
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(getText(), (w - fm.stringWidth(getText())) / 2,
                        (h - fm.getHeight()) / 2 + fm.getAscent());
                g2.dispose();
            }
        }
    }

    private static void paintFieldFrame(Graphics g, int w, int h, boolean focused, VectorIcon.Kind leadingIcon) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int pad = 2;
        double rw = w - pad * 2.0 - 1;
        double rh = h - pad * 2.0 - 1;
        if (focused) {
            g2.setColor(Theme.ring());
            g2.setStroke(new BasicStroke(3f));
            g2.draw(new RoundRectangle2D.Double(pad - 1, pad - 1, rw + 2, rh + 2, 18, 18));
        }
        g2.setColor(Theme.surface());
        g2.fill(new RoundRectangle2D.Double(pad, pad, rw, rh, 16, 16));
        g2.setColor(focused ? Theme.accent() : Theme.borderStrong());
        g2.setStroke(new BasicStroke(1f));
        g2.draw(new RoundRectangle2D.Double(pad, pad, rw, rh, 16, 16));

        if (leadingIcon != null) {
            new VectorIcon(leadingIcon, 17, Theme.muted()).paintIcon(null, g2, 13, (h - 17) / 2);
        }
        g2.dispose();
    }

    public static JPanel labeled(String labelText, Component input) {
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.setOpaque(false);
        JLabel lbl = new JLabel(labelText) {
            @Override
            public Color getForeground() {
                return Theme.text2();
            }
        };
        lbl.setFont(Theme.fontSemi(13));
        p.add(lbl, BorderLayout.NORTH);
        p.add(input, BorderLayout.CENTER);
        return p;
    }

    public static JPanel fieldRow(String labelText, Component input) {
        return labeled(labelText, input);
    }

    public static JPanel searchBox(IconTextField tf) {
        tf.setPreferredSize(new Dimension(260, 38));
        return tf;
    }

    public static JPanel inlineFlow(Component... comps) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        p.setOpaque(false);
        for (Component c : comps) p.add(c);
        return p;
    }
}
