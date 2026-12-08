package com.fixloop.ui;

import java.awt.Color;
import java.awt.Font;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.prefs.Preferences;

/**
 * Design tokens, theme management (Light/Dark), typography, and formatting helpers
 * mirroring the exact palette and constants of the original FixLoop web interface.
 */
public final class Theme {

    private static final Preferences PREFS = Preferences.userNodeForPackage(Theme.class);
    private static final String THEME_PREF_KEY = "fixloop_theme";
    private static volatile boolean dark = "dark".equals(PREFS.get(THEME_PREF_KEY, "light"));
    private static final List<Runnable> LISTENERS = new CopyOnWriteArrayList<>();

    public static final List<String> CATEGORIES = List.of("Laptop", "Mobile", "AC", "Appliance", "TV", "Other");
    public static final List<String> REPAIR_STEPS = List.of(
            "REQUESTED", "ASSIGNED", "ESTIMATE_SENT", "APPROVED", "IN_PROGRESS", "COMPLETED"
    );
    public static final Map<String, String> STEP_SHORT = Map.of(
            "REQUESTED", "Requested",
            "ASSIGNED", "Assigned",
            "ESTIMATE_SENT", "Estimate",
            "APPROVED", "Approved",
            "IN_PROGRESS", "Repairing",
            "COMPLETED", "Completed"
    );
    public static final Map<String, String> STATUS_LABEL = Map.of(
            "REQUESTED", "Requested",
            "ASSIGNED", "Assigned",
            "ESTIMATE_SENT", "Estimate sent",
            "APPROVED", "Approved",
            "IN_PROGRESS", "In progress",
            "COMPLETED", "Completed",
            "CANCELLED", "Cancelled"
    );

    public static final String FONT_FAMILY = "Segoe UI";

    private Theme() {
    }

    public static boolean isDark() {
        return dark;
    }

    public static void toggleTheme() {
        dark = !dark;
        PREFS.put(THEME_PREF_KEY, dark ? "dark" : "light");
        for (Runnable r : LISTENERS) {
            r.run();
        }
    }

    public static void addThemeListener(Runnable listener) {
        LISTENERS.add(listener);
    }

    public static void removeThemeListener(Runnable listener) {
        LISTENERS.remove(listener);
    }

    // ===== Surfaces & Text =====
    public static Color bg() { return dark ? hex("#0B0C0E") : hex("#F6F6F3"); }
    public static Color surface() { return dark ? hex("#121417") : hex("#FFFFFF"); }
    public static Color surface2() { return dark ? hex("#181B20") : hex("#FAF9F6"); }
    public static Color surfaceHover() { return dark ? hex("#21252C") : hex("#F0EFEA"); }
    public static Color topbarBg() { return dark ? new Color(18, 20, 23, 240) : new Color(255, 255, 255, 242); }
    public static Color text() { return dark ? hex("#F4F4F2") : hex("#141619"); }
    public static Color text2() { return dark ? hex("#D4D6DA") : hex("#2E343B"); }
    public static Color muted() { return dark ? hex("#989EA6") : hex("#5A626A"); }
    public static Color placeholder() { return hex("#8A9199"); }
    public static Color border() { return dark ? hex("#252930") : hex("#E5E4DE"); }
    public static Color borderStrong() { return dark ? hex("#363C46") : hex("#CECDC5"); }

    // ===== Sidebar / Showcase (always dark) =====
    public static Color asideBg() { return hex("#111315"); }
    public static Color asideSurface() { return hex("#1B1E22"); }
    public static Color asideHover() { return hex("#262B31"); }
    public static Color asideBorder() { return new Color(255, 255, 255, 23); }
    public static Color asideStrongBorder() { return new Color(255, 255, 255, 36); }
    public static Color asideText() { return hex("#D4D6DA"); }
    public static Color asideMuted() { return hex("#8C929B"); }
    public static Color asideLead() { return hex("#B4B9C2"); }
    public static Color asideSubText() { return hex("#9CA3AF"); }

    // ===== Brand & Primary =====
    public static Color primary() { return dark ? hex("#F4F4F2") : hex("#141619"); }
    public static Color primaryHover() { return dark ? hex("#E2E2DE") : hex("#272B30"); }
    public static Color primaryText() { return dark ? hex("#111315") : hex("#FFFFFF"); }

