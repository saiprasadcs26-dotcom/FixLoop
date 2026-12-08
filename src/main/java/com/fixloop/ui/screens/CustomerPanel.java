package com.fixloop.ui.screens;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fixloop.dto.FeedbackRequest;
import com.fixloop.dto.InvoiceExtractionResponse;
import com.fixloop.dto.MeResponse;
import com.fixloop.dto.NotificationResponse;
import com.fixloop.dto.ProductRequest;
import com.fixloop.dto.ProductResponse;
import com.fixloop.dto.RecommendationResponse;
import com.fixloop.dto.RepairCreateRequest;
import com.fixloop.dto.RepairDiagnosisResponse;
import com.fixloop.dto.RepairResponse;
import com.fixloop.ui.Theme;
import com.fixloop.ui.VectorIcon;
import com.fixloop.ui.api.ApiClient;
import com.fixloop.ui.components.DropzonePanel;
import com.fixloop.ui.components.FixloopWidgets;
import com.fixloop.ui.components.ModalDialog;
import com.fixloop.ui.components.OverlayManager;
import com.fixloop.ui.components.RoundedPanel;
import com.fixloop.ui.components.StyledButton;
import com.fixloop.ui.components.StyledInputs;
import com.fixloop.ui.components.TagBadge;

import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Customer Panel reproducing customer.js:
 * My Products (KPIs, AI invoice scan, invoice preview/upload, repair vs replace, history drawer),
 * My Repairs (timeline, estimates, diagnostics, rating), Alerts, and Profile & Security.
 */
public class CustomerPanel extends WorkspaceShell {

    private String tab = "products";
    private String query = "";
    private String filter = "";
    private List<ProductResponse> products = List.of();
    private List<RepairResponse> repairs = List.of();
    private List<NotificationResponse> notes = List.of();

    private JPanel listContainer;

    public CustomerPanel(JFrame frame, ApiClient api, OverlayManager overlay, MeResponse me, Runnable onSignOut) {
        super(frame, api, overlay, "Customer Panel", me, () -> {}, () -> {}, onSignOut);
        setTopbarHandlers(() -> syncAndRender("Refreshed."), () -> goTab("alerts"));
        syncAndRender(null);
    }

