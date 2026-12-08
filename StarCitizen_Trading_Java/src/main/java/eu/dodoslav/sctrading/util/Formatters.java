package eu.dodoslav.sctrading.util;

import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public final class Formatters {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter
        .ofPattern("d. M. yyyy HH:mm", Locale.of("sk", "SK"))
        .withZone(ZoneId.of("UTC"));

    private static final int STOCK_STATUS_MAX_TIER = 7;
    private static final double STOCK_USAGE_LOW = 0.30;
    private static final double STOCK_USAGE_HIGH = 0.70;

    private Formatters() {}

    public static String escapeHtml(Object value) {
        if (value == null) return "";
        return value.toString()
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    /**
     * Decode the small fixed set of entities UEX occasionally bakes into a raw
     * field value (e.g. company_name arriving as "Grey&apos;s Market"). Without
     * this, escaping would double-encode the "&". Not a general HTML decoder.
     */
    public static String decodeHtmlEntities(Object value) {
        if (value == null) return "";
        return value.toString()
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&apos;", "'")
                .replace("&#39;", "'");
    }

    /** Thousand-separated with spaces ("12 345"), keeping up to 3 fraction digits. */
    public static String readableNumber(double num) {
        DecimalFormat fmt = new DecimalFormat("#,##0.###", DecimalFormatSymbols.getInstance(Locale.US));
        fmt.setRoundingMode(RoundingMode.HALF_UP);
        return fmt.format(num).replace(",", " ");
    }

    public static String readableNumber(long num) {
        DecimalFormat fmt = new DecimalFormat("#,##0", DecimalFormatSymbols.getInstance(Locale.US));
        return fmt.format(num).replace(",", " ");
    }

    /** "~18 min" under an hour, "~1h 15m" above, "~2h" on an exact hour. */
    public static String formatDuration(double minutes) {
        long total = Math.round(minutes);
        if (total < 60) return "~" + total + " min";
        long hours = total / 60;
        long mins = total % 60;
        return mins == 0 ? "~" + hours + "h" : "~" + hours + "h " + mins + "m";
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

    /**
     * Confidence multiplier for how much to trust a route built from data this
     * old. Deliberately more aggressive than getStalenessLevel: a missing
     * timestamp gets the *lowest* confidence here (no reason to trust data we
     * can't date), whereas getStalenessLevel treats it as fresh.
     */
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

    /**
     * Estimate a terminal's max SCU from current stock and status tier (0-7).
     * Returns 0 when there is no signal; callers must treat 0 as "don't render
     * a max", not "capacity is zero".
     */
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
