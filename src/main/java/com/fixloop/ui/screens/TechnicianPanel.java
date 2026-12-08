package com.fixloop.ui.screens;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fixloop.dto.CompleteRequest;
import com.fixloop.dto.EstimateRequest;
import com.fixloop.dto.MeResponse;
import com.fixloop.dto.NotificationResponse;
import com.fixloop.dto.RepairResponse;
import com.fixloop.dto.SkillsRequest;
import com.fixloop.ui.Theme;
import com.fixloop.ui.VectorIcon;
import com.fixloop.ui.api.ApiClient;
import com.fixloop.ui.components.FixloopWidgets;
import com.fixloop.ui.components.ModalDialog;
import com.fixloop.ui.components.OverlayManager;
import com.fixloop.ui.components.RoundedPanel;
import com.fixloop.ui.components.StyledButton;
import com.fixloop.ui.components.TagBadge;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JFrame;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Technician Panel reproducing technician.js:
 * My Jobs (KPIs, filter chips, search, job cards with timeline, estimates, status updates,
 * AI diagnostics drawer), Alerts, and Profile & Skills.
 */
public class TechnicianPanel extends WorkspaceShell {

    private String tab = "jobs";
    private String query = "";
    private String filter = "";
    private MeResponse meState;
    private List<RepairResponse> jobs = List.of();
    private List<NotificationResponse> notes = List.of();
    private JPanel listContainer;

    public TechnicianPanel(JFrame frame, ApiClient api, OverlayManager overlay, MeResponse me, Runnable onSignOut) {
        super(frame, api, overlay, "Technician Panel", me, () -> {}, () -> {}, onSignOut);
        this.meState = me;
        setTopbarHandlers(() -> syncAndRender("Refreshed."), () -> goTab("alerts"));
        syncAndRender(null);
    }

