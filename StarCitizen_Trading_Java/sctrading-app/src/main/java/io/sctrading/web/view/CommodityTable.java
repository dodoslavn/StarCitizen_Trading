package io.sctrading.web.view;

import io.sctrading.core.config.Settings;
import io.sctrading.core.market.MarketSnapshot;
import io.sctrading.core.model.PriceQuote;
import io.sctrading.core.model.StockLevel;
import io.sctrading.core.text.Freshness;
import io.sctrading.core.text.Numbers;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class CommodityTable {

    private final String commodity;
    private final List<Row> sellRows;
    private final List<Row> buyRows;
    private final Spread spread;
    private final BestTrip bestTrip;
    private final BestTrip avgTrip;
    private final DepthSummary depth;

    private CommodityTable(String commodity, List<Row> sellRows, List<Row> buyRows,
                           Spread spread, BestTrip bestTrip, BestTrip avgTrip,
                           DepthSummary depth) {
        this.commodity = commodity;
        this.sellRows = sellRows;
        this.buyRows = buyRows;
        this.spread = spread;
        this.bestTrip = bestTrip;
        this.avgTrip = avgTrip;
        this.depth = depth;
    }

    public static CommodityTable of(MarketSnapshot market, Settings settings,
                                    String commodity, List<PriceQuote> quotes) {
        List<Row> sellRows = new ArrayList<>();
        List<Row> buyRows = new ArrayList<>();

        for (PriceQuote quote : quotes) {
            if (quote.sellable()) {
                sellRows.add(Row.of(settings, quote, market.sellSideStock(quote), Side.SELL));
            }
            if (quote.buyable()) {
                buyRows.add(Row.of(settings, quote, market.buySideStock(quote), Side.BUY));
            }
        }

        sellRows.sort(Comparator.comparingDouble(Row::price).reversed());
        buyRows.sort(Comparator.comparingDouble(Row::price));

        return new CommodityTable(commodity, sellRows, buyRows,
                Spread.between(buyRows, sellRows),
                BestTrip.latest(sellRows, buyRows),
                BestTrip.average(sellRows, buyRows),
                DepthSummary.of(quotes, market));
    }

    public String getCommodity() { return commodity; }
    public String getAnchor()    { return "comm-" + commodity; }
    public List<Row> getSellRows() { return sellRows; }
    public List<Row> getBuyRows()  { return buyRows; }
    public Spread getSpread()      { return spread; }
    public boolean isTradeable()   { return spread != null; }
    public BestTrip getBestTrip()  { return bestTrip; }
    public BestTrip getAvgTrip()   { return avgTrip; }
    public DepthSummary getDepth() { return depth; }

    public enum Side { BUY, SELL }

    // ── Terminal row ────────────────────────────────────────────────────────

    public static final class Row {

        private final String terminal;
        private final String locationTrail;
        private final String boxSizes;
        private final String updated;
        private final double price;
        private final double priceAvg;
        private final long stockRaw;
        private final long stockAvgRaw;
        private final StockLevel stockLevel;
        private final String stockClass;
        private final String freshnessClass;

        private Row(String terminal, String locationTrail, String boxSizes, String updated,
                    double price, double priceAvg, long stockRaw, long stockAvgRaw,
                    StockLevel stockLevel, String stockClass, String freshnessClass) {
            this.terminal = terminal;
            this.locationTrail = locationTrail;
            this.boxSizes = boxSizes;
            this.updated = updated;
            this.price = price;
            this.priceAvg = priceAvg;
            this.stockRaw = stockRaw;
            this.stockAvgRaw = stockAvgRaw;
            this.stockLevel = stockLevel;
            this.stockClass = stockClass;
            this.freshnessClass = freshnessClass;
        }

        static Row of(Settings settings, PriceQuote quote, StockLevel stock, Side side) {
            Freshness freshness = Freshness.of(quote.updatedAt(),
                    settings.staleAfterMinutes(), settings.veryStaleAfterMinutes());

            double price, priceAvg;
            long stockRaw, stockAvgRaw;
            if (side == Side.SELL) {
                price = quote.sellPrice();
                priceAvg = quote.sellPriceAvg();
                stockRaw = quote.sellStock();
                stockAvgRaw = quote.sellStockAvg();
            } else {
                price = quote.buyPrice();
                priceAvg = quote.buyPriceAvg();
                stockRaw = quote.buyStock();
                stockAvgRaw = quote.buyStockAvg();
            }

            String boxSizes = quote.containerSizes() == null || quote.containerSizes().isBlank()
                    ? "Unknown"
                    : quote.containerSizes().replace(",", ", ") + " SCU";

            return new Row(
                    quote.terminal().label(),
                    quote.terminal().location().trail(),
                    boxSizes,
                    Freshness.formatDateTime(quote.updatedAt()),
                    price, priceAvg, stockRaw, stockAvgRaw, stock,
                    stockClass(stock, side), freshness.cssClass());
        }

        private static String stockClass(StockLevel stock, Side side) {
            if (!stock.known()) return "";
            double ratio = stock.fillRatio();
            if (side == Side.BUY) {
                if (ratio >= 0.60) return "stock-available";
                if (ratio >= 0.20) return "stock-medium";
                return "stock-depleted";
            }
            if (ratio <= 0.40) return "stock-available";
            if (ratio <= 0.80) return "stock-medium";
            return "stock-depleted";
        }

        public String getTerminal()      { return terminal; }
        public String getLocationTrail() { return locationTrail; }
        public String getBoxSizes()      { return boxSizes; }
        public String getUpdated()       { return updated; }

        public double price()        { return price; }
        public double priceAvgRaw()  { return priceAvg; }
        public long   stockRaw()     { return stockRaw; }
        public long   stockAvgRaw()  { return stockAvgRaw; }

        public String getPrice()     { return Numbers.readable(price); }
        public String getPriceAvg()  { return Numbers.readable(priceAvg); }
        public String getStock()     { return Numbers.readable(stockLevel.current()); }
        public String getStockAvg()  { return Numbers.readable(stockAvgRaw); }

        /** "/ 34 230", or "/ ~34 230" when inferred, or "" when capacity is unknown. */
        public String getCapacity() {
            if (!stockLevel.known()) return "";
            return "/ " + (stockLevel.confirmed() ? "" : "~") + Numbers.readable(stockLevel.capacity());
        }

        public String getCapacityTitle() {
            if (!stockLevel.known()) return "No capacity recorded for this terminal";
            return stockLevel.confirmed()
                    ? "Confirmed max stock observed"
                    : "Estimated max capacity (based on current stock level)";
        }

        /** data-tip value: "Boxes: ...\nUpdated: ..." */
        public String getTip() {
            return "Boxes: " + boxSizes + "\nUpdated: " + updated;
        }

        public String getRowClass() {
            return freshnessClass.isEmpty() ? stockClass : stockClass + " " + freshnessClass;
        }
    }

    // ── Best single-route trip ───────────────────────────────────────────────

    public record BestTrip(String buyLabel, String sellLabel,
                           long scu, double investment, double profit) {

        public String getBuyLabel()      { return buyLabel; }
        public String getSellLabel()     { return sellLabel; }
        public String getScuText()       { return Numbers.readable(scu); }
        public String getInvestmentText(){ return Numbers.readable(investment); }
        public String getProfitText()    { return Numbers.readable(profit); }

        static BestTrip latest(List<Row> sellRows, List<Row> buyRows) {
            if (sellRows.isEmpty() || buyRows.isEmpty()) return null;
            BestTrip best = null;
            for (Row sell : sellRows) {
                for (Row buy : buyRows) {
                    if (sell.getTerminal().equals(buy.getTerminal())) continue;
                    double margin = sell.price() - buy.price();
                    if (margin <= 0) continue;
                    long scu = Math.min(sell.stockRaw(), buy.stockRaw());
                    if (scu <= 0) continue;
                    double profit = margin * scu;
                    if (best == null || profit > best.profit) {
                        best = new BestTrip(buy.getTerminal(), sell.getTerminal(),
                                scu, buy.price() * scu, profit);
                    }
                }
            }
            return best;
        }

        static BestTrip average(List<Row> sellRows, List<Row> buyRows) {
            if (sellRows.isEmpty() || buyRows.isEmpty()) return null;
            BestTrip best = null;
            for (Row sell : sellRows) {
                for (Row buy : buyRows) {
                    if (sell.getTerminal().equals(buy.getTerminal())) continue;
                    double margin = sell.priceAvgRaw() - buy.priceAvgRaw();
                    if (margin <= 0) continue;
                    long scu = Math.min(sell.stockAvgRaw(), buy.stockAvgRaw());
                    if (scu <= 0) continue;
                    double profit = margin * scu;
                    if (best == null || profit > best.profit) {
                        best = new BestTrip(buy.getTerminal(), sell.getTerminal(),
                                scu, buy.priceAvgRaw() * scu, profit);
                    }
                }
            }
            return best;
        }
    }

    // ── Market depth summary ────────────────────────────────────────────────

    public static final class DepthSummary {

        private final long supplyNow, supplyAvg, supplyMax;
        private final int supplyTerminals;
        private final long demandNow, demandAvg, demandMax;
        private final int demandTerminals;
        private final double bestBuy, bestSell;

        private DepthSummary(long supplyNow, long supplyAvg, long supplyMax, int supplyTerminals,
                             long demandNow, long demandAvg, long demandMax, int demandTerminals,
                             double bestBuy, double bestSell) {
            this.supplyNow  = supplyNow;  this.supplyAvg  = supplyAvg;  this.supplyMax  = supplyMax;
            this.supplyTerminals = supplyTerminals;
            this.demandNow  = demandNow;  this.demandAvg  = demandAvg;  this.demandMax  = demandMax;
            this.demandTerminals = demandTerminals;
            this.bestBuy  = bestBuy;
            this.bestSell = bestSell;
        }

        static DepthSummary of(List<PriceQuote> quotes, MarketSnapshot market) {
            long supplyNow = 0, supplyAvg = 0, supplyMax = 0;
            long demandNow = 0, demandAvg = 0, demandMax = 0;
            int supplyTerminals = 0, demandTerminals = 0;
            double bestBuy = Double.MAX_VALUE, bestSell = 0;

            for (PriceQuote q : quotes) {
                if (q.buyable() && q.buyStock() > 0) {
                    StockLevel sl = market.buySideStock(q);
                    supplyNow += sl.current();
                    supplyAvg += q.buyStockAvg();
                    supplyMax += sl.capacity();
                    supplyTerminals++;
                    bestBuy = Math.min(bestBuy, q.buyPrice());
                }
                if (q.sellable() && q.sellStock() > 0) {
                    StockLevel sl = market.sellSideStock(q);
                    demandNow += sl.current();
                    demandAvg += q.sellStockAvg();
                    demandMax += sl.capacity();
                    demandTerminals++;
                    bestSell = Math.max(bestSell, q.sellPrice());
                }
            }

            return new DepthSummary(supplyNow, supplyAvg, supplyMax, supplyTerminals,
                    demandNow, demandAvg, demandMax, demandTerminals,
                    bestBuy == Double.MAX_VALUE ? 0 : bestBuy, bestSell);
        }

        public boolean isHasData() { return supplyNow > 0 || demandNow > 0; }
        public int getSupplyTerminals() { return supplyTerminals; }
        public int getDemandTerminals() { return demandTerminals; }

        private double margin()       { return bestSell - bestBuy; }
        private long tradeableNow()   { return Math.min(supplyNow, demandNow); }
        private long tradeableMax()   { return Math.min(supplyMax, demandMax); }
        private double potentialNow() { double m = margin(); return m > 0 ? tradeableNow() * m : 0; }
        private double potentialMax() { double m = margin(); return m > 0 ? tradeableMax() * m : 0; }

        // ── Cell text ──────────────────────────────────────────────────

        public String getDemandText() {
            String max = demandMax > 0 ? " / " + Numbers.readable(demandMax) : "";
            return Numbers.readable(demandNow) + " (~" + Numbers.readable(demandAvg) + ")" + max;
        }

        public String getSupplyText() {
            String max = supplyMax > 0 ? " / " + Numbers.readable(supplyMax) : "";
            return Numbers.readable(supplyNow) + " (~" + Numbers.readable(supplyAvg) + ")" + max;
        }

        public String getTradeableText() {
            long trMax = tradeableMax();
            String max = trMax > 0 ? " / " + Numbers.readable(trMax) : "";
            return Numbers.readable(tradeableNow()) + max;
        }

        public String getPotentialText() {
            double potMax = potentialMax();
            String max = potMax > 0 ? " / " + Numbers.readable(potMax) : "";
            return Numbers.readable(potentialNow()) + max;
        }

        // ── Cell colors (inline style values) ─────────────────────────

        public String getDemandStyle()     { return cellStyle(demandNow, demandMax, true); }
        public String getSupplyStyle()     { return cellStyle(supplyNow, supplyMax, false); }
        public String getTradeableStyle()  { return cellStyle(tradeableNow(), tradeableMax(), false); }
        public String getPotentialStyle()  { return cellStyle((long) potentialNow(), (long) potentialMax(), false); }

        // ── Percent cells ──────────────────────────────────────────────

        public String getDemandPercent()   { return percent(demandNow, demandMax); }
        public String getSupplyPercent()   { return percent(supplyNow, supplyMax); }
        public String getTradeablePercent(){ return percent(tradeableNow(), tradeableMax()); }
        public String getPotentialPercent(){ return percent((long) potentialNow(), (long) potentialMax()); }

        public String getDemandPercentStyle()    { return cellStyle(demandNow, demandMax, true); }
        public String getSupplyPercentStyle()    { return cellStyle(supplyNow, supplyMax, false); }
        public String getTradeablePercentStyle() { return cellStyle(tradeableNow(), tradeableMax(), false); }
        public String getPotentialPercentStyle() { return cellStyle((long) potentialNow(), (long) potentialMax(), false); }

        // ── Helpers ────────────────────────────────────────────────────

        private static String cellStyle(long current, long max, boolean invert) {
            if (max == 0) return "";
            int p = (int) Math.round((double) current / max * 100);
            if (invert) {
                if (p <= 30) return "color:#b8e0b8";
                if (p >= 70) return "color:#ffb0b0";
            } else {
                if (p >= 70) return "color:#b8e0b8";
                if (p <= 30) return "color:#ffb0b0";
            }
            return "color:#aaa";
        }

        private static String percent(long current, long max) {
            if (max == 0) return "";
            return Math.round((double) current / max * 100) + "%";
        }
    }

    // ── Spread ──────────────────────────────────────────────────────────────

    public record Spread(double rawPerScu, double rawPercent, String buyAt, String sellAt,
                         double rawPerScuReal, double rawPercentReal) {

        public String getPerScu()     { return Numbers.readable(rawPerScu); }
        public String getPercent()    { return Numbers.decimals(rawPercent, 2); }
        public String getBuyAt()      { return buyAt; }
        public String getSellAt()     { return sellAt; }

        /** Left sidebar primary value: avg-filtered spread, or "-". */
        public String getPerScuReal() {
            return Double.isNaN(rawPerScuReal) ? "-" : Numbers.readable(rawPerScuReal);
        }
        /** Right sidebar primary value: avg-filtered percent, or "-". */
        public String getPercentReal() {
            return Double.isNaN(rawPercentReal) ? "-" : Numbers.decimals(rawPercentReal, 2);
        }

        static Spread between(List<Row> buyRows, List<Row> sellRows) {
            if (buyRows.isEmpty() || sellRows.isEmpty()) return null;
            Row cheapest = buyRows.get(0);
            Row dearest  = sellRows.get(0);
            double perScu = dearest.price() - cheapest.price();
            if (perScu <= 0) return null;
            double percent = perScu / cheapest.price() * 100;

            // "Real" spread: terminals that actually see regular throughput (avg stock > 0)
            Row cheapestReal = buyRows.stream().filter(r -> r.stockAvgRaw() > 0).findFirst().orElse(null);
            Row dearestReal  = sellRows.stream().filter(r -> r.stockAvgRaw() > 0).findFirst().orElse(null);
            double perScuReal   = Double.NaN;
            double percentReal  = Double.NaN;
            if (cheapestReal != null && dearestReal != null) {
                double real = dearestReal.price() - cheapestReal.price();
                if (real > 0) {
                    perScuReal  = real;
                    percentReal = real / cheapestReal.price() * 100;
                }
            }

            return new Spread(perScu, percent,
                    cheapest.getTerminal(), dearest.getTerminal(),
                    perScuReal, percentReal);
        }
    }
}
