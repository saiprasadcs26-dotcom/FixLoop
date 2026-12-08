package com.fixloop.ui;

import com.fixloop.dto.RepairDiagnosisResponse;
import com.fixloop.ui.api.ApiClient;
import com.fixloop.ui.components.ChartsPanel;
import com.fixloop.ui.components.FixloopWidgets;
import com.fixloop.ui.components.StyledInputs;
import com.fixloop.ui.components.TagBadge;
import com.fixloop.ui.screens.AuthPanel;
import org.junit.jupiter.api.Test;

import javax.swing.JComboBox;
import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SwingUiTest {

    @Test
    void allVectorIconsPaintWithoutError() {
        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        for (VectorIcon.Kind kind : VectorIcon.Kind.values()) {
            VectorIcon icon = new VectorIcon(kind, 20, Color.DARK_GRAY);
            icon.paintIcon(null, g2, 4, 4);
        }
        g2.dispose();
        assertNotNull(VectorIcon.createAppIconImage());
    }

    @Test
    void themeToggleSwitchesLightAndDarkPalettes() {
        boolean initial = Theme.isDark();
        try {
            if (initial) Theme.toggleTheme();
            assertEquals(Color.decode("#F6F6F3"), Theme.bg());
            assertEquals(Color.decode("#111315"), Theme.asideBg());
            Theme.toggleTheme();
            assertTrue(Theme.isDark());
            assertEquals(Color.decode("#0B0C0E"), Theme.bg());
        } finally {
            while (Theme.isDark() != initial) {
                Theme.toggleTheme();
            }
        }
    }

    @Test
    void chartsAndTimelinePaintCleanly() {
        Map<String, Long> statusMap = new LinkedHashMap<>();
        statusMap.put("REQUESTED", 3L);
        statusMap.put("COMPLETED", 5L);
        JPanel donut = ChartsPanel.donutChart(statusMap, Theme.STATUS_LABEL);
        donut.setSize(420, 180);
        donut.doLayout();

        Map<String, Long> monthMap = new LinkedHashMap<>();
        monthMap.put("2026-01", 4L);
        monthMap.put("2026-02", 7L);
        JPanel col = ChartsPanel.columnChart(monthMap);
        col.setSize(420, 190);
        col.doLayout();

        JPanel bars = ChartsPanel.categoryBars(Map.of("Laptop", 4L, "Mobile", 2L));
        bars.setSize(500, 120);
        bars.doLayout();

        BufferedImage img = new BufferedImage(520, 220, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        donut.paint(g2);
        col.paint(g2);
        bars.paint(g2);
        for (String status : List.of("REQUESTED", "ASSIGNED", "ESTIMATE_SENT", "APPROVED",
                "IN_PROGRESS", "COMPLETED", "CANCELLED")) {
            TagBadge.TimelineStepper stepper = new TagBadge.TimelineStepper(status);
            stepper.setSize(460, 48);
            stepper.paint(g2);
        }
        g2.dispose();
    }

    @Test
    void authPanelAndDiagnosticBoxLayoutAndPaintCleanly() {
        ApiClient client = new ApiClient("http://localhost:8080");
        AuthPanel auth = new AuthPanel(client, r -> {});
        auth.setSize(1280, 800);
        auth.doLayout();

        RepairDiagnosisResponse diag = new RepairDiagnosisResponse(
                "Faulty charging IC",
                "HIGH",
                List.of("Try another cable", "Inspect charging port"),
                BigDecimal.valueOf(1500),
                BigDecimal.valueOf(3000),
                "Mobile",
                "Out of warranty; repair recommended."
        );
        JPanel diagPanel = FixloopWidgets.diagBox(diag);
        diagPanel.setSize(400, 300);
        diagPanel.doLayout();

        BufferedImage img = new BufferedImage(1280, 800, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        for (String tab : List.of("login", "register", "forgot", "reset")) {
            auth.showTab(tab);
            auth.doLayout();
            auth.paint(g2);
        }
        Theme.toggleTheme();
        try {
            auth.showTab("login");
            auth.doLayout();
            auth.paint(g2);
        } finally {
            Theme.toggleTheme();
        }
        diagPanel.paint(g2);
        JComboBox<String> combo = StyledInputs.combo(new String[]{"Choose technician...", "Skanda (Laptop)"});
        combo.setSelectedIndex(1);
        combo.setSize(260, 36);
        combo.doLayout();
        combo.paint(g2);
        g2.dispose();
    }
}
