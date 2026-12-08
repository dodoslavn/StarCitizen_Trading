package eu.dodoslav.sctrading.service;

import eu.dodoslav.sctrading.cache.DataCache;
import eu.dodoslav.sctrading.config.AppConfig;
import eu.dodoslav.sctrading.model.CommodityPrice;
import eu.dodoslav.sctrading.model.InitEntry;
import eu.dodoslav.sctrading.model.TerminalPricing;
import eu.dodoslav.sctrading.model.view.CommodityView;
import eu.dodoslav.sctrading.model.view.CommodityView.*;
import eu.dodoslav.sctrading.model.view.ProfitRow;
import eu.dodoslav.sctrading.util.Formatters;
import eu.dodoslav.sctrading.util.Formatters.Staleness;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** Builds the main page's view model from cached trading data. */
@Service
public class MainPageService {

    private static final String GREEN = "#b8e0b8";
    private static final String RED = "#ffb0b0";
    private static final String NEUTRAL = "#aaa";

    private final DataCache cache;
    private final TradingService trading;
    private final AppConfig config;

    public MainPageService(DataCache cache, TradingService trading, AppConfig config) {
        this.cache = cache;
        this.trading = trading;
        this.config = config;
    }

    public record MainPage(List<CommodityView> commodities, List<ProfitRow> byUec, List<ProfitRow> byPerc) {}

    public MainPage build() {
        Map<String, List<TerminalPricing>> sellData = trading.generateSellData();
        Map<String, List<TerminalPricing>> buyData = trading.generateBuyData();

        List<CommodityView> views = new ArrayList<>();
        List<ProfitRow> profits = new ArrayList<>();

        for (String commodity : trading.getCommodities()) {
            List<TerminalPricing> sell = new ArrayList<>(sellData.getOrDefault(commodity, List.of()));
            List<TerminalPricing> buy = new ArrayList<>(buyData.getOrDefault(commodity, List.of()));

            // Best price first on each side: cheapest to acquire, dearest to dispose.
            buy.sort(Comparator.comparingDouble(p -> p.price));
            sell.sort(Comparator.comparingDouble((TerminalPricing p) -> p.price).reversed());

            Profit profit = calculateProfit(buy, sell);
            if (profit != null) {
                // The panel groups thousands; the commodity header below prints the
                // raw figure ungrouped. Both match the page they appear on.
                profits.add(new ProfitRow(commodity, profit.uec,
                    Formatters.readableNumber(profit.uec),
                    profit.uecReal != null ? Formatters.readableNumber(profit.uecReal) : "-",
                    profit.perc, fixed2(profit.perc),
                    profit.percReal != null ? fixed2(profit.percReal) : "-"));
            }

            views.add(new CommodityView(
                commodity,
                profit != null ? "( " + trim(profit.uec) + " aUEC - " + fixed2(profit.perc) + "% )" : "",
                sell.stream().map(p -> terminalRow(p, "sell")).toList(),
                buy.stream().map(p -> terminalRow(p, "buy")).toList(),
                bestRoutes(commodity),
                depth(commodity)));
        }

        List<ProfitRow> byUec = new ArrayList<>(profits);
        byUec.sort(Comparator.comparingDouble((ProfitRow r) -> r.uec).reversed());
        List<ProfitRow> byPerc = new ArrayList<>(profits);
        byPerc.sort(Comparator.comparingDouble((ProfitRow r) -> r.perc).reversed());

        return new MainPage(views, byUec, byPerc);
    }

    // ---------- commodity header profit ----------

    private record Profit(double uec, double perc, Double uecReal, Double percReal) {}

    /**
     * Headline profit for the commodity, plus the "real" variant restricted to
     * terminals that actually report stock. Both sides are already sorted
     * best-price-first, so index 0 is the best pairing.
     */
    private Profit calculateProfit(List<TerminalPricing> buy, List<TerminalPricing> sell) {
        if (buy.isEmpty() || sell.isEmpty()) return null;

        double uec = sell.get(0).price - buy.get(0).price;
        double perc = ((sell.get(0).price - buy.get(0).price) / buy.get(0).price) * 100;

        List<TerminalPricing> sellReal = sell.stream().filter(p -> p.scuAvg != 0).toList();
        List<TerminalPricing> buyReal = buy.stream().filter(p -> p.scuAvg != 0).toList();

        Double uecReal = null;
        Double percReal = null;
        if (!sellReal.isEmpty() && !buyReal.isEmpty()) {
            double r = sellReal.get(0).price - buyReal.get(0).price;
            double rp = (r / buyReal.get(0).price) * 100;
            if (r >= 0) uecReal = r;
            if (rp >= 0) percReal = rp;
        }

        return new Profit(uec, perc, uecReal, percReal);
    }

    // ---------- terminal rows ----------

