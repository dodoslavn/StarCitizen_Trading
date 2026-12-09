package eu.dodoslav.sctrading.core.text;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * How old a quote looks to a reader.
 *
 * Distinct from analysis confidence on purpose: an undated quote is shown as
 * current (greying a row for a missing timestamp is just noise) while the
 * route maths treats the same quote as least trustworthy.
 */
public enum Freshness {

    CURRENT(""),
    STALE("stale"),
    VERY_STALE("very-stale");

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter
            .ofPattern("d. M. yyyy HH:mm", Locale.of("sk", "SK"))
            .withZone(ZoneId.of("UTC"));

    private static final DateTimeFormatter DATE_ONLY = DateTimeFormatter
            .ofPattern("d. M. yyyy", Locale.of("sk", "SK"))
            .withZone(ZoneId.of("UTC"));

    private final String cssClass;

    Freshness(String cssClass) { this.cssClass = cssClass; }

    public String cssClass() { return cssClass; }

    public static Freshness of(long epochSeconds, int staleMinutes, int veryStaleMinutes) {
        if (epochSeconds <= 0) return CURRENT;
        long ageMinutes = (System.currentTimeMillis() - epochSeconds * 1000L) / 60_000L;
        if (ageMinutes > veryStaleMinutes) return VERY_STALE;
        if (ageMinutes > staleMinutes) return STALE;
        return CURRENT;
    }

    public static String formatDateTime(long epochSeconds) {
        return epochSeconds <= 0 ? "Unknown"
                : DATE_TIME.format(Instant.ofEpochSecond(epochSeconds)) + " UTC";
    }

    public static String formatDate(long epochSeconds) {
        return epochSeconds <= 0 ? "Unknown"
                : DATE_ONLY.format(Instant.ofEpochSecond(epochSeconds));
    }

    /** Whole days since the quote, used for the reporting-priority colours. */
    public static double ageInDays(long epochSeconds) {
        if (epochSeconds <= 0) return Double.MAX_VALUE;
        return (System.currentTimeMillis() - epochSeconds * 1000.0) / 86_400_000.0;
    }
}
