package eu.dodoslav.sctrading.webcommon;

import eu.dodoslav.sctrading.core.text.Numbers;

/**
 * Formatting exposed to JSP as EL functions, declared in
 * META-INF/sctrading.tld.
 *
 * This is what keeps the views free of scriptlets: a page writes
 * ${sc:num(route.profit)} rather than embedding Java, and the formatting
 * rules stay in one tested place.
 */
public final class ViewFunctions {

    private ViewFunctions() {}

    /** Thousands separated by spaces. */
    public static String num(double value) {
        return Numbers.readable(value);
    }

    /** Whole number, no decimals — for SCU and aUEC totals. */
    public static String round(double value) {
        return Numbers.readable(Math.round(value));
    }

    public static String decimals(double value, int places) {
        return Numbers.decimals(value, places);
    }

    /** "~18 min" or "~1h 15m". */
    public static String duration(double minutes) {
        return Numbers.duration(minutes);
    }

    /** Percentage as a whole number, or "—" when it is not known. */
    public static String percent(int value) {
        return value < 0 ? "—" : value + "%";
    }
}