    public void syncAndRender(String toastMsg) {
        executeAsync(() -> {
            MeResponse freshMe = api.get("/api/me", MeResponse.class);
            List<RepairResponse> j = api.get("/api/repairs", new TypeReference<>() {});
            List<NotificationResponse> n = api.get("/api/notifications", new TypeReference<>() {});
            return new Object[]{freshMe, j, n};
        }, data -> {
            this.meState = (MeResponse) data[0];
            updateMe(this.meState);
            @SuppressWarnings("unchecked")
            List<RepairResponse> j = (List<RepairResponse>) data[1];
            @SuppressWarnings("unchecked")
            List<NotificationResponse> n = (List<NotificationResponse>) data[2];
            this.jobs = j;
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
        List<NavItem> nav = List.of(
                new NavItem("jobs", "My Jobs", VectorIcon.Kind.WRENCH, 0),
                new NavItem("alerts", "Alerts", VectorIcon.Kind.BELL, unread),
                new NavItem("profile", "Profile & Skills", VectorIcon.Kind.USER, 0)
        );

        String title;
        String subtitle;
        List<Component> headerActions = List.of();
        JPanel body;

        switch (tab) {
            case "jobs" -> {
                title = "My Jobs";
                subtitle = "Inspect assigned repair tickets, run diagnostics, and update repair status.";
                String sk = (meState.skills() == null || meState.skills().isBlank()) ? "Not set" : meState.skills();
                headerActions = List.of(new TagBadge("Skills: " + sk, TagBadge.Tone.NEUTRAL));
                body = buildJobsPage();
            }
            case "alerts" -> {
                title = "Alerts & Notifications";
                subtitle = "New job assignments, customer approvals, and cancellations.";
                body = buildAlertsBody(notes);
            }
            default -> {
                title = "Profile & Skills";
                subtitle = "Keep your specialist skills and account password up to date.";
                StyledButton editName = StyledButton.ghost("Edit name").small();
                editName.addActionListener(e -> openEditName(() -> syncAndRender(null)));
                StyledButton editSkills = StyledButton.ghost("Edit skills").small();
                editSkills.addActionListener(e -> openEditSkills());
                StyledButton changePw = StyledButton.ghost("Change password").small();
                changePw.addActionListener(e -> openChangePassword());
                body = buildProfileCard("Technician account", List.of(editName, editSkills, changePw));
            }
        }

        renderShell(nav, tab, unread, title, subtitle, headerActions, this::goTab, body);
    }

    private JPanel buildJobsPage() {
        JPanel page = new JPanel();
        page.setOpaque(false);
        page.setLayout(new BoxLayout(page, BoxLayout.Y_AXIS));

        long pendingEst = jobs.stream().filter(r -> "ASSIGNED".equals(r.status())).count();
        long active = jobs.stream().filter(r -> "APPROVED".equals(r.status()) || "IN_PROGRESS".equals(r.status())).count();
        long done = jobs.stream().filter(r -> "COMPLETED".equals(r.status())).count();
        String rating = (meState.ratingCount() != null && meState.ratingCount() > 0)
                ? String.format("%.1f (%d)", meState.rating(), meState.ratingCount())
                : "—";

        FixloopWidgets.ResponsiveGridPanel stats = new FixloopWidgets.ResponsiveGridPanel(210, 4, 14, 14);
        stats.setAlignmentX(Component.LEFT_ALIGNMENT);
        stats.add(FixloopWidgets.statCard("Awaiting Estimate", String.valueOf(pendingEst),
                VectorIcon.Kind.CLOCK, "warn", "Need your quote"));
        stats.add(FixloopWidgets.statCard("Approved / Active", String.valueOf(active),
                VectorIcon.Kind.WRENCH, "", "Ready or in progress"));
        stats.add(FixloopWidgets.statCard("Completed Jobs", String.valueOf(done),
                VectorIcon.Kind.SHIELD, "ok", "Closed repairs"));
        stats.add(FixloopWidgets.statCard("Customer Rating", rating,
                VectorIcon.Kind.STAR, "accent", "Verified feedback"));

        List<ChipItem> chips = new ArrayList<>();
        chips.add(new ChipItem("", "All", jobs.size()));
        for (Map.Entry<String, String> entry : Theme.STATUS_LABEL.entrySet()) {
            int cnt = (int) jobs.stream().filter(r -> entry.getKey().equals(r.status())).count();
            if (cnt > 0) chips.add(new ChipItem(entry.getKey(), entry.getValue(), cnt));
        }

        JPanel toolbar = buildToolbar(chips, filter, query, "Search jobs...",
                val -> {
                    filter = val;
                    render();
                },
                qVal -> {
                    query = qVal;
                    refreshJobsListOnly();
                });
        toolbar.setAlignmentX(Component.LEFT_ALIGNMENT);

        listContainer = new JPanel(new BorderLayout());
        listContainer.setOpaque(false);
        listContainer.setAlignmentX(Component.LEFT_ALIGNMENT);
        refreshJobsListOnly();

        page.add(stats);
        page.add(Box.createVerticalStrut(18));
        page.add(toolbar);
        page.add(Box.createVerticalStrut(14));
        page.add(listContainer);
        return page;
    }

    private void refreshJobsListOnly() {
        if (listContainer == null) return;
        listContainer.removeAll();
        String lq = query.toLowerCase();
        List<RepairResponse> rev = new ArrayList<>(jobs);
        Collections.reverse(rev);
        List<RepairResponse> filtered = rev.stream()
                .filter(r -> (filter.isEmpty() || filter.equals(r.status()))
                        && (r.productName() + " " + r.issue() + " " + r.ownerName()).toLowerCase().contains(lq))
                .toList();

        if (filtered.isEmpty()) {
            listContainer.add(FixloopWidgets.emptyState("No assigned jobs match your filter."), BorderLayout.CENTER);
        } else {
            JPanel stack = new JPanel();
            stack.setOpaque(false);
            stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));
            for (int i = 0; i < filtered.size(); i++) {
                stack.add(jobCard(filtered.get(i)));
                if (i < filtered.size() - 1) stack.add(Box.createVerticalStrut(14));
            }
            listContainer.add(stack, BorderLayout.CENTER);
        }
        listContainer.revalidate();
        listContainer.repaint();
    }

