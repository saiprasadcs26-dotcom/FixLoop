package com.fixloop.ui;

import com.fixloop.dto.AuthResponse;
import com.fixloop.dto.MeResponse;
import com.fixloop.ui.api.ApiClient;
import com.fixloop.ui.components.FixloopWidgets;
import com.fixloop.ui.components.OverlayManager;
import com.fixloop.ui.components.RoundedPanel;
import com.fixloop.ui.components.StyledButton;
import com.fixloop.ui.screens.AdminPanel;
import com.fixloop.ui.screens.AuthPanel;
import com.fixloop.ui.screens.CustomerPanel;
import com.fixloop.ui.screens.TechnicianPanel;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.GraphicsConfiguration;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.MenuItem;
import java.awt.PopupMenu;
import java.awt.Rectangle;
import java.awt.SystemTray;
import java.awt.TrayIcon;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.prefs.Preferences;

/**
 * Main Swing JFrame hosting FixLoop: handles initial JWT session check,
 * boot loading/error card, routing between AuthPanel and role workspaces,
 * window bounds persistence, keyboard shortcuts, system tray integration,
 * 10-minute JWT refresh, and 30-second auto-refresh.
 */
public class FixloopFrame extends JFrame {

    private static final Preferences WIN_PREFS = Preferences.userNodeForPackage(FixloopFrame.class);

    private final ApiClient api;
    private final OverlayManager overlay;
    private final JPanel rootContainer = new JPanel(new BorderLayout());
    private Timer autoRefreshTimer;
    private Timer jwtRefreshTimer;
    private JPanel currentWorkspace;
    private TrayIcon trayIcon;

    public FixloopFrame(String baseUrl) {
        super("FixLoop — Warranty & Repair Operations");
        this.api = new ApiClient(baseUrl);
        this.overlay = new OverlayManager(this);

        setIconImage(VectorIcon.createAppIconImage());
        setMinimumSize(new Dimension(980, 680));
        restoreWindowBounds();

        setContentPane(rootContainer);
        installKeyboardShortcuts();
        installSystemTray();

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                saveWindowBounds();
            }

