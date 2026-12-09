package eu.dodoslav.sctrading.core.market;

import eu.dodoslav.sctrading.core.model.PriceQuote;
import eu.dodoslav.sctrading.core.model.Ship;
import eu.dodoslav.sctrading.core.model.StockLevel;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * An immutable view of the market at one instant: every quote, the ships, and
 * the capacities observed from price history.
 *
 * Being immutable is what makes the concurrency story trivial — the refresh
 * thread builds a whole new snapshot and swaps it in one reference write, so
 * a request always reads one internally consistent set of numbers and never
 * needs a lock.
 */
public final class MarketSnapshot {

    public static final MarketSnapshot EMPTY = new MarketSnapshot(
            List.of(), List.of(), Map.of(), Map.of(), null, Instant.EPOCH);

    private final List<PriceQuote> quotes;
    private final List<Ship> ships;
    private final Map<String, Long> confirmedSellCapacity;
    private final Map<String, Long> confirmedBuyCapacity;
    private final Map<String, Double> terminalDistances;
    private final String gameVersion;
    private final Instant takenAt;

    private final List<String> commodities;
    private final List<String> systems;

    public MarketSnapshot(List<PriceQuote> quotes,
                          List<Ship> ships,
                          Map<String, Long> confirmedSellCapacity,
                          Map<String, Long> confirmedBuyCapacity,
                          String gameVersion,
                          Instant takenAt) {
        this(quotes, ships, confirmedSellCapacity, confirmedBuyCapacity, Map.of(), gameVersion, takenAt);
    }

    public MarketSnapshot(List<PriceQuote> quotes,
                          List<Ship> ships,
                          Map<String, Long> confirmedSellCapacity,
                          Map<String, Long> confirmedBuyCapacity,
                          Map<String, Double> terminalDistances,
                          String gameVersion,
                          Instant takenAt) {
        this.quotes = List.copyOf(quotes);
        this.ships = List.copyOf(ships);
        this.confirmedSellCapacity = Map.copyOf(confirmedSellCapacity);
        this.confirmedBuyCapacity = Map.copyOf(confirmedBuyCapacity);
        this.terminalDistances = Map.copyOf(terminalDistances);
        this.gameVersion = gameVersion;
        this.takenAt = takenAt;

        this.commodities = this.quotes.stream().map(PriceQuote::commodity).distinct().toList();
        this.systems = this.quotes.stream()
                .map(q -> q.terminal().location().system())
                .filter(s -> s != null && !s.isEmpty())
                .distinct().sorted().toList();
    }

    public List<PriceQuote> quotes() { return quotes; }
    public List<Ship> ships() { return ships; }
    public String gameVersion() { return gameVersion; }
    public Instant takenAt() { return takenAt; }

    /** Commodity names in the order UEX returned them. */
    public List<String> commodities() { return commodities; }

    /** Star system names, sorted. */
    public List<String> systems() { return systems; }

    public boolean isEmpty() { return quotes.isEmpty(); }

    /** Distance in Gm, or -1 when the pair was never scanned. */
    public double distanceGm(int fromTerminalId, int toTerminalId) {
        Double d = terminalDistances.get(fromTerminalId + "_" + toTerminalId);
        if (d == null) d = terminalDistances.get(toTerminalId + "_" + fromTerminalId);
        return d != null ? d : -1;
    }

    public int distanceCount() { return terminalDistances.size(); }

    /** Pairs with a capacity on either side — the two maps overlap partially. */
    public int confirmedCapacityCount() {
        java.util.Set<String> pairs = new java.util.HashSet<>(confirmedSellCapacity.keySet());
        pairs.addAll(confirmedBuyCapacity.keySet());
        return pairs.size();
    }

    /** How much of the market has a capacity observed rather than inferred. */
    public int capacityCoveragePercent() {
        long pairs = quotes.stream().map(PriceQuote::pairKey).distinct().count();
        if (pairs == 0) return 0;
        return (int) Math.round(confirmedCapacityCount() / (double) pairs * 100);
    }

    /** Stock the player can acquire here, with the best capacity we know of. */
    public StockLevel sellSideStock(PriceQuote quote) {
        Long known = confirmedSellCapacity.get(quote.pairKey());
        return known != null
                ? StockLevel.confirmed(quote.sellStock(), known)
                : StockLevel.estimated(quote.sellStock(), quote.sellStatus());
    }

    /** Room the terminal has to take cargo off the player. */
    public StockLevel buySideStock(PriceQuote quote) {
        Long known = confirmedBuyCapacity.get(quote.pairKey());
        return known != null
                ? StockLevel.confirmed(quote.buyStock(), known)
                : StockLevel.estimated(quote.buyStock(), quote.buyStatus());
    }

    /** Quotes grouped by commodity, preserving commodity order. */
    public Map<String, List<PriceQuote>> byCommodity() {
        Map<String, List<PriceQuote>> grouped = new LinkedHashMap<>();
        for (PriceQuote q : quotes) {
            grouped.computeIfAbsent(q.commodity(), k -> new ArrayList<>()).add(q);
        }
        grouped.replaceAll((k, v) -> Collections.unmodifiableList(v));
        return Collections.unmodifiableMap(grouped);
    }

    public Ship shipBySlug(String slug) {
        if (slug == null || slug.isBlank()) return null;
        return ships.stream().filter(s -> slug.equals(s.slug())).findFirst().orElse(null);
    }

    /** Smallest ship, used as a conservative default: it fits everywhere. */
    public Ship smallestShip() {
        return ships.isEmpty() ? null : ships.get(0);
    }
}