    public void syncAndRender(String toastMsg) {
        executeAsync(() -> {
            List<ProductResponse> p = api.get("/api/products", new TypeReference<>() {});
            List<RepairResponse> r = api.get("/api/repairs", new TypeReference<>() {});
            List<NotificationResponse> n = api.get("/api/notifications", new TypeReference<>() {});
            return new Object[]{p, r, n};
        }, data -> {
            @SuppressWarnings("unchecked")
            List<ProductResponse> p = (List<ProductResponse>) data[0];
            @SuppressWarnings("unchecked")
            List<RepairResponse> r = (List<RepairResponse>) data[1];
            @SuppressWarnings("unchecked")
            List<NotificationResponse> n = (List<NotificationResponse>) data[2];
            this.products = p;
            this.repairs = r;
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
                new NavItem("products", "My Products", VectorIcon.Kind.BOX, 0),
                new NavItem("repairs", "My Repairs", VectorIcon.Kind.WRENCH, 0),
                new NavItem("alerts", "Alerts", VectorIcon.Kind.BELL, unread),
                new NavItem("profile", "Profile & Security", VectorIcon.Kind.USER, 0)
        );

        String title;
        String subtitle;
        List<Component> headerActions = List.of();
        JPanel body;

        switch (tab) {
            case "products" -> {
                title = "My Products";
                subtitle = "Track warranty coverage, store invoices, and monitor lifecycle health.";
                StyledButton scanBtn = StyledButton.ghost("Scan invoice").iconKind(VectorIcon.Kind.FILE_SCAN);
                scanBtn.addActionListener(e -> openScanDialog());
                StyledButton addBtn = StyledButton.primary("Add product").iconKind(VectorIcon.Kind.PLUS);
                addBtn.addActionListener(e -> openAddProduct());
                headerActions = List.of(scanBtn, addBtn);
                body = buildProductsPage();
            }
            case "repairs" -> {
                title = "My Repairs";
                subtitle = "Review technician estimates, run diagnostics, and track live progress.";
                body = buildRepairsPage();
            }
            case "alerts" -> {
                title = "Alerts & Notifications";
                subtitle = "Warranty expiration reminders and repair status updates.";
                body = buildAlertsBody(notes);
            }
            default -> {
                title = "Profile & Security";
                subtitle = "Manage your account display name and password.";
                StyledButton editName = StyledButton.ghost("Edit name").small();
                editName.addActionListener(e -> openEditName(this::render));
                StyledButton changePw = StyledButton.ghost("Change password").small();
                changePw.addActionListener(e -> openChangePassword());
                body = buildProfileCard("Customer account", List.of(editName, changePw));
            }
        }

        renderShell(nav, tab, unread, title, subtitle, headerActions, this::goTab, body);
    }

    private JPanel buildProductsPage() {
        JPanel page = new JPanel();
        page.setOpaque(false);
        page.setLayout(new BoxLayout(page, BoxLayout.Y_AXIS));

        long active = products.stream().filter(p -> "ACTIVE".equals(p.warrantyStatus())).count();
        long expiring = products.stream().filter(p -> "EXPIRING_SOON".equals(p.warrantyStatus())).count();
        long open = repairs.stream().filter(r -> !"COMPLETED".equals(r.status()) && !"CANCELLED".equals(r.status())).count();

        FixloopWidgets.ResponsiveGridPanel stats = new FixloopWidgets.ResponsiveGridPanel(210, 4, 14, 14);
        stats.setAlignmentX(Component.LEFT_ALIGNMENT);
        stats.add(FixloopWidgets.statCard("Registered Products", String.valueOf(products.size()),
                VectorIcon.Kind.BOX, "", "Tracked in your account"));
        stats.add(FixloopWidgets.statCard("Active Warranties", String.valueOf(active),
                VectorIcon.Kind.SHIELD, "ok", "Covered for service"));
        stats.add(FixloopWidgets.statCard("Expiring Within 30d", String.valueOf(expiring),
                VectorIcon.Kind.CLOCK, "warn", "Book checkups soon"));
        stats.add(FixloopWidgets.statCard("Open Repairs", String.valueOf(open),
                VectorIcon.Kind.WRENCH, "accent", "In active workflow"));

        List<ChipItem> chips = new ArrayList<>();
        chips.add(new ChipItem("", "All", products.size()));
        for (String cat : Theme.CATEGORIES) {
            int cnt = (int) products.stream().filter(p -> cat.equals(p.category())).count();
            if (cnt > 0) chips.add(new ChipItem(cat, cat, cnt));
        }

        JPanel toolbar = buildToolbar(chips, filter, query, "Search products...",
                val -> {
                    filter = val;
                    render();
                },
                qVal -> {
                    query = qVal;
                    refreshProductListOnly();
                });
        toolbar.setAlignmentX(Component.LEFT_ALIGNMENT);

        listContainer = new JPanel(new BorderLayout());
        listContainer.setOpaque(false);
        listContainer.setAlignmentX(Component.LEFT_ALIGNMENT);
        refreshProductListOnly();

        page.add(stats);
        page.add(Box.createVerticalStrut(18));
        page.add(toolbar);
        page.add(Box.createVerticalStrut(14));
        page.add(listContainer);
        return page;
    }

    private void refreshProductListOnly() {
        if (listContainer == null) return;
        listContainer.removeAll();
        String lq = query.toLowerCase();
        List<ProductResponse> filtered = products.stream()
                .filter(p -> (filter.isEmpty() || filter.equals(p.category()))
                        && (p.name() + " " + p.category()).toLowerCase().contains(lq))
                .toList();

        if (filtered.isEmpty()) {
            listContainer.add(FixloopWidgets.emptyState(
                    "No products registered yet. Add a product manually or scan an invoice to auto-fill."),
                    BorderLayout.CENTER);
        } else {
            FixloopWidgets.ResponsiveGridPanel grid = new FixloopWidgets.ResponsiveGridPanel(340, 0, 16, 16);
            for (ProductResponse p : filtered) {
                grid.add(productCard(p));
            }
            listContainer.add(grid, BorderLayout.CENTER);
        }
        listContainer.revalidate();
        listContainer.repaint();
    }

    private RoundedPanel productCard(ProductResponse p) {
        RoundedPanel card = new RoundedPanel();
        card.radius(12).bg(Theme::surface).border(Theme::border).shadow(true);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

        // Header
        JPanel head = new JPanel(new BorderLayout(10, 0));
        head.setOpaque(false);
        head.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel titleRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        titleRow.setOpaque(false);
        titleRow.add(new TagBadge.IconTile(Theme.categoryIcon(p.category()), 38,
                Theme::surface2, Theme::border, Theme::accentText));

        JPanel titleTxt = new JPanel();
        titleTxt.setOpaque(false);
        titleTxt.setLayout(new BoxLayout(titleTxt, BoxLayout.Y_AXIS));
        JLabel name = new JLabel(p.name());
        name.setFont(Theme.fontSemi(16));
        name.setForeground(Theme.text());
        JLabel cat = new JLabel(p.category());
        cat.setFont(Theme.font(13));
        cat.setForeground(Theme.muted());
        titleTxt.add(name);
        titleTxt.add(cat);
        titleRow.add(titleTxt);

        TagBadge wBadge = warrantyBadge(p);
        JPanel wWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        wWrap.setOpaque(false);
        wWrap.add(wBadge);

        head.add(titleRow, BorderLayout.CENTER);
        head.add(wWrap, BorderLayout.EAST);
        card.add(head);

        card.add(Box.createVerticalStrut(12));
        JPanel meta = FixloopWidgets.metaGrid(new String[][]{
                {"Purchase Price", Theme.money(p.price())},
                {"Bought On", String.valueOf(p.purchaseDate())},
                {"Warranty End", String.valueOf(p.warrantyEndDate())}
        });
        meta.setAlignmentX(Component.LEFT_ALIGNMENT);
        meta.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        card.add(meta);

        // Lifecycle condition
        card.add(Box.createVerticalStrut(11));
        long daysUsed = Math.max(0, ChronoUnit.DAYS.between(p.purchaseDate(), LocalDate.now()));
        double usedMonths = daysUsed / 30.4375;
        double ratio = (p.expectedLifespanMonths() != null && p.expectedLifespanMonths() > 0)
                ? Math.min(1.0, usedMonths / p.expectedLifespanMonths()) : 0.0;
        String lifeText = ratio < 0.6 ? "Healthy" : ratio < 1.0 ? "Aging" : "Past lifespan";

        JPanel lifeRow = new JPanel(new BorderLayout());
        lifeRow.setOpaque(false);
        lifeRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel lLeft = new JLabel("Lifecycle condition");
        lLeft.setFont(Theme.font(12));
        lLeft.setForeground(Theme.muted());
        JLabel lRight = new JLabel(lifeText);
        lRight.setFont(Theme.font(12));
        lRight.setForeground(Theme.muted());
        lifeRow.add(lLeft, BorderLayout.WEST);
        lifeRow.add(lRight, BorderLayout.EAST);

        TagBadge.LifecycleBar bar = new TagBadge.LifecycleBar(
                ratio,
                ratio < 0.6 ? Theme::okBar : ratio < 1.0 ? Theme::warnBar : Theme::badBar,
                7
        );
        bar.setAlignmentX(Component.LEFT_ALIGNMENT);
        bar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 10));

