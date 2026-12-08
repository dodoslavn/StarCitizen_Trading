package eu.dodoslav.sctrading.service;

import eu.dodoslav.sctrading.Fixtures;
import eu.dodoslav.sctrading.cache.DataCache;
import eu.dodoslav.sctrading.model.*;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static eu.dodoslav.sctrading.Fixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class TradingServiceTest {

    private static DataCache cacheWith(List<CommodityPrice> prices, Map<String, InitEntry> init) {
        DataCache cache = new DataCache();
        cache.setPrices(prices);
        cache.setInitData(init);
        return cache;
    }

    private static TradingService serviceWith(List<CommodityPrice> prices, Map<String, InitEntry> init) {
        return new TradingService(cacheWith(prices, init));
    }

    // ---------- smart routes: basics ----------

    @Test
    void pairsSellAndBuyRowsOfSameCommodityIntoRoute() {
        TradingService svc = serviceWith(List.of(
            sellRow("Aluminum", "Terminal A", 100, 50, now()),
            buyRow("Aluminum", "Terminal B", 40, 80, now())
        ), Map.of());

        List<SmartRoute> routes = svc.calculateSmartRoutes(new SmartRouteFilters()).routes();
        assertEquals(1, routes.size());

        SmartRoute r = routes.get(0);
        assertEquals("Aluminum", r.commodity);
        assertEquals("Terminal A", r.sellTerminal);
        assertEquals("Terminal B", r.buyTerminal);
        assertEquals(60, r.priceDelta);
        assertEquals(50, r.amount); // no ship/wallet/demand cap -> sell stock only
        assertEquals(3000, r.rawProfit);
        assertEquals(1.0, r.confidence);
        assertEquals(3000, r.discountedProfit);
        assertEquals(2000, r.investment);
        assertEquals(150, r.roi);
    }

    @Test
    void doesNotPairDifferentCommodities() {
        TradingService svc = serviceWith(List.of(
            sellRow("Aluminum", "A", 100, 50, now()),
            buyRow("Titanium", "B", 40, 80, now())
        ), Map.of());

        assertTrue(svc.calculateSmartRoutes(new SmartRouteFilters()).routes().isEmpty());
    }

    @Test
    void dropsRoutesWithNonPositivePriceDelta() {
        TradingService svc = serviceWith(List.of(
            sellRow("Aluminum", "A", 40, 50, now()),
            buyRow("Aluminum", "B", 100, 80, now())
        ), Map.of());

        assertTrue(svc.calculateSmartRoutes(new SmartRouteFilters()).routes().isEmpty());
    }

    @Test
    void discountsProfitByLowerOfTheTwoSidesConfidence() {
        TradingService svc = serviceWith(List.of(
            sellRow("Aluminum", "A", 100, 50, now()),
            buyRow("Aluminum", "B", 40, 80, daysAgo(10))
        ), Map.of());

        SmartRoute r = svc.calculateSmartRoutes(new SmartRouteFilters()).routes().get(0);
        assertEquals(0.3, r.confidence);
        assertEquals(3000, r.rawProfit);
        assertEquals(900, r.discountedProfit, 1e-9);
    }

    @Test
    void sortsByDiscountedProfitAndCapsAt30() {
        List<CommodityPrice> prices = new java.util.ArrayList<>();
        for (int i = 0; i < 40; i++) {
            prices.add(sellRow("Commodity" + i, "Sell" + i, 100 + i, 50, now()));
            prices.add(buyRow("Commodity" + i, "Buy" + i, 10, 80, now()));
        }
        TradingService svc = serviceWith(prices, Map.of());

        SmartRouteFilters f = new SmartRouteFilters();
        f.sort = "profit";
        List<SmartRoute> routes = svc.calculateSmartRoutes(f).routes();

        assertEquals(30, routes.size());
        for (int i = 1; i < routes.size(); i++) {
            assertTrue(routes.get(i - 1).discountedProfit >= routes.get(i).discountedProfit);
        }
    }

    @Test
    void sortsByAuecPerHourByDefault() {
        TradingService svc = serviceWith(List.of(
            sellRow("SlowGoods", "SlowSell", 200, 50, now()),
            buyRow("SlowGoods", "SlowBuy", 100, 80, now()),
            sellRow("FastGoods", "FastSell", 200, 50, now()),
            buyRow("FastGoods", "FastBuy", 100, 80, now())
        ), Map.of(
            "SlowSell", entry().system("Pyro").planet("Bloom").outpost("Remote").autoLoad(false).build(),
            "SlowBuy", entry().system("Stanton").planet("ArcCorp").outpost("Another").autoLoad(false).build(),
            "FastSell", entry().system("Stanton").planet("ArcCorp").station("A").autoLoad(true).build(),
            "FastBuy", entry().system("Stanton").planet("ArcCorp").station("B").autoLoad(true).build()
        ));

        List<SmartRoute> routes = svc.calculateSmartRoutes(new SmartRouteFilters()).routes();
        assertEquals("FastGoods", routes.get(0).commodity);
        assertTrue(routes.get(0).perHour > routes.get(1).perHour);
    }

    @Test
    void everyRouteHasPositiveTripTimeAndRiskAdjustedPerHour() {
        TradingService svc = serviceWith(List.of(
            sellRow("Aluminum", "A", 100, 50, now()),
            buyRow("Aluminum", "B", 40, 80, now())
        ), Map.of());

        SmartRoute r = svc.calculateSmartRoutes(new SmartRouteFilters()).routes().get(0);
        assertTrue(r.tripTimeMin > 0);
        assertTrue(r.perHour > 0);
        assertEquals(r.expectedProfit / (r.tripTimeMin / 60), r.perHour, 1e-9);
        assertEquals(r.discountedProfit * r.survival, r.expectedProfit, 1e-9);
    }

    @Test
    void sortsByRoiWhenRequested() {
        TradingService svc = serviceWith(List.of(
            sellRow("Cheap", "S1", 20, 10, now()),
            buyRow("Cheap", "B1", 5, 80, now()),
            sellRow("Expensive", "S2", 10100, 10, now()),
            buyRow("Expensive", "B2", 10000, 80, now())
        ), Map.of());

        SmartRouteFilters f = new SmartRouteFilters();
        f.sort = "roi";
        // ROI 300% vs 1%
        assertEquals("Cheap", svc.calculateSmartRoutes(f).routes().get(0).commodity);
    }

    // ---------- smart routes: caps ----------

    @Test
    void demandCapUsesConfirmedMaxAtBuyTerminalNotRawScuBuy() {
        CommodityPrice buy = buyRow("Aluminum", "B", 40, 999999, now());
        buy.idCommodity = 5;
        buy.idTerminal = 12;

        DataCache cache = cacheWith(List.of(
            sellRow("Aluminum", "A", 100, 5000, now()), buy), Map.of());
        cache.setConfirmedMax("5_12", "buy", 300);

        SmartRoute r = new TradingService(cache).calculateSmartRoutes(new SmartRouteFilters()).routes().get(0);
        assertEquals(300, r.amount);
    }

    @Test
    void demandCapIsUnconstrainedWhenNoConfirmedOrEstimatedMaxExists() {
        TradingService svc = serviceWith(List.of(
            sellRow("Aluminum", "A", 100, 5000, now()),
            buyRow("Aluminum", "B", 40, 80, now())
        ), Map.of());

        // status_buy is 0 so there is no estimate either -> limited by sell stock
        assertEquals(5000, svc.calculateSmartRoutes(new SmartRouteFilters()).routes().get(0).amount);
    }

    private static DataCache shipConstraintCache() {
        DataCache cache = cacheWith(List.of(
            sellRow("Aluminum", "A", 100, 5000, now()),
            buyRow("Aluminum", "B", 40, 5000, now())
        ), Map.of(
            "A", entry().system("Stanton").code("ST").build(),
            "B", entry().system("Stanton").code("ST").build()
        ));
        cache.setVehicles(List.of(smallShip()));
        return cache;
    }

    @Test
    void capsAmountAtShipCapacity() {
        SmartRouteFilters f = new SmartRouteFilters();
        f.shipSlug = "small-ship";
        SmartRoute r = new TradingService(shipConstraintCache()).calculateSmartRoutes(f).routes().get(0);
        assertEquals(20, r.amount);
    }

    @Test
    void capsAmountByWalletDividedByAcquisitionPrice() {
        SmartRouteFilters f = new SmartRouteFilters();
        f.shipSlug = "small-ship";
        f.wallet = 100;
        SmartRoute r = new TradingService(shipConstraintCache()).calculateSmartRoutes(f).routes().get(0);
        assertEquals(2, r.amount); // floor(100/40), tighter than the ship's 20
    }

    @Test
    void walletOfZeroMeansUnlimited() {
        SmartRouteFilters f = new SmartRouteFilters();
        f.shipSlug = "small-ship";
        f.wallet = 0;
        SmartRoute r = new TradingService(shipConstraintCache()).calculateSmartRoutes(f).routes().get(0);
        assertEquals(20, r.amount);
    }

    @Test
    void dropsRouteEntirelyWhenAmountWouldBeZero() {
        SmartRouteFilters f = new SmartRouteFilters();
        f.shipSlug = "small-ship";
        f.wallet = 10; // floor(10/40) = 0
        assertTrue(new TradingService(shipConstraintCache()).calculateSmartRoutes(f).routes().isEmpty());
    }

    @Test
    void fallsBackToSmallestShipWhenSlugUnknown() {
        SmartRouteFilters f = new SmartRouteFilters();
        f.shipSlug = "nonexistent";
        assertEquals("small-ship",
            new TradingService(shipConstraintCache()).calculateSmartRoutes(f).ship().slug);
    }

    // ---------- smart routes: system + safety filters ----------

    private static TradingService crossSystemService() {
        return serviceWith(List.of(
            sellRow("Aluminum", "StantonSell", 100, 50, now()),
            buyRow("Aluminum", "StantonBuy", 40, 80, now()),
            buyRow("Aluminum", "PyroBuy", 40, 80, now())
        ), Map.of(
            "StantonSell", entry().system("Stanton").code("ST").build(),
            "StantonBuy", entry().system("Stanton").code("ST").build(),
            "PyroBuy", entry().system("Pyro").code("PY").build()
        ));
    }

    @Test
    void systemFilterRequiresBothTerminalsInRequestedSystem() {
        SmartRouteFilters f = new SmartRouteFilters();
        f.system = "Stanton";
        List<SmartRoute> routes = crossSystemService().calculateSmartRoutes(f).routes();

        assertEquals(1, routes.size());
        assertEquals("StantonBuy", routes.get(0).buyTerminal);
        assertEquals("StantonSell", routes.get(0).sellTerminal);
    }

    @Test
    void sameSystemOnlyDropsCrossSystemRoutes() {
        SmartRouteFilters f = new SmartRouteFilters();
        f.sameSystemOnly = true;
        List<SmartRoute> routes = crossSystemService().calculateSmartRoutes(f).routes();

        assertEquals(1, routes.size());
        assertEquals("StantonBuy", routes.get(0).buyTerminal);
    }

    @Test
    void safeOnlyDropsRoutesTouchingSystemBelow90PercentSurvival() {
        SmartRouteFilters f = new SmartRouteFilters();
        f.safeOnly = true;
        List<SmartRoute> routes = crossSystemService().calculateSmartRoutes(f).routes();

        assertEquals(1, routes.size());
        assertEquals("StantonBuy", routes.get(0).buyTerminal);
    }

    @Test
    void eachRouteCarriesSurvivalExpectedProfitAndCapitalAtRisk() {
        SmartRouteFilters f = new SmartRouteFilters();
        f.system = "Stanton";
        f.wallet = 1000;
        SmartRoute r = crossSystemService().calculateSmartRoutes(f).routes().get(0);

        assertEquals(0.98, r.survival);
        assertEquals(r.discountedProfit * 0.98, r.expectedProfit, 1e-9);
        assertEquals(r.investment * (1 - 0.98), r.capitalAtRisk, 1e-9);
    }

    // ---------- ship feasibility helpers ----------

    @Test
    void nonLandingShipsNeedStationOrDockingPort() {
        Vehicle capital = capitalShip();
        assertTrue(TradingService.terminalReachable(entry().station("Some Station").build(), capital));
        assertTrue(TradingService.terminalReachable(entry().dockingPort(true).build(), capital));
        assertFalse(TradingService.terminalReachable(entry().outpost("Some Outpost").build(), capital));
    }

    @Test
    void shipsNeedingAutoLoadAreBlockedAtManualTerminals() {
        Vehicle big = bigManualShip();
        assertTrue(TradingService.terminalReachable(entry().autoLoad(true).build(), big));
        assertFalse(TradingService.terminalReachable(entry().autoLoad(false).build(), big));
    }

    @Test
    void smallLandingShipsWorkAnywhereLandable() {
        Vehicle small = smallShip();
        assertTrue(TradingService.terminalReachable(entry().outpost("Remote Outpost").build(), small));
        assertTrue(TradingService.terminalReachable(entry().autoLoad(false).build(), small));
    }

    @Test
    void containerSizesCompatibility() {
        assertTrue(TradingService.containerSizesCompatible("1,2,4", "4,8,16"));
        assertFalse(TradingService.containerSizesCompatible("1,2", "8,16,24,32"));
        assertTrue(TradingService.containerSizesCompatible("", "1,2"));
        assertTrue(TradingService.containerSizesCompatible("1,2", null));
    }

    @Test
    void resolveShipReturnsNullWhenNoVehiclesCached() {
        assertNull(serviceWith(List.of(), Map.of()).resolveShip("anything"));
    }

    @Test
    void resolveShipMatchesBySlugElseSmallest() {
        DataCache cache = new DataCache();
        cache.setVehicles(List.of(smallShip(), bigManualShip()));
        TradingService svc = new TradingService(cache);

        assertEquals("big-ship", svc.resolveShip("big-ship").slug);
        assertEquals("small-ship", svc.resolveShip("").slug);
        assertEquals("small-ship", svc.resolveShip("unknown-slug").slug);
    }

    // ---------- legacy best routes ----------

    @Test
    void bestRoutesUsesAverageFieldsAndCapsAtScuCapacity() {
        CommodityPrice sell = sellRow("Aluminum", "A", 0, 0, now());
        sell.priceSellAvg = 100;
        sell.scuSellAvg = 500;
        CommodityPrice buy = buyRow("Aluminum", "B", 0, 0, now());
        buy.priceBuyAvg = 40;
        buy.scuBuyAvg = 500;

        TradingService svc = serviceWith(List.of(sell, buy), Map.of(
            "A", entry().system("Stanton").code("ST").build(),
            "B", entry().system("Stanton").code("ST").build()));

        List<TradeRoute> routes = svc.calculateBestRoutes(100, "");
        assertEquals(1, routes.size());
        TradeRoute r = routes.get(0);
        assertEquals(100, r.amount); // capped by the 100 SCU request
        assertEquals(60, r.profitPerScu);
        assertEquals(6000, r.profit);
        assertEquals(4000, r.investment);
        assertEquals("ST", r.buySystem);
    }

    @Test
    void bestRoutesFiltersBySystemOnBothEnds() {
        CommodityPrice sell = sellRow("Aluminum", "A", 0, 0, now());
        sell.priceSellAvg = 100;
        sell.scuSellAvg = 500;
        CommodityPrice buy = buyRow("Aluminum", "B", 0, 0, now());
        buy.priceBuyAvg = 40;
        buy.scuBuyAvg = 500;

        TradingService svc = serviceWith(List.of(sell, buy), Map.of(
            "A", entry().system("Stanton").code("ST").build(),
            "B", entry().system("Pyro").code("PY").build()));

        assertTrue(svc.calculateBestRoutes(100, "Stanton").isEmpty());
        assertEquals(1, svc.calculateBestRoutes(100, "").size());
    }

    // ---------- sell/buy data + market depth ----------

    @Test
    void generateSellDataPrefixesTerminalWithSystemCode() {
        TradingService svc = serviceWith(List.of(
            sellRow("Aluminum", "Area 18", 100, 50, now())
        ), Map.of("Area 18", entry().system("Stanton").code("ST").city("Area 18").build()));

        List<TerminalPricing> rows = svc.generateSellData().get("Aluminum");
        assertEquals(1, rows.size());
        assertEquals("(ST) Area 18", rows.get(0).terminalName);
        assertEquals("Stanton › Area 18", rows.get(0).locationDetail);
    }

    @Test
    void generateSellDataMarksUnknownTerminalWithQuestionMark() {
        TradingService svc = serviceWith(List.of(
            sellRow("Aluminum", "Mystery Post", 100, 50, now())
        ), Map.of());

        assertEquals("(?) Mystery Post", svc.generateSellData().get("Aluminum").get(0).terminalName);
    }

    @Test
    void generateSellDataSkipsRowsWithoutPrice() {
        TradingService svc = serviceWith(List.of(
            sellRow("Aluminum", "A", 0, 50, now())
        ), Map.of());

        assertTrue(svc.generateSellData().isEmpty());
    }

    @Test
    void generateSellDataPrefersConfirmedMaxOverEstimate() {
        CommodityPrice sell = sellRow("Aluminum", "A", 100, 100, now());
        sell.idCommodity = 5;
        sell.idTerminal = 12;
        sell.statusSell = 1; // estimate would be 700

        DataCache cache = cacheWith(List.of(sell), Map.of());
        cache.setConfirmedMax("5_12", "sell", 250);

        TerminalPricing row = new TradingService(cache).generateSellData().get("Aluminum").get(0);
        assertEquals(250, row.scuMax);
        assertFalse(row.scuMaxIsEstimate);
    }

    @Test
    void generateSellDataFallsBackToEstimateWhenNoConfirmedMax() {
        CommodityPrice sell = sellRow("Aluminum", "A", 100, 100, now());
        sell.statusSell = 1;

        TerminalPricing row = serviceWith(List.of(sell), Map.of())
            .generateSellData().get("Aluminum").get(0);
        assertEquals(700, row.scuMax); // 100 / (1/7)
        assertTrue(row.scuMaxIsEstimate);
    }

    @Test
    void marketDepthRanksByCurrentPotentialAndDropsNonTradeable() {
        CommodityPrice sellHigh = sellRow("Big", "S1", 200, 100, now());
        CommodityPrice buyHigh = buyRow("Big", "B1", 100, 100, now());
        CommodityPrice sellLow = sellRow("Small", "S2", 20, 10, now());
        CommodityPrice buyLow = buyRow("Small", "B2", 10, 10, now());
        // Negative margin -> excluded entirely
        CommodityPrice sellBad = sellRow("Loss", "S3", 10, 10, now());
        CommodityPrice buyBad = buyRow("Loss", "B3", 50, 10, now());

        TradingService svc = serviceWith(
            List.of(sellHigh, buyHigh, sellLow, buyLow, sellBad, buyBad), Map.of());

        List<MarketDepthRow> rows = svc.generateMarketDepth(null);
        assertEquals(2, rows.size());
        assertEquals("Big", rows.get(0).commodity);
        assertEquals(100, rows.get(0).margin);
        assertEquals(100, rows.get(0).tradeableCurrent);
        assertEquals(10000, rows.get(0).potentialCurrent);
        assertTrue(rows.get(0).potentialCurrent > rows.get(1).potentialCurrent);
    }

    @Test
    void marketDepthRespectsSystemFilter() {
        TradingService svc = serviceWith(List.of(
            sellRow("Aluminum", "StantonSell", 200, 100, now()),
            buyRow("Aluminum", "StantonBuy", 100, 100, now()),
            sellRow("Titanium", "PyroSell", 200, 100, now()),
            buyRow("Titanium", "PyroBuy", 100, 100, now())
        ), Map.of(
            "StantonSell", entry().system("Stanton").code("ST").build(),
            "StantonBuy", entry().system("Stanton").code("ST").build(),
            "PyroSell", entry().system("Pyro").code("PY").build(),
            "PyroBuy", entry().system("Pyro").code("PY").build()
        ));

        List<MarketDepthRow> rows = svc.generateMarketDepth("Stanton");
        assertEquals(1, rows.size());
        assertEquals("Aluminum", rows.get(0).commodity);
    }

    @Test
    void getSystemNamesReturnsSortedUniqueNames() {
        TradingService svc = serviceWith(List.of(), Map.of(
            "a", entry().system("Pyro").build(),
            "b", entry().system("Stanton").build(),
            "c", entry().system("Stanton").build()
        ));

        assertEquals(List.of("Pyro", "Stanton"), svc.getSystemNames());
    }

    @Test
    void getCommoditiesReturnsDistinctNames() {
        TradingService svc = serviceWith(List.of(
            sellRow("Aluminum", "A", 100, 10, now()),
            buyRow("Aluminum", "B", 40, 10, now()),
            sellRow("Titanium", "C", 100, 10, now())
        ), Map.of());

        assertEquals(List.of("Aluminum", "Titanium"), svc.getCommodities());
    }
}
