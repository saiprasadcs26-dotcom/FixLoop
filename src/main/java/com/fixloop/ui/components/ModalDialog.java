package com.fixloop.ui.components;

import com.fixloop.ui.Theme;
import com.fixloop.validation.EmailValidator;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.KeyStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Custom styled modal dialog matching <dialog> in app.css (16px rounded surface,
 * dimmed backdrop on parent frame, Escape-to-close, and form field builders).
 */
public final class ModalDialog {

    public enum FieldType { TEXT, EMAIL, PASSWORD, NUMBER, DATE, SELECT, TEXTAREA, FILE }

    public record SelectOption(String value, String label) {
        @Override
        public String toString() {
            return label;
        }
    }

    public static final class FieldSpec {
        public final String key;
        public final String label;
        public final FieldType type;
        public final String value;
        public final String placeholder;
        public final boolean required;
        public final List<SelectOption> options;

        private FieldSpec(String key, String label, FieldType type, String value,
                          String placeholder, boolean required, List<SelectOption> options) {
            this.key = key;
            this.label = label;
            this.type = type;
            this.value = value;
            this.placeholder = placeholder;
            this.required = required;
            this.options = options;
        }

        public static FieldSpec text(String key, String label, String value) {
            return new FieldSpec(key, label, FieldType.TEXT, value, "", true, List.of());
        }

        public static FieldSpec optionalText(String key, String label, String value) {
            return new FieldSpec(key, label, FieldType.TEXT, value, "", false, List.of());
        }

        public static FieldSpec email(String key, String label) {
            return new FieldSpec(key, label, FieldType.EMAIL, "", "", true, List.of());
        }

        public static FieldSpec password(String key, String label) {
            return new FieldSpec(key, label, FieldType.PASSWORD, "", "", true, List.of());
        }

        public static FieldSpec number(String key, String label, String value, boolean required) {
            return new FieldSpec(key, label, FieldType.NUMBER, value, "", required, List.of());
        }

        public static FieldSpec date(String key, String label, String value) {
            return new FieldSpec(key, label, FieldType.DATE, value, "YYYY-MM-DD", true, List.of());
        }

        public static FieldSpec select(String key, String label, String value, List<SelectOption> options) {
            return new FieldSpec(key, label, FieldType.SELECT, value, "", true, options);
        }

        public static FieldSpec textarea(String key, String label, String value, boolean required) {
            return new FieldSpec(key, label, FieldType.TEXTAREA, value, "", required, List.of());
        }

        public static FieldSpec file(String key, String label) {
            return new FieldSpec(key, label, FieldType.FILE, "", "", true, List.of());
        }
    }

    public static final class FormValues {
        private final Map<String, String> strings = new LinkedHashMap<>();
        private final Map<String, File> files = new LinkedHashMap<>();

        public String get(String key) {
            return strings.getOrDefault(key, "");
        }

        public File getFile(String key) {
            return files.get(key);
        }
    }

    private ModalDialog() {
    }

    public static JDialog createBaseDialog(JFrame owner, OverlayManager overlay, int width, Runnable onClose) {
        JDialog dlg = new JDialog(owner, true);
        dlg.setUndecorated(true);
        dlg.setBackground(new Color(0, 0, 0, 0));

        RoundedPanel shell = new RoundedPanel(new BorderLayout())
                .radius(16).bg(Theme::surface).border(Theme::border).shadow(true);
        shell.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        shell.setPreferredSize(new Dimension(width, 100)); // height recalculated on pack
        dlg.setContentPane(shell);

        dlg.getRootPane().registerKeyboardAction(
                e -> {
                    if (onClose != null) onClose.run();
                    dlg.dispose();
                },
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW
        );

        dlg.addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
                if (overlay != null) overlay.pushModalBackdrop();
            }

            @Override
            public void windowClosed(WindowEvent e) {
                if (overlay != null) overlay.popModalBackdrop();
            }

