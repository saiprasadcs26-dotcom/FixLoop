package com.fixloop.ui.screens;

import com.fasterxml.jackson.databind.JsonNode;
import com.fixloop.dto.AuthResponse;
import com.fixloop.dto.ForgotPasswordRequest;
import com.fixloop.dto.LoginRequest;
import com.fixloop.dto.RegisterRequest;
import com.fixloop.dto.ResetPasswordRequest;
import com.fixloop.ui.Theme;
import com.fixloop.ui.VectorIcon;
import com.fixloop.validation.EmailValidator;
import com.fixloop.ui.api.ApiClient;
import com.fixloop.ui.components.FixloopWidgets;
import com.fixloop.ui.components.RoundedPanel;
import com.fixloop.ui.components.StyledButton;
import com.fixloop.ui.components.StyledInputs;
import com.fixloop.ui.components.TagBadge;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Editorial 50/50 split authentication view with dynamic card sizing,
 * crisp Light/Dark theme reactivity, and polished form ergonomics.
 */
public class AuthPanel extends JPanel {

    private final ApiClient api;
    private final Consumer<AuthResponse> onAuthenticated;
    private final StyledButton themeBtn;
    private final StyledInputs.PillTabBar tabBar;

    private final JLabel cardTitle;
    private final JLabel cardSub;
    private final JPanel msgWrap = new JPanel(new BorderLayout());
    private final RoundedPanel msgBox;
    private final JLabel msgIcon;
    private final JLabel msgLabel;
    private boolean msgIsOk = false;

    private final JPanel formSlot = new JPanel(new BorderLayout());
    private final Map<String, JPanel> formViews = new LinkedHashMap<>();
    private final RoundedPanel authCard;

    // Login inputs
    private final StyledInputs.IconTextField loginEmail = new StyledInputs.IconTextField("you@company.com", VectorIcon.Kind.MAIL);
    private final StyledInputs.IconPasswordField loginPw = new StyledInputs.IconPasswordField("Enter your password", VectorIcon.Kind.LOCK);
    private final StyledButton loginSubmit = StyledButton.primary("Sign In");

    // Register inputs
    private final StyledInputs.IconTextField regName = new StyledInputs.IconTextField("Your full name", VectorIcon.Kind.USER);
    private final StyledInputs.IconTextField regEmail = new StyledInputs.IconTextField("you@company.com", VectorIcon.Kind.MAIL);
    private final StyledInputs.IconPasswordField regPw = new StyledInputs.IconPasswordField("Create a strong password", VectorIcon.Kind.LOCK);
    private final StyledInputs.IconPasswordField regConfirm = new StyledInputs.IconPasswordField("Repeat your password", VectorIcon.Kind.LOCK);
    private final StyledButton regSubmit = StyledButton.primary("Create Customer Account");

    // Forgot inputs
    private final StyledInputs.IconTextField forgotEmail = new StyledInputs.IconTextField("you@company.com", VectorIcon.Kind.MAIL);
    private final StyledButton forgotSubmit = StyledButton.primary("Send Reset Code");

    // Reset inputs
    private final StyledInputs.IconTextField resetToken = new StyledInputs.IconTextField("Paste reset code", VectorIcon.Kind.KEY);
    private final StyledInputs.IconPasswordField resetPw = new StyledInputs.IconPasswordField("New password", VectorIcon.Kind.LOCK);
    private final StyledInputs.IconPasswordField resetConfirm = new StyledInputs.IconPasswordField("Confirm new password", VectorIcon.Kind.LOCK);
    private final StyledButton resetSubmit = StyledButton.primary("Update Password");

