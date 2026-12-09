package eu.dodoslav.sctrading.core.analysis;

import eu.dodoslav.sctrading.core.market.MarketSnapshot;
import eu.dodoslav.sctrading.core.model.PriceQuote;
import eu.dodoslav.sctrading.core.model.StockLevel;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * How much of a commodity the market can actually absorb, and what that is
 * worth — aggregated across every terminal.
 *
 * "Tradeable" is the smaller of supply and demand, because a run is capped by
 * whichever side runs out first; multiplying it by the best margin gives the
 * realistic size of the opportunity rather than a headline number.
 */
public record MarketDepth(
        String commodity,
        long supplyNow, long supplyMax, int supplyTerminals,
        long demandNow, long demandMax, int demandTerminals,
        double bestBuyPrice, double bestSellPrice) {

    public double margin() {
        return bestSellPrice - bestBuyPrice;
    }

    public double marginPercent() {
        return bestBuyPrice > 0 ? margin() / bestBuyPrice * 100 : 0;
    }

    public long tradeableNow() {
        return Math.min(supplyNow, demandNow);
    }

    public long tradeableMax() {
        return Math.min(supplyMax, demandMax);
    }

    public double potentialNow() {
        return margin() > 0 ? tradeableNow() * margin() : 0;
    }

    public double potentialMax() {
        return margin() > 0 ? tradeableMax() * margin() : 0;
    }

    public int supplyFillPercent() {
        return supplyMax > 0 ? (int) Math.round((double) supplyNow / supplyMax * 100) : -1;
    }

    public int demandFillPercent() {
        return demandMax > 0 ? (int) Math.round((double) demandNow / demandMax * 100) : -1;
    }

    public boolean worthTrading() {
        return margin() > 0 && potentialNow() > 0;
    }

    /**
     * Depth per commodity, biggest opportunity first.
     *
     * @param system restrict to one star system, or null for all
     */
    public static List<MarketDepth> across(MarketSnapshot market, String system) {
        Map<String, Accumulator> byCommodity = new LinkedHashMap<>();

        for (PriceQuote quote : market.quotes()) {
            if (system != null && !system.isEmpty()
                    && !system.equals(quote.terminal().location().system())) {
                continue;
            }
            byCommodity.computeIfAbsent(quote.commodity(), Accumulator::new).add(market, quote);
        }

        List<MarketDepth> depths = new ArrayList<>();
        for (Accumulator a : byCommodity.values()) {
            MarketDepth depth = a.build();
            if (depth.worthTrading()) depths.add(depth);
        }
        depths.sort(Comparator.comparingDouble(MarketDepth::potentialNow).reversed());
        return List.copyOf(depths);
    }

    /** Mutable while summing; discarded once the record is built. */
    private static final class Accumulator {
        private final String commodity;
        private long supplyNow, supplyMax, demandNow, demandMax;
        private int supplyTerminals, demandTerminals;
        private double bestBuy = Double.MAX_VALUE;
        private double bestSell;

        Accumulator(String commodity) { this.commodity = commodity; }

        void add(MarketSnapshot market, PriceQuote quote) {
            // Supply: what the player can pick up here.
            if (quote.buyable() && quote.buyStock() > 0) {
                StockLevel level = market.buySideStock(quote);
                supplyNow += level.current();
                supplyMax += level.capacity();
                supplyTerminals++;
                bestBuy = Math.min(bestBuy, quote.buyPrice());
            }
            // Demand: what terminals will take off the player.
            if (quote.sellable() && quote.sellStock() > 0) {
                StockLevel level = market.sellSideStock(quote);
                demandNow += level.current();
                demandMax += level.capacity();
                demandTerminals++;
                bestSell = Math.max(bestSell, quote.sellPrice());
            }
        }

        MarketDepth build() {
            return new MarketDepth(commodity,
                    supplyNow, supplyMax, supplyTerminals,
                    demandNow, demandMax, demandTerminals,
                    bestBuy == Double.MAX_VALUE ? 0 : bestBuy, bestSell);
        }
    }
}
