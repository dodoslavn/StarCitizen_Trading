package eu.dodoslav.sctrading.controller;

import eu.dodoslav.sctrading.cache.DataCache;
import eu.dodoslav.sctrading.model.SmartRouteFilters;
import eu.dodoslav.sctrading.model.Vehicle;
import eu.dodoslav.sctrading.service.MarketPageService;
import eu.dodoslav.sctrading.service.PriceIndexService;
import eu.dodoslav.sctrading.service.SmartPageService;
import eu.dodoslav.sctrading.service.StalePageService;
import eu.dodoslav.sctrading.service.TradingService;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;
import eu.dodoslav.sctrading.util.Risk;
import eu.dodoslav.sctrading.util.Validation;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import jakarta.servlet.http.HttpServletRequest;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * TouchPortal sub-pages — a tablet-oriented view of the same data.
 *
 * Literal paths are declared before the {scu} wildcard, and that wildcard is
 * constrained to digits, so "stale"/"smart"/"market" can never be swallowed by
 * the best-routes route.
 */
@Controller
public class TouchportalController {

    private final DataCache cache;
    private final TradingService trading;
    private final StalePageService stalePage;
    private final SmartPageService smartPage;
    private final MarketPageService marketPage;
    private final PriceIndexService priceIndex;
    private final TemplateEngine templateEngine;

    public TouchportalController(DataCache cache, TradingService trading,
                                 StalePageService stalePage, SmartPageService smartPage,
                                 MarketPageService marketPage, PriceIndexService priceIndex,
                                 TemplateEngine templateEngine) {
        this.cache = cache;
        this.trading = trading;
        this.stalePage = stalePage;
        this.smartPage = smartPage;
        this.marketPage = marketPage;
        this.priceIndex = priceIndex;
        this.templateEngine = templateEngine;
    }

    @GetMapping("/touchportal")
    public String hub() {
        return "touchportal/hub";
    }

    @GetMapping({"/touchportal/stale", "/touchportal/stale/{system}"})
    public String stale(@PathVariable(required = false) String system,
                        @RequestParam(name = "showPlatinum", required = false) String showPlatinum,
                        Model model) {
        if (!cache.hasData()) return "loading";

        String validSystem = Validation.validateSystemName(system);
        boolean hidePlatinum = !"1".equals(showPlatinum);

        StalePageService.StalePage page = stalePage.build(validSystem, hidePlatinum);
        List<String> systems = trading.getSystemNames();

        Map<String, String> staleUrls = new LinkedHashMap<>();
        for (String s : systems) staleUrls.put(s, staleUrl(s, hidePlatinum));

        model.addAttribute("columns", page.columns());
        model.addAttribute("totalTerminals", page.totalTerminals());
        model.addAttribute("systems", systems);
        model.addAttribute("system", validSystem);
        model.addAttribute("hidePlatinum", hidePlatinum);
        model.addAttribute("staleUrls", staleUrls);
        model.addAttribute("allSystemsUrl", staleUrl("", hidePlatinum));
        model.addAttribute("platinumToggleUrl", staleUrl(validSystem, !hidePlatinum));
        return "touchportal/stale";
    }

    /**
     * Both filters travel together in every link, so switching system does not
     * silently reset the platinum toggle (or vice versa). Platinum terminals
     * are hidden by default, so the query param only appears when overriding.
     */
    private static String staleUrl(String system, boolean hidePlatinum) {
        String path = "/touchportal/stale"
            + (system != null && !system.isEmpty()
                ? "/" + URLEncoder.encode(system, StandardCharsets.UTF_8) : "");
        return hidePlatinum ? path : path + "?showPlatinum=1";
    }

    /** Both planners ship the whole price index and compute in the browser. */
    @GetMapping("/touchportal/chain")
    public String chain(Model model) {
        return clientSidePlanner(model, false, "touchportal/chain");
    }

    @GetMapping("/touchportal/best-from")
    public String bestFrom(Model model) {
        return clientSidePlanner(model, true, "touchportal/bestfrom");
    }

    private String clientSidePlanner(Model model, boolean withLocation, String view) {
        if (!cache.hasData()) return "loading";

        Map<String, Object> index = priceIndex.build(withLocation);
        model.addAttribute("index", index);
        model.addAttribute("terminals", priceIndex.terminalNames(index));
        model.addAttribute("ships", cache.getVehicles());
        return view;
    }

