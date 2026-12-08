package com.fixloop.ui.screens;

import com.fixloop.dto.MeResponse;
import com.fixloop.dto.NotificationResponse;
import com.fixloop.dto.PasswordChangeRequest;
import com.fixloop.dto.ProfileRequest;
import com.fixloop.dto.RepairDiagnosisResponse;
import com.fixloop.dto.RepairResponse;
import com.fixloop.ui.Theme;
import com.fixloop.ui.VectorIcon;
import com.fixloop.ui.api.ApiClient;
import com.fixloop.ui.components.FixloopWidgets;
import com.fixloop.ui.components.ModalDialog;
import com.fixloop.ui.components.OverlayManager;
import com.fixloop.ui.components.RoundedPanel;
import com.fixloop.ui.components.StyledButton;
import com.fixloop.ui.components.StyledInputs;
import com.fixloop.ui.components.TagBadge;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.event.ActionListener;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

/**
 * Shared authenticated workspace shell matching renderShell() in common.js:
 * 262px dark left sidebar, topbar with actions/refresh/bell/theme toggle,
 * scrollable main content area (max 1240px), and shared domain helpers.
 */
public class WorkspaceShell extends JPanel {

    public record NavItem(String key, String label, VectorIcon.Kind icon, int badgeCount) {}
    public record ChipItem(String value, String label, int count) {}

    protected final JFrame frame;
    protected final ApiClient api;
    protected final OverlayManager overlay;
    private Runnable onRefresh;
    private Runnable onAlerts;
    private final Runnable onSignOut;

    private final JPanel navListPanel = new JPanel();
    private final JPanel whoPanel = new JPanel(new BorderLayout(10, 0));
    private final JLabel crumbLabel = new JLabel();
    private final JLabel titleLabel = new JLabel();
    private final JLabel subtitleLabel = new JLabel();
    private final JPanel headerActionsWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
    private final StyledButton bellBtn;
    private final StyledButton themeBtn;
    private final JPanel mainInner;
    private final JScrollPane mainScroll;

    private final String actorLabel;
    private MeResponse me;

