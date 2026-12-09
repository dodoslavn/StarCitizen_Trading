package eu.dodoslav.sctrading.core.analysis;

/**
 * How much to trust a quote given its age.
 *
 * Note this is deliberately harsher than the display staleness tiers: an
 * undated quote scores lowest here, because a route built on data we cannot
 * even date should not outrank a route built on data we can. The display
 * layer treats the same quote as fresh, since greying out a whole row for a
 * missing timestamp would be noise.
 */
public enum DataConfidence {

    FRESH("Fresh", 1.00, "#8fd68f"),
    RECENT("Recent", 0.70, "#c2e08a"),
    AGING("Aging", 0.30, "#ffb366"),
    STALE("Stale", 0.05, "#ff8080");

    private final String label;
    private final double multiplier;
    private final String colour;

    DataConfidence(String label, double multiplier, String colour) {
        this.label = label;
        this.multiplier = multiplier;
        this.colour = colour;
    }

    public String label() { return label; }
    public double multiplier() { return multiplier; }
    public String colour() { return colour; }

    public static DataConfidence of(long updatedAtEpochSeconds) {
        if (updatedAtEpochSeconds <= 0) return STALE;
        double ageDays = (System.currentTimeMillis() - updatedAtEpochSeconds * 1000.0) / 86_400_000.0;
        if (ageDays < 1) return FRESH;
        if (ageDays < 7) return RECENT;
        if (ageDays < 30) return AGING;
        return STALE;
    }

    /** The weaker of two quotes governs a route built from both. */
    public static DataConfidence weaker(DataConfidence a, DataConfidence b) {
        return a.multiplier <= b.multiplier ? a : b;
    }
}
