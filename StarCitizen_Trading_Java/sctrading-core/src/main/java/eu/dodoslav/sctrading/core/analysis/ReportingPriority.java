package eu.dodoslav.sctrading.core.analysis;

import eu.dodoslav.sctrading.core.market.MarketSnapshot;
import eu.dodoslav.sctrading.core.model.PriceQuote;
import eu.dodoslav.sctrading.core.model.Terminal;
import eu.dodoslav.sctrading.core.text.Freshness;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Which terminals most need somebody to visit and report prices.
 *
 * A terminal is judged by its *most recent* update across all commodities:
 * if even the newest figure there is old, nobody has been in a while. The
 * urgency scale is the inverse of the trading view's — data from the last
 * day is the stuff you can safely skip.
 */
public record ReportingPriority(Terminal terminal, long lastUpdated, Urgency urgency) {

    /**
     * Platinum Bay runs single-item kiosks alongside the real terminal at the
     * same station. They are almost never updated and would swamp the list
     * with stops not worth a detour, so they are hidden unless asked for.
     */
    private static final String KIOSK_PREFIX = "Platinum ";

    public enum Urgency {
        /** Updated today: skip it. */
        FRESH("fresh"),
        /** A few days old: worth reporting if passing. */
        NORMAL("normal"),
        /** Over a week: getting unreliable. */
        AGING("aging"),
        /** Over a month: effectively unknown. */
        URGENT("urgent");

        private final String cssClass;

        Urgency(String cssClass) { this.cssClass = cssClass; }

        public String cssClass() { return cssClass; }

        static Urgency of(long updatedAt) {
            double days = Freshness.ageInDays(updatedAt);
            if (days < 1) return FRESH;
            if (days > 30) return URGENT;
            if (days > 7) return AGING;
            return NORMAL;
        }
    }

    public String lastUpdatedLabel() {
        return Freshness.formatDate(lastUpdated);
    }

    /** Terminals grouped by the body they orbit, each group oldest first. */
    public static Map<String, List<ReportingPriority>> byPlanet(
            MarketSnapshot market, String system, boolean includeKiosks) {

        Map<Integer, ReportingPriority> newestPerTerminal = new LinkedHashMap<>();

        for (PriceQuote quote : market.quotes()) {
            if (quote.updatedAt() <= 0) continue;
            if (!includeKiosks && quote.terminal().name().startsWith(KIOSK_PREFIX)) continue;
            if (system != null && !system.isEmpty()
                    && !system.equals(quote.terminal().location().system())) {
                continue;
            }

            newestPerTerminal.merge(quote.terminal().id(),
                    new ReportingPriority(quote.terminal(), quote.updatedAt(),
                            Urgency.of(quote.updatedAt())),
                    (a, b) -> a.lastUpdated() >= b.lastUpdated() ? a : b);
        }

        Map<String, List<ReportingPriority>> byPlanet = new LinkedHashMap<>();
        for (ReportingPriority entry : newestPerTerminal.values()) {
            String planet = entry.terminal().location().planet();
            byPlanet.computeIfAbsent(planet == null ? "Elsewhere" : planet,
                    k -> new ArrayList<>()).add(entry);
        }

        // Alphabetical for a stable column order, with the catch-all last.
        List<String> order = new ArrayList<>(byPlanet.keySet());
        order.sort((a, b) -> {
            if (a.equals("Elsewhere")) return 1;
            if (b.equals("Elsewhere")) return -1;
            return a.compareTo(b);
        });

        Map<String, List<ReportingPriority>> sorted = new LinkedHashMap<>();
        for (String planet : order) {
            List<ReportingPriority> group = byPlanet.get(planet);
            group.sort(Comparator.comparingLong(ReportingPriority::lastUpdated));
            sorted.put(planet, List.copyOf(group));
        }
        return sorted;
    }
}
