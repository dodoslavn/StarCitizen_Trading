package eu.dodoslav.sctrading.core.model;

/**
 * Current stock against the capacity we believe a terminal has.
 *
 * `confirmed` distinguishes a capacity actually observed in price history
 * from one inferred from UEX's 0-7 status tier; the UI marks the latter with
 * a tilde. A capacity of 0 means "no idea" and must not be rendered as a real
 * limit.
 */
public record StockLevel(long current, long capacity, boolean confirmed) {

    /** UEX reports fullness as an 8-tier scale; tier N is N/7 of capacity. */
    private static final int MAX_TIER = 7;

    public static StockLevel unknown(long current) {
        return new StockLevel(current, 0, false);
    }

    public static StockLevel confirmed(long current, long capacity) {
        // A terminal holding more than was ever recorded is itself a new high.
        return new StockLevel(current, Math.max(capacity, current), capacity >= current);
    }

    /** Infer capacity from the status tier; 0 when there is no signal at all. */
    public static StockLevel estimated(long current, int statusTier) {
        if (current == 0 || statusTier == 0) return unknown(current);
        double fraction = Math.min(statusTier, MAX_TIER) / (double) MAX_TIER;
        return new StockLevel(current, Math.max(Math.round(current / fraction), current), false);
    }

    public boolean known() { return capacity > 0; }

    /** 0..1, or -1 when capacity is unknown. */
    public double fillRatio() {
        return known() ? (double) current / capacity : -1;
    }

    public int fillPercent() {
        return known() ? (int) Math.round(fillRatio() * 100) : -1;
    }
}