    private RoundedPanel jobCard(RepairResponse r) {
        JPanel actions = null;
        if ("ASSIGNED".equals(r.status())) {
            JPanel btns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
            btns.setOpaque(false);
            StyledButton estBtn = StyledButton.primary("Send estimate").small();
            estBtn.addActionListener(e -> openSendEstimate(r));
            StyledButton rejBtn = StyledButton.ghost("Return to admin").small();
            rejBtn.addActionListener(e -> ModalDialog.ask(frame, overlay, "Return job to admin?",
                    List.of(), "Return job",
                    v -> runAction(() -> {
                        api.put("/api/repairs/" + r.id() + "/reject", null, RepairResponse.class);
                        return null;
                    }, "Job returned to admin.", () -> syncAndRender(null))));
            btns.add(estBtn);
            btns.add(rejBtn);
            actions = btns;
        } else if ("APPROVED".equals(r.status())) {
            JPanel btns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
            btns.setOpaque(false);
            StyledButton startBtn = StyledButton.primary("Start repair").small();
            startBtn.addActionListener(e -> runAction(() -> {
                api.put("/api/repairs/" + r.id() + "/start", null, RepairResponse.class);
                return null;
            }, "Repair started.", () -> syncAndRender(null)));
            btns.add(startBtn);
            actions = btns;
        } else if ("IN_PROGRESS".equals(r.status())) {
            JPanel btns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
            btns.setOpaque(false);
            StyledButton finBtn = StyledButton.primary("Mark completed").small();
            finBtn.addActionListener(e -> openCompleteRepair(r));
            btns.add(finBtn);
            actions = btns;
        }

        StyledButton diagBtn = StyledButton.accent("Issue Diagnostics").small().iconKind(VectorIcon.Kind.ACTIVITY);
        diagBtn.addActionListener(e -> openRepairDiagnosticsDrawer(r));

        return buildRepairCard(
                r,
                new String[][]{
                        {"Customer", r.ownerName()},
                        {"Estimate", formatCost(r.estimatedCost())},
                        {"Final Cost", formatCost(r.finalCost())},
                        {"Rating", r.rating() != null ? r.rating() + "/5" : "—"}
                },
                actions,
                List.of(diagBtn)
        );
    }

    private void openSendEstimate(RepairResponse r) {
        ModalDialog.ask(frame, overlay, "Send estimate",
                List.of(ModalDialog.FieldSpec.number("cost", "Estimated cost (₹)", "", true)),
                "Send",
                v -> {
                    BigDecimal cost = new BigDecimal(v.get("cost"));
                    if (cost.compareTo(BigDecimal.ZERO) <= 0) {
                        overlay.showToast("Estimated cost must be greater than 0.", OverlayManager.ToastTone.ERR);
                        return;
                    }
                    runAction(() -> {
                        api.put("/api/repairs/" + r.id() + "/estimate", new EstimateRequest(cost), RepairResponse.class);
                        return null;
                    }, "Estimate sent.", () -> syncAndRender(null));
                });
    }

    private void openCompleteRepair(RepairResponse r) {
        String initCost = r.estimatedCost() == null ? "" : r.estimatedCost().toPlainString();
        ModalDialog.ask(frame, overlay, "Complete repair",
                List.of(ModalDialog.FieldSpec.number("finalCost", "Final cost (₹)", initCost, true)),
                "Complete",
                v -> runAction(() -> {
                    api.put("/api/repairs/" + r.id() + "/complete",
                            new CompleteRequest(new BigDecimal(v.get("finalCost"))), RepairResponse.class);
                    return null;
                }, "Marked completed.", () -> syncAndRender(null)));
    }

    private void openEditSkills() {
        ModalDialog.ask(frame, overlay, "Update skills",
                List.of(ModalDialog.FieldSpec.optionalText("skills", "Skills (e.g. Laptop, Mobile, AC)",
                        meState.skills() == null ? "" : meState.skills())),
                "Save",
                v -> runAction(() -> {
                    api.put("/api/me/skills", new SkillsRequest(v.get("skills")), MeResponse.class);
                    return null;
                }, "Skills updated.", () -> syncAndRender(null)));
    }
}
