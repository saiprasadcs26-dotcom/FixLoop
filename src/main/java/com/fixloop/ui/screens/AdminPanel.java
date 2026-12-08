package com.fixloop.ui.screens;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fixloop.dto.AnalyticsResponse;
import com.fixloop.dto.AssignRequest;
import com.fixloop.dto.CustomerSummaryResponse;
import com.fixloop.dto.MeResponse;
import com.fixloop.dto.NotificationResponse;
import com.fixloop.dto.RepairResponse;
import com.fixloop.dto.TechnicianCreateRequest;
import com.fixloop.dto.TechnicianPasswordRequest;
import com.fixloop.dto.TechnicianResponse;
import com.fixloop.ui.Theme;
import com.fixloop.ui.VectorIcon;
import com.fixloop.ui.api.ApiClient;
import com.fixloop.ui.components.ChartsPanel;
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
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Admin Panel reproducing admin.js:
 * Analytics Overview (banner, KPIs, Donut/Column/Category charts),
 * Repair Requests (triage & technician assignment), Technicians, Customers table,
 * Alerts, and Profile & Security.
 */
public class AdminPanel extends WorkspaceShell {

    private String tab = "overview";
    private String query = "";
    private String filter = "";

    private AnalyticsResponse stats;
    private List<RepairResponse> repairs = List.of();
    private List<TechnicianResponse> techs = List.of();
    private List<CustomerSummaryResponse> customers = List.of();
    private List<NotificationResponse> notes = List.of();
    private JPanel listContainer;

    public AdminPanel(JFrame frame, ApiClient api, OverlayManager overlay, MeResponse me, Runnable onSignOut) {
        super(frame, api, overlay, "Admin Panel", me, () -> {}, () -> {}, onSignOut);
        setTopbarHandlers(() -> syncAndRender("Refreshed."), () -> goTab("alerts"));
        syncAndRender(null);
    }

    public void syncAndRender(String toastMsg) {
        executeAsync(() -> {
            AnalyticsResponse st = api.get("/api/admin/analytics", AnalyticsResponse.class);
            List<RepairResponse> r = api.get("/api/repairs", new TypeReference<>() {});
            List<TechnicianResponse> t = api.get("/api/admin/technicians", new TypeReference<>() {});
            List<CustomerSummaryResponse> c = api.get("/api/admin/customers", new TypeReference<>() {});
            List<NotificationResponse> n = api.get("/api/notifications", new TypeReference<>() {});
            return new Object[]{st, r, t, c, n};
        }, data -> {
            this.stats = (AnalyticsResponse) data[0];
            @SuppressWarnings("unchecked")
            List<RepairResponse> r = (List<RepairResponse>) data[1];
            @SuppressWarnings("unchecked")
            List<TechnicianResponse> t = (List<TechnicianResponse>) data[2];
            @SuppressWarnings("unchecked")
            List<CustomerSummaryResponse> c = (List<CustomerSummaryResponse>) data[3];
            @SuppressWarnings("unchecked")
            List<NotificationResponse> n = (List<NotificationResponse>) data[4];
            this.repairs = r;
            this.techs = t;
            this.customers = c;
            this.notes = n;
            if (toastMsg != null) {
                overlay.showToast(toastMsg, OverlayManager.ToastTone.OK);
            }
            render();
        });
    }

    public void backgroundSync() {
        if (isUserEditing()) return;
        syncAndRender(null);
    }

    private void goTab(String target) {
        tab = target;
        query = "";
        filter = "";
        if ("alerts".equals(tab) && notes.stream().anyMatch(n -> !n.read())) {
            List<NotificationResponse> updated = new ArrayList<>();
            for (NotificationResponse n : notes) {
                updated.add(new NotificationResponse(n.id(), n.message(), n.sentAt(), true));
            }
            notes = updated;
            executeAsync(() -> {
                api.post("/api/notifications/read-all", null, Void.class);
                return null;
            }, ignored -> {});
        }
        render();
    }