    public record Header(String label, String title, String cls) {}

    private static final List<Header> MARKET_HEADERS = List.of(
        new Header("Commodity", "Commodity name", ""),
        new Header("Margin aUEC/SCU", "Best sell price minus best buy price", ""),
        new Header("Profit %", "Margin as a percentage of the buy price — capital efficiency", ""),
        new Header("Supply", "Current buy stock SCU across all terminals", "sup-col"),
        new Header("Supply Max", "Maximum buy stock SCU across all terminals", "sup-col"),
        new Header("Supply %", "Buy stock as % of max — how full terminals are (green = well stocked)", "sup-col"),
        new Header("Supply", "Current / max / fill % of buy stock across all terminals", "sup-combined"),
        new Header("Demand", "Current sell demand SCU across all terminals", "dem-col"),
        new Header("Demand Max", "Maximum sell demand SCU across all terminals", "dem-col"),
        new Header("Demand %", "Sell stock as % of max — how much is available for you to buy (green = well stocked)", "dem-col"),
        new Header("Demand", "Current / max / fill % of sell demand across all terminals", "dem-combined"),
        new Header("Tradeable SCU", "min(supply, demand) — how much you can actually move right now", ""),
        new Header("Potential aUEC", "Tradeable SCU × margin — total market opportunity right now", ""));

    private static final String ALL_KEY = "All";

    @GetMapping("/touchportal/market")
    public String market(HttpServletRequest request, Model model) {
        if (!cache.hasData()) return "loading";

        String ctx = request.getContextPath();

        List<String> systems = trading.getSystemNames();
        List<String> switcherKeys = new java.util.ArrayList<>();
        switcherKeys.add(ALL_KEY);
        switcherKeys.addAll(systems);

        // The client swaps the table body by assigning innerHTML, so each
        // system's rows are pre-rendered here through the same fragment the
        // initial page uses — no duplicate row markup.
        Map<String, String> marketData = new LinkedHashMap<>();
        marketData.put(ALL_KEY, renderRows(marketPage.rows(trading.generateMarketDepth(null)), ctx));
        for (String s : systems) {
            marketData.put(s, renderRows(marketPage.rows(trading.generateMarketDepth(s)), ctx));
        }

        model.addAttribute("headers", MARKET_HEADERS);
        model.addAttribute("allRows", marketPage.rows(trading.generateMarketDepth(null)));
        model.addAttribute("marketData", marketData);
        model.addAttribute("switcherKeys", switcherKeys);
        model.addAttribute("allKey", ALL_KEY);
        model.addAttribute("ctx", ctx);
        return "touchportal/market";
    }

    private String renderRows(List<MarketPageService.Row> rows, String contextPath) {
        Context ctx = new Context();
        ctx.setVariable("rows", rows);
        ctx.setVariable("ctx", contextPath);
        return templateEngine.process("touchportal/market-rows", ctx).trim();
    }

    private static final List<String> VALID_SORTS = List.of("profit", "roi", "hour");