        card.add(lifeRow);
        card.add(Box.createVerticalStrut(4));
        card.add(bar);

        // Primary Action Row
        card.add(Box.createVerticalStrut(12));
        JPanel primaryRow = new JPanel(new FixloopWidgets.WrapLayout(FlowLayout.LEFT, 8, 4));
        primaryRow.setOpaque(false);
        primaryRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        boolean activeRepair = repairs.stream()
                .anyMatch(r -> r.productId().equals(p.id())
                        && !"COMPLETED".equals(r.status()) && !"CANCELLED".equals(r.status()));
        if (activeRepair) {
            StyledButton progBtn = StyledButton.accent("Repair in progress").small().iconKind(VectorIcon.Kind.WRENCH);
            progBtn.addActionListener(e -> goTab("repairs"));
            primaryRow.add(progBtn);
        } else {
            StyledButton reqBtn = StyledButton.primary("Request repair").small().iconKind(VectorIcon.Kind.WRENCH);
            reqBtn.addActionListener(e -> openRequestRepairDialog(p));
            primaryRow.add(reqBtn);
        }
        StyledButton recBtn = StyledButton.ghost("Repair vs. replace").small();
        recBtn.addActionListener(e -> openRecommendationPrompt(p));
        primaryRow.add(recBtn);
        card.add(primaryRow);

        // Card Footer
        card.add(Box.createVerticalStrut(10));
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

        StyledButton histBtn = StyledButton.subtle("History").small();
        histBtn.addActionListener(e -> openHistoryDrawer(p));
        StyledButton editBtn = StyledButton.subtle("Edit").small();
        editBtn.addActionListener(e -> openEditProduct(p));
        StyledButton invBtn = StyledButton.subtle(p.hasInvoice() ? "View invoice" : "Upload invoice").small();
        invBtn.addActionListener(e -> {
            if (p.hasInvoice()) openInvoicePreview(p);
            else openUploadInvoiceDialog(p, "Upload invoice", "Invoice document or photo", "Invoice uploaded.");
        });
        foot.add(histBtn);
        foot.add(editBtn);
        foot.add(invBtn);

        if (p.hasInvoice()) {
            StyledButton repInvBtn = StyledButton.subtle("Replace").small();
            repInvBtn.addActionListener(e ->
                    openUploadInvoiceDialog(p, "Replace invoice", "New invoice document or photo", "Invoice updated."));
            foot.add(repInvBtn);
        }

        StyledButton delBtn = StyledButton.link("Delete");
        delBtn.addActionListener(e -> ModalDialog.ask(frame, overlay, "Delete " + p.name() + "?",
                List.of(), "Delete",
                v -> runAction(() -> {
                    api.delete("/api/products/" + p.id());
                    return null;
                }, "Product deleted.", () -> syncAndRender(null))));
        foot.add(delBtn);