    public WorkspaceShell(JFrame frame, ApiClient api, OverlayManager overlay,
                          String actorLabel, MeResponse me,
                          Runnable onRefresh, Runnable onAlerts, Runnable onSignOut) {
        this.frame = frame;
        this.api = api;
        this.overlay = overlay;
        this.actorLabel = actorLabel;
        this.me = me;
        this.onRefresh = onRefresh;
        this.onAlerts = onAlerts;
        this.onSignOut = onSignOut;

        setLayout(new BorderLayout());
        setOpaque(false);

        // ===== Left Sidebar (262px, always #111315) =====
        JPanel aside = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                g.setColor(Theme.asideBg());
                g.fillRect(0, 0, getWidth(), getHeight());
                g.setColor(Theme.asideBorder());
                g.drawLine(getWidth() - 1, 0, getWidth() - 1, getHeight());
            }
        };
        aside.setOpaque(false);
        aside.setPreferredSize(new Dimension(262, 100));
        aside.setBorder(BorderFactory.createEmptyBorder(20, 14, 16, 14));

        // Brand Header
        JPanel brandBox = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                g.setColor(Theme.asideBorder());
                g.drawLine(0, getHeight() - 1, getWidth(), getHeight() - 1);
            }
        };
        brandBox.setOpaque(false);
        brandBox.setLayout(new BoxLayout(brandBox, BoxLayout.Y_AXIS));
        brandBox.setBorder(BorderFactory.createEmptyBorder(2, 8, 16, 8));

        JPanel lockup = TagBadge.logoLockup(true, 19);
        lockup.setAlignmentX(Component.LEFT_ALIGNMENT);
        TagBadge pill = new TagBadge(actorLabel.toUpperCase(), TagBadge.Tone.DARK_PILL, true);
        pill.setAlignmentX(Component.LEFT_ALIGNMENT);

        brandBox.add(lockup);
        brandBox.add(Box.createVerticalStrut(10));
        brandBox.add(pill);

        navListPanel.setOpaque(false);
        navListPanel.setLayout(new BoxLayout(navListPanel, BoxLayout.Y_AXIS));
        navListPanel.setBorder(BorderFactory.createEmptyBorder(14, 0, 14, 0));

        whoPanel.setOpaque(false);
        whoPanel.setBorder(BorderFactory.createEmptyBorder(14, 8, 4, 4));
        JPanel whoWrap = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                g.setColor(Theme.asideBorder());
                g.drawLine(0, 0, getWidth(), 0);
            }
        };
        whoWrap.setOpaque(false);
        whoWrap.add(whoPanel, BorderLayout.CENTER);
        refreshWhoFooter();

        aside.add(brandBox, BorderLayout.NORTH);
        aside.add(navListPanel, BorderLayout.CENTER);
        aside.add(whoWrap, BorderLayout.SOUTH);

        // ===== Right Workspace =====
        JPanel workspace = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                g.setColor(Theme.bg());
                g.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        workspace.setOpaque(false);

        JPanel topbar = new JPanel(new BorderLayout(16, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                g.setColor(Theme.topbarBg());
                g.fillRect(0, 0, getWidth(), getHeight());
                g.setColor(Theme.border());
                g.drawLine(0, getHeight() - 1, getWidth(), getHeight() - 1);
            }
        };
        topbar.setOpaque(false);
        topbar.setBorder(BorderFactory.createEmptyBorder(14, 32, 14, 32));

        JPanel titleLeft = new JPanel();
        titleLeft.setOpaque(false);
        titleLeft.setLayout(new BoxLayout(titleLeft, BoxLayout.Y_AXIS));
        crumbLabel.setText(("FixLoop · " + actorLabel).toUpperCase());
        crumbLabel.setFont(Theme.fontSemi(11));
        crumbLabel.setForeground(Theme.muted());

        titleLabel.setFont(Theme.fontSemi(21));
        titleLabel.setForeground(Theme.text());

        subtitleLabel.setFont(Theme.font(13));
        subtitleLabel.setForeground(Theme.muted());

        titleLeft.add(crumbLabel);
        titleLeft.add(Box.createVerticalStrut(2));
        titleLeft.add(titleLabel);
        titleLeft.add(Box.createVerticalStrut(2));
        titleLeft.add(subtitleLabel);

        JPanel topRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        topRight.setOpaque(false);
        headerActionsWrap.setOpaque(false);

        StyledButton refreshBtn = StyledButton.iconBtn(VectorIcon.Kind.REFRESH, "Refresh data");
        refreshBtn.addActionListener(e -> {
            if (this.onRefresh != null) this.onRefresh.run();
        });

        bellBtn = StyledButton.iconBtn(VectorIcon.Kind.BELL, "Alerts");
        bellBtn.addActionListener(e -> {
            if (this.onAlerts != null) this.onAlerts.run();
        });

        themeBtn = StyledButton.ghost("").small();
        syncThemeBtn();
        themeBtn.addActionListener(e -> {
            Theme.toggleTheme();
            syncThemeBtn();
            revalidate();
            repaint();
        });

        topRight.add(headerActionsWrap);
        topRight.add(refreshBtn);
        topRight.add(bellBtn);
        topRight.add(themeBtn);

        topbar.add(titleLeft, BorderLayout.CENTER);
        topbar.add(topRight, BorderLayout.EAST);

        // Scrollable <main>
        mainInner = new JPanel();
        mainInner.setOpaque(false);
        mainInner.setLayout(new BoxLayout(mainInner, BoxLayout.Y_AXIS));
        mainInner.setBorder(BorderFactory.createEmptyBorder(24, 32, 44, 32));

        JPanel mainConstraint = new JPanel(new BorderLayout()) {
            @Override
            public Dimension getPreferredSize() {
                Dimension d = super.getPreferredSize();
                return new Dimension(Math.min(1240, d.width), d.height);
            }
        };
        mainConstraint.setOpaque(false);
        mainConstraint.add(mainInner, BorderLayout.NORTH);

        JPanel mainOuter = new JPanel(new BorderLayout());
        mainOuter.setOpaque(false);
        mainOuter.add(mainConstraint, BorderLayout.CENTER);

        mainScroll = new JScrollPane(mainOuter);
        mainScroll.setOpaque(false);
        mainScroll.getViewport().setOpaque(false);
        mainScroll.setBorder(null);
        mainScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        mainScroll.getVerticalScrollBar().setUnitIncrement(18);

        workspace.add(topbar, BorderLayout.NORTH);
        workspace.add(mainScroll, BorderLayout.CENTER);

        add(aside, BorderLayout.WEST);
        add(workspace, BorderLayout.CENTER);
    }

    public void setTopbarHandlers(Runnable onRefresh, Runnable onAlerts) {
        this.onRefresh = onRefresh;
        this.onAlerts = onAlerts;
    }

    public void updateMe(MeResponse updated) {
        this.me = updated;
        refreshWhoFooter();
    }

    private void refreshWhoFooter() {
        whoPanel.removeAll();
        TagBadge.AvatarBadge avatar = new TagBadge.AvatarBadge(Theme.initials(me.name()), 34);

        JPanel meta = new JPanel();
        meta.setOpaque(false);
        meta.setLayout(new BoxLayout(meta, BoxLayout.Y_AXIS));
        JLabel nameLbl = new JLabel(me.name());
        nameLbl.setFont(Theme.fontSemi(13.5f));
        nameLbl.setForeground(Color.WHITE);
        JLabel emailLbl = new JLabel(me.email());
        emailLbl.setFont(Theme.font(12));
        emailLbl.setForeground(Theme.asideMuted());
        meta.add(nameLbl);
        meta.add(emailLbl);

        StyledButton outBtn = StyledButton.asideIconBtn(VectorIcon.Kind.LOGOUT, "Sign out");
        outBtn.addActionListener(e -> onSignOut.run());

        whoPanel.add(avatar, BorderLayout.WEST);
        whoPanel.add(meta, BorderLayout.CENTER);
        whoPanel.add(outBtn, BorderLayout.EAST);
        whoPanel.revalidate();
        whoPanel.repaint();
    }

    private void syncThemeBtn() {
        themeBtn.iconKind(Theme.isDark() ? VectorIcon.Kind.SUN : VectorIcon.Kind.MOON);
        themeBtn.setLabelText(Theme.isDark() ? "Light" : "Dark");
    }

    public void renderShell(List<NavItem> navItems, String activeTab, int unreadCount,
                            String title, String subtitle, List<Component> headerActions,
                            Consumer<String> onNavClick, Component body) {
        int scrollPos = mainScroll.getVerticalScrollBar().getValue();

        crumbLabel.setForeground(Theme.muted());
        titleLabel.setText(title);
        titleLabel.setForeground(Theme.text());
        subtitleLabel.setText(subtitle == null ? "" : subtitle);
        subtitleLabel.setForeground(Theme.muted());
        subtitleLabel.setVisible(subtitle != null && !subtitle.isBlank());
        syncThemeBtn();
        bellBtn.bellDot(unreadCount > 0);

        navListPanel.removeAll();
        for (int i = 0; i < navItems.size(); i++) {
            NavItem item = navItems.get(i);
            StyledButton btn = StyledButton.nav(item.label(), item.icon(), item.badgeCount(), item.key().equals(activeTab));
            btn.setAlignmentX(Component.LEFT_ALIGNMENT);
            btn.addActionListener(e -> onNavClick.accept(item.key()));
            navListPanel.add(btn);
            if (i < navItems.size() - 1) {
                navListPanel.add(Box.createVerticalStrut(4));
            }
        }
        navListPanel.revalidate();
        navListPanel.repaint();

        headerActionsWrap.removeAll();
        if (headerActions != null) {
            for (Component c : headerActions) {
                headerActionsWrap.add(c);
            }
        }
        headerActionsWrap.revalidate();
        headerActionsWrap.repaint();

        mainInner.removeAll();
        if (body instanceof JPanel jp) {
            jp.setAlignmentX(Component.LEFT_ALIGNMENT);
        }
        mainInner.add(body);
        mainInner.revalidate();
        mainInner.repaint();

        SwingUtilities.invokeLater(() -> mainScroll.getVerticalScrollBar().setValue(scrollPos));
    }

    public int getScrollPosition() {
        return mainScroll.getVerticalScrollBar().getValue();
    }

    public void setScrollPosition(int val) {
        SwingUtilities.invokeLater(() -> mainScroll.getVerticalScrollBar().setValue(val));
    }

    public boolean isUserEditing() {
        if (overlay.isDrawerOpen()) return true;
        java.awt.Window activeWin = javax.swing.FocusManager.getCurrentManager().getActiveWindow();
        if (activeWin instanceof javax.swing.JDialog) return true;
        Component focus = javax.swing.FocusManager.getCurrentManager().getFocusOwner();
        return focus instanceof javax.swing.text.JTextComponent || focus instanceof javax.swing.JComboBox;
    }

    protected <T> void executeAsync(Callable<T> task, Consumer<T> onSuccess) {
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return task.call();
            }

            @Override
            protected void done() {
                try {
                    onSuccess.accept(get());
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    overlay.showToast(cause.getMessage(), OverlayManager.ToastTone.ERR);
                }
            }
        }.execute();
    }

    protected void runAction(Callable<Void> action, String successMsg, Runnable syncAndRender) {
        executeAsync(() -> {
            action.call();
            return null;
        }, ignored -> {
            if (successMsg != null && !successMsg.isBlank()) {
                overlay.showToast(successMsg, OverlayManager.ToastTone.OK);
            }
            syncAndRender.run();
        });
    }

    protected JPanel buildToolbar(List<ChipItem> chips, String activeChip, String query,
                                  String searchPlaceholder, Consumer<String> onChipSelect,
                                  Consumer<String> onSearchChange) {
        JPanel toolbar = new JPanel(new BorderLayout(12, 8));
        toolbar.setOpaque(false);
        toolbar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 120));

        JPanel chipWrap = new JPanel(new FixloopWidgets.WrapLayout(FlowLayout.LEFT, 6, 6));
        chipWrap.setOpaque(false);
        for (ChipItem c : chips) {
            StyledButton chip = StyledButton.chip(c.label(), c.count(), c.value().equals(activeChip));
            chip.addActionListener(e -> onChipSelect.accept(c.value()));
            chipWrap.add(chip);
        }

        StyledInputs.IconTextField search = new StyledInputs.IconTextField(searchPlaceholder, VectorIcon.Kind.SEARCH);
        search.setText(query);
        search.setPreferredSize(new Dimension(260, 38));
        search.field().getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { onSearchChange.accept(search.getText()); }
            @Override public void removeUpdate(DocumentEvent e) { onSearchChange.accept(search.getText()); }
            @Override public void changedUpdate(DocumentEvent e) { onSearchChange.accept(search.getText()); }
        });

        JPanel searchWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 4));
        searchWrap.setOpaque(false);
        searchWrap.add(search);

        toolbar.add(chipWrap, BorderLayout.CENTER);
        toolbar.add(searchWrap, BorderLayout.EAST);
        return toolbar;
    }

    protected JPanel buildAlertsBody(List<NotificationResponse> notes) {
        if (notes == null || notes.isEmpty()) {
            return FixloopWidgets.emptyState("You are all caught up.");
        }
        JPanel stack = new JPanel();
        stack.setOpaque(false);
        stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));
        for (int i = 0; i < notes.size(); i++) {
            NotificationResponse n = notes.get(i);
            RoundedPanel card = new RoundedPanel();
            card.radius(12).bg(Theme::surface).border(Theme::border).shadow(true);
            card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
            card.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
            card.setAlignmentX(Component.LEFT_ALIGNMENT);

            JPanel top = new JPanel(new BorderLayout(12, 0));
            top.setOpaque(false);
            top.setAlignmentX(Component.LEFT_ALIGNMENT);
            JLabel msg = new JLabel("<html><body style='width:680px'>" + FixloopWidgets.escapeHtml(n.message()) + "</body></html>");
            msg.setFont(Theme.font(14));
            msg.setForeground(Theme.text());
            top.add(msg, BorderLayout.CENTER);
            if (!n.read()) {
                JPanel tagWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
                tagWrap.setOpaque(false);
                tagWrap.add(new TagBadge("New", TagBadge.Tone.WARN));
                top.add(tagWrap, BorderLayout.EAST);
            }

            String ts = n.sentAt() == null ? "" : n.sentAt().toString().replace('T', ' ');
            if (ts.length() > 16) ts = ts.substring(0, 16);
            JLabel timeLbl = new JLabel(ts);
            timeLbl.setFont(Theme.font(12));
            timeLbl.setForeground(Theme.muted());
            timeLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

            card.add(top);
            card.add(Box.createVerticalStrut(8));
            card.add(timeLbl);

            stack.add(card);
            if (i < notes.size() - 1) stack.add(Box.createVerticalStrut(12));
        }
        return stack;
    }

    protected JPanel buildProfileCard(String roleText, List<StyledButton> extraButtons) {
        RoundedPanel card = new RoundedPanel();
        card.radius(12).bg(Theme::surface).border(Theme::border).shadow(true);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createEmptyBorder(20, 22, 20, 22));

        JLabel name = new JLabel(me.name());
        name.setFont(Theme.fontSemi(16));
        name.setForeground(Theme.text());
        name.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel sub = new JLabel(me.email() + " · " + roleText);
        sub.setFont(Theme.font(14));
        sub.setForeground(Theme.muted());
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);

        card.add(name);
        card.add(Box.createVerticalStrut(6));
        card.add(sub);

        if ("TECHNICIAN".equals(me.role())) {
            card.add(Box.createVerticalStrut(10));
            String skills = (me.skills() == null || me.skills().isBlank()) ? "None listed" : me.skills();
            JLabel sk = new JLabel("<html><b>Skills:</b> " + FixloopWidgets.escapeHtml(skills) + "</html>");
            sk.setFont(Theme.font(14));
            sk.setForeground(Theme.text());
            sk.setAlignmentX(Component.LEFT_ALIGNMENT);
            card.add(sk);

            card.add(Box.createVerticalStrut(6));
            String ratingTxt = (me.ratingCount() != null && me.ratingCount() > 0)
                    ? String.format("Average rating %.1f across %d completed repairs", me.rating(), me.ratingCount())
                    : "No customer ratings yet";
            JLabel rt = new JLabel(ratingTxt);
            rt.setFont(Theme.font(13));
            rt.setForeground(Theme.muted());
            rt.setAlignmentX(Component.LEFT_ALIGNMENT);
            card.add(rt);
        }

        card.add(Box.createVerticalStrut(14));
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        btns.setOpaque(false);
        btns.setAlignmentX(Component.LEFT_ALIGNMENT);
        for (StyledButton b : extraButtons) {
            btns.add(b);
        }
        card.add(btns);
        return card;
    }

    protected void openEditName(Runnable onUpdated) {
        ModalDialog.ask(frame, overlay, "Edit display name",
                List.of(ModalDialog.FieldSpec.text("name", "Full name", me.name())),
                "Save",
                v -> executeAsync(
                        () -> api.put("/api/me", new ProfileRequest(v.get("name")), com.fixloop.dto.AuthResponse.class),
                        res -> {
                            me = new MeResponse(me.id(), res.name(), me.email(), me.role(),
                                    me.skills(), me.rating(), me.ratingCount());
                            updateMe(me);
                            overlay.showToast("Profile updated.", OverlayManager.ToastTone.OK);
                            onUpdated.run();
                        }));
    }

    protected void openChangePassword() {
        ModalDialog.ask(frame, overlay, "Change password",
                List.of(
                        ModalDialog.FieldSpec.password("currentPassword", "Current password"),
                        ModalDialog.FieldSpec.password("newPassword", "New password (6 or more characters)"),
                        ModalDialog.FieldSpec.password("confirmPassword", "Confirm new password")
                ),
                "Update",
                v -> {
                    String np = v.get("newPassword");
                    String cp = v.get("confirmPassword");
                    if (!np.equals(cp)) {
                        overlay.showToast("New passwords do not match.", OverlayManager.ToastTone.ERR);
                        return;
                    }
                    if (np.length() < 6) {
                        overlay.showToast("Password must have at least 6 characters.", OverlayManager.ToastTone.ERR);
                        return;
                    }
                    executeAsync(() -> {
                        api.put("/api/me/password", new PasswordChangeRequest(v.get("currentPassword"), np), Void.class);
                        return null;
                    }, ignored -> overlay.showToast("Password updated.", OverlayManager.ToastTone.OK));
                });
    }

    protected void openRepairDiagnosticsDrawer(RepairResponse r) {
        overlay.showToast("Analyzing issue…", OverlayManager.ToastTone.NEUTRAL);
        executeAsync(
                () -> api.post("/api/ai/diagnose", Map.of("repairId", r.id()), RepairDiagnosisResponse.class),
                diag -> overlay.openDrawer(r.productName(), "Issue Diagnostics", FixloopWidgets.diagBox(diag))
        );
    }

    protected RoundedPanel buildRepairCard(RepairResponse r, String[][] metaPairs,
                                           Component extraActions, List<Component> footButtons) {
        RoundedPanel card = new RoundedPanel();
        card.radius(12).bg(Theme::surface).border(Theme::border).shadow(true);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);

        // Card Header
        JPanel head = new JPanel(new BorderLayout(12, 0));
        head.setOpaque(false);
        head.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel titleRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        titleRow.setOpaque(false);
        titleRow.add(new TagBadge.IconTile(Theme.categoryIcon(r.category()), 38,
                Theme::surface2, Theme::border, Theme::accentText));

        JPanel titleTxt = new JPanel();
        titleTxt.setOpaque(false);
        titleTxt.setLayout(new BoxLayout(titleTxt, BoxLayout.Y_AXIS));
        JLabel pName = new JLabel(r.productName());
        pName.setFont(Theme.fontSemi(16));
        pName.setForeground(Theme.text());
        JLabel pCat = new JLabel(r.category());
        pCat.setFont(Theme.font(13));
        pCat.setForeground(Theme.muted());
        titleTxt.add(pName);
        titleTxt.add(pCat);
        titleRow.add(titleTxt);

        TagBadge.Tone tagTone = "COMPLETED".equals(r.status()) ? TagBadge.Tone.OK
                : "CANCELLED".equals(r.status()) ? TagBadge.Tone.BAD : TagBadge.Tone.NEUTRAL;
        JPanel tagWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        tagWrap.setOpaque(false);
        tagWrap.add(new TagBadge(Theme.statusLabel(r.status()), tagTone));

        head.add(titleRow, BorderLayout.CENTER);
        head.add(tagWrap, BorderLayout.EAST);
        card.add(head);

        card.add(Box.createVerticalStrut(11));
        JLabel issueLbl = new JLabel("<html><body style='width:680px'>" + FixloopWidgets.escapeHtml(r.issue()) + "</body></html>");
        issueLbl.setFont(Theme.font(14));
        issueLbl.setForeground(Theme.text());
        issueLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(issueLbl);

        card.add(Box.createVerticalStrut(10));
        TagBadge.TimelineStepper stepper = new TagBadge.TimelineStepper(r.status());
        stepper.setAlignmentX(Component.LEFT_ALIGNMENT);
        stepper.setMaximumSize(new Dimension(Integer.MAX_VALUE, stepper.getPreferredSize().height));
        card.add(stepper);

        card.add(Box.createVerticalStrut(10));
        JPanel meta = FixloopWidgets.metaGrid(metaPairs);
        meta.setAlignmentX(Component.LEFT_ALIGNMENT);
        meta.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        card.add(meta);

        if (r.feedbackComment() != null && !r.feedbackComment().isBlank()) {
            card.add(Box.createVerticalStrut(10));
            String prefix = "TECHNICIAN".equals(me.role()) ? "Customer review: \"" : "Your review: \"";
            JLabel rev = new JLabel("<html>" + prefix + FixloopWidgets.escapeHtml(r.feedbackComment()) + "\"</html>");
            rev.setFont(Theme.font(13));
            rev.setForeground(Theme.muted());
            rev.setAlignmentX(Component.LEFT_ALIGNMENT);
            card.add(rev);
        }

        if (extraActions != null) {
            card.add(Box.createVerticalStrut(11));
            if (extraActions instanceof JPanel jp) {
                jp.setAlignmentX(Component.LEFT_ALIGNMENT);
            }
            card.add(extraActions);
        }

        card.add(Box.createVerticalStrut(12));
        JPanel foot = new JPanel(new FixloopWidgets.WrapLayout(FlowLayout.LEFT, 8, 4)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                g.setColor(Theme.border());
                g.drawLine(0, 0, getWidth(), 0);
            }
        };
        foot.setOpaque(false);
        foot.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));
        foot.setAlignmentX(Component.LEFT_ALIGNMENT);
        for (Component c : footButtons) {
            foot.add(c);
        }
        card.add(foot);

        return card;
    }

    protected static String formatCost(BigDecimal val) {
        return (val != null && val.compareTo(BigDecimal.ZERO) > 0) ? Theme.money(val) : "—";
    }

    protected static ActionListener diagListener(Runnable r) {
        return e -> r.run();
    }
}