    @GetMapping("/touchportal/smart")
    public String smart(@RequestParam(name = "ship", required = false) String ship,
                        @RequestParam(name = "shipBracket", required = false) String shipBracket,
                        @RequestParam(name = "wallet", required = false) String wallet,
                        @RequestParam(name = "sort", required = false) String sort,
                        @RequestParam(name = "system", required = false) String system,
                        @RequestParam(name = "safe", required = false) String safe,
                        @RequestParam(name = "sameSystem", required = false) String sameSystem,
                        Model model) {
        SmartRouteFilters filters = new SmartRouteFilters();
        filters.shipSlug = Validation.validateShipId(ship);
        filters.shipBracket = Validation.validateShipBracket(shipBracket);
        filters.wallet = Validation.validateWallet(wallet);
        // Null-guarded: List.of(...).contains(null) throws rather than returning false
        filters.sort = sort != null && VALID_SORTS.contains(sort) ? sort : "hour";
        filters.system = Validation.validateSystemName(system);
        filters.safeOnly = "1".equals(safe);
        filters.sameSystemOnly = "1".equals(sameSystem);

        if (!cache.hasData()) return "loading";

        // Ship selection is always a distinct step before routes are shown —
        // otherwise every filter and 100+ ships land on one page.
        List<Vehicle> vehicles = cache.getVehicles();
        if (filters.shipSlug.isEmpty() && !vehicles.isEmpty()) {
            String bracket = filters.shipBracket.isEmpty()
                ? SmartPageService.SHIP_BRACKETS.get(0).key() : filters.shipBracket;
            model.addAttribute("picker", smartPage.shipPicker(filters, null, bracket));
            return "touchportal/smart-picker";
        }

        TradingService.SmartRouteResult result = trading.calculateSmartRoutes(filters);
        Vehicle ship_ = result.ship();

        model.addAttribute("filters", filters);
        model.addAttribute("rows", smartPage.rows(result.routes()));
        model.addAttribute("showCapitalAtRisk", filters.wallet > 0);
        model.addAttribute("shipInfo", ship_ != null
            ? "Pad: " + blankTo(ship_.padType, "n/a") + " · Boxes: " + blankTo(ship_.containerSizes, "n/a") + " SCU"
            : "Vehicle data not loaded yet - showing unconstrained routes.");

        if (!vehicles.isEmpty()) {
            model.addAttribute("changeShipUrl",
                "/touchportal/smart?" + smartPage.queryString(filters, Map.of("ship", "")));
            model.addAttribute("changeShipLabel",
                "Change ship" + (ship_ != null ? " (" + ship_.displayName() + ")" : ""));
        }

        model.addAttribute("sortLinks", List.of(
            filterLink(filters, Map.of("sort", "hour"), "Sort by aUEC/hour", "hour".equals(filters.sort)),
            filterLink(filters, Map.of("sort", "profit"), "Sort by profit", "profit".equals(filters.sort)),
            filterLink(filters, Map.of("sort", "roi"), "Sort by ROI", "roi".equals(filters.sort))));

        List<FilterLink> systemLinks = new java.util.ArrayList<>();
        for (String sys : Risk.SYSTEM_SURVIVAL.keySet()) {
            systemLinks.add(filterLink(filters, Map.of("system", sys), sys, sys.equals(filters.system)));
        }
        systemLinks.add(filterLink(filters, Map.of("system", ""), "All systems", filters.system.isEmpty()));
        model.addAttribute("systemLinks", systemLinks);

        model.addAttribute("toggleLinks", List.of(
            filterLink(filters, Map.of("safe", filters.safeOnly ? "" : "1"),
                "Safe routes only", filters.safeOnly),
            filterLink(filters, Map.of("sameSystem", filters.sameSystemOnly ? "" : "1"),
                "Same system only", filters.sameSystemOnly)));

        Map<String, String> hidden = new LinkedHashMap<>();
        if (!filters.sort.isEmpty()) hidden.put("sort", filters.sort);
        if (!filters.system.isEmpty()) hidden.put("system", filters.system);
        if (!filters.shipBracket.isEmpty()) hidden.put("shipBracket", filters.shipBracket);
        if (!filters.shipSlug.isEmpty()) hidden.put("ship", filters.shipSlug);
        if (filters.safeOnly) hidden.put("safe", "1");
        if (filters.sameSystemOnly) hidden.put("sameSystem", "1");
        model.addAttribute("hiddenInputs", hidden.entrySet());

        return "touchportal/smart";
    }

    public record FilterLink(String label, String url, boolean active) {}

    private FilterLink filterLink(SmartRouteFilters filters, Map<String, String> overrides,
                                  String label, boolean active) {
        return new FilterLink(label, "/touchportal/smart?" + smartPage.queryString(filters, overrides), active);
    }

    private static String blankTo(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    @GetMapping({"/touchportal/{scu:[0-9]+}", "/touchportal/{scu:[0-9]+}/{system}"})
    public String bestRoutes(@PathVariable String scu,
                             @PathVariable(required = false) String system,
                             Model model) {
        if (!cache.hasData()) return "loading";

        int validScu = Validation.validateSCU(scu);
        String validSystem = Validation.validateSystemName(system);

        model.addAttribute("routes", trading.calculateBestRoutes(validScu, validSystem));
        model.addAttribute("systems", trading.getSystemNames());
        model.addAttribute("scu", validScu);
        model.addAttribute("system", validSystem);
        return "touchportal/routes";
    }
}
