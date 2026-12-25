package io.sctrading.touchportal.view;

import io.sctrading.core.market.MarketSnapshot;
import jakarta.servlet.http.HttpServletRequest;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The route finder's filter state, and the links that change one filter
 * without losing the rest.
 *
 * Every control on the page is a plain link built from here, so the page
 * needs no JavaScript, each view is a real URL that can be bookmarked or
 * pinned to a TouchPortal button, and the back button behaves.
 */
public record Filters(
        String shipSlug,
        long wallet,
        String sort,
        String system,
        boolean safeOnly,
        boolean sameSystemOnly,
        String basePath) {

    public static Filters from(HttpServletRequest request, MarketSnapshot market) {
        return from(request, market, "touchportal/smart");
    }

    public static Filters from(HttpServletRequest request, MarketSnapshot market, String basePath) {
        String ship = request.getParameter("ship");
        String cleanShip = ship == null ? "" : ship.toLowerCase().replaceAll("[^a-z0-9\\-]", "");
        // An unknown slug falls back to no ship rather than silently picking
        // one, so the page always matches what the controls show.
        if (!cleanShip.isEmpty() && market.shipBySlug(cleanShip) == null) cleanShip = "";

        String system = request.getParameter("system");
        String cleanSystem = system == null ? "" : system.replaceAll("[^A-Za-z0-9 \\-]", "");
        if (!cleanSystem.isEmpty() && !market.systems().contains(cleanSystem)) cleanSystem = "";

        return new Filters(
                cleanShip,
                parseWallet(request.getParameter("wallet")),
                sortKey(request.getParameter("sort")),
                cleanSystem,
                "1".equals(request.getParameter("safe")),
                "1".equals(request.getParameter("same")),
                basePath);
    }

    private static long parseWallet(String raw) {
        if (raw == null || raw.isBlank()) return 0;
        try {
            double value = Double.parseDouble(raw.trim());
            return value <= 0 ? 0 : (long) Math.min(value, 1_000_000_000L);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static String sortKey(String raw) {
        return switch (raw == null ? "" : raw) {
            case "profit", "roi" -> raw;
            default -> "hour";
        };
    }

    /** This filter set as a query string, with one key replaced. */
    public String linkWith(String key, String value) {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("ship", shipSlug);
        params.put("wallet", wallet > 0 ? String.valueOf(wallet) : "");
        params.put("sort", "hour".equals(sort) ? "" : sort);
        params.put("system", system);
        params.put("safe", safeOnly ? "1" : "");
        params.put("same", sameSystemOnly ? "1" : "");
        params.put(key, value == null ? "" : value);

        StringBuilder query = new StringBuilder();
        params.forEach((k, v) -> {
            if (v == null || v.isEmpty()) return;
            query.append(query.isEmpty() ? '?' : '&')
                 .append(k).append('=')
                 .append(URLEncoder.encode(v, StandardCharsets.UTF_8));
        });
        return basePath + query;
    }

    /** Flips a boolean filter. */
    public String linkToggling(String key, boolean currentlyOn) {
        return linkWith(key, currentlyOn ? "" : "1");
    }

    // Convenience accessors for the view, which cannot call record components
    // with arguments.

    public String getShipSlug() { return shipSlug; }
    public long getWallet() { return wallet; }
    public String getSort() { return sort; }
    public String getSystem() { return system; }
    public boolean isSafeOnly() { return safeOnly; }
    public boolean isSameSystemOnly() { return sameSystemOnly; }
}