        card.add(foot);
        return card;
    }

    private static TagBadge warrantyBadge(ProductResponse p) {
        if ("EXPIRED".equals(p.warrantyStatus())) {
            return new TagBadge("Warranty expired", TagBadge.Tone.BAD);
        }
        if ("EXPIRING_SOON".equals(p.warrantyStatus())) {
            String txt = p.warrantyDaysLeft() == 0 ? "Expires today" : "Expires in " + p.warrantyDaysLeft() + "d";
            return new TagBadge(txt, TagBadge.Tone.WARN);
        }
        return new TagBadge("Active · " + p.warrantyDaysLeft() + "d left", TagBadge.Tone.OK);
    }

    private JPanel buildRepairsPage() {
        JPanel page = new JPanel();
        page.setOpaque(false);
        page.setLayout(new BoxLayout(page, BoxLayout.Y_AXIS));

        List<ChipItem> chips = new ArrayList<>();
        chips.add(new ChipItem("", "All", repairs.size()));
        for (Map.Entry<String, String> entry : Theme.STATUS_LABEL.entrySet()) {
            int cnt = (int) repairs.stream().filter(r -> entry.getKey().equals(r.status())).count();
            if (cnt > 0) chips.add(new ChipItem(entry.getKey(), entry.getValue(), cnt));
        }

        JPanel toolbar = buildToolbar(chips, filter, query, "Search repairs...",
                val -> {
                    filter = val;
                    render();
                },
                qVal -> {
                    query = qVal;
                    refreshRepairListOnly();
                });
        toolbar.setAlignmentX(Component.LEFT_ALIGNMENT);

        listContainer = new JPanel(new BorderLayout());
        listContainer.setOpaque(false);
        listContainer.setAlignmentX(Component.LEFT_ALIGNMENT);
        refreshRepairListOnly();

        page.add(toolbar);
        page.add(Box.createVerticalStrut(14));
        page.add(listContainer);
        return page;
    }

    private void refreshRepairListOnly() {
        if (listContainer == null) return;
        listContainer.removeAll();
        String lq = query.toLowerCase();
        List<RepairResponse> rev = new ArrayList<>(repairs);
        Collections.reverse(rev);
        List<RepairResponse> filtered = rev.stream()
                .filter(r -> (filter.isEmpty() || filter.equals(r.status()))
                        && (r.productName() + " " + r.issue()).toLowerCase().contains(lq))
                .toList();

        if (filtered.isEmpty()) {
            listContainer.add(FixloopWidgets.emptyState("No repair requests match your filter."), BorderLayout.CENTER);
        } else {
            JPanel stack = new JPanel();
            stack.setOpaque(false);
            stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));
            for (int i = 0; i < filtered.size(); i++) {
                stack.add(customerRepairCard(filtered.get(i)));
                if (i < filtered.size() - 1) stack.add(Box.createVerticalStrut(14));
            }
            listContainer.add(stack, BorderLayout.CENTER);
        }
        listContainer.revalidate();
        listContainer.repaint();
    }

    private RoundedPanel customerRepairCard(RepairResponse r) {
        JPanel extra = null;
        if ("ESTIMATE_SENT".equals(r.status()) && r.recommendation() != null) {
            JPanel box = new JPanel();
            box.setOpaque(false);
            box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
            RoundedPanel recBox = FixloopWidgets.recommendationBox(
                    r.recommendation().repair(), r.recommendation().reasons());
            recBox.setAlignmentX(Component.LEFT_ALIGNMENT);

            JPanel btns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
            btns.setOpaque(false);
            btns.setAlignmentX(Component.LEFT_ALIGNMENT);
            StyledButton okBtn = StyledButton.primary("Approve estimate").small();
            okBtn.addActionListener(e -> runAction(() -> {
                api.put("/api/repairs/" + r.id() + "/approve", null, RepairResponse.class);
                return null;
            }, "Estimate approved.", () -> syncAndRender(null)));
            StyledButton noBtn = StyledButton.ghost("Reject estimate").small();
            noBtn.addActionListener(e -> runAction(() -> {
                api.put("/api/repairs/" + r.id() + "/cancel", null, RepairResponse.class);
                return null;
            }, "Repair cancelled.", () -> syncAndRender(null)));
            btns.add(okBtn);
            btns.add(noBtn);

            box.add(recBox);
            box.add(Box.createVerticalStrut(10));
            box.add(btns);
            extra = box;
        } else if ("REQUESTED".equals(r.status()) || "ASSIGNED".equals(r.status())) {
            JPanel btns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
            btns.setOpaque(false);
            StyledButton cancelBtn = StyledButton.ghost("Cancel request").small();
            cancelBtn.addActionListener(e -> runAction(() -> {
                api.put("/api/repairs/" + r.id() + "/cancel", null, RepairResponse.class);
                return null;
            }, "Repair cancelled.", () -> syncAndRender(null)));
            btns.add(cancelBtn);
            extra = btns;
        } else if ("COMPLETED".equals(r.status()) && r.rating() == null) {
            JPanel btns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
            btns.setOpaque(false);
            StyledButton rateBtn = StyledButton.amber("Rate & review").small().iconKind(VectorIcon.Kind.STAR);
            rateBtn.addActionListener(e -> openRateDialog(r));
            btns.add(rateBtn);
            extra = btns;
        }

        StyledButton diagBtn = StyledButton.accent("Issue Diagnostics").small().iconKind(VectorIcon.Kind.ACTIVITY);
        diagBtn.addActionListener(e -> openRepairDiagnosticsDrawer(r));

        return buildRepairCard(
                r,
                new String[][]{
                        {"Technician", r.technicianName() != null ? r.technicianName() : "Pending"},
                        {"Estimate", formatCost(r.estimatedCost())},
                        {"Final Cost", formatCost(r.finalCost())},
                        {"Rating", r.rating() != null ? r.rating() + "/5" : "—"}
                },
                extra,
                List.of(diagBtn)
        );
    }

    private List<ModalDialog.FieldSpec> productFields(String name, String category, String price,
                                                      String purchaseDate, String warrantyEndDate,
                                                      String lifespanMonths) {
        List<ModalDialog.SelectOption> catOpts = Theme.CATEGORIES.stream()
                .map(c -> new ModalDialog.SelectOption(c, c))
                .toList();
        return List.of(
                ModalDialog.FieldSpec.text("name", "Product name", name == null ? "" : name),
                ModalDialog.FieldSpec.select("category", "Category",
                        (category == null || category.isBlank()) ? "Laptop" : category, catOpts),
                ModalDialog.FieldSpec.number("price", "Price paid (₹)", price == null ? "" : price, true),
                ModalDialog.FieldSpec.date("purchaseDate", "Purchase date",
                        (purchaseDate == null || purchaseDate.isBlank()) ? Theme.todayIso() : purchaseDate),
                ModalDialog.FieldSpec.date("warrantyEndDate", "Warranty ends on",
                        (warrantyEndDate == null || warrantyEndDate.isBlank())
                                ? Theme.addDaysIso(Theme.todayIso(), 365) : warrantyEndDate),
                ModalDialog.FieldSpec.number("expectedLifespanMonths", "Expected lifespan (months)",
                        (lifespanMonths == null || lifespanMonths.isBlank()) ? "48" : lifespanMonths, true)
        );
    }

    private ProductRequest parseProductRequest(ModalDialog.FormValues v) {
        LocalDate pd = LocalDate.parse(v.get("purchaseDate"));
        LocalDate wed = LocalDate.parse(v.get("warrantyEndDate"));
        if (wed.isBefore(pd)) {
            throw new IllegalArgumentException("The warranty cannot end before the purchase date.");
        }
        return new ProductRequest(
                v.get("name").trim(),
                v.get("category"),
                new BigDecimal(v.get("price")),
                pd,
                wed,
                Integer.parseInt(v.get("expectedLifespanMonths"))
        );
    }

    private void openAddProduct() {
        ModalDialog.ask(frame, overlay, "Add product",
                productFields("", "Laptop", "", Theme.todayIso(), Theme.addDaysIso(Theme.todayIso(), 365), "48"),
                "Save",
                v -> {
                    try {
                        ProductRequest req = parseProductRequest(v);
                        runAction(() -> {
                            api.post("/api/products", req, ProductResponse.class);
                            return null;
                        }, "Product added.", () -> syncAndRender(null));
                    } catch (Exception ex) {
                        overlay.showToast(ex.getMessage(), OverlayManager.ToastTone.ERR);
                    }
                });
    }

    private void openEditProduct(ProductResponse p) {
        ModalDialog.ask(frame, overlay, "Edit product",
                productFields(
                        p.name(),
                        p.category(),
                        p.price() == null ? "" : p.price().toPlainString(),
                        String.valueOf(p.purchaseDate()),
                        String.valueOf(p.warrantyEndDate()),
                        p.expectedLifespanMonths() == null ? "48" : String.valueOf(p.expectedLifespanMonths())
                ),
                "Save",
                v -> {
                    try {
                        ProductRequest req = parseProductRequest(v);
                        runAction(() -> {
                            api.put("/api/products/" + p.id(), req, ProductResponse.class);
                            return null;
                        }, "Product updated.", () -> syncAndRender(null));
                    } catch (Exception ex) {
                        overlay.showToast(ex.getMessage(), OverlayManager.ToastTone.ERR);
                    }
                });
    }

    private void openUploadInvoiceDialog(ProductResponse p, String title, String label, String okMsg) {
        ModalDialog.ask(frame, overlay, title,
                List.of(ModalDialog.FieldSpec.file("f", label)),
                "Upload",
                v -> runAction(() -> {
                    api.postMultipart("/api/products/" + p.id() + "/invoice", v.getFile("f"), ProductResponse.class);
                    return null;
                }, okMsg, () -> syncAndRender(null)));
    }

    private void openRecommendationPrompt(ProductResponse p) {
        ModalDialog.ask(frame, overlay, "Repair or replace?",
                List.of(ModalDialog.FieldSpec.number("cost", "Repair cost you were quoted (₹), optional", "", false)),
                "Check",
                v -> {
                    String cost = v.get("cost");
                    String path = "/api/products/" + p.id() + "/recommendation"
                            + (cost.isEmpty() ? "" : "?cost=" + URLEncoder.encode(cost, StandardCharsets.UTF_8));
                    executeAsync(() -> api.get(path, RecommendationResponse.class),
                            rc -> ModalDialog.info(frame, overlay, p.name(),
                                    FixloopWidgets.recommendationBox(rc.repair(), rc.reasons())));
                });
    }

    private void openHistoryDrawer(ProductResponse p) {
        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));

        JPanel meta = FixloopWidgets.metaGrid(new String[][]{
                {"Category", p.category()},
                {"Price", Theme.money(p.price())},
                {"Warranty", String.valueOf(p.warrantyEndDate())}
        });
        meta.setAlignmentX(Component.LEFT_ALIGNMENT);
        meta.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        body.add(meta);
        body.add(Box.createVerticalStrut(14));

        List<RepairResponse> list = repairs.stream().filter(r -> r.productId().equals(p.id())).toList();
        if (list.isEmpty()) {
            RoundedPanel emp = FixloopWidgets.emptyState("No repairs recorded yet for this product.");
            emp.setAlignmentX(Component.LEFT_ALIGNMENT);
            body.add(emp);
        } else {
            for (int i = 0; i < list.size(); i++) {
                RepairResponse r = list.get(i);
                RoundedPanel c = new RoundedPanel();
                c.radius(12).bg(Theme::surface).border(Theme::border).shadow(true);
                c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS));
                c.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
                c.setAlignmentX(Component.LEFT_ALIGNMENT);

                JPanel top = new JPanel(new BorderLayout());
                top.setOpaque(false);
                top.setAlignmentX(Component.LEFT_ALIGNMENT);
                JLabel st = new JLabel(Theme.statusLabel(r.status()));
                st.setFont(Theme.fontBold(13.5f));
                st.setForeground(Theme.text());
                JLabel cost = new JLabel(r.finalCost() != null ? Theme.money(r.finalCost()) : "");
                cost.setFont(Theme.font(12));
                cost.setForeground(Theme.muted());
                top.add(st, BorderLayout.WEST);
                top.add(cost, BorderLayout.EAST);

                JLabel issue = new JLabel("<html><body style='width:340px'>" + FixloopWidgets.escapeHtml(r.issue()) + "</body></html>");
                issue.setFont(Theme.font(13));
                issue.setForeground(Theme.text());
                issue.setAlignmentX(Component.LEFT_ALIGNMENT);

                c.add(top);
                c.add(Box.createVerticalStrut(6));
                c.add(issue);
                body.add(c);
                if (i < list.size() - 1) body.add(Box.createVerticalStrut(10));
            }
        }
        overlay.openDrawer(p.name(), "Product details & repair history", body);
    }

    private void openRequestRepairDialog(ProductResponse p) {
        JDialog dlg = ModalDialog.createBaseDialog(frame, overlay, 470, null);
        JPanel shell = (JPanel) dlg.getContentPane();

        JLabel title = new JLabel("Request a repair");
        title.setFont(Theme.fontSemi(17));
        title.setForeground(Theme.text());
        shell.add(title, BorderLayout.NORTH);

        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));

        StyledInputs.StyledTextAreaPanel ta = new StyledInputs.StyledTextAreaPanel(
                "", "Explain symptoms, error messages, or damage...", 3);
        JPanel field = StyledInputs.labeled("Describe the issue", ta);
        field.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel diagWrap = new JPanel(new BorderLayout());
        diagWrap.setOpaque(false);
        diagWrap.setAlignmentX(Component.LEFT_ALIGNMENT);

        body.add(Box.createVerticalStrut(12));
        body.add(field);
        body.add(Box.createVerticalStrut(10));
        body.add(diagWrap);

        JPanel foot = new JPanel(new BorderLayout(8, 0));
        foot.setOpaque(false);
        foot.setBorder(BorderFactory.createEmptyBorder(14, 0, 0, 0));

        StyledButton aiBtn = StyledButton.accent("Quick Diagnostics").small().iconKind(VectorIcon.Kind.ACTIVITY);
        aiBtn.addActionListener(e -> {
            String issue = ta.getText().trim();
            if (issue.isEmpty()) {
                overlay.showToast("Describe the issue first.", OverlayManager.ToastTone.ERR);
                return;
            }
            diagWrap.removeAll();
            JLabel loading = new JLabel("Analyzing issue…");
            loading.setFont(Theme.font(13));
            loading.setForeground(Theme.muted());
            diagWrap.add(loading, BorderLayout.CENTER);
            ModalDialog.finishAndShow(dlg, frame);

            executeAsync(() -> api.post("/api/ai/diagnose",
                            Map.of("productId", p.id(), "issue", issue), RepairDiagnosisResponse.class),
                    res -> {
                        diagWrap.removeAll();
                        diagWrap.add(FixloopWidgets.diagBox(res), BorderLayout.CENTER);
                        ModalDialog.finishAndShow(dlg, frame);
                    });
        });

        JPanel rightBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightBtns.setOpaque(false);
        StyledButton cancelBtn = StyledButton.ghost("Cancel");
        cancelBtn.addActionListener(e -> dlg.dispose());
        StyledButton sendBtn = StyledButton.primary("Send request");
        sendBtn.addActionListener(e -> {
            String issue = ta.getText().trim();
            if (issue.isEmpty()) {
                overlay.showToast("Describe the issue first.", OverlayManager.ToastTone.ERR);
                return;
            }
            dlg.dispose();
            runAction(() -> {
                api.post("/api/repairs", new RepairCreateRequest(p.id(), issue), RepairResponse.class);
                return null;
            }, "Repair requested.", () -> {
                tab = "repairs";
                syncAndRender(null);
            });
        });
        rightBtns.add(cancelBtn);
        rightBtns.add(sendBtn);

        foot.add(aiBtn, BorderLayout.WEST);
        foot.add(rightBtns, BorderLayout.EAST);

        shell.add(body, BorderLayout.CENTER);
        shell.add(foot, BorderLayout.SOUTH);
        ModalDialog.finishAndShow(dlg, frame);
    }

    private void openScanDialog() {
        AtomicReference<SwingWorker<InvoiceExtractionResponse, Void>> activeWorker = new AtomicReference<>();
        JDialog dlg = ModalDialog.createBaseDialog(frame, overlay, 470, () -> {
            SwingWorker<InvoiceExtractionResponse, Void> w = activeWorker.get();
            if (w != null) w.cancel(true);
        });
        JPanel shell = (JPanel) dlg.getContentPane();

        JLabel title = new JLabel("Scan invoice");
        title.setFont(Theme.fontSemi(17));
        title.setForeground(Theme.text());
        shell.add(title, BorderLayout.NORTH);

        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));

        DropzonePanel dz = new DropzonePanel();
        JPanel dzWrap = StyledInputs.labeled("Invoice document or photo", dz);
        dzWrap.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel statusWrap = new JPanel(new BorderLayout());
        statusWrap.setOpaque(false);
        statusWrap.setAlignmentX(Component.LEFT_ALIGNMENT);

        body.add(Box.createVerticalStrut(12));
        body.add(dzWrap);
        body.add(Box.createVerticalStrut(12));
        body.add(statusWrap);

        JPanel foot = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        foot.setOpaque(false);
        foot.setBorder(BorderFactory.createEmptyBorder(14, 0, 0, 0));
        StyledButton cancelBtn = StyledButton.ghost("Cancel");
        StyledButton scanBtn = StyledButton.primary("Scan");

        FixloopWidgets.SpinnerIndicator spinner = new FixloopWidgets.SpinnerIndicator();
        cancelBtn.addActionListener(e -> {
            SwingWorker<InvoiceExtractionResponse, Void> w = activeWorker.get();
            if (w != null) w.cancel(true);
            spinner.stop();
            dlg.dispose();
        });

        scanBtn.addActionListener(e -> {
            File file = dz.getSelectedFile();
            if (file == null || !file.exists() || file.length() == 0) {
                overlay.showToast("Choose a PDF, PNG, or JPG invoice file first.", OverlayManager.ToastTone.ERR);
                return;
            }
            scanBtn.setEnabled(false);
            scanBtn.setLabelText("Scanning…");
            dz.setEnabled(false);

            RoundedPanel statusBox = new RoundedPanel(new FlowLayout(FlowLayout.LEFT, 10, 0))
                    .radius(8).bg(Theme::accentSoft).border(Theme::accentBorder);
            statusBox.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
            spinner.start();
            JLabel stLbl = new JLabel("Reading invoice details with AI…");
            stLbl.setFont(Theme.fontSemi(13));
            stLbl.setForeground(Theme.accentText());
            statusBox.add(spinner);
            statusBox.add(stLbl);
            statusWrap.removeAll();
            statusWrap.add(statusBox, BorderLayout.CENTER);
            ModalDialog.finishAndShow(dlg, frame);

            SwingWorker<InvoiceExtractionResponse, Void> worker = new SwingWorker<>() {
                @Override
                protected InvoiceExtractionResponse doInBackground() {
                    return api.postMultipart("/api/ai/extract-invoice", file, InvoiceExtractionResponse.class);
                }

                @Override
                protected void done() {
                    spinner.stop();
                    if (isCancelled()) return;
                    dlg.dispose();
                    try {
                        InvoiceExtractionResponse ex = get();
                        if (ex.notes() != null && !ex.notes().isBlank()) {
                            overlay.showToast(ex.notes(), OverlayManager.ToastTone.NEUTRAL);
                        }
                        ModalDialog.ask(frame, overlay, "Review extracted product",
                                productFields(
                                        ex.name(),
                                        ex.category(),
                                        ex.price() == null ? "" : ex.price().toPlainString(),
                                        ex.purchaseDate() == null ? "" : ex.purchaseDate().toString(),
                                        ex.warrantyEndDate() == null ? "" : ex.warrantyEndDate().toString(),
                                        ex.expectedLifespanMonths() == null ? "" : String.valueOf(ex.expectedLifespanMonths())
                                ),
                                "Save",
                                fv -> {
                                    ProductRequest req;
                                    try {
                                        req = parseProductRequest(fv);
                                    } catch (Exception ve) {
                                        overlay.showToast(ve.getMessage(), OverlayManager.ToastTone.ERR);
                                        return;
                                    }
                                    executeAsync(() -> {
                                        ProductResponse created = api.post("/api/products", req, ProductResponse.class);
                                        try {
                                            api.postMultipart("/api/products/" + created.id() + "/invoice",
                                                    file, ProductResponse.class);
                                            return null;
                                        } catch (Exception upErr) {
                                            return upErr.getMessage();
                                        }
                                    }, uploadErr -> {
                                        if (uploadErr == null) {
                                            syncAndRender("Product and invoice saved.");
                                        } else {
                                            syncAndRender(null);
                                            overlay.showToast("Product saved, but invoice upload failed: " + uploadErr,
                                                    OverlayManager.ToastTone.ERR);
                                        }
                                    });
                                });
                    } catch (Exception ex) {
                        Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                        JPanel errPanel = new JPanel();
                        errPanel.setOpaque(false);
                        errPanel.setLayout(new BoxLayout(errPanel, BoxLayout.Y_AXIS));
                        RoundedPanel errBox = new RoundedPanel(new BorderLayout())
                                .radius(8).bg(Theme::badBg).border(Theme::badBorder);
                        errBox.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
                        JLabel msg = new JLabel("<html><body style='width:370px'>"
                                + FixloopWidgets.escapeHtml(cause.getMessage()) + "</body></html>");
                        msg.setFont(Theme.fontSemi(13));
                        msg.setForeground(Theme.bad());
                        errBox.add(msg, BorderLayout.CENTER);
                        JLabel hint = new JLabel("<html><body style='width:390px'>Check that the server invoice-extraction API key is configured in <code>.env</code>, or use <b>Add product</b> to enter details manually.</body></html>");
                        hint.setFont(Theme.font(13));
                        hint.setForeground(Theme.muted());
                        errPanel.add(errBox);
                        errPanel.add(Box.createVerticalStrut(10));
                        errPanel.add(hint);
                        ModalDialog.info(frame, overlay, "Could not scan invoice", errPanel);
                    }
                }
            };
            activeWorker.set(worker);
            worker.execute();
        });

        foot.add(cancelBtn);
        foot.add(scanBtn);
        shell.add(body, BorderLayout.CENTER);
        shell.add(foot, BorderLayout.SOUTH);
        ModalDialog.finishAndShow(dlg, frame);
    }

    private void openInvoicePreview(ProductResponse p) {
        executeAsync(() -> api.getBytes("/api/products/" + p.id() + "/invoice"), file -> {
            String ct = file.contentType() == null ? "" : file.contentType().toLowerCase();
            boolean isImg = ct.startsWith("image/");
            String ext = ct.contains("pdf") ? "pdf" : ct.contains("png") ? "png" : "jpg";

            JDialog dlg = ModalDialog.createBaseDialog(frame, overlay, 720, null);
            JPanel shell = (JPanel) dlg.getContentPane();

            JLabel title = new JLabel(p.name() + " — Invoice");
            title.setFont(Theme.fontSemi(17));
            title.setForeground(Theme.text());
            shell.add(title, BorderLayout.NORTH);

            RoundedPanel preview = new RoundedPanel(new BorderLayout())
                    .radius(8).bg(Theme::surface2).border(Theme::border);
            preview.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

            if (isImg) {
                try {
                    BufferedImage img = ImageIO.read(new ByteArrayInputStream(file.bytes()));
                    if (img != null) {
                        int maxW = 650;
                        int maxH = 420;
                        double scale = Math.min(1.0, Math.min(maxW / (double) img.getWidth(), maxH / (double) img.getHeight()));
                        int nw = Math.max(1, (int) Math.round(img.getWidth() * scale));
                        int nh = Math.max(1, (int) Math.round(img.getHeight() * scale));
                        Image scaled = img.getScaledInstance(nw, nh, Image.SCALE_SMOOTH);
                        JLabel imgLbl = new JLabel(new ImageIcon(scaled));
                        imgLbl.setHorizontalAlignment(JLabel.CENTER);
                        preview.add(imgLbl, BorderLayout.CENTER);
                    }
                } catch (Exception ignored) {
                }
            } else {
                JPanel pdfInfo = new JPanel();
                pdfInfo.setOpaque(false);
                pdfInfo.setLayout(new BoxLayout(pdfInfo, BoxLayout.Y_AXIS));
                pdfInfo.setBorder(BorderFactory.createEmptyBorder(36, 20, 36, 20));
                TagBadge.IconTile icon = new TagBadge.IconTile(VectorIcon.Kind.FILE_SCAN, 44,
                        Theme::surface, Theme::border, Theme::accentText);
                icon.setAlignmentX(Component.CENTER_ALIGNMENT);
                JLabel lbl = new JLabel("PDF Invoice (" + Math.max(1, file.bytes().length / 1024) + " KB)");
                lbl.setFont(Theme.fontSemi(14));
                lbl.setForeground(Theme.text());
                lbl.setAlignmentX(Component.CENTER_ALIGNMENT);
                JLabel sub = new JLabel("Use Download or Open externally below to view the full PDF.");
                sub.setFont(Theme.font(13));
                sub.setForeground(Theme.muted());
                sub.setAlignmentX(Component.CENTER_ALIGNMENT);
                pdfInfo.add(icon);
                pdfInfo.add(Box.createVerticalStrut(10));
                pdfInfo.add(lbl);
                pdfInfo.add(Box.createVerticalStrut(4));
                pdfInfo.add(sub);
                preview.add(pdfInfo, BorderLayout.CENTER);
            }

            JPanel previewWrap = new JPanel(new BorderLayout());
            previewWrap.setOpaque(false);
            previewWrap.setBorder(BorderFactory.createEmptyBorder(12, 0, 0, 0));
            previewWrap.add(preview, BorderLayout.CENTER);
            shell.add(previewWrap, BorderLayout.CENTER);

            JPanel foot = new JPanel(new BorderLayout());
            foot.setOpaque(false);
            foot.setBorder(BorderFactory.createEmptyBorder(14, 0, 0, 0));

            JPanel leftBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
            leftBtns.setOpaque(false);
            StyledButton dlBtn = StyledButton.ghost("Download");
            dlBtn.addActionListener(e -> {
                JFileChooser fc = new JFileChooser();
                fc.setSelectedFile(new File("invoice." + ext));
                if (fc.showSaveDialog(dlg) == JFileChooser.APPROVE_OPTION) {
                    try {
                        Files.write(fc.getSelectedFile().toPath(), file.bytes());
                        overlay.showToast("Invoice saved.", OverlayManager.ToastTone.OK);
                    } catch (Exception ex) {
                        overlay.showToast("Could not save file: " + ex.getMessage(), OverlayManager.ToastTone.ERR);
                    }
                }
            });
            StyledButton openExtBtn = StyledButton.ghost("Open in viewer");
            openExtBtn.addActionListener(e -> {
                try {
                    File tmp = Files.createTempFile("fixloop-invoice-", "." + ext).toFile();
                    tmp.deleteOnExit();
                    Files.write(tmp.toPath(), file.bytes());
                    Desktop.getDesktop().open(tmp);
                } catch (Exception ex) {
                    overlay.showToast("Could not open system viewer.", OverlayManager.ToastTone.ERR);
                }
            });
            leftBtns.add(dlBtn);
            leftBtns.add(openExtBtn);

            StyledButton closeBtn = StyledButton.primary("Close");
            closeBtn.addActionListener(e -> dlg.dispose());

            foot.add(leftBtns, BorderLayout.WEST);
            foot.add(closeBtn, BorderLayout.EAST);
            shell.add(foot, BorderLayout.SOUTH);

            ModalDialog.finishAndShow(dlg, frame);
        });
    }

    private void openRateDialog(RepairResponse r) {
        List<ModalDialog.SelectOption> opts = List.of(
                new ModalDialog.SelectOption("5", "5 - Excellent"),
                new ModalDialog.SelectOption("4", "4 - Good"),
                new ModalDialog.SelectOption("3", "3 - Okay"),
                new ModalDialog.SelectOption("2", "2 - Poor"),
                new ModalDialog.SelectOption("1", "1 - Bad")
        );
        ModalDialog.ask(frame, overlay, "Rate & review this repair",
                List.of(
                        ModalDialog.FieldSpec.select("rating", "Rating", "5", opts),
                        ModalDialog.FieldSpec.textarea("comment", "Review comment (optional)", "", false)
                ),
                "Submit",
                v -> runAction(() -> {
                    api.post("/api/repairs/" + r.id() + "/feedback",
                            new FeedbackRequest(Integer.parseInt(v.get("rating")), v.get("comment")),
                            RepairResponse.class);
                    return null;
                }, "Thanks for your feedback.", () -> syncAndRender(null)));
    }
}
