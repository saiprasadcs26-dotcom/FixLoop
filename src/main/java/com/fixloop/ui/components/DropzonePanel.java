package com.fixloop.ui.components;

import com.fixloop.ui.Theme;
import com.fixloop.ui.VectorIcon;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.TransferHandler;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.datatransfer.DataFlavor;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.util.List;
import java.util.function.Consumer;

/**
 * Dashed drag-and-drop and click-to-browse invoice upload dropzone matching .dropzone in app.css.
 */
public class DropzonePanel extends RoundedPanel {

    private File selectedFile;
    private final JLabel fileNameLabel;
    private boolean dragging = false;
    private Consumer<File> onFileChange;

    public DropzonePanel() {
        radius(12)
                .bg(() -> dragging ? Theme.accentSoft() : Theme.surface2())
                .border(() -> dragging ? Theme.accent() : Theme.borderStrong())
                .dashed(true);

        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(BorderFactory.createEmptyBorder(20, 16, 20, 16));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        TagBadge.IconTile iconTile = new TagBadge.IconTile(
                VectorIcon.Kind.UPLOAD, 36, Theme::surface, Theme::border, Theme::accentText
        );
        iconTile.setAlignmentX(Component.CENTER_ALIGNMENT);

        fileNameLabel = new JLabel("Choose or drop invoice file");
        fileNameLabel.setFont(Theme.fontSemi(13));
        fileNameLabel.setForeground(Theme.text());
        fileNameLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel sub = new JLabel("PDF, PNG, or JPG up to 5 MB");
        sub.setFont(Theme.font(12));
        sub.setForeground(Theme.muted());
        sub.setAlignmentX(Component.CENTER_ALIGNMENT);

        add(iconTile);
        add(Box.createVerticalStrut(8));
        add(fileNameLabel);
        add(Box.createVerticalStrut(6));
        add(sub);

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (isEnabled()) {
                    dragging = true;
                    repaint();
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                dragging = false;
                repaint();
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (isEnabled()) {
                    browse();
                }
            }
        });

        setTransferHandler(new TransferHandler() {
            @Override
            public boolean canImport(TransferSupport support) {
                if (!isEnabled() || !support.isDataFlavorSupported(DataFlavor.javaFileListFlavor)) {
                    return false;
                }
                dragging = true;
                repaint();
                return true;
            }

            @Override
            @SuppressWarnings("unchecked")
            public boolean importData(TransferSupport support) {
                dragging = false;
                repaint();
                try {
                    List<File> files = (List<File>) support.getTransferable()
                            .getTransferData(DataFlavor.javaFileListFlavor);
                    if (files != null && !files.isEmpty()) {
                        setSelectedFile(files.get(0));
                        return true;
                    }
                } catch (Exception ignored) {
                }
                return false;
            }
        });
    }

    public void onFileChange(Consumer<File> listener) {
        this.onFileChange = listener;
    }

    public File getSelectedFile() {
        return selectedFile;
    }

    public void setSelectedFile(File file) {
        this.selectedFile = file;
        if (file != null) {
            long kb = Math.max(1, Math.round(file.length() / 1024.0));
            fileNameLabel.setText(file.getName() + " (" + kb + " KB)");
        } else {
            fileNameLabel.setText("Choose or drop invoice file");
        }
        if (onFileChange != null) {
            onFileChange.accept(file);
        }
    }

    private void browse() {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Choose invoice file");
        fc.setFileFilter(new FileNameExtensionFilter("Invoice files (PDF, PNG, JPG)", "pdf", "png", "jpg", "jpeg"));
        if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            setSelectedFile(fc.getSelectedFile());
        }
    }
}