    public AuthPanel(ApiClient api, Consumer<AuthResponse> onAuthenticated) {
        this.api = api;
        this.onAuthenticated = onAuthenticated;

        setLayout(new GridLayout(1, 2));
        setOpaque(true);

        // ===== Left Editorial Showcase =====
        RoundedPanel showcase = new RoundedPanel(new BorderLayout())
                .radius(0)
                .bg(Theme::asideBg)
                .border(Theme::asideBorder)
                .showcaseGlow(true);
        showcase.setBorder(BorderFactory.createEmptyBorder(44, 54, 40, 54));

        JPanel showcaseStack = new JPanel();
        showcaseStack.setOpaque(false);
        showcaseStack.setLayout(new BoxLayout(showcaseStack, BoxLayout.Y_AXIS));

        JPanel logoWrap = TagBadge.logoLockup(true, 21);
        logoWrap.setAlignmentX(Component.LEFT_ALIGNMENT);
        showcaseStack.add(logoWrap);
        showcaseStack.add(Box.createVerticalGlue());

        TagBadge eyebrow = new TagBadge("WARRANTY & REPAIR OPERATIONS", TagBadge.Tone.DARK_PILL, true);
        eyebrow.setAlignmentX(Component.LEFT_ALIGNMENT);
        showcaseStack.add(eyebrow);
        showcaseStack.add(Box.createVerticalStrut(16));

        JLabel heroTitle = new JLabel("<html>Warranty tracking &amp; repair<br>lifecycle, unified.</html>");
        heroTitle.setFont(Theme.fontBold(36));
        heroTitle.setForeground(Color.WHITE);
        heroTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        showcaseStack.add(heroTitle);
        showcaseStack.add(Box.createVerticalStrut(14));

        JLabel heroLead = new JLabel("<html><body style='width:420px'>Manage product coverage, extract invoice records automatically, coordinate technician estimates, and oversee service quality from one platform.</body></html>");
        heroLead.setFont(Theme.font(15));
        heroLead.setForeground(Theme.asideLead());
        heroLead.setAlignmentX(Component.LEFT_ALIGNMENT);
        showcaseStack.add(heroLead);
        showcaseStack.add(Box.createVerticalStrut(28));

        JPanel editorialList = new JPanel();
        editorialList.setOpaque(false);
        editorialList.setLayout(new BoxLayout(editorialList, BoxLayout.Y_AXIS));
        editorialList.setAlignmentX(Component.LEFT_ALIGNMENT);
        editorialList.setMaximumSize(new Dimension(500, 360));
        editorialList.add(editorialItem(VectorIcon.Kind.FILE_SCAN, "Automated Invoice Capture",
                "Upload PDF or image receipts to extract purchase dates, pricing, and warranty coverage.", true));
        editorialList.add(editorialItem(VectorIcon.Kind.ACTIVITY, "Guided Diagnostics & Estimates",
                "Pre-repair issue triage, cost benchmarks, and transparent repair-versus-replace recommendations.", false));
        editorialList.add(editorialItem(VectorIcon.Kind.SHIELD, "Dedicated Role Workspaces",
                "Separate, access-controlled portals for customers, technicians, and administrators.", false));
        showcaseStack.add(editorialList);
        showcaseStack.add(Box.createVerticalGlue());

        JPanel footNote = new JPanel(new FlowLayout(FlowLayout.LEFT, 20, 0));
        footNote.setOpaque(false);
        footNote.add(footItem(VectorIcon.Kind.LOCK, "Encrypted JWT Sessions"));
        footNote.add(footItem(VectorIcon.Kind.WRENCH, "Real-Time Status Tracking"));

        showcase.add(showcaseStack, BorderLayout.CENTER);
        showcase.add(footNote, BorderLayout.SOUTH);

        // ===== Right Auth Panel =====
        JPanel rightPanel = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                g.setColor(Theme.bg());
                g.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        rightPanel.setOpaque(false);
        rightPanel.setBorder(BorderFactory.createEmptyBorder(20, 28, 24, 28));

        JPanel themeBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        themeBar.setOpaque(false);
        themeBtn = StyledButton.ghost("").small();
        syncThemeBtn();
        themeBtn.addActionListener(e -> {
            Theme.toggleTheme();
            syncThemeBtn();
            revalidate();
            repaint();
        });
        themeBar.add(themeBtn);
        rightPanel.add(themeBar, BorderLayout.NORTH);

        // Centered Auth Card (dynamic height hugging active form)
        authCard = new RoundedPanel() {
            @Override
            public Dimension getPreferredSize() {
                Dimension d = super.getPreferredSize();
                return new Dimension(436, d.height);
            }

            @Override
            public Dimension getMaximumSize() {
                Dimension d = getPreferredSize();
                return new Dimension(436, d.height);
            }
        };
        authCard.radius(16).bg(Theme::surface).border(Theme::border).shadow(true);
        authCard.setLayout(new BoxLayout(authCard, BoxLayout.Y_AXIS));
        authCard.setBorder(BorderFactory.createEmptyBorder(32, 34, 28, 34));

        cardTitle = dynamicLabel("Sign in to FixLoop", 23, true, Theme::text);
        cardTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        cardSub = dynamicLabel("Enter your credentials to open your assigned workspace.", 13.5f, false, Theme::muted);
        cardSub.setAlignmentX(Component.LEFT_ALIGNMENT);

        tabBar = new StyledInputs.PillTabBar(
                List.of(
                        new StyledInputs.PillTabBar.TabItem("login", "Sign In"),
                        new StyledInputs.PillTabBar.TabItem("register", "Sign Up"),
                        new StyledInputs.PillTabBar.TabItem("forgot", "Forgot Password")
                ),
                "login",
                this::showTab
        );
        tabBar.setAlignmentX(Component.LEFT_ALIGNMENT);
        tabBar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));

        msgBox = new RoundedPanel(new BorderLayout(8, 0))
                .radius(8)
                .bg(() -> msgIsOk ? Theme.okBg() : Theme.badBg())
                .border(() -> msgIsOk ? Theme.okBorder() : Theme.badBorder());
        msgBox.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        msgIcon = new JLabel();
        msgLabel = new JLabel();
        msgLabel.setFont(Theme.fontSemi(13));
        msgBox.add(msgIcon, BorderLayout.WEST);
        msgBox.add(msgLabel, BorderLayout.CENTER);

        msgWrap.setOpaque(false);
        msgWrap.setBorder(BorderFactory.createEmptyBorder(0, 0, 14, 0));
        msgWrap.setAlignmentX(Component.LEFT_ALIGNMENT);
        msgWrap.add(msgBox, BorderLayout.CENTER);
        msgWrap.setVisible(false);

        formViews.put("login", buildLoginForm());
        formViews.put("register", buildRegisterForm());
        formViews.put("forgot", buildForgotForm());
        formViews.put("reset", buildResetForm());

        formSlot.setOpaque(false);
        formSlot.setAlignmentX(Component.LEFT_ALIGNMENT);
        formSlot.add(formViews.get("login"), BorderLayout.CENTER);

        JPanel cardFoot = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                g.setColor(Theme.border());
                g.drawLine(0, 0, getWidth(), 0);
            }
        };
        cardFoot.setOpaque(false);
        cardFoot.setBorder(BorderFactory.createEmptyBorder(16, 0, 0, 0));
        cardFoot.setAlignmentX(Component.LEFT_ALIGNMENT);
        cardFoot.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        cardFoot.add(new JLabel(new VectorIcon(VectorIcon.Kind.SHIELD, 15, Theme::muted)));
        JLabel footTxt = dynamicLabel("Secured with JWT authentication & BCrypt", 12, false, Theme::muted);
        cardFoot.add(footTxt);

        authCard.add(cardTitle);
        authCard.add(Box.createVerticalStrut(5));
        authCard.add(cardSub);
        authCard.add(Box.createVerticalStrut(20));
        authCard.add(tabBar);
        authCard.add(Box.createVerticalStrut(16));
        authCard.add(msgWrap);
        authCard.add(formSlot);
        authCard.add(Box.createVerticalStrut(20));
        authCard.add(cardFoot);

        JPanel centerStage = new JPanel(new GridBagLayout());
        centerStage.setOpaque(false);
        centerStage.add(authCard, new GridBagConstraints());

        JScrollPane rightScroll = new JScrollPane(centerStage);
        rightScroll.setOpaque(false);
        rightScroll.getViewport().setOpaque(false);
        rightScroll.setBorder(null);
        rightScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        rightScroll.getVerticalScrollBar().setUnitIncrement(16);

        rightPanel.add(rightScroll, BorderLayout.CENTER);

        add(showcase);
        add(rightPanel);
    }

    private static JLabel dynamicLabel(String text, float size, boolean bold, Supplier<Color> fg) {
        JLabel l = new JLabel(text) {
            @Override
            public Color getForeground() {
                return fg.get();
            }
        };
        l.setFont(bold ? Theme.fontBold(size) : Theme.font(size));
        return l;
    }

    private JPanel editorialItem(VectorIcon.Kind iconKind, String title, String desc, boolean topBorder) {
        JPanel row = new JPanel(new BorderLayout(14, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                g.setColor(Theme.asideBorder());
                if (topBorder) g.drawLine(0, 0, getWidth(), 0);
                g.drawLine(0, getHeight() - 1, getWidth(), getHeight() - 1);
            }
        };
        row.setOpaque(false);
        row.setBorder(BorderFactory.createEmptyBorder(15, 0, 15, 0));

        TagBadge.IconTile tile = new TagBadge.IconTile(
                iconKind, 34,
                () -> new Color(255, 255, 255, 18),
                () -> new Color(255, 255, 255, 30),
                () -> Theme.hex("#E2E8F0")
        );
        JPanel iconWrap = new JPanel(new BorderLayout());
        iconWrap.setOpaque(false);
        iconWrap.add(tile, BorderLayout.NORTH);

        JPanel txt = new JPanel();
        txt.setOpaque(false);
        txt.setLayout(new BoxLayout(txt, BoxLayout.Y_AXIS));
        JLabel t = new JLabel(title);
        t.setFont(Theme.fontSemi(14));
        t.setForeground(Color.WHITE);
        JLabel d = new JLabel("<html><body style='width:360px'>" + desc + "</body></html>");
        d.setFont(Theme.font(13));
        d.setForeground(Theme.asideSubText());
        txt.add(t);
        txt.add(Box.createVerticalStrut(3));
        txt.add(d);

        row.add(iconWrap, BorderLayout.WEST);
        row.add(txt, BorderLayout.CENTER);
        return row;
    }

    private JPanel footItem(VectorIcon.Kind iconKind, String text) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        p.setOpaque(false);
        p.add(new JLabel(new VectorIcon(iconKind, 15, Theme.asideMuted())));
        JLabel l = new JLabel(text);
        l.setFont(Theme.font(12.5f));
        l.setForeground(Theme.asideMuted());
        p.add(l);
        return p;
    }

    private JPanel buildLoginForm() {
        JPanel p = formColumn();
        loginEmail.field().addActionListener(e -> loginPw.field().requestFocusInWindow());
        p.add(wrapLeft(StyledInputs.labeled("Email address", loginEmail)));
        p.add(Box.createVerticalStrut(14));

        // Password label row with right-aligned "Forgot password?" link
        JPanel pwHeader = new JPanel(new BorderLayout());
        pwHeader.setOpaque(false);
        JLabel pwLbl = dynamicLabel("Password", 13, true, Theme::text2);
        StyledButton forgotLink = StyledButton.link("Forgot password?");
        forgotLink.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
        forgotLink.addActionListener(e -> showTab("forgot"));
        pwHeader.add(pwLbl, BorderLayout.WEST);
        pwHeader.add(forgotLink, BorderLayout.EAST);

        JPanel pwGroup = new JPanel(new BorderLayout(0, 6));
        pwGroup.setOpaque(false);
        pwGroup.add(pwHeader, BorderLayout.NORTH);
        pwGroup.add(loginPw, BorderLayout.CENTER);
        p.add(wrapLeft(pwGroup));
        p.add(Box.createVerticalStrut(18));

        loginSubmit.setAlignmentX(Component.LEFT_ALIGNMENT);
        loginSubmit.setPreferredSize(new Dimension(368, 44));
        loginSubmit.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        loginSubmit.addActionListener(e -> submitLogin());
        loginPw.field().addActionListener(e -> submitLogin());
        p.add(loginSubmit);
        p.add(Box.createVerticalStrut(12));

        JPanel signupHint = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 0));
        signupHint.setOpaque(false);
        signupHint.setAlignmentX(Component.LEFT_ALIGNMENT);
        signupHint.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        JLabel qLbl = dynamicLabel("New to FixLoop?", 13, false, Theme::muted);
        StyledButton goReg = StyledButton.link("Create a customer account");
        goReg.addActionListener(e -> showTab("register"));
        signupHint.add(qLbl);
        signupHint.add(goReg);
        p.add(signupHint);
        return p;
    }

    private JPanel buildRegisterForm() {
        JPanel p = formColumn();
        p.add(wrapLeft(StyledInputs.labeled("Full name", regName)));
        p.add(Box.createVerticalStrut(10));
        p.add(wrapLeft(StyledInputs.labeled("Email address", regEmail)));
        p.add(Box.createVerticalStrut(10));
        p.add(wrapLeft(StyledInputs.labeled("Password (6+ characters)", regPw)));
        p.add(Box.createVerticalStrut(6));
        StyledInputs.PasswordStrengthBar meter = new StyledInputs.PasswordStrengthBar(regPw.field());
        meter.setAlignmentX(Component.LEFT_ALIGNMENT);
        meter.setMaximumSize(new Dimension(Integer.MAX_VALUE, 18));
        p.add(meter);
        p.add(Box.createVerticalStrut(10));
        p.add(wrapLeft(StyledInputs.labeled("Confirm password", regConfirm)));
        p.add(Box.createVerticalStrut(16));

        regSubmit.setAlignmentX(Component.LEFT_ALIGNMENT);
        regSubmit.setPreferredSize(new Dimension(368, 44));
        regSubmit.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        regSubmit.addActionListener(e -> submitRegister());
        regConfirm.field().addActionListener(e -> submitRegister());
        p.add(regSubmit);
        return p;
    }

    private JPanel buildForgotForm() {
        JPanel p = formColumn();
        JLabel info = dynamicLabel(
                "<html><body style='width:340px'>Enter your registered email address and we will email you a 30-minute recovery code.</body></html>",
                13, false, Theme::muted);
        info.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(info);
        p.add(Box.createVerticalStrut(14));
        p.add(wrapLeft(StyledInputs.labeled("Email address", forgotEmail)));
        p.add(Box.createVerticalStrut(16));

        forgotSubmit.setAlignmentX(Component.LEFT_ALIGNMENT);
        forgotSubmit.setPreferredSize(new Dimension(368, 44));
        forgotSubmit.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        forgotSubmit.addActionListener(e -> submitForgot());
        forgotEmail.field().addActionListener(e -> submitForgot());
        p.add(forgotSubmit);
        p.add(Box.createVerticalStrut(12));

        StyledButton goReset = StyledButton.link("Already have a reset code?");
        goReset.addActionListener(e -> showTab("reset"));
        JPanel linkRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        linkRow.setOpaque(false);
        linkRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        linkRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        linkRow.add(goReset);
        p.add(linkRow);
        return p;
    }

    private JPanel buildResetForm() {
        JPanel p = formColumn();
        JLabel info = dynamicLabel(
                "<html><body style='width:340px'>Paste the reset code from your email and choose a new password.</body></html>",
                13, false, Theme::muted);
        info.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(info);
        p.add(Box.createVerticalStrut(12));
        p.add(wrapLeft(StyledInputs.labeled("Reset code / token", resetToken)));
        p.add(Box.createVerticalStrut(10));
        p.add(wrapLeft(StyledInputs.labeled("New password (6+ characters)", resetPw)));
        p.add(Box.createVerticalStrut(6));
        StyledInputs.PasswordStrengthBar meter = new StyledInputs.PasswordStrengthBar(resetPw.field());
        meter.setAlignmentX(Component.LEFT_ALIGNMENT);
        meter.setMaximumSize(new Dimension(Integer.MAX_VALUE, 18));
        p.add(meter);
        p.add(Box.createVerticalStrut(10));
        p.add(wrapLeft(StyledInputs.labeled("Confirm new password", resetConfirm)));
        p.add(Box.createVerticalStrut(16));

        resetSubmit.setAlignmentX(Component.LEFT_ALIGNMENT);
        resetSubmit.setPreferredSize(new Dimension(368, 44));
        resetSubmit.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        resetSubmit.addActionListener(e -> submitReset());
        resetConfirm.field().addActionListener(e -> submitReset());
        p.add(resetSubmit);
        p.add(Box.createVerticalStrut(12));

        StyledButton backLogin = StyledButton.link("Back to Sign In");
        backLogin.addActionListener(e -> showTab("login"));
        JPanel linkRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        linkRow.setOpaque(false);
        linkRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        linkRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        linkRow.add(backLogin);
        p.add(linkRow);
        return p;
    }

    private static JPanel formColumn() {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        return p;
    }

    private static JPanel wrapLeft(JPanel panel) {
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);
        return panel;
    }

    private void syncThemeBtn() {
        themeBtn.iconKind(Theme.isDark() ? VectorIcon.Kind.SUN : VectorIcon.Kind.MOON);
        themeBtn.setLabelText(Theme.isDark() ? "Light" : "Dark");
    }

    public void showTab(String name) {
        showMsg("", false);
        if ("login".equals(name) || "register".equals(name) || "forgot".equals(name)) {
            tabBar.setActiveKey(name);
        }
        switch (name) {
            case "register" -> {
                cardTitle.setText("Create your account");
                cardSub.setText("Sign up as a customer to manage warranties and repairs.");
            }
            case "forgot" -> {
                cardTitle.setText("Reset your password");
                cardSub.setText("We will email you a password recovery code.");
            }
            case "reset" -> {
                cardTitle.setText("Choose a new password");
                cardSub.setText("Paste your recovery code and enter your new password.");
            }
            default -> {
                cardTitle.setText("Sign in to FixLoop");
                cardSub.setText("Enter your credentials to open your assigned workspace.");
            }
        }
        formSlot.removeAll();
        JPanel view = formViews.getOrDefault(name, formViews.get("login"));
        formSlot.add(view, BorderLayout.CENTER);
        authCard.revalidate();
        revalidate();
        repaint();
    }

    private void showMsg(String text, boolean ok) {
        if (text == null || text.isBlank()) {
            msgWrap.setVisible(false);
        } else {
            msgIsOk = ok;
            msgIcon.setIcon(new VectorIcon(ok ? VectorIcon.Kind.SHIELD : VectorIcon.Kind.X, 15,
                    ok ? Theme::ok : Theme::bad));
            msgLabel.setText("<html><body style='width:310px'>" + FixloopWidgets.escapeHtml(text) + "</body></html>");
            msgLabel.setForeground(ok ? Theme.ok() : Theme.bad());
            msgWrap.setVisible(true);
        }
        authCard.revalidate();
        revalidate();
        repaint();
    }

    private void submitLogin() {
        String email = loginEmail.getText().trim();
        String pw = loginPw.getPasswordText();
        if (email.isEmpty() || pw.isEmpty()) {
            showMsg("Please enter your email and password.", false);
            return;
        }
        if (!EmailValidator.isValid(email)) {
            showMsg("Please enter a valid email address.", false);
            return;
        }
        showMsg("", false);
        runAsync(loginSubmit, "Signing in…",
                () -> api.post("/api/auth/login", new LoginRequest(email, pw), AuthResponse.class),
                res -> {
                    api.setToken(res.token());
                    onAuthenticated.accept(res);
                });
    }

    private void submitRegister() {
        String name = regName.getText().trim();
        String email = regEmail.getText().trim();
        String pw = regPw.getPasswordText();
        String confirm = regConfirm.getPasswordText();
        if (name.isEmpty() || email.isEmpty() || pw.length() < 6) {
            showMsg("Please enter name, email, and a password of at least 6 characters.", false);
            return;
        }
        if (!EmailValidator.isValid(email)) {
            showMsg("Please enter a valid email address.", false);
            return;
        }
        if (!pw.equals(confirm)) {
            showMsg("Passwords do not match.", false);
            return;
        }
        showMsg("", false);
        runAsync(regSubmit, "Creating account…",
                () -> api.post("/api/auth/register", new RegisterRequest(name, email, pw), AuthResponse.class),
                res -> {
                    api.setToken(res.token());
                    onAuthenticated.accept(res);
                });
    }

    private void submitForgot() {
        String email = forgotEmail.getText().trim();
        if (email.isEmpty()) {
            showMsg("Please enter your email address.", false);
            return;
        }
        if (!EmailValidator.isValid(email)) {
            showMsg("Please enter a valid email address.", false);
            return;
        }
        showMsg("", false);
        runAsync(forgotSubmit, "Sending…",
                () -> api.post("/api/auth/forgot-password", new ForgotPasswordRequest(email), JsonNode.class),
                res -> {
                    showTab("reset");
                    showMsg(res != null && res.hasNonNull("message")
                            ? res.get("message").asText()
                            : "If an active account exists for that email, a reset code has been sent.", true);
                });
    }

    private void submitReset() {
        String token = resetToken.getText().trim();
        String pw = resetPw.getPasswordText();
        String confirm = resetConfirm.getPasswordText();
        if (token.isEmpty() || pw.length() < 6) {
            showMsg("Enter your reset code and a new password of at least 6 characters.", false);
            return;
        }
        if (!pw.equals(confirm)) {
            showMsg("Passwords do not match.", false);
            return;
        }
        showMsg("", false);
        runAsync(resetSubmit, "Updating…",
                () -> api.post("/api/auth/reset-password", new ResetPasswordRequest(token, pw), JsonNode.class),
                res -> {
                    showTab("login");
                    showMsg(res != null && res.hasNonNull("message") ? res.get("message").asText() : "Password updated.", true);
                });
    }

    private <T> void runAsync(StyledButton btn, String busyLabel, java.util.concurrent.Callable<T> task,
                              Consumer<T> onSuccess) {
        String orig = btn.getText();
        btn.setEnabled(false);
        btn.setLabelText(busyLabel);
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return task.call();
            }

            @Override
            protected void done() {
                btn.setEnabled(true);
                btn.setLabelText(orig);
                try {
                    onSuccess.accept(get());
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    showMsg(cause.getMessage(), false);
                }
            }
        }.execute();
    }
}
