package eu.dodoslav.sctrading.core.analysis;

import eu.dodoslav.sctrading.core.model.Location;

import java.util.Map;

/**
 * Chance of completing a run without losing the cargo.
 *
 * These are community folklore rather than measured numbers, and are stated
 * per star system. Crusader and the like are planets inside Stanton, so they
 * inherit it rather than getting an entry.
 */
public final class RiskModel {

    private static final Map<String, Double> SURVIVAL_BY_SYSTEM = Map.of(
            "Stanton", 0.98,
            "Pyro", 0.60,
            "Nyx", 0.65);

    private static final double UNKNOWN_SYSTEM_SURVIVAL = 0.90;

    /** Below this a route counts as unsafe for the "safe only" filter. */
    public static final double SAFE_THRESHOLD = 0.90;

    private RiskModel() {}

    /** Governed by the riskier end of the route. */
    public static double survival(Location from, Location to) {
        return Math.min(survival(from), survival(to));
    }

    public static double survival(Location location) {
        if (location == null || location.system() == null) return UNKNOWN_SYSTEM_SURVIVAL;
        // getOrDefault, not Map.of lookup on a null key — an unplaced terminal
        // legitimately has no system and Map.of would throw.
        return SURVIVAL_BY_SYSTEM.getOrDefault(location.system(), UNKNOWN_SYSTEM_SURVIVAL);
    }

    public static Band band(double survival) {
        if (survival >= 0.95) return Band.SAFE;
        if (survival >= 0.80) return Band.MODERATE;
        return Band.RISKY;
    }

    public enum Band {
        SAFE("Safe", "#8fd68f"),
        MODERATE("Moderate", "#ffb366"),
        RISKY("Risky", "#ff8080");

        private final String label;
        private final String colour;

        Band(String label, String colour) { this.label = label; this.colour = colour; }

        public String label() { return label; }
        public String colour() { return colour; }
    }
}