    private void render() {
        int unread = (int) notes.stream().filter(n -> !n.read()).count();
        int pendingAssign = (int) repairs.stream().filter(r -> "REQUESTED".equals(r.status())).count();
        List<NavItem> nav = List.of(
                new NavItem("overview", "Analytics", VectorIcon.Kind.CHART, 0),
                new NavItem("requests", "Repair Requests", VectorIcon.Kind.WRENCH, pendingAssign),
                new NavItem("techs", "Technicians", VectorIcon.Kind.SHIELD, 0),
                new NavItem("customers", "Customers", VectorIcon.Kind.USERS, 0),
                new NavItem("alerts", "Alerts", VectorIcon.Kind.BELL, unread),
                new NavItem("profile", "Profile & Security", VectorIcon.Kind.USER, 0)
        );

        String title;
        String subtitle;
        List<Component> headerActions = List.of();
        JPanel body;

        switch (tab) {
            case "overview" -> {
                title = "Analytics Overview";
                subtitle = "Live operational telemetry across customers, registered products, and repairs.";
                StyledButton addTech = StyledButton.primary("Create technician account").iconKind(VectorIcon.Kind.PLUS);
                addTech.addActionListener(e -> openCreateTechnician());
                headerActions = List.of(addTech);
                body = buildOverviewPage(pendingAssign);
            }
            case "requests" -> {
                title = "Repair Requests";
                subtitle = "Triage incoming requests and assign qualified technicians.";
                body = buildRequestsPage();
            }
            case "techs" -> {
                title = "Technicians";
                subtitle = "Provision technician accounts, review ratings, and manage availability.";
                StyledButton addTech = StyledButton.primary("Create technician account").iconKind(VectorIcon.Kind.PLUS);
                addTech.addActionListener(e -> openCreateTechnician());
                headerActions = List.of(addTech);
                body = buildTechsPage();
            }
            case "customers" -> {
                title = "Customers";
                subtitle = "Directory of registered customer accounts and activity.";
                body = buildCustomersPage();
            }
            case "alerts" -> {
                title = "Alerts & Notifications";
                subtitle = "New repair requests and technician rejections requiring attention.";
                body = buildAlertsBody(notes);
            }
            default -> {
                title = "Profile & Security";
                subtitle = "Manage your administrator display name and password.";
                StyledButton editName = StyledButton.ghost("Edit name").small();
                editName.addActionListener(e -> openEditName(this::render));
                StyledButton changePw = StyledButton.ghost("Change password").small();
                changePw.addActionListener(e -> openChangePassword());
                body = buildProfileCard("Administrator", List.of(editName, changePw));
            }
        }

        renderShell(nav, tab, unread, title, subtitle, headerActions, this::goTab, body);
    }

    private JPanel buildOverviewPage(int pending) {
        JPanel page = new JPanel();
        page.setOpaque(false);
        page.setLayout(new BoxLayout(page, BoxLayout.Y_AXIS));

        if (pending > 0) {
            RoundedPanel banner = new RoundedPanel(new BorderLayout(12, 0))
                    .radius(12).bg(Theme::accentSoft).border(Theme::accentBorder);
            banner.setBorder(BorderFactory.createEmptyBorder(13, 18, 13, 18));
            banner.setAlignmentX(Component.LEFT_ALIGNMENT);
            banner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 72));

            JPanel txt = new JPanel();
            txt.setOpaque(false);
            txt.setLayout(new BoxLayout(txt, BoxLayout.Y_AXIS));
            JLabel bTitle = new JLabel(pending + " repair request" + (pending == 1 ? "" : "s")
                    + " awaiting technician assignment");
            bTitle.setFont(Theme.fontBold(14));
            bTitle.setForeground(Theme.text());
            JLabel bSub = new JLabel("Review diagnostics and assign an active technician.");
            bSub.setFont(Theme.font(13));
            bSub.setForeground(Theme.muted());
            txt.add(bTitle);
            txt.add(Box.createVerticalStrut(2));
            txt.add(bSub);