    public static Color accent() { return dark ? hex("#93B4D8") : hex("#1E3A5F"); }
    public static Color accentLogoBg() { return hex("#1E3A5F"); }
    public static Color accentSoft() { return dark ? new Color(147, 180, 216, 36) : hex("#EEF3F8"); }
    public static Color accentText() { return dark ? hex("#C2D6EC") : hex("#1E3A5F"); }
    public static Color accentBorder() { return dark ? new Color(147, 180, 216, 77) : hex("#CBD8E6"); }
    public static Color ring() { return dark ? new Color(147, 180, 216, 72) : new Color(30, 58, 95, 51); }

    // ===== Semantic Status =====
    public static Color ok() { return dark ? hex("#86EFAC") : hex("#14532D"); }
    public static Color okBg() { return dark ? new Color(34, 197, 94, 31) : hex("#EEF7F1"); }
    public static Color okBorder() { return dark ? new Color(134, 239, 172, 72) : hex("#C3E3CE"); }
    public static Color okBar() { return hex("#2E6F4E"); }

    public static Color warn() { return dark ? hex("#FCD34D") : hex("#78350F"); }
    public static Color warnBg() { return dark ? new Color(245, 158, 11, 31) : hex("#FCF6EA"); }
    public static Color warnBorder() { return dark ? new Color(252, 211, 77, 72) : hex("#EDD4A6"); }
    public static Color warnBar() { return hex("#B45309"); }

    public static Color bad() { return dark ? hex("#FCA5A5") : hex("#7F1D1D"); }
    public static Color badBg() { return dark ? new Color(239, 68, 68, 31) : hex("#FDF1F1"); }
    public static Color badBorder() { return dark ? new Color(252, 165, 165, 72) : hex("#F2C7C7"); }
    public static Color badBar() { return hex("#B91C1C"); }

    public static Color shadowColor() { return dark ? new Color(0, 0, 0, 115) : new Color(20, 22, 25, 15); }
    public static Color backdropColor() { return new Color(10, 12, 16, 130); }

    // ===== Fonts =====
    public static Font font(float size) {
        return new Font(FONT_FAMILY, Font.PLAIN, Math.round(size));
    }

    public static Font fontSemi(float size) {
        return new Font(FONT_FAMILY, Font.BOLD, Math.round(size));
    }

    public static Font fontBold(float size) {
        return new Font(FONT_FAMILY, Font.BOLD, Math.round(size));
    }

    // ===== Formatting Helpers =====
    public static String money(BigDecimal amount) {
        return money(amount == null ? 0.0 : amount.doubleValue());
    }

    public static String money(double amount) {
        NumberFormat nf = NumberFormat.getNumberInstance(new Locale("en", "IN"));
        nf.setMaximumFractionDigits(2);
        return "₹" + nf.format(amount);
    }

    public static String initials(String name) {
        if (name == null || name.isBlank()) return "U";
        String[] parts = name.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < Math.min(2, parts.length); i++) {
            if (!parts[i].isEmpty()) {
                sb.append(Character.toUpperCase(parts[i].charAt(0)));
            }
        }
        return sb.isEmpty() ? "U" : sb.toString();
    }

    public static String statusLabel(String status) {
        return status == null ? "" : STATUS_LABEL.getOrDefault(status, status);
    }

    public static String stepShort(String status) {
        return status == null ? "" : STEP_SHORT.getOrDefault(status, status);
    }

    public static VectorIcon.Kind categoryIcon(String category) {
        if (category == null) return VectorIcon.Kind.BOX;
        return switch (category) {
            case "Laptop" -> VectorIcon.Kind.LAPTOP;
            case "Mobile" -> VectorIcon.Kind.PHONE;
            case "AC" -> VectorIcon.Kind.WIND;
            case "TV" -> VectorIcon.Kind.TV;
            case "Appliance" -> VectorIcon.Kind.CPU;
            default -> VectorIcon.Kind.BOX;
        };
    }

    public static String todayIso() {
        return LocalDate.now().toString();
    }

    public static String addDaysIso(String iso, int days) {
        try {
            return LocalDate.parse(iso).plusDays(days).toString();
        } catch (Exception e) {
            return LocalDate.now().plusDays(days).toString();
        }
    }

    public static Color hex(String hex) {
        return Color.decode(hex);
    }
}
