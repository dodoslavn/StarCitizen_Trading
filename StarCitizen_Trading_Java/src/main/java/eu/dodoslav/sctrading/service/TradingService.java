package eu.dodoslav.sctrading.service;

import eu.dodoslav.sctrading.cache.DataCache;
import eu.dodoslav.sctrading.model.*;
import eu.dodoslav.sctrading.util.Formatters;
import eu.dodoslav.sctrading.util.Risk;
import eu.dodoslav.sctrading.util.TravelTime;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Trading business logic.
 *
 * UEX field semantics (see CLAUDE.md before touching any profit formula):
 * fields are named from the *player's* action. `priceBuy`/`scuBuy` apply when
 * the player BUYS from the terminal (the player's cost); `priceSell`/
 * `scuSellStock` apply when the player SELLS to the terminal (the player's
 * revenue). So profit = sell.priceSell - buy.priceBuy is revenue minus cost
 * and is correct — it only looks backward if you assume `priceBuy` means
 * "the terminal buys".
 */
@Service
public class TradingService {

    private static final int BEST_ROUTES_SHOWN = 20;
    private static final int SMART_ROUTES_SHOWN = 30;
    private static final long UNBOUNDED = Long.MAX_VALUE;

    private final DataCache cache;

    public TradingService(DataCache cache) {
        this.cache = cache;
    }

    public List<String> getCommodities() {
        return cache.getPrices().stream()
            .map(p -> p.commodityName)
            .distinct()
            .toList();
    }

    /**
     * How much of the live commodity/terminal pair space has a confirmed max
     * stock figure rather than an estimate. Shown as a progress bar on /about.
     */
    public int maxInventoryCoveragePercent() {
        long totalPairs = cache.getPrices().stream()
            .map(CommodityPrice::inventoryKey)
            .distinct()
            .count();
        if (totalPairs == 0) return 0;
        return (int) Math.round(cache.exportConfirmedMax().size() / (double) totalPairs * 100);
    }

    public List<String> getSystemNames() {
        return cache.getInitData().values().stream()
            .map(e -> e.systemName)
            .filter(Objects::nonNull)
            .distinct()
            .sorted()
            .toList();
    }

    /** "(ST) " for a known system code, "(?) " when the terminal isn't in init data. */
    private String systemPrefix(String terminalName) {
        InitEntry entry = cache.getInitEntry(terminalName);
        return (entry != null && entry.systemCode != null) ? "(" + entry.systemCode + ") " : "(?) ";
    }

    private String locationLabel(String terminalName) {
        InitEntry entry = cache.getInitEntry(terminalName);
        return entry != null ? entry.locationLabel() : null;
    }

    /** Sell-side pricing (player sells here — revenue), grouped by commodity. */
    public Map<String, List<TerminalPricing>> generateSellData() {
        Map<String, List<TerminalPricing>> commodities = new LinkedHashMap<>();

        for (CommodityPrice item : cache.getPrices()) {
            if (item.priceSell == 0) continue;

            Long confirmedMax = cache.getConfirmedMax(item.inventoryKey(), "sell");
            long scuMax = confirmedMax != null
                ? confirmedMax
                : Formatters.estimateMaxInventory(item.scuSellStock, item.statusSell);

            commodities.computeIfAbsent(item.commodityName, k -> new ArrayList<>())
                .add(new TerminalPricing(
                    systemPrefix(item.terminalName) + item.terminalName,
                    item.containerSizes,
                    locationLabel(item.terminalName),
                    item.priceSell,
                    item.priceSellAvg,
                    item.scuSellStock,
                    item.scuSellStockAvg,
                    scuMax,
                    confirmedMax == null,
                    item.statusSell,
                    item.dateModified,
                    item.idTerminal,
                    item.idCommodity));
        }

        return commodities;
    }

    /** Buy-side pricing (player buys here — cost), grouped by commodity. */
    public Map<String, List<TerminalPricing>> generateBuyData() {
        Map<String, List<TerminalPricing>> commodities = new LinkedHashMap<>();

        for (CommodityPrice item : cache.getPrices()) {
            if (item.priceBuy == 0) continue;

            Long confirmedMax = cache.getConfirmedMax(item.inventoryKey(), "buy");
            long scuMax = confirmedMax != null
                ? confirmedMax
                : Formatters.estimateMaxInventory(item.scuBuy, item.statusBuy);

            commodities.computeIfAbsent(item.commodityName, k -> new ArrayList<>())
                .add(new TerminalPricing(
                    systemPrefix(item.terminalName) + item.terminalName,
                    item.containerSizes,
                    locationLabel(item.terminalName),
                    item.priceBuy,
                    item.priceBuyAvg,
                    item.scuBuy,
                    item.scuBuyAvg,
                    scuMax,
                    confirmedMax == null,
                    item.statusBuy,
                    item.dateModified,
                    item.idTerminal,
                    item.idCommodity));
        }

        return commodities;
    }

    /**
     * Legacy best-routes ranking used by /touchportal/{scu}. Ranks on the
     * *_avg price/stock fields rather than current values, and caps the
     * traded amount at the given SCU capacity.
     */
    public List<TradeRoute> calculateBestRoutes(int scu, String solarSystem) {
        List<CommodityPrice> prices = cache.getPrices();
        List<CommodityPrice> sellRows = prices.stream().filter(t -> t.priceSellAvg > 0).toList();
        List<CommodityPrice> buyRows = prices.stream().filter(t -> t.priceBuyAvg > 0).toList();

        Map<String, List<CommodityPrice>> buyByCommodity = new HashMap<>();
        for (CommodityPrice buy : buyRows) {
            buyByCommodity.computeIfAbsent(buy.commodityName, k -> new ArrayList<>()).add(buy);
        }

        boolean filterSystem = solarSystem != null && !solarSystem.isBlank();
        List<TradeRoute> deals = new ArrayList<>();

        for (CommodityPrice sell : sellRows) {
            List<CommodityPrice> candidates = buyByCommodity.get(sell.commodityName);
            if (candidates == null) continue;

            InitEntry sellInit = cache.getInitEntry(sell.terminalName);
            if (filterSystem && (sellInit == null || !solarSystem.equals(sellInit.systemName))) continue;

            for (CommodityPrice buy : candidates) {
                InitEntry buyInit = cache.getInitEntry(buy.terminalName);
                if (filterSystem && (buyInit == null || !solarSystem.equals(buyInit.systemName))) continue;

                long amount = Math.min(Math.min(sell.scuSellAvg, buy.scuBuyAvg), scu);
                if (amount <= 0) continue;

                double profitPerScu = sell.priceSellAvg - buy.priceBuyAvg;
                double profit = profitPerScu * amount;
                if (profit <= 0) continue;

                deals.add(new TradeRoute(
                    sell.commodityName,
                    profit,
                    profitPerScu,
                    buy.priceBuyAvg * amount,
                    amount,
                    buy.terminalName,
                    buyInit != null && buyInit.systemCode != null ? buyInit.systemCode : "?",
                    sell.terminalName,
                    sellInit != null && sellInit.systemCode != null ? sellInit.systemCode : "?",
                    buy.priceBuyAvg,
                    sell.priceSellAvg));
            }
        }

        deals.sort(Comparator.comparingDouble((TradeRoute r) -> r.profit).reversed());
        return deals.size() > BEST_ROUTES_SHOWN ? deals.subList(0, BEST_ROUTES_SHOWN) : deals;
    }

    public record SmartRouteResult(List<SmartRoute> routes, Vehicle ship) {}

    /**
     * Multi-factor route ranking: ship feasibility, wallet cap, data-age
     * confidence discount, trip-time estimate and per-system survival.
     */
    public SmartRouteResult calculateSmartRoutes(SmartRouteFilters filters) {
        Vehicle ship = resolveShip(filters.shipSlug);
        List<CommodityPrice> prices = cache.getPrices();
        Map<String, Double> distances = cache.getTerminalDistances();

        List<CommodityPrice> sellRows = prices.stream()
            .filter(t -> t.priceSell > 0 && t.scuSellStock > 0).toList();
        List<CommodityPrice> buyRows = prices.stream()
            .filter(t -> t.priceBuy > 0 && t.scuBuy > 0).toList();

        Map<String, List<CommodityPrice>> buyByCommodity = new HashMap<>();
        for (CommodityPrice buy : buyRows) {
            buyByCommodity.computeIfAbsent(buy.commodityName, k -> new ArrayList<>()).add(buy);
        }

        boolean filterSystem = filters.system != null && !filters.system.isBlank();
        List<SmartRoute> routes = new ArrayList<>();

        for (CommodityPrice sell : sellRows) {
            List<CommodityPrice> candidates = buyByCommodity.get(sell.commodityName);
            if (candidates == null) continue;

            InitEntry sellInit = cache.getInitEntry(sell.terminalName);
            if (filterSystem && (sellInit == null || !filters.system.equals(sellInit.systemName))) continue;
            if (ship != null && (!terminalReachable(sellInit, ship)
                || !containerSizesCompatible(ship.containerSizes, sell.containerSizes))) continue;

            for (CommodityPrice buy : candidates) {
                double priceDelta = sell.priceSell - buy.priceBuy; // revenue - cost
                if (priceDelta <= 0) continue;

                InitEntry buyInit = cache.getInitEntry(buy.terminalName);
                if (filterSystem && (buyInit == null || !filters.system.equals(buyInit.systemName))) continue;
                if (filters.sameSystemOnly && !sameSystem(buyInit, sellInit)) continue;

                double survival = Risk.routeSurvival(buyInit, sellInit);
                if (filters.safeOnly && survival < 0.90) continue;

                if (ship != null && (!terminalReachable(buyInit, ship)
                    || !containerSizesCompatible(ship.containerSizes, buy.containerSizes))) continue;

                long stockCap = sell.scuSellStock;

                Long confirmed = cache.getConfirmedMax(buy.inventoryKey(), "buy");
                long buyMaxRaw = confirmed != null
                    ? confirmed
                    : Formatters.estimateMaxInventory(buy.scuBuy, buy.statusBuy);
                long demandCap = buyMaxRaw > 0 ? buyMaxRaw : UNBOUNDED;

                long shipCap = ship != null ? ship.scu : UNBOUNDED;
                long walletCap = filters.wallet > 0
                    ? (long) Math.floor(filters.wallet / buy.priceBuy) : UNBOUNDED;

                long amount = Math.min(Math.min(stockCap, demandCap), Math.min(shipCap, walletCap));
                if (amount <= 0) continue;

                double rawProfit = priceDelta * amount;
                double confidence = Math.min(
                    Formatters.dataAgeConfidence(sell.dateModified),
                    Formatters.dataAgeConfidence(buy.dateModified));
                double investment = amount * buy.priceBuy;
                double discountedProfit = rawProfit * confidence;
                double tripTimeMin = TravelTime.estimateTripTimeMin(
                    buyInit, sellInit, (int) amount, buy.idTerminal, sell.idTerminal, distances);
                double expectedProfit = discountedProfit * survival;

                routes.add(new SmartRoute(
                    sell.commodityName,
                    buy.terminalName,
                    buyInit != null && buyInit.systemCode != null ? buyInit.systemCode : "?",
                    buyInit != null ? buyInit.systemName : "",
                    sell.terminalName,
                    sellInit != null && sellInit.systemCode != null ? sellInit.systemCode : "?",
                    sellInit != null ? sellInit.systemName : "",
                    priceDelta,
                    amount,
                    rawProfit,
                    confidence,
                    discountedProfit,
                    investment,
                    (priceDelta / buy.priceBuy) * 100,
                    tripTimeMin,
                    survival,
                    expectedProfit,
                    investment * (1 - survival),
                    expectedProfit / (tripTimeMin / 60)));
            }
        }

        Comparator<SmartRoute> comparator = switch (filters.sort == null ? "hour" : filters.sort) {
            case "profit" -> Comparator.comparingDouble((SmartRoute r) -> r.discountedProfit);
            case "roi" -> Comparator.comparingDouble((SmartRoute r) -> r.roi);
            default -> Comparator.comparingDouble((SmartRoute r) -> r.perHour);
        };
        routes.sort(comparator.reversed());

        List<SmartRoute> capped = routes.size() > SMART_ROUTES_SHOWN
            ? routes.subList(0, SMART_ROUTES_SHOWN) : routes;
        return new SmartRouteResult(capped, ship);
    }

    /**
     * The requested ship, or the smallest-SCU ship as a conservative default
     * (always feasible everywhere, unlike a hardcoded slug that could vanish
     * if UEX renames a ship). Null when no vehicles are cached yet.
     */
    public Vehicle resolveShip(String shipSlug) {
        List<Vehicle> vehicles = cache.getVehicles();
        if (vehicles.isEmpty()) return null;
        if (shipSlug != null && !shipSlug.isBlank()) {
            for (Vehicle v : vehicles) {
                if (shipSlug.equals(v.slug)) return v;
            }
        }
        return vehicles.get(0); // sorted ascending by SCU
    }

    private boolean sameSystem(InitEntry a, InitEntry b) {
        if (a == null || b == null) return a == b;
        return Objects.equals(a.systemName, b.systemName);
    }

    /** Can this ship physically reach and use this terminal at all? */
    static boolean terminalReachable(InitEntry entry, Vehicle ship) {
        if (!ship.canLand()) {
            // XL-pad / non-landing capital ships need a station or a docking port.
            if (entry == null) return false;
            return entry.spaceStationName != null || entry.hasDockingPort;
        }
        // Moving 400+ SCU by hand isn't practical.
        if (ship.needsAutoLoad() && (entry == null || !entry.isAutoLoad)) return false;
        return true;
    }

    /** Do the ship's accepted SCU box sizes overlap with the terminal's? */
    static boolean containerSizesCompatible(String shipSizesCsv, String terminalSizesCsv) {
        if (shipSizesCsv == null || shipSizesCsv.isBlank()) return true; // unknown -> assume ok
        if (terminalSizesCsv == null || terminalSizesCsv.isBlank()) return true;

        Set<String> shipSizes = new HashSet<>();
        for (String s : shipSizesCsv.split(",")) shipSizes.add(s.trim());

        for (String s : terminalSizesCsv.split(",")) {
            if (shipSizes.contains(s.trim())) return true;
        }
        return false;
    }

    /** Market depth per commodity, ranked by current market potential. */
    public List<MarketDepthRow> generateMarketDepth(String systemFilter) {
        boolean filterSystem = systemFilter != null && !systemFilter.isBlank();
        Map<String, Accumulator> byCommodity = new LinkedHashMap<>();

        for (CommodityPrice item : cache.getPrices()) {
            if (filterSystem) {
                InitEntry entry = cache.getInitEntry(item.terminalName);
                if (entry == null || !systemFilter.equals(entry.systemName)) continue;
            }

            Accumulator acc = byCommodity.computeIfAbsent(item.commodityName, k -> new Accumulator());

            if (item.priceBuy > 0 && item.scuBuy > 0) {
                Long confirmed = cache.getConfirmedMax(item.inventoryKey(), "buy");
                acc.buyCurrent += item.scuBuy;
                acc.buyMax += confirmed != null
                    ? confirmed
                    : Formatters.estimateMaxInventory(item.scuBuyAvg, item.statusBuy);
                acc.buyTerminals++;
                if (item.priceBuy < acc.bestBuyPrice) acc.bestBuyPrice = item.priceBuy;
            }

            if (item.priceSell > 0 && item.scuSellStock > 0) {
                Long confirmed = cache.getConfirmedMax(item.inventoryKey(), "sell");
                acc.sellCurrent += item.scuSellStock;
                acc.sellMax += confirmed != null
                    ? confirmed
                    : Formatters.estimateMaxInventory(item.scuSellStockAvg, item.statusSell);
                acc.sellTerminals++;
                if (item.priceSell > acc.bestSellPrice) acc.bestSellPrice = item.priceSell;
            }
        }

        List<MarketDepthRow> rows = new ArrayList<>();
        byCommodity.forEach((name, acc) -> {
            double bestBuy = acc.bestBuyPrice == Double.MAX_VALUE ? 0 : acc.bestBuyPrice;
            double margin = acc.bestSellPrice - bestBuy;
            long tradeableCurrent = Math.min(acc.buyCurrent, acc.sellCurrent);
            long tradeableMax = Math.min(acc.buyMax, acc.sellMax);
            double potentialCurrent = margin > 0 && tradeableCurrent > 0 ? tradeableCurrent * margin : 0;
            double potentialMax = margin > 0 && tradeableMax > 0 ? tradeableMax * margin : 0;

            if (margin > 0 && potentialCurrent > 0) {
                rows.add(new MarketDepthRow(name, acc.buyCurrent, acc.buyMax, acc.buyTerminals,
                    acc.sellCurrent, acc.sellMax, acc.sellTerminals, bestBuy, acc.bestSellPrice,
                    margin, tradeableCurrent, tradeableMax, potentialCurrent, potentialMax));
            }
        });

        rows.sort(Comparator.comparingDouble((MarketDepthRow r) -> r.potentialCurrent).reversed());
        return rows;
    }

    private static class Accumulator {
        long buyCurrent, buyMax, sellCurrent, sellMax;
        int buyTerminals, sellTerminals;
        double bestBuyPrice = Double.MAX_VALUE;
        double bestSellPrice = 0;
    }
}