            StyledButton revBtn = StyledButton.primary("Review queue").small();
            revBtn.addActionListener(e -> goTab("requests"));
            JPanel btnWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 4));
            btnWrap.setOpaque(false);
            btnWrap.add(revBtn);

            banner.add(txt, BorderLayout.CENTER);
            banner.add(btnWrap, BorderLayout.EAST);
            page.add(banner);
            page.add(Box.createVerticalStrut(18));
        }

        if (stats == null) {
            page.add(FixloopWidgets.emptyState("Loading analytics..."));
            return page;
        }

        FixloopWidgets.ResponsiveGridPanel kpis = new FixloopWidgets.ResponsiveGridPanel(210, 4, 14, 14);
        kpis.setAlignmentX(Component.LEFT_ALIGNMENT);
        kpis.add(FixloopWidgets.statCard("Customers", String.valueOf(stats.customers()),
                VectorIcon.Kind.USERS, "", "Registered accounts"));
        kpis.add(FixloopWidgets.statCard("Registered Products", String.valueOf(stats.products()),
                VectorIcon.Kind.BOX, "ok", "Tracked warranties"));
        kpis.add(FixloopWidgets.statCard("Total Repairs", String.valueOf(stats.repairs()),
                VectorIcon.Kind.WRENCH, "warn", pending + " awaiting assignment"));
        kpis.add(FixloopWidgets.statCard("Avg. Repair Cost", Theme.money(stats.averageRepairCost()),
                VectorIcon.Kind.CHART, "accent", "Completed jobs"));
        page.add(kpis);
        page.add(Box.createVerticalStrut(18));

        FixloopWidgets.ResponsiveGridPanel charts = new FixloopWidgets.ResponsiveGridPanel(350, 2, 16, 16);
        charts.setAlignmentX(Component.LEFT_ALIGNMENT);
        charts.add(chartCard("Repairs by status", ChartsPanel.donutChart(stats.repairsByStatus(), Theme.STATUS_LABEL)));
        charts.add(chartCard("Monthly repair volume", ChartsPanel.columnChart(stats.repairsByMonth())));
        page.add(charts);
        page.add(Box.createVerticalStrut(16));

        RoundedPanel catCard = chartCard("Repairs by category", ChartsPanel.categoryBars(stats.repairsByCategory()));
        catCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        page.add(catCard);
        return page;
    }

    private RoundedPanel chartCard(String title, JPanel content) {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 12))
                .radius(12).bg(Theme::surface).border(Theme::border).shadow(true);
        card.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        JLabel h = new JLabel(title);
        h.setFont(Theme.fontSemi(16));
        h.setForeground(Theme.text());
        card.add(h, BorderLayout.NORTH);
        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildRequestsPage() {
        JPanel page = new JPanel();
        page.setOpaque(false);
        page.setLayout(new BoxLayout(page, BoxLayout.Y_AXIS));

        List<ChipItem> chips = new ArrayList<>();
        chips.add(new ChipItem("", "All", repairs.size()));
        for (Map.Entry<String, String> entry : Theme.STATUS_LABEL.entrySet()) {
            int cnt = (int) repairs.stream().filter(r -> entry.getKey().equals(r.status())).count();
            if (cnt > 0) chips.add(new ChipItem(entry.getKey(), entry.getValue(), cnt));
        }

        JPanel toolbar = buildToolbar(chips, filter, query, "Search requests...",
                val -> {
                    filter = val;
                    render();
                },
                qVal -> {
                    query = qVal;
                    refreshRequestsListOnly();
                });
        toolbar.setAlignmentX(Component.LEFT_ALIGNMENT);

        listContainer = new JPanel(new BorderLayout());
        listContainer.setOpaque(false);
        listContainer.setAlignmentX(Component.LEFT_ALIGNMENT);
        refreshRequestsListOnly();

        page.add(toolbar);
        page.add(Box.createVerticalStrut(14));
        page.add(listContainer);
        return page;
    }

    private void refreshRequestsListOnly() {
        if (listContainer == null) return;
        listContainer.removeAll();
        String lq = query.toLowerCase();
        List<RepairResponse> rev = new ArrayList<>(repairs);
        Collections.reverse(rev);
        List<RepairResponse> filtered = rev.stream()
                .filter(r -> (filter.isEmpty() || filter.equals(r.status()))
                        && (r.productName() + " " + r.issue() + " " + r.ownerName()).toLowerCase().contains(lq))
                .toList();

        if (filtered.isEmpty()) {
            listContainer.add(FixloopWidgets.emptyState("No repair requests match your filter."), BorderLayout.CENTER);
        } else {
            JPanel stack = new JPanel();
            stack.setOpaque(false);
            stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));
            for (int i = 0; i < filtered.size(); i++) {
                stack.add(adminRepairCard(filtered.get(i)));
                if (i < filtered.size() - 1) stack.add(Box.createVerticalStrut(14));
            }
            listContainer.add(stack, BorderLayout.CENTER);
        }
        listContainer.revalidate();
        listContainer.repaint();
    }

    private RoundedPanel adminRepairCard(RepairResponse r) {
        JPanel actions = null;
        if ("REQUESTED".equals(r.status())) {
            List<TechnicianResponse> activeTechs = techs.stream().filter(t -> !t.blocked()).toList();
            if (activeTechs.isEmpty()) {
                JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
                row.setOpaque(false);
                JLabel msg = new JLabel("No active technicians available.");
                msg.setFont(Theme.font(13));
                msg.setForeground(Theme.muted());
                StyledButton createLink = StyledButton.link("Create a technician account");
                createLink.addActionListener(e -> openCreateTechnician());
                row.add(msg);
                row.add(createLink);
                actions = row;
            } else {
                JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
                row.setOpaque(false);
                List<TechChoice> choices = new ArrayList<>();
                choices.add(new TechChoice(null, "Choose technician..."));
                for (TechnicianResponse t : activeTechs) {
                    String sk = (t.skills() == null || t.skills().isBlank()) ? "General" : t.skills();
                    choices.add(new TechChoice(t.userId(), t.name() + " (" + sk + ")"));
                }
                JComboBox<TechChoice> cb = StyledInputs.combo(choices.toArray(new TechChoice[0]));
                cb.setPreferredSize(new Dimension(260, 34));

                StyledButton assignBtn = StyledButton.primary("Assign technician").small();
                assignBtn.addActionListener(e -> {
                    TechChoice sel = (TechChoice) cb.getSelectedItem();
                    if (sel == null || sel.userId() == null) {
                        overlay.showToast("Choose a technician first.", OverlayManager.ToastTone.NEUTRAL);
                        return;
                    }
                    runAction(() -> {
                        api.put("/api/repairs/" + r.id() + "/assign", new AssignRequest(sel.userId()), RepairResponse.class);
                        return null;
                    }, "Technician assigned.", () -> syncAndRender(null));
                });
                row.add(cb);
                row.add(assignBtn);
                actions = row;
            }
        }

        List<Component> foot = new ArrayList<>();
        StyledButton diagBtn = StyledButton.accent("Issue Diagnostics").small().iconKind(VectorIcon.Kind.ACTIVITY);
        diagBtn.addActionListener(e -> openRepairDiagnosticsDrawer(r));
        foot.add(diagBtn);

        boolean canCancel = !"COMPLETED".equals(r.status()) && !"CANCELLED".equals(r.status())
                && !"IN_PROGRESS".equals(r.status());
        if (canCancel) {
            StyledButton cancelBtn = StyledButton.ghost("Cancel repair").small();
            cancelBtn.addActionListener(e -> ModalDialog.ask(frame, overlay, "Cancel this repair request?",
                    List.of(), "Cancel repair",
                    v -> runAction(() -> {
                        api.put("/api/repairs/" + r.id() + "/cancel", null, RepairResponse.class);
                        return null;
                    }, "Repair cancelled.", () -> syncAndRender(null))));
            foot.add(cancelBtn);
        }

        return buildRepairCard(
                r,
                new String[][]{
                        {"Customer", r.ownerName()},
                        {"Technician", r.technicianName() != null ? r.technicianName() : "Unassigned"},
                        {"Estimate", formatCost(r.estimatedCost())},
                        {"Final Cost", formatCost(r.finalCost())}
                },
                actions,
                foot
        );
    }

    private JPanel buildTechsPage() {
        if (techs.isEmpty()) {
            return FixloopWidgets.emptyState("No technicians yet. Create a technician account to assign repair jobs.");
        }
        FixloopWidgets.ResponsiveGridPanel grid = new FixloopWidgets.ResponsiveGridPanel(340, 0, 16, 16);
        for (TechnicianResponse t : techs) {
            long openJobs = repairs.stream()
                    .filter(r -> t.userId().equals(r.technicianId())
                            && !"COMPLETED".equals(r.status()) && !"CANCELLED".equals(r.status()))
                    .count();

            RoundedPanel card = new RoundedPanel();
            card.radius(12).bg(Theme::surface).border(Theme::border).shadow(true);
            card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
            card.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

            JPanel head = new JPanel(new BorderLayout(10, 0));
            head.setOpaque(false);
            head.setAlignmentX(Component.LEFT_ALIGNMENT);

            JPanel titleRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
            titleRow.setOpaque(false);
            titleRow.add(new TagBadge.AvatarBadge(Theme.initials(t.name()), 32));
            JPanel txt = new JPanel();
            txt.setOpaque(false);
            txt.setLayout(new BoxLayout(txt, BoxLayout.Y_AXIS));
            JLabel name = new JLabel(t.name());
            name.setFont(Theme.fontSemi(16));
            name.setForeground(Theme.text());
            JLabel email = new JLabel(t.email());
            email.setFont(Theme.font(13));
            email.setForeground(Theme.muted());
            txt.add(name);
            txt.add(email);
            titleRow.add(txt);

            JPanel statusWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
            statusWrap.setOpaque(false);
            statusWrap.add(new TagBadge(t.blocked() ? "Blocked" : "Active",
                    t.blocked() ? TagBadge.Tone.BAD : TagBadge.Tone.OK));

            head.add(titleRow, BorderLayout.CENTER);
            head.add(statusWrap, BorderLayout.EAST);
            card.add(head);

            card.add(Box.createVerticalStrut(12));
            String skills = (t.skills() == null || t.skills().isBlank()) ? "General" : t.skills();
            String rating = (t.ratingCount() != null && t.ratingCount() > 0)
                    ? String.format("%.1f (%d)", t.rating(), t.ratingCount()) : "—";
            JPanel meta = FixloopWidgets.metaGrid(new String[][]{
                    {"Skills", skills},
                    {"Rating", rating},
                    {"Open Jobs", String.valueOf(openJobs)}
            });
            meta.setAlignmentX(Component.LEFT_ALIGNMENT);
            meta.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
            card.add(meta);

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
            foot.setBorder(BorderFactory.createEmptyBorder(12, 0, 0, 0));
            foot.setAlignmentX(Component.LEFT_ALIGNMENT);
            String actLabel = t.blocked() ? "Unblock" : "Block";
            StyledButton blkBtn = StyledButton.ghost(actLabel + " technician").small();
            blkBtn.addActionListener(e -> ModalDialog.ask(frame, overlay, actLabel + " technician " + t.name() + "?",
                    List.of(), actLabel,
                    v -> runAction(() -> {
                        api.put("/api/admin/technicians/" + t.userId() + "/block", null, TechnicianResponse.class);
                        return null;
                    }, "Technician updated.", () -> syncAndRender(null))));
            StyledButton pwBtn = StyledButton.subtle("Reset password").small();
            pwBtn.addActionListener(e -> ModalDialog.ask(frame, overlay,
                    "Reset password for " + t.name(),
                    List.of(ModalDialog.FieldSpec.password("newPassword", "New password (6 or more characters)")),
                    "Update",
                    v -> {
                        String pw = v.get("newPassword");
                        if (pw.length() < 6) {
                            overlay.showToast("Password must have at least 6 characters.", OverlayManager.ToastTone.ERR);
                            return;
                        }
                        runAction(() -> {
                            api.put("/api/admin/technicians/" + t.userId() + "/password",
                                    new TechnicianPasswordRequest(pw), Void.class);
                            return null;
                        }, "Technician password updated.", () -> syncAndRender(null));
                    }));
            StyledButton delBtn = StyledButton.danger("Delete").small();
            delBtn.addActionListener(e -> ModalDialog.ask(frame, overlay,
                    "Delete technician " + t.name() + "?",
                    List.of(), "Delete",
                    v -> runAction(() -> {
                        api.delete("/api/admin/technicians/" + t.userId());
                        return null;
                    }, "Technician account deleted.", () -> syncAndRender(null))));
            foot.add(blkBtn);
            foot.add(pwBtn);
            foot.add(delBtn);
            card.add(foot);

            grid.add(card);
        }
        return grid;
    }

    private JPanel buildCustomersPage() {
        if (customers.isEmpty()) {
            return FixloopWidgets.emptyState("No registered customers yet.");
        }

        RoundedPanel tableWrap = new RoundedPanel(new BorderLayout())
                .radius(12).bg(Theme::surface).border(Theme::border).shadow(true);

        JPanel grid = new JPanel(new GridBagLayout());
        grid.setOpaque(false);

        String[] headers = {"CUSTOMER", "EMAIL", "PRODUCTS", "REPAIRS", "STATUS", "ACTION"};
        double[] weights = {0.26, 0.28, 0.11, 0.11, 0.12, 0.12};

        // Header Row
        JPanel headerRow = new JPanel(new GridBagLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                g.setColor(Theme.surface2());
                g.fillRect(0, 0, getWidth(), getHeight());
                g.setColor(Theme.border());
                g.drawLine(0, getHeight() - 1, getWidth(), getHeight() - 1);
            }
        };
        headerRow.setOpaque(false);
        headerRow.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        GridBagConstraints hgc = new GridBagConstraints();
        hgc.gridy = 0;
        hgc.fill = GridBagConstraints.HORIZONTAL;
        hgc.anchor = GridBagConstraints.WEST;
        for (int c = 0; c < headers.length; c++) {
            hgc.gridx = c;
            hgc.weightx = weights[c];
            JLabel h = new JLabel(headers[c]);
            h.setFont(Theme.fontBold(11.5f));
            h.setForeground(Theme.muted());
            headerRow.add(h, hgc);
        }

        GridBagConstraints rgc = new GridBagConstraints();
        rgc.gridx = 0;
        rgc.gridy = 0;
        rgc.weightx = 1.0;
        rgc.fill = GridBagConstraints.HORIZONTAL;
        grid.add(headerRow, rgc);

        for (int i = 0; i < customers.size(); i++) {
            CustomerSummaryResponse c = customers.get(i);
            boolean last = (i == customers.size() - 1);
            final boolean[] hovered = {false};
            JPanel row = new JPanel(new GridBagLayout()) {
                @Override
                protected void paintComponent(Graphics g) {
                    if (hovered[0]) {
                        g.setColor(Theme.surfaceHover());
                        g.fillRect(0, 0, getWidth(), getHeight());
                    }
                    if (!last) {
                        g.setColor(Theme.border());
                        g.drawLine(0, getHeight() - 1, getWidth(), getHeight() - 1);
                    }
                }
            };
            row.setOpaque(false);
            row.setBorder(BorderFactory.createEmptyBorder(11, 16, 11, 16));
            row.addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hovered[0] = true; row.repaint(); }
                @Override public void mouseExited(MouseEvent e) { hovered[0] = false; row.repaint(); }
            });

            GridBagConstraints cgc = new GridBagConstraints();
            cgc.gridy = 0;
            cgc.fill = GridBagConstraints.HORIZONTAL;
            cgc.anchor = GridBagConstraints.WEST;
            cgc.insets = new Insets(0, 0, 0, 8);

            // Col 0: Avatar + Name
            cgc.gridx = 0;
            cgc.weightx = weights[0];
            JPanel userCell = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
            userCell.setOpaque(false);
            userCell.add(new TagBadge.AvatarBadge(Theme.initials(c.name()), 32));
            JLabel nameLbl = new JLabel(c.name());
            nameLbl.setFont(Theme.fontBold(14));
            nameLbl.setForeground(Theme.text());
            userCell.add(nameLbl);
            row.add(userCell, cgc);

            // Col 1: Email
            cgc.gridx = 1;
            cgc.weightx = weights[1];
            JLabel emailLbl = new JLabel(c.email());
            emailLbl.setFont(Theme.font(14));
            emailLbl.setForeground(Theme.text());
            row.add(emailLbl, cgc);

            // Col 2: Products
            cgc.gridx = 2;
            cgc.weightx = weights[2];
            JLabel prodLbl = new JLabel(String.valueOf(c.productCount()));
            prodLbl.setFont(Theme.font(14));
            prodLbl.setForeground(Theme.text());
            row.add(prodLbl, cgc);

            // Col 3: Repairs
            cgc.gridx = 3;
            cgc.weightx = weights[3];
            JLabel repLbl = new JLabel(String.valueOf(c.repairCount()));
            repLbl.setFont(Theme.font(14));
            repLbl.setForeground(Theme.text());
            row.add(repLbl, cgc);

            // Col 4: Status
            cgc.gridx = 4;
            cgc.weightx = weights[4];
            JPanel stWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
            stWrap.setOpaque(false);
            stWrap.add(new TagBadge(c.blocked() ? "Blocked" : "Active",
                    c.blocked() ? TagBadge.Tone.BAD : TagBadge.Tone.OK));
            row.add(stWrap, cgc);

            // Col 5: Action
            cgc.gridx = 5;
            cgc.weightx = weights[5];
            cgc.insets = new Insets(0, 0, 0, 0);
            String act = c.blocked() ? "Unblock" : "Block";
            StyledButton blkBtn = StyledButton.ghost(act).small();
            blkBtn.addActionListener(e -> ModalDialog.ask(frame, overlay, act + " customer " + c.name() + "?",
                    List.of(), act,
                    v -> runAction(() -> {
                        api.put("/api/admin/customers/" + c.id() + "/block", null, CustomerSummaryResponse.class);
                        return null;
                    }, "Customer updated.", () -> syncAndRender(null))));
            JPanel actWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
            actWrap.setOpaque(false);
            actWrap.add(blkBtn);
            row.add(actWrap, cgc);

            rgc.gridy++;
            grid.add(row, rgc);
        }

        tableWrap.add(grid, BorderLayout.CENTER);
        return tableWrap;
    }

    private void openCreateTechnician() {
        ModalDialog.ask(frame, overlay, "Create technician account",
                List.of(
                        ModalDialog.FieldSpec.text("name", "Full name", ""),
                        ModalDialog.FieldSpec.email("email", "Email"),
                        ModalDialog.FieldSpec.password("password", "Temporary password (6 or more characters)"),
                        ModalDialog.FieldSpec.optionalText("skills", "Skills (e.g. Laptop, Mobile, AC)", "")
                ),
                "Create account",
                v -> {
                    if (v.get("password").length() < 6) {
                        overlay.showToast("Password must have at least 6 characters.", OverlayManager.ToastTone.ERR);
                        return;
                    }
                    runAction(() -> {
                        api.post("/api/admin/technicians",
                                new TechnicianCreateRequest(v.get("name"), v.get("email"), v.get("password"), v.get("skills")),
                                TechnicianResponse.class);
                        return null;
                    }, "Technician account created.", () -> syncAndRender(null));
                });
    }

    private record TechChoice(Long userId, String label) {
        @Override
        public String toString() {
            return label;
        }
    }
}
