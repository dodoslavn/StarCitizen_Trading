package eu.dodoslav.sctrading.web.view;

import eu.dodoslav.sctrading.core.config.Settings;
import eu.dodoslav.sctrading.core.market.MarketSnapshot;
import eu.dodoslav.sctrading.core.model.PriceQuote;
import eu.dodoslav.sctrading.core.model.StockLevel;
import eu.dodoslav.sctrading.core.text.Freshness;
import eu.dodoslav.sctrading.core.text.Numbers;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * One commodity's block on the front page: where to buy it, where to sell it,
 * and what the spread is.
 *
 * Everything a row needs is resolved here rather than in the JSP, so the view
 * stays a loop over prepared values and the decisions below stay testable.
 */
public final class CommodityTable {

    private final String commodity;
    private final List<Row> sellRows;
    private final List<Row> buyRows;
    private final Spread spread;

    private CommodityTable(String commodity, List<Row> sellRows, List<Row> buyRows, Spread spread) {
        this.commodity = commodity;
        this.sellRows = sellRows;
        this.buyRows = buyRows;
        this.spread = spread;
    }

    public static CommodityTable of(MarketSnapshot market, Settings settings,
                                    String commodity, List<PriceQuote> quotes) {
        List<Row> sellRows = new ArrayList<>();
        List<Row> buyRows = new ArrayList<>();

        for (PriceQuote quote : quotes) {
            // Revenue side: the player sells here.
            if (quote.sellable()) {
                sellRows.add(Row.of(settings, quote, market.sellSideStock(quote),
                        quote.sellPrice(), quote.sellPriceAvg(), Side.SELL));
            }
            // Cost side: the player buys here.
            if (quote.buyable()) {
                buyRows.add(Row.of(settings, quote, market.buySideStock(quote),
                        quote.buyPrice(), quote.buyPriceAvg(), Side.BUY));
            }
        }

        // Best offer first on each side: dearest to sell into, cheapest to buy from.
        sellRows.sort(Comparator.comparingDouble(Row::price).reversed());
        buyRows.sort(Comparator.comparingDouble(Row::price));

        return new CommodityTable(commodity, sellRows, buyRows, Spread.between(buyRows, sellRows));
    }

    public String getCommodity() { return commodity; }
    public String getAnchor() { return "c-" + commodity.replaceAll("[^A-Za-z0-9]+", "-"); }
    public List<Row> getSellRows() { return sellRows; }
    public List<Row> getBuyRows() { return buyRows; }
    public Spread getSpread() { return spread; }
    public boolean isTradeable() { return spread != null; }

    public enum Side { BUY, SELL }

    /** A terminal's offer for this commodity. */
    public static final class Row {

        private final String terminal;
        private final String locationTrail;
        private final String boxSizes;
        private final String updated;
        private final double price;
        private final double priceAvg;
        private final StockLevel stock;
        private final String stockClass;
        private final String freshnessClass;

        private Row(String terminal, String locationTrail, String boxSizes, String updated,
                    double price, double priceAvg, StockLevel stock,
                    String stockClass, String freshnessClass) {
            this.terminal = terminal;
            this.locationTrail = locationTrail;
            this.boxSizes = boxSizes;
            this.updated = updated;
            this.price = price;
            this.priceAvg = priceAvg;
            this.stock = stock;
            this.stockClass = stockClass;
            this.freshnessClass = freshnessClass;
        }

        static Row of(Settings settings, PriceQuote quote, StockLevel stock,
                      double price, double priceAvg, Side side) {
            Freshness freshness = Freshness.of(quote.updatedAt(),
                    settings.staleAfterMinutes(), settings.veryStaleAfterMinutes());

            return new Row(
                    quote.terminal().label(),
                    quote.terminal().location().trail(),
                    quote.containerSizes() == null || quote.containerSizes().isBlank()
                            ? "Unknown" : quote.containerSizes().replace(",", ", ") + " SCU",
                    Freshness.formatDateTime(quote.updatedAt()),
                    price, priceAvg, stock,
                    stockClass(stock, side), freshness.cssClass());
        }

        /**
         * Colour by how full the terminal is, which is more honest than UEX's
         * status tier — that can claim "full" on a terminal at 15% capacity.
         * Falls back to the tier only when capacity is genuinely unknown.
         *
         * Buying: a full terminal is good news. Selling: an empty one is.
         */
        private static String stockClass(StockLevel stock, Side side) {
            if (!stock.known()) return "stock-unknown";
            double ratio = stock.fillRatio();
            if (side == Side.BUY) {
                if (ratio >= 0.60) return "stock-good";
                if (ratio >= 0.20) return "stock-fair";
                return "stock-poor";
            }
            if (ratio <= 0.40) return "stock-good";
            if (ratio <= 0.80) return "stock-fair";
            return "stock-poor";
        }

        public String getTerminal() { return terminal; }
        public String getLocationTrail() { return locationTrail; }
        public String getBoxSizes() { return boxSizes; }
        public String getUpdated() { return updated; }
        public double price() { return price; }

        public String getPrice() { return Numbers.readable(price); }
        public String getPriceAvg() { return Numbers.readable(priceAvg); }
        public String getStock() { return Numbers.readable(stock.current()); }

        /** "/ 34 230", or "/ ~34 230" when the capacity is inferred. */
        public String getCapacity() {
            if (!stock.known()) return "";
            return (stock.confirmed() ? "" : "~") + Numbers.readable(stock.capacity());
        }

        /** Average price, shown on hover rather than crowding the column. */
        public String getPriceTitle() {
            return "Average " + Numbers.readable(priceAvg) + " aUEC";
        }

        /** Capacity and where the figure came from. */
        public String getStockTitle() {
            if (!stock.known()) return "No capacity recorded for this terminal";
            return (stock.confirmed()
                    ? "Capacity " + Numbers.readable(stock.capacity()) + " (recorded)"
                    : "Capacity about " + Numbers.readable(stock.capacity()) + " (estimated)")
                    + " \u2014 " + stock.fillPercent() + "% full";
        }

        public int getFillPercent() { return stock.fillPercent(); }
        /**
         * The row's full class list. Built here rather than joined in the
         * view: JSP's whitespace trimming silently swallows the separator
         * between two adjacent expressions.
         */
        public String getRowClass() {
            return freshnessClass.isEmpty() ? stockClass : stockClass + " " + freshnessClass;
        }
    }

    /** The best spread available for this commodity right now. */
    public record Spread(double perScu, double percent, String buyAt, String sellAt) {

        static Spread between(List<Row> buyRows, List<Row> sellRows) {
            if (buyRows.isEmpty() || sellRows.isEmpty()) return null;
            Row cheapest = buyRows.get(0);
            Row dearest = sellRows.get(0);
            double perScu = dearest.price() - cheapest.price();
            if (perScu <= 0) return null;
            return new Spread(perScu, perScu / cheapest.price() * 100,
                    cheapest.getTerminal(), dearest.getTerminal());
        }

        public String getPerScu() { return Numbers.readable(perScu); }
        public String getPercent() { return Numbers.decimals(percent, 2); }
        public String getBuyAt() { return buyAt; }
        public String getSellAt() { return sellAt; }
    }
}
