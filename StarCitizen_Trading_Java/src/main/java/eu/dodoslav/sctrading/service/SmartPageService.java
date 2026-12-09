package eu.dodoslav.sctrading.service;

import eu.dodoslav.sctrading.cache.DataCache;
import eu.dodoslav.sctrading.model.SmartRouteFilters;
import eu.dodoslav.sctrading.model.Vehicle;
import org.springframework.stereotype.Service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.Collator;
import java.util.*;

/** Ship picker, filter links and badges for the Smart Routes page. */
@Service
public class SmartPageService {

    public record Bracket(String key, String label, int min, int max) {}

    /** `key` travels in ?shipBracket=; keep in sync with Validation.validateShipBracket. */
    public static final List<Bracket> SHIP_BRACKETS = List.of(
        new Bracket("small", "Small (< 50 SCU)", 0, 50),
        new Bracket("medium", "Medium (50-150 SCU)", 50, 150),
        new Bracket("large", "Large (150-500 SCU)", 150, 500),
        new Bracket("very-large", "Very Large (500+ SCU)", 500, Integer.MAX_VALUE)
    );

    /** Grouping and sort still use the full UEX name; only the label shortens. */
    private static final Map<String, String> MANUFACTURER_ABBREVIATIONS = Map.of(
        "Roberts Space Industries", "RSI",
        "Musashi Industrial and Starflight Concern", "MISC"
    );

    private final DataCache cache;

    public SmartPageService(DataCache cache) {
        this.cache = cache;
    }

    public record ShipLink(String name, String url, int scu, boolean selected) {}

    public record ManufacturerGroup(String label, List<ShipLink> ships) {}

    public record BracketButton(String label, String url, boolean active) {}

    public record ShipPicker(List<BracketButton> brackets, List<ManufacturerGroup> groups) {}

    /**
     * With 100+ ships the list is shown one SCU bracket at a time — a native
     * &lt;select&gt; is not an option because TouchPortal's embedded panel
     * mishandles large dropdown overlays (it kicks back to the hub URL).
     */
    public ShipPicker shipPicker(SmartRouteFilters filters, Vehicle selectedShip, String activeBracketKey) {
        List<BracketButton> buttons = SHIP_BRACKETS.stream()
            .map(b -> new BracketButton(b.label(),
                "/touchportal/smart?" + queryString(filters, Map.of("shipBracket", b.key())),
                b.key().equals(activeBracketKey)))
            .toList();

        Bracket bracket = SHIP_BRACKETS.stream()
            .filter(b -> b.key().equals(activeBracketKey))
            .findFirst().orElse(SHIP_BRACKETS.get(0));

        Map<String, List<Vehicle>> byManufacturer = new TreeMap<>();
        for (Vehicle v : cache.getVehicles()) {
            if (v.scu < bracket.min() || v.scu >= bracket.max()) continue;
            byManufacturer.computeIfAbsent(v.manufacturer(), k -> new ArrayList<>()).add(v);
        }

        Collator collator = Collator.getInstance(Locale.ENGLISH);
        List<ManufacturerGroup> groups = new ArrayList<>();
        byManufacturer.forEach((manufacturer, ships) -> {
            ships.sort((a, b) -> collator.compare(a.displayName(), b.displayName()));
            List<ShipLink> links = ships.stream()
                .map(v -> new ShipLink(
                    v.displayName(),
                    "/touchportal/smart?" + queryString(filters,
                        Map.of("ship", v.slug, "shipBracket", activeBracketKey)),
                    v.scu,
                    selectedShip != null && v.slug.equals(selectedShip.slug)))
                .toList();
            groups.add(new ManufacturerGroup(
                MANUFACTURER_ABBREVIATIONS.getOrDefault(manufacturer, manufacturer), links));
        });

        return new ShipPicker(buttons, groups);
    }

    /**
     * Current filters with some keys overridden, so toggling one filter never
     * drops the others. Key order matches the Node implementation so URLs stay
     * identical. An override value of "" removes the key.
     */
    public String queryString(SmartRouteFilters f, Map<String, String> overrides) {
        Map<String, String> params = new LinkedHashMap<>();
        put(params, overrides, "sort", f.sort);
        put(params, overrides, "ship", f.shipSlug);
        put(params, overrides, "shipBracket", f.shipBracket);
        put(params, overrides, "wallet", f.wallet > 0 ? String.valueOf(f.wallet) : "");
        put(params, overrides, "system", f.system);
        put(params, overrides, "safe", f.safeOnly ? "1" : "");
        put(params, overrides, "sameSystem", f.sameSystemOnly ? "1" : "");

        StringBuilder sb = new StringBuilder();
        params.forEach((k, v) -> {
            if (sb.length() > 0) sb.append('&');
            sb.append(k).append('=').append(URLEncoder.encode(v, StandardCharsets.UTF_8));
        });
        return sb.toString();
    }

    private static void put(Map<String, String> params, Map<String, String> overrides,
                            String key, String current) {
        String value = overrides.containsKey(key) ? overrides.get(key) : current;
        if (value != null && !value.isEmpty()) params.put(key, value);
    }

    public record Badge(String label, String color) {}

    public record RouteRow(eu.dodoslav.sctrading.model.SmartRoute route,
                           Badge confidence, Badge risk, int survivalPct) {}

    public List<RouteRow> rows(List<eu.dodoslav.sctrading.model.SmartRoute> routes) {
        return routes.stream()
            .map(r -> new RouteRow(r, confidenceBadge(r.confidence), riskBadge(r.survival),
                (int) Math.round(r.survival * 100)))
            .toList();
    }

    /** Tiers line up with Formatters.dataAgeConfidence's own 1d / 7d / 30d steps. */
    private static Badge confidenceBadge(double confidence) {
        if (confidence >= 1.0) return new Badge("Fresh", "#8fd68f");
        if (confidence >= 0.7) return new Badge("Recent", "#c2e08a");
        if (confidence >= 0.3) return new Badge("Aging", "#ffb366");
        return new Badge("Stale", "#ff8080");
    }

    private static Badge riskBadge(double survival) {
        if (survival >= 0.95) return new Badge("Safe", "#8fd68f");
        if (survival >= 0.80) return new Badge("Moderate", "#ffb366");
        return new Badge("Risky", "#ff8080");
    }
}