            @Override
            public void windowClosed(WindowEvent e) {
                saveWindowBounds();
                stopTimers();
                removeSystemTray();
            }
        });

        Theme.addThemeListener(() -> SwingUtilities.invokeLater(() -> {
            rootContainer.revalidate();
            rootContainer.repaint();
            overlay.layoutOverlays();
        }));

        api.setOnUnauthorized(() -> SwingUtilities.invokeLater(() -> {
            stopTimers();
            overlay.closeDrawer();
            showAuth();
            overlay.showToast("Session expired. Please sign in again.", OverlayManager.ToastTone.ERR);
        }));

        if (api.getToken() != null) {
            bootSession();
        } else {
            showAuth();
        }
    }

    private void restoreWindowBounds() {
        int w = WIN_PREFS.getInt("win_w", 1320);
        int h = WIN_PREFS.getInt("win_h", 840);
        w = Math.max(980, w);
        h = Math.max(680, h);
        setSize(w, h);

        int x = WIN_PREFS.getInt("win_x", Integer.MIN_VALUE);
        int y = WIN_PREFS.getInt("win_y", Integer.MIN_VALUE);
        if (x != Integer.MIN_VALUE && y != Integer.MIN_VALUE) {
            GraphicsConfiguration gc = getGraphicsConfiguration();
            Rectangle bounds = gc != null ? gc.getBounds() : new Rectangle(0, 0, 1920, 1080);
            if (x >= bounds.x - 100 && x < bounds.x + bounds.width - 150
                    && y >= bounds.y - 40 && y < bounds.y + bounds.height - 150) {
                setLocation(x, y);
            } else {
                setLocationRelativeTo(null);
            }
        } else {
            setLocationRelativeTo(null);
        }
        if (WIN_PREFS.getBoolean("win_max", false)) {
            setExtendedState(getExtendedState() | JFrame.MAXIMIZED_BOTH);
        }
    }

    private void saveWindowBounds() {
        boolean max = (getExtendedState() & JFrame.MAXIMIZED_BOTH) == JFrame.MAXIMIZED_BOTH;
        WIN_PREFS.putBoolean("win_max", max);
        if (!max) {
            WIN_PREFS.putInt("win_x", getX());
            WIN_PREFS.putInt("win_y", getY());
            WIN_PREFS.putInt("win_w", getWidth());
            WIN_PREFS.putInt("win_h", getHeight());
        }
    }

    private void installKeyboardShortcuts() {
        JComponent root = getRootPane();
        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "closeDrawer");
        root.getActionMap().put("closeDrawer", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (overlay.isDrawerOpen()) {
                    overlay.closeDrawer();
                }
            }
        });

        AbstractAction refreshAct = new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                refreshActiveWorkspace(true);
            }
        };
        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0), "refreshData");
        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_R, InputEvent.CTRL_DOWN_MASK), "refreshData");
        root.getActionMap().put("refreshData", refreshAct);

        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_D, InputEvent.CTRL_DOWN_MASK), "toggleTheme");
        root.getActionMap().put("toggleTheme", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                Theme.toggleTheme();
            }
        });
    }

    private void installSystemTray() {
        if (!SystemTray.isSupported()) return;
        try {
            SystemTray tray = SystemTray.getSystemTray();
            PopupMenu menu = new PopupMenu();

            MenuItem openItem = new MenuItem("Open FixLoop");
            openItem.addActionListener(e -> SwingUtilities.invokeLater(() -> {
                if ((getExtendedState() & JFrame.ICONIFIED) != 0) {
                    setExtendedState(getExtendedState() & ~JFrame.ICONIFIED);
                }
                setVisible(true);
                toFront();
                requestFocus();
            }));

            MenuItem themeItem = new MenuItem("Toggle Light / Dark");
            themeItem.addActionListener(e -> SwingUtilities.invokeLater(Theme::toggleTheme));

            MenuItem exitItem = new MenuItem("Exit FixLoop");
            exitItem.addActionListener(e -> SwingUtilities.invokeLater(this::dispose));

            menu.add(openItem);
            menu.add(themeItem);
            menu.addSeparator();
            menu.add(exitItem);

            trayIcon = new TrayIcon(VectorIcon.createAppIconImage(), "FixLoop", menu);
            trayIcon.setImageAutoSize(true);
            trayIcon.addActionListener(e -> openItem.getActionListeners()[0].actionPerformed(e));
            tray.add(trayIcon);
        } catch (Exception ignored) {
            trayIcon = null;
        }
    }

    private void removeSystemTray() {
        if (trayIcon != null && SystemTray.isSupported()) {
            try {
                SystemTray.getSystemTray().remove(trayIcon);
            } catch (Exception ignored) {
            }
            trayIcon = null;
        }
    }

    private void refreshActiveWorkspace(boolean showToast) {
        String msg = showToast ? "Refreshed." : null;
        if (currentWorkspace instanceof CustomerPanel cp) {
            if (showToast) cp.syncAndRender(msg); else cp.backgroundSync();
        } else if (currentWorkspace instanceof TechnicianPanel tp) {
            if (showToast) tp.syncAndRender(msg); else tp.backgroundSync();
        } else if (currentWorkspace instanceof AdminPanel ap) {
            if (showToast) ap.syncAndRender(msg); else ap.backgroundSync();
        }
    }

    private void showBootLoading() {
        setTitle("FixLoop — Loading…");
        JPanel p = new JPanel(new GridBagLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                g.setColor(Theme.bg());
                g.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        JPanel row = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        row.setOpaque(false);
        FixloopWidgets.SpinnerIndicator spin = new FixloopWidgets.SpinnerIndicator();
        spin.start();
        JLabel lbl = new JLabel("Loading FixLoop…");
        lbl.setFont(Theme.fontSemi(14.5f));
        lbl.setForeground(Theme.muted());
        row.add(spin);
        row.add(lbl);
        p.add(row, new GridBagConstraints());
        swapRoot(p);
    }

    private void showBootError(String message) {
        setTitle("FixLoop — Error");
        JPanel outer = new JPanel(new GridBagLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                g.setColor(Theme.bg());
                g.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        RoundedPanel card = new RoundedPanel();
        card.radius(12).bg(Theme::surface).border(Theme::border).shadow(true);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        card.setPreferredSize(new Dimension(440, 175));

        JLabel title = new JLabel("Unable to load workspace");
        title.setFont(Theme.fontSemi(16));
        title.setForeground(Theme.text());
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel msg = new JLabel("<html><center>" + FixloopWidgets.escapeHtml(message) + "</center></html>");
        msg.setFont(Theme.font(13));
        msg.setForeground(Theme.muted());
        msg.setAlignmentX(Component.CENTER_ALIGNMENT);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        btns.setOpaque(false);
        btns.setAlignmentX(Component.CENTER_ALIGNMENT);
        StyledButton outBtn = StyledButton.ghost("Sign out");
        outBtn.addActionListener(e -> signOut());
        StyledButton retryBtn = StyledButton.primary("Retry");
        retryBtn.addActionListener(e -> bootSession());
        btns.add(outBtn);
        btns.add(retryBtn);

        card.add(title);
        card.add(Box.createVerticalStrut(10));
        card.add(msg);
        card.add(Box.createVerticalStrut(16));
        card.add(btns);
        outer.add(card, new GridBagConstraints());
        swapRoot(outer);
    }

    private void bootSession() {
        showBootLoading();
        new SwingWorker<MeResponse, Void>() {
            @Override
            protected MeResponse doInBackground() {
                return api.get("/api/me", MeResponse.class);
            }

            @Override
            protected void done() {
                try {
                    MeResponse me = get();
                    openRoleWorkspace(me);
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    if (api.getToken() == null) {
                        showAuth();
                    } else {
                        showBootError(cause.getMessage() != null ? cause.getMessage() : "Unexpected error.");
                    }
                }
            }
        }.execute();
    }

    private void showAuth() {
        stopTimers();
        currentWorkspace = null;
        setTitle("FixLoop — Warranty & Repair Operations");
        AuthPanel auth = new AuthPanel(api, authRes -> {
            MeResponse me = new MeResponse(authRes.id(), authRes.name(), authRes.email(), authRes.role(),
                    null, null, null);
            openRoleWorkspace(me);
        });
        swapRoot(auth);
    }

    private void openRoleWorkspace(MeResponse me) {
        stopTimers();
        overlay.closeDrawer();
        switch (me.role()) {
            case "CUSTOMER" -> {
                setTitle("FixLoop — Customer Panel");
                CustomerPanel cp = new CustomerPanel(this, api, overlay, me, this::signOut);
                currentWorkspace = cp;
                swapRoot(cp);
            }
            case "TECHNICIAN" -> {
                setTitle("FixLoop — Technician Panel");
                TechnicianPanel tp = new TechnicianPanel(this, api, overlay, me, this::signOut);
                currentWorkspace = tp;
                swapRoot(tp);
            }
            case "ADMIN" -> {
                setTitle("FixLoop — Admin Panel");
                AdminPanel ap = new AdminPanel(this, api, overlay, me, this::signOut);
                currentWorkspace = ap;
                swapRoot(ap);
            }
            default -> showAuth();
        }
        startTimers();
    }

    private void signOut() {
        api.setToken(null);
        showAuth();
    }

    private void startTimers() {
        autoRefreshTimer = new Timer(30_000, e -> {
            if (!isActive()) return;
            refreshActiveWorkspace(false);
        });
        autoRefreshTimer.start();

        jwtRefreshTimer = new Timer(10 * 60 * 1000, e -> {
            if (api.getToken() == null) return;
            new SwingWorker<AuthResponse, Void>() {
                @Override
                protected AuthResponse doInBackground() {
                    return api.post("/api/auth/refresh", java.util.Map.of(), AuthResponse.class);
                }

                @Override
                protected void done() {
                    try {
                        AuthResponse refreshed = get();
                        if (refreshed != null && refreshed.token() != null) {
                            api.setToken(refreshed.token());
                        }
                    } catch (Exception ignored) {
                    }
                }
            }.execute();
        });
        jwtRefreshTimer.start();
    }

    private void stopTimers() {
        if (autoRefreshTimer != null) {
            autoRefreshTimer.stop();
            autoRefreshTimer = null;
        }
        if (jwtRefreshTimer != null) {
            jwtRefreshTimer.stop();
            jwtRefreshTimer = null;
        }
    }

    private void swapRoot(Component view) {
        rootContainer.removeAll();
        rootContainer.add(view, BorderLayout.CENTER);
        rootContainer.revalidate();
        rootContainer.repaint();
        overlay.layoutOverlays();
    }
}
