package eu.dodoslav.sctrading.core.text;

import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/** Number shapes used across both applications. */
public final class Numbers {

    private Numbers() {}

    /** Thousands separated by spaces, up to 3 decimals: "12 345.5". */
    public static String readable(double value) {
        DecimalFormat format = new DecimalFormat("#,##0.###",
                DecimalFormatSymbols.getInstance(Locale.US));
        format.setRoundingMode(RoundingMode.HALF_UP);
        return format.format(value).replace(',', ' ');
    }

    public static String readable(long value) {
        return new DecimalFormat("#,##0", DecimalFormatSymbols.getInstance(Locale.US))
                .format(value).replace(',', ' ');
    }

    public static String decimals(double value, int places) {
        return String.format(Locale.US, "%." + places + "f", value);
    }

    /** "~18 min" below an hour, "~1h 15m" above, "~2h" on the hour. */
    public static String duration(double minutes) {
        long total = Math.round(minutes);
        if (total < 60) return "~" + total + " min";
        long hours = total / 60;
        long rest = total % 60;
        return rest == 0 ? "~" + hours + "h" : "~" + hours + "h " + rest + "m";
    }
}