    private TerminalRow terminalRow(TerminalPricing p, String side) {
        // Floor the displayed max at current live stock: if the terminal holds
        // more right now than any scan recorded, that's a new high worth showing
        // immediately — and it stops being an estimate.
        long maxInventory = p.scuMax > 0 ? Math.max(p.scuMax, p.scu) : 0;
        boolean maxIsEstimate = maxInventory > p.scuMax ? false : p.scuMaxIsEstimate;

        Staleness staleness = Formatters.getStalenessLevel(p.dateModified,
            config.getCache().getStaleAfterMinutes(), config.getCache().getVeryStaleAfterMinutes());

        StringBuilder classes = new StringBuilder(stockClass(p, side, maxInventory));
        String stalenessClass = Formatters.stalenessClass(staleness);
        if (!stalenessClass.isEmpty()) classes.append(' ').append(stalenessClass);

        String maxSuffix = maxInventory > 0
            ? " / " + (maxIsEstimate ? "~" : "") + Formatters.readableNumber(maxInventory)
            : "";

        return new TerminalRow(
            p.terminalName,
            p.locationDetail != null ? p.locationDetail : "",
            "Boxes: " + Formatters.formatContainerSizes(p.containerSizes)
                + "\nUpdated: " + Formatters.formatDateTime(p.dateModified),
            classes.toString(),
            Formatters.readableNumber(p.price) + " (~" + Formatters.readableNumber(p.priceAvg) + ")",
            Formatters.readableNumber(p.scu) + " (~" + Formatters.readableNumber(p.scuAvg) + ")" + maxSuffix,
            maxIsEstimate
                ? "Estimated max capacity (based on current stock level)"
                : "Confirmed max stock observed");
    }

    /**
     * Prefer ratio-based tinting (stock / max) when max is known — UEX's status
     * field can disagree with the actual SCU numbers (status=6 "full" on a
     * 15%-capacity terminal). Fall back to status (0-7) only when max is unknown.
     * Buy side: high fill = well stocked. Sell side: low fill = high demand.
     */
    private String stockClass(TerminalPricing p, String side, long maxInventory) {
        boolean buySide = "buy".equals(side);

        if (maxInventory > 0) {
            double ratio = (double) p.scu / maxInventory;
            if (buySide) {
                if (ratio >= 0.6) return "stock-available";
                if (ratio >= 0.2) return "stock-medium";
                return "stock-depleted";
            }
            if (ratio <= 0.4) return "stock-available";
            if (ratio <= 0.8) return "stock-medium";
            return "stock-depleted";
        }

        int status = p.status;
        if (buySide) {
            if (status >= 6) return "stock-available";
            if (status >= 2) return "stock-medium";
            return "stock-depleted";
        }
        if (status <= 1) return "stock-available";
        if (status <= 5) return "stock-medium";
        return "stock-depleted";
    }

    // ---------- per-commodity best routes ----------

    /**
     * Two headline trips for this commodity: one on latest reported figures and
     * one on averages. Unlike the touchportal route list this is unfiltered and
     * uncapped — it is the single best pairing by raw profit.
     */
    private BestRoutes bestRoutes(String commodity) {
        List<CommodityPrice> sellRows = cache.getPrices().stream()
            .filter(d -> d.commodityName.equals(commodity) && d.priceSellAvg > 0).toList();
        List<CommodityPrice> buyRows = cache.getPrices().stream()
            .filter(d -> d.commodityName.equals(commodity) && d.priceBuyAvg > 0).toList();

        if (sellRows.isEmpty() || buyRows.isEmpty()) return null;

        Deal latest = null;
        Deal average = null;
        for (CommodityPrice sell : sellRows) {
            for (CommodityPrice buy : buyRows) {
                long amount = Math.min(sell.scuSell, buy.scuBuy);
                Deal d = new Deal((sell.priceSell - buy.priceBuy) * amount,
                    buy.priceBuy * amount, amount, buy, sell);
                if (latest == null || d.profit > latest.profit) latest = d;

                long amountAvg = Math.min(sell.scuSellAvg, buy.scuBuyAvg);
                Deal a = new Deal((sell.priceSellAvg - buy.priceBuyAvg) * amountAvg,
                    buy.priceBuyAvg * amountAvg, amountAvg, buy, sell);
                if (average == null || a.profit > average.profit) average = a;
            }
        }

        return new BestRoutes(
            routeLine(latest, ""),
            routeLine(average, "~ "));
    }

    private record Deal(double profit, double investment, long amount,
                        CommodityPrice buy, CommodityPrice sell) {}

    private RouteLine routeLine(Deal d, String prefix) {
        return new RouteLine(
            label(d.buy.terminalName),
            label(d.sell.terminalName),
            prefix + Formatters.readableNumber(d.profit) + " aUEC",
            prefix + Formatters.readableNumber(d.amount) + " SCU",
            "( " + prefix + Formatters.readableNumber(d.investment) + " aUEC )");
    }

    private String label(String terminalName) {
        InitEntry e = cache.getInitEntry(terminalName);
        return "(" + (e != null && e.systemCode != null ? e.systemCode : "?") + ") " + terminalName;
    }

