package eu.dodoslav.sctrading.controller;

import eu.dodoslav.sctrading.cache.DataCache;
import eu.dodoslav.sctrading.model.MarketDepthRow;
import eu.dodoslav.sctrading.model.SmartRoute;
import eu.dodoslav.sctrading.model.SmartRouteFilters;
import eu.dodoslav.sctrading.model.TradeRoute;
import eu.dodoslav.sctrading.service.DataRefreshService;
import eu.dodoslav.sctrading.service.TradingService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
public class DebugController {

    private final DataCache cache;
    private final DataRefreshService refreshService;
    private final TradingService trading;

    public DebugController(DataCache cache, DataRefreshService refreshService, TradingService trading) {
        this.cache = cache;
        this.refreshService = refreshService;
        this.trading = trading;
    }

    @GetMapping("/debug")
    public Map<String, Object> debug() {
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("hasData", cache.hasData());
        info.put("priceCount", cache.getPrices().size());
        info.put("terminalCount", cache.getInitData().size());
        info.put("vehicleCount", cache.getVehicles().size());
        info.put("gameVersion", cache.getGameVersion());
        info.put("lastUpdate", cache.getLastUpdate() != null ? cache.getLastUpdate().toString() : null);
        info.put("terminalDistances", cache.getTerminalDistances().size());
        info.put("confirmedMaxPairs", cache.exportConfirmedMax().size());
        return info;
    }

    @GetMapping("/debug/trading")
    public Map<String, Object> debugTrading() {
        Map<String, Object> info = new LinkedHashMap<>();

        info.put("commodities", trading.getCommodities().size());
        info.put("systems", trading.getSystemNames());
        info.put("sellDataCommodities", trading.generateSellData().size());
        info.put("buyDataCommodities", trading.generateBuyData().size());

        List<TradeRoute> best = trading.calculateBestRoutes(696, "");
        info.put("bestRoutes", best.size());
        if (!best.isEmpty()) {
            TradeRoute r = best.get(0);
            info.put("topBestRoute", Map.of(
                "commodity", r.commodity,
                "buy", r.buySystem + " " + r.buyLocation,
                "sell", r.sellSystem + " " + r.sellLocation,
                "amount", r.amount,
                "profit", Math.round(r.profit)));
        }

        TradingService.SmartRouteResult smart = trading.calculateSmartRoutes(new SmartRouteFilters());
        info.put("smartRoutes", smart.routes().size());
        info.put("resolvedShip", smart.ship() != null ? smart.ship().displayName() + " (" + smart.ship().scu + " SCU)" : null);
        if (!smart.routes().isEmpty()) {
            SmartRoute r = smart.routes().get(0);
            info.put("topSmartRoute", Map.of(
                "commodity", r.commodity,
                "buy", r.buyCode + " " + r.buyTerminal,
                "sell", r.sellCode + " " + r.sellTerminal,
                "amount", r.amount,
                "profit", Math.round(r.discountedProfit),
                "roiPct", Math.round(r.roi),
                "tripMin", Math.round(r.tripTimeMin),
                "perHour", Math.round(r.perHour),
                "survival", r.survival));
        }

        List<MarketDepthRow> depth = trading.generateMarketDepth(null);
        info.put("marketDepthRows", depth.size());
        if (!depth.isEmpty()) {
            MarketDepthRow d = depth.get(0);
            info.put("topMarketDepth", Map.of(
                "commodity", d.commodity,
                "margin", Math.round(d.margin),
                "tradeableCurrent", d.tradeableCurrent,
                "potentialCurrent", Math.round(d.potentialCurrent)));
        }

        return info;
    }

    @GetMapping("/refresh")
    public String refresh() {
        try {
            refreshService.refreshPrices();
            return "Data refresh triggered at " + Instant.now();
        } catch (Exception e) {
            return "Refresh failed: " + e.getMessage();
        }
    }
}
