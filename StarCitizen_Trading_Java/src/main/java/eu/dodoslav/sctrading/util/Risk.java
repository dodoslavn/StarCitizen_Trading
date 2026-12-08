package eu.dodoslav.sctrading.util;

import eu.dodoslav.sctrading.model.InitEntry;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Hand-curated per-system survival multipliers. These are folklore, not
 * measured data — adjust on community feedback. Crusader is a planet within
 * Stanton, not its own system, so it inherits Stanton's multiplier.
 */
public final class Risk {

    public static final double DEFAULT_SURVIVAL = 0.90;
    public static final Map<String, Double> SYSTEM_SURVIVAL;

    static {
        // A LinkedHashMap rather than Map.of: the immutable map throws NPE on a
        // null-key lookup, and an unknown terminal legitimately has no system.
        Map<String, Double> m = new LinkedHashMap<>();
        m.put("Stanton", 0.98);
        m.put("Pyro", 0.60);
        m.put("Nyx", 0.65);
        SYSTEM_SURVIVAL = Collections.unmodifiableMap(m);
    }

    private Risk() {}

    /** Probability of completing the route, taken from the riskier of the two ends. */
    public static double routeSurvival(InitEntry buyEntry, InitEntry sellEntry) {
        return Math.min(survivalOf(buyEntry), survivalOf(sellEntry));
    }

    private static double survivalOf(InitEntry entry) {
        if (entry == null || entry.systemName == null) return DEFAULT_SURVIVAL;
        return SYSTEM_SURVIVAL.getOrDefault(entry.systemName, DEFAULT_SURVIVAL);
    }
}
