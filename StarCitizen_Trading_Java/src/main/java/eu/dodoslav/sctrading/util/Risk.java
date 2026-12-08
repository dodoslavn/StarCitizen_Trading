package eu.dodoslav.sctrading.util;

import eu.dodoslav.sctrading.model.InitEntry;

import java.util.Map;

public final class Risk {

    private static final Map<String, Double> SYSTEM_SURVIVAL = Map.of(
        "Stanton", 0.98,
        "Pyro", 0.60,
        "Nyx", 0.65
    );
    private static final double DEFAULT_SURVIVAL = 0.90;

    private Risk() {}

    public static double routeSurvival(InitEntry buyEntry, InitEntry sellEntry) {
        double buySurvival = buyEntry != null
            ? SYSTEM_SURVIVAL.getOrDefault(buyEntry.systemName, DEFAULT_SURVIVAL) : DEFAULT_SURVIVAL;
        double sellSurvival = sellEntry != null
            ? SYSTEM_SURVIVAL.getOrDefault(sellEntry.systemName, DEFAULT_SURVIVAL) : DEFAULT_SURVIVAL;
        return Math.min(buySurvival, sellSurvival);
    }
}