            @Override
            public void windowClosing(WindowEvent e) {
                if (onClose != null) onClose.run();
            }
        });
        return dlg;
    }

    public static void finishAndShow(JDialog dlg, JFrame owner) {
        JPanel content = (JPanel) dlg.getContentPane();
        Dimension pref = content.getLayout().preferredLayoutSize(content);
        int maxH = Math.max(300, owner.getHeight() - 80);
        int targetH = Math.min(maxH, pref.height);
        content.setPreferredSize(new Dimension(pref.width, targetH));
        dlg.pack();
        dlg.setLocationRelativeTo(owner);
        dlg.setVisible(true);
    }

    public static void ask(JFrame owner, OverlayManager overlay, String title,
                           List<FieldSpec> fields, String okLabel, Consumer<FormValues> onOk) {
        JDialog dlg = createBaseDialog(owner, overlay, 460, null);
        JPanel shell = (JPanel) dlg.getContentPane();

        JLabel titleLbl = new JLabel(title);
        titleLbl.setFont(Theme.fontSemi(17));
        titleLbl.setForeground(Theme.text());
        shell.add(titleLbl, BorderLayout.NORTH);

        JPanel formBody = new JPanel();
        formBody.setOpaque(false);
        formBody.setLayout(new BoxLayout(formBody, BoxLayout.Y_AXIS));

        List<Runnable> extractors = new ArrayList<>();
        FormValues values = new FormValues();
        JLabel errLbl = new JLabel();
        errLbl.setFont(Theme.font(12.5f));
        errLbl.setForeground(Theme.bad());
        errLbl.setVisible(false);
        errLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        for (FieldSpec f : fields) {
            formBody.add(Box.createVerticalStrut(12));
            switch (f.type) {
                case FILE -> {
                    DropzonePanel dz = new DropzonePanel();
                    JPanel row = StyledInputs.labeled(f.label, dz);
                    row.setAlignmentX(Component.LEFT_ALIGNMENT);
                    formBody.add(row);
                    extractors.add(() -> {
                        File file = dz.getSelectedFile();
                        if (f.required && (file == null || !file.exists())) {
                            throw new IllegalArgumentException("Please choose a file for " + f.label + ".");
                        }
                        values.files.put(f.key, file);
                    });
                }
                case TEXTAREA -> {
                    StyledInputs.StyledTextAreaPanel ta = new StyledInputs.StyledTextAreaPanel(f.value, f.placeholder, 3);
                    JPanel row = StyledInputs.labeled(f.label, ta);
                    row.setAlignmentX(Component.LEFT_ALIGNMENT);
                    formBody.add(row);
                    extractors.add(() -> {
                        String v = ta.getText();
                        if (f.required && v.trim().isEmpty()) {
                            throw new IllegalArgumentException(f.label + " is required.");
                        }
                        values.strings.put(f.key, v);
                    });
                }
                case SELECT -> {
                    SelectOption[] opts = f.options.toArray(new SelectOption[0]);
                    JComboBox<SelectOption> cb = StyledInputs.combo(opts);
                    if (f.value != null) {
                        for (SelectOption o : opts) {
                            if (o.value().equals(f.value)) {
                                cb.setSelectedItem(o);
                                break;
                            }
                        }
                    }
                    JPanel row = StyledInputs.labeled(f.label, cb);
                    row.setAlignmentX(Component.LEFT_ALIGNMENT);
                    formBody.add(row);
                    extractors.add(() -> {
                        SelectOption sel = (SelectOption) cb.getSelectedItem();
                        values.strings.put(f.key, sel == null ? "" : sel.value());
                    });
                }
                case PASSWORD -> {
                    StyledInputs.IconPasswordField pf = new StyledInputs.IconPasswordField(f.placeholder, null);
                    JPanel row = StyledInputs.labeled(f.label, pf);
                    row.setAlignmentX(Component.LEFT_ALIGNMENT);
                    formBody.add(row);
                    extractors.add(() -> {
                        String v = pf.getPasswordText();
                        if (f.required && v.isEmpty()) {
                            throw new IllegalArgumentException(f.label + " is required.");
                        }
                        values.strings.put(f.key, v);
                    });
                }
                default -> {
                    StyledInputs.IconTextField tf = new StyledInputs.IconTextField(f.placeholder, null);
                    tf.setText(f.value);
                    JPanel row = StyledInputs.labeled(f.label, tf);
                    row.setAlignmentX(Component.LEFT_ALIGNMENT);
                    formBody.add(row);
                    extractors.add(() -> {
                        String v = tf.getText().trim();
                        if (f.required && v.isEmpty()) {
                            throw new IllegalArgumentException(f.label + " is required.");
                        }
                        if (f.type == FieldType.EMAIL && !v.isEmpty() && !EmailValidator.isValid(v)) {
                            throw new IllegalArgumentException("Please enter a valid email address.");
                        }
                        if (f.type == FieldType.NUMBER && !v.isEmpty()) {
                            try {
                                double d = Double.parseDouble(v);
                                if (d < 0) throw new IllegalArgumentException(f.label + " cannot be negative.");
                            } catch (NumberFormatException ex) {
                                throw new IllegalArgumentException(f.label + " must be a valid number.");
                            }
                        }
                        values.strings.put(f.key, v);
                    });
                }
            }
        }

        formBody.add(Box.createVerticalStrut(8));
        formBody.add(errLbl);

        JScrollPane sp = new JScrollPane(formBody);
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.setBorder(null);
        sp.getVerticalScrollBar().setUnitIncrement(14);
        shell.add(sp, BorderLayout.CENTER);

        JPanel foot = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        foot.setOpaque(false);
        foot.setBorder(BorderFactory.createEmptyBorder(14, 0, 0, 0));

        StyledButton cancelBtn = StyledButton.ghost("Cancel");
        cancelBtn.addActionListener(e -> dlg.dispose());

        StyledButton okBtn = StyledButton.primary(okLabel == null || okLabel.isBlank() ? "Save" : okLabel);
        okBtn.addActionListener(e -> {
            try {
                errLbl.setVisible(false);
                for (Runnable r : extractors) {
                    r.run();
                }
                dlg.dispose();
                onOk.accept(values);
            } catch (IllegalArgumentException ex) {
                errLbl.setText(ex.getMessage());
                errLbl.setVisible(true);
                dlg.pack();
            }
        });
        dlg.getRootPane().setDefaultButton(okBtn);

        foot.add(cancelBtn);
        foot.add(okBtn);
        shell.add(foot, BorderLayout.SOUTH);

        finishAndShow(dlg, owner);
    }

    public static void info(JFrame owner, OverlayManager overlay, String title, Component body) {
        JDialog dlg = createBaseDialog(owner, overlay, 470, null);
        JPanel shell = (JPanel) dlg.getContentPane();

        JLabel titleLbl = new JLabel(title);
        titleLbl.setFont(Theme.fontSemi(17));
        titleLbl.setForeground(Theme.text());
        shell.add(titleLbl, BorderLayout.NORTH);

        JPanel mid = new JPanel(new BorderLayout());
        mid.setOpaque(false);
        mid.setBorder(BorderFactory.createEmptyBorder(12, 0, 0, 0));
        mid.add(body, BorderLayout.CENTER);
        shell.add(mid, BorderLayout.CENTER);

        JPanel foot = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        foot.setOpaque(false);
        foot.setBorder(BorderFactory.createEmptyBorder(14, 0, 0, 0));
        StyledButton closeBtn = StyledButton.primary("Close");
        closeBtn.addActionListener(e -> dlg.dispose());
        dlg.getRootPane().setDefaultButton(closeBtn);
        foot.add(closeBtn);
        shell.add(foot, BorderLayout.SOUTH);

        finishAndShow(dlg, owner);
    }
}
