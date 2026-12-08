package eu.dodoslav.sctrading.util;

import org.springframework.stereotype.Component;

/**
 * Formatting helpers reachable from Thymeleaf as {@code ${@fmt.xxx(...)}}.
 * Thin delegation to {@link Formatters} — keeps templates free of
 * fully-qualified T(...) expressions.
 */
@Component("fmt")
public class TemplateFormatters {

    public String number(double v) {
        return Formatters.readableNumber(v);
    }

    public String number(long v) {
        return Formatters.readableNumber(v);
    }

    public String duration(double minutes) {
        return Formatters.formatDuration(minutes);
    }

    public String dateTime(long unixSec) {
        return Formatters.formatDateTime(unixSec);
    }

    public String containerSizes(String csv) {
        return Formatters.formatContainerSizes(csv);
    }

    /** Percentage with two decimals, e.g. "54.32". */
    public String percent(double v) {
        return String.format(java.util.Locale.US, "%.2f", v);
    }

    /** One decimal, used for ROI. */
    public String decimal1(double v) {
        return String.format(java.util.Locale.US, "%.1f", v);
    }

    public long round(double v) {
        return Math.round(v);
    }
}
