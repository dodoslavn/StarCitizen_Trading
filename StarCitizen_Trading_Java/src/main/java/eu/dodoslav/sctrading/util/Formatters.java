package eu.dodoslav.sctrading.util;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public final class Formatters {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter
        .ofPattern("d. M. yyyy HH:mm", new Locale("sk", "SK"))
        .withZone(ZoneId.of("UTC"));

    private static final int STOCK_STATUS_MAX_TIER = 7;
    private static final double STOCK_USAGE_LOW = 0.30;
    private static final double STOCK_USAGE_HIGH = 0.70;

    private Formatters() {}

    public static String escapeHtml(Object value) {
        if (value == null) return "";
        String s = value.toString();
        // Decode any entities UEX baked into raw field values before re-encoding
        s = decodeHtmlEntities(s);
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    private static String decodeHtmlEntities(String s) {
        return s.replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&apos;", "'")
                .replace("&#39;", "'");
    }

    public static String readableNumber(long num) {
        // Thousand-separated with spaces: 12 345
        String formatted = String.format(Locale.US, "%,d", num);
        return formatted.replace(",", " "); // non-breaking space for HTML or regular space
    }

    public static String readableNumber(double num) {
        return readableNumber(Math.round(num));
    }

    public enum Staleness { FRESH, STALE, VERY_STALE }

    public static Staleness getStalenessLevel(long unixSec, int staleMinutes, int veryStaleMinutes) {
        if (unixSec == 0) return Staleness.FRESH;
        long ageMinutes = (System.currentTimeMillis() - unixSec * 1000L) / 60000L;
        if (ageMinutes > veryStaleMinutes) return Staleness.VERY_STALE;
        if (ageMinutes > staleMinutes) return Staleness.STALE;
        return Staleness.FRESH;
    }

    public static String stalenessClass(Staleness s) {
        return switch (s) {
            case STALE -> "stale";
            case VERY_STALE -> "very-stale";
            default -> "";
        };
    }

    public static double dataAgeConfidence(long unixSec) {
        if (unixSec == 0) return 0.05;
        double ageDays = (System.currentTimeMillis() - unixSec * 1000L) / 86_400_000.0;
        if (ageDays < 1) return 1.0;
        if (ageDays < 7) return 0.7;
        if (ageDays < 30) return 0.3;
        return 0.05;
    }

    public static String formatDateTime(long unixSec) {
        if (unixSec == 0) return "Unknown";
        return DATE_FMT.format(Instant.ofEpochSecond(unixSec)) + " UTC";
    }

    public static long estimateMaxInventory(long currentStock, int status) {
        if (currentStock == 0 || status == 0) return 0;
        double fraction = Math.min(status, STOCK_STATUS_MAX_TIER) / (double) STOCK_STATUS_MAX_TIER;
        return Math.round(currentStock / fraction);
    }

    public static String stockUsageClass(long stock, long max, String side, Staleness staleness) {
        if (staleness != Staleness.FRESH) return "";
        if (max <= 0) return "";
        double fraction = (double) stock / max;
        if ("buy".equals(side)) {
            if (fraction <= STOCK_USAGE_LOW) return "stock-orange";
            if (fraction >= STOCK_USAGE_HIGH) return "stock-green";
        } else if ("sell".equals(side)) {
            if (fraction <= STOCK_USAGE_LOW) return "stock-green";
            if (fraction >= STOCK_USAGE_HIGH) return "stock-red";
        }
        return "";
    }

    public static String formatContainerSizes(String containerSizes) {
        if (containerSizes == null || containerSizes.isBlank()) return "Unknown";
        return containerSizes.replace(",", ", ") + " SCU";
    }
}