    // ---------- per-commodity market depth ----------

    /**
     * Note this deliberately estimates max from *current* stock, where the
     * standalone Market Depth page estimates from the average. Keeping both as
     * they are preserves each page's existing numbers.
     */
    private Depth depth(String commodity) {
        long buyCurrent = 0, buyAvg = 0, buyMax = 0, sellCurrent = 0, sellAvg = 0, sellMax = 0;
        int buyTerminals = 0, sellTerminals = 0;
        double bestBuyPrice = Double.MAX_VALUE, bestSellPrice = 0;

        for (CommodityPrice d : cache.getPrices()) {
            if (!d.commodityName.equals(commodity)) continue;

            if (d.priceBuy > 0 && d.scuBuy > 0) {
                Long confirmed = cache.getConfirmedMax(d.inventoryKey(), "buy");
                buyCurrent += d.scuBuy;
                buyAvg += d.scuBuyAvg;
                buyMax += confirmed != null ? confirmed
                    : Formatters.estimateMaxInventory(d.scuBuy, d.statusBuy);
                buyTerminals++;
                if (d.priceBuy < bestBuyPrice) bestBuyPrice = d.priceBuy;
            }

            if (d.priceSell > 0 && d.scuSellStock > 0) {
                Long confirmed = cache.getConfirmedMax(d.inventoryKey(), "sell");
                sellCurrent += d.scuSellStock;
                sellAvg += d.scuSellStockAvg;
                sellMax += confirmed != null ? confirmed
                    : Formatters.estimateMaxInventory(d.scuSellStock, d.statusSell);
                sellTerminals++;
                if (d.priceSell > bestSellPrice) bestSellPrice = d.priceSell;
            }
        }

        if (buyCurrent == 0 && sellCurrent == 0) return null;

        double bestBuy = bestBuyPrice == Double.MAX_VALUE ? 0 : bestBuyPrice;
        double margin = bestSellPrice - bestBuy;
        long tradeableCurrent = Math.min(buyCurrent, sellCurrent);
        long tradeableMax = Math.min(buyMax, sellMax);
        double potentialCurrent = margin > 0 && tradeableCurrent > 0 ? tradeableCurrent * margin : 0;
        double potentialMax = margin > 0 && tradeableMax > 0 ? tradeableMax * margin : 0;

        return new Depth(
            "How much of this commodity terminals will buy from you (current / avg / max SCU across "
                + sellTerminals + " terminal" + (sellTerminals != 1 ? "s" : "") + ")",
            "How much of this commodity you can buy from terminals (current / avg / max SCU across "
                + buyTerminals + " terminal" + (buyTerminals != 1 ? "s" : "") + ")",
            "How much you can actually trade right now — limited by whichever side is smaller (current / max SCU)",
            "Total market opportunity — tradeable SCU × best margin (current / max aUEC)",
            cell(withAvg(sellCurrent, sellAvg, sellMax, "SCU"), sellCurrent, sellMax, true),
            cell(withAvg(buyCurrent, buyAvg, buyMax, "SCU"), buyCurrent, buyMax, false),
            cell(plain(tradeableCurrent, tradeableMax, "SCU"), tradeableCurrent, tradeableMax, false),
            cell(plain(potentialCurrent, potentialMax, "aUEC"), potentialCurrent, potentialMax, false));
    }

    private String withAvg(long current, long avg, long max, String unit) {
        return Formatters.readableNumber(current) + " (~" + Formatters.readableNumber(avg) + ")"
            + (max > 0 ? " / " + Formatters.readableNumber(max) : "") + " " + unit;
    }

    private String plain(double current, double max, String unit) {
        return Formatters.readableNumber(current)
            + (max > 0 ? " / " + Formatters.readableNumber(max) : "") + " " + unit;
    }

    /** `invert` flips the colour scale for demand, where a low fill is good. */
    private Cell cell(String valueText, double current, double max, boolean invert) {
        if (max <= 0) return new Cell(valueText, "", null, NEUTRAL);

        int pct = (int) Math.round(current / max * 100);
        String valueColor = "";
        String pctColor = NEUTRAL;

        if (invert) {
            if (pct <= 30) { valueColor = GREEN; pctColor = GREEN; }
            else if (pct >= 70) { valueColor = RED; pctColor = RED; }
        } else {
            if (pct >= 70) { valueColor = GREEN; pctColor = GREEN; }
            else if (pct <= 30) { valueColor = RED; pctColor = RED; }
        }

        return new Cell(valueText, valueColor, pct, pctColor);
    }

    // ---------- number formatting ----------

    /** Up to 4 decimals, trailing zeros trimmed. */
    private static String trim(double v) {
        return new java.text.DecimalFormat("0.####",
            java.text.DecimalFormatSymbols.getInstance(java.util.Locale.US)).format(v);
    }

    private static String fixed2(double v) {
        return String.format(java.util.Locale.US, "%.2f", v);
    }
}
