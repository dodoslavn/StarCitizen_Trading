package eu.dodoslav.sctrading.core.analysis;

import eu.dodoslav.sctrading.core.market.MarketSnapshot;
import eu.dodoslav.sctrading.core.model.PriceQuote;
import eu.dodoslav.sctrading.core.model.Ship;
import eu.dodoslav.sctrading.core.model.StockLevel;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Finds profitable routes in a snapshot.
 *
 * Candidates are indexed by commodity rather than compared pairwise across
 * every quote: with ~2600 quotes the naive form is millions of comparisons
 * per request, the indexed form a few thousand.
 */
public final class RouteFinder {

    private final MarketSnapshot market;

    public RouteFinder(MarketSnapshot market) {
        this.market = market;
    }

    /** What a caller may constrain. Null or absent means "no constraint". */
    public record Criteria(
            Ship ship,
            long walletAuec,
            String system,
            boolean safeOnly,
            boolean sameSystemOnly,
            int limit,
            Sort sort) {

        public static Criteria defaults() {
            return new Criteria(null, 0, null, false, false, 30, Sort.PROFIT_PER_HOUR);
        }

        public Criteria withShip(Ship ship) {
            return new Criteria(ship, walletAuec, system, safeOnly, sameSystemOnly, limit, sort);
        }
    }

    public enum Sort {
        PROFIT_PER_HOUR(Comparator.comparingDouble(TradeRoute::profitPerHour)),
        EXPECTED_PROFIT(Comparator.comparingDouble(TradeRoute::expectedProfit)),
        ROI(Comparator.comparingDouble(TradeRoute::roiPercent));

        private final Comparator<TradeRoute> ascending;

        Sort(Comparator<TradeRoute> ascending) { this.ascending = ascending; }

        Comparator<TradeRoute> best() { return ascending.reversed(); }

        public static Sort fromKey(String key) {
            if (key == null) return PROFIT_PER_HOUR;
            return switch (key) {
                case "profit" -> EXPECTED_PROFIT;
                case "roi" -> ROI;
                default -> PROFIT_PER_HOUR;
            };
        }
    }

    public List<TradeRoute> find(Criteria criteria) {
        Map<String, List<PriceQuote>> buyable = indexBuyableByCommodity(criteria);
        List<TradeRoute> routes = new ArrayList<>();

        for (PriceQuote sellTo : market.quotes()) {
            // The player disposes of cargo here, so this terminal's "sell"
            // price is the revenue side.
            if (!sellTo.sellable() || sellTo.sellStock() <= 0) continue;
            if (excludedBySystem(criteria, sellTo)) continue;
            if (!usableByShip(criteria, sellTo)) continue;

            List<PriceQuote> sources = buyable.get(sellTo.commodity());
            if (sources == null) continue;

            for (PriceQuote buyFrom : sources) {
                TradeRoute route = evaluate(criteria, buyFrom, sellTo);
                if (route != null) routes.add(route);
            }
        }

        routes.sort(criteria.sort().best());
        return routes.size() > criteria.limit()
                ? List.copyOf(routes.subList(0, criteria.limit()))
                : List.copyOf(routes);
    }

    private TradeRoute evaluate(Criteria criteria, PriceQuote buyFrom, PriceQuote sellTo) {
        double margin = sellTo.sellPrice() - buyFrom.buyPrice();
        if (margin <= 0) return null;

        if (excludedBySystem(criteria, buyFrom)) return null;
        if (criteria.sameSystemOnly() && !sameSystem(buyFrom, sellTo)) return null;

        double survival = RiskModel.survival(
                buyFrom.terminal().location(), sellTo.terminal().location());
        if (criteria.safeOnly() && survival < RiskModel.SAFE_THRESHOLD) return null;

        if (!usableByShip(criteria, buyFrom)) return null;

        long quantity = tradeableQuantity(criteria, buyFrom, sellTo);
        if (quantity <= 0) return null;

        DataConfidence confidence = DataConfidence.weaker(
                DataConfidence.of(buyFrom.updatedAt()),
                DataConfidence.of(sellTo.updatedAt()));

        return new TradeRoute(
                sellTo.commodity(),
                buyFrom.terminal(), sellTo.terminal(),
                buyFrom.buyPrice(), sellTo.sellPrice(),
                quantity,
                quantity * buyFrom.buyPrice(),
                quantity * margin,
                confidence,
                survival,
                TripEstimator.minutes(market, buyFrom.terminal(), sellTo.terminal(), quantity));
    }

    /**
     * The smallest of: stock on offer, room at the destination, the hold, and
     * what the wallet can front.
     */
    private long tradeableQuantity(Criteria criteria, PriceQuote buyFrom, PriceQuote sellTo) {
        long quantity = sellTo.sellStock();

        StockLevel destination = market.buySideStock(buyFrom);
        if (destination.known()) quantity = Math.min(quantity, destination.capacity());

        if (criteria.ship() != null) {
            quantity = Math.min(quantity, criteria.ship().capacityScu());
        }
        if (criteria.walletAuec() > 0 && buyFrom.buyPrice() > 0) {
            quantity = Math.min(quantity, (long) (criteria.walletAuec() / buyFrom.buyPrice()));
        }
        return quantity;
    }

    private Map<String, List<PriceQuote>> indexBuyableByCommodity(Criteria criteria) {
        Map<String, List<PriceQuote>> index = new HashMap<>();
        for (PriceQuote q : market.quotes()) {
            if (!q.buyable() || q.buyStock() <= 0) continue;
            index.computeIfAbsent(q.commodity(), k -> new ArrayList<>()).add(q);
        }
        return index;
    }

    private static boolean excludedBySystem(Criteria criteria, PriceQuote quote) {
        return criteria.system() != null
                && !criteria.system().isEmpty()
                && !criteria.system().equals(quote.terminal().location().system());
    }

    private static boolean usableByShip(Criteria criteria, PriceQuote quote) {
        Ship ship = criteria.ship();
        return ship == null
                || (ship.canUse(quote.terminal()) && ship.boxesFit(quote.containerSizes()));
    }

    private static boolean sameSystem(PriceQuote a, PriceQuote b) {
        return java.util.Objects.equals(
                a.terminal().location().system(), b.terminal().location().system());
    }
}
