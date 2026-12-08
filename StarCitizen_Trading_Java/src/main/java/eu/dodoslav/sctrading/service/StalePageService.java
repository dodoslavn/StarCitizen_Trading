package eu.dodoslav.sctrading.service;

import eu.dodoslav.sctrading.cache.DataCache;
import eu.dodoslav.sctrading.model.CommodityPrice;
import eu.dodoslav.sctrading.model.InitEntry;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * "Oldest terminal data" page: one row per terminal showing the most recent
 * update across all its commodities, oldest first. Surfaces terminals nobody
 * has visited in a while so players know where reporting prices is worth most.
 */
@Service
public class StalePageService {

    /**
     * "Platinum Bay" runs small single-item kiosks (e.g. "Platinum CRU-L1"),
     * distinct from the main trade terminal at the same station. They are
     * almost never updated and aren't realistically worth a special trip.
     */
    private static final String PLATINUM_PREFIX = "Platinum ";

    private static final DateTimeFormatter SHORT_DATE = DateTimeFormatter
        .ofPattern("d. M. yyyy", Locale.of("sk", "SK"))
        .withZone(ZoneId.of("UTC"));

    private static final long DAY_MS = 24 * 60 * 60 * 1000L;

    private final DataCache cache;

    public StalePageService(DataCache cache) {
        this.cache = cache;
    }

    public record PlanetColumn(String planet, String anchorId, List<TerminalRow> terminals) {}

    public record TerminalRow(String displayName, String date, String rowClass, String breadcrumb) {}

    public record StalePage(List<PlanetColumn> columns, int totalTerminals) {}

    public StalePage build(String systemFilter, boolean hidePlatinum) {
        boolean filterSystem = systemFilter != null && !systemFilter.isBlank();

        // Keep the most recent update per terminal; the "oldest newest-update"
        // is what identifies a neglected terminal.
        Map<String, Newest> perTerminal = new LinkedHashMap<>();
        for (CommodityPrice item : cache.getPrices()) {
            if (item.dateModified == 0) continue;
            if (hidePlatinum && item.terminalName.startsWith(PLATINUM_PREFIX)) continue;

            InitEntry entry = cache.getInitEntry(item.terminalName);
            if (filterSystem && (entry == null || !systemFilter.equals(entry.systemName))) continue;

            Newest prev = perTerminal.get(item.terminalName);
            if (prev == null || item.dateModified > prev.dateModified) {
                perTerminal.put(item.terminalName, new Newest(item.dateModified, entry));
            }
        }

        Map<String, List<Map.Entry<String, Newest>>> byPlanet = new LinkedHashMap<>();
        perTerminal.forEach((name, info) -> {
            String planet = info.entry != null && info.entry.planetName != null
                ? info.entry.planetName : "Other";
            byPlanet.computeIfAbsent(planet, k -> new ArrayList<>())
                .add(Map.entry(name, info));
        });

        // Alphabetical for a stable column layout, "Other" last — it's the
        // miscellaneous bucket.
        List<String> planets = new ArrayList<>(byPlanet.keySet());
        planets.sort((a, b) -> {
            if (a.equals("Other")) return 1;
            if (b.equals("Other")) return -1;
            return a.compareTo(b);
        });

        List<PlanetColumn> columns = new ArrayList<>();
        for (String planet : planets) {
            List<Map.Entry<String, Newest>> terminals = byPlanet.get(planet);
            terminals.sort(Comparator.comparingLong(e -> e.getValue().dateModified));

            List<TerminalRow> rows = terminals.stream().map(e -> {
                Newest info = e.getValue();
                // The system code prefix is noise once a system is picked.
                String prefix = filterSystem ? "" : "("
                    + (info.entry != null && info.entry.systemCode != null ? info.entry.systemCode : "?")
                    + ") ";
                return new TerminalRow(
                    prefix + e.getKey(),
                    SHORT_DATE.format(Instant.ofEpochSecond(info.dateModified)),
                    recencyClass(info.dateModified),
                    breadcrumb(info.entry));
            }).toList();

            columns.add(new PlanetColumn(planet, planetAnchorId(planet), rows));
        }

        return new StalePage(columns, perTerminal.size());
    }

    private record Newest(long dateModified, InitEntry entry) {}

    /**
     * Inverted vs the main commodity table: data updated in the last 24h is
     * what the player can safely skip, month-old data is urgent.
     */
    private static String recencyClass(long dateModified) {
        double ageDays = (System.currentTimeMillis() - dateModified * 1000.0) / DAY_MS;
        if (ageDays < 1) return "recent";     // gray — skip
        if (ageDays > 30) return "very-old";  // red — urgent
        if (ageDays > 7) return "aging";      // orange
        return "";                            // 1-7 days — default white
    }

    /** URL-hash-safe id so a pinned planet column survives the auto-refresh. */
    static String planetAnchorId(String planet) {
        return "planet-" + planet.replaceAll("[^a-zA-Z0-9]+", "-");
    }

    /**
     * "Where is this terminal" trail. The terminal's own name is left out — it
     * is rendered next to the tooltip already. Repeats are dropped: UEX often
     * repeats a planet as the orbit of its moons.
     */
    static String breadcrumb(InitEntry e) {
        if (e == null) return "";
        List<String> parts = new ArrayList<>();
        for (String p : new String[]{e.systemName, e.planetName, e.moonName, e.orbitName,
                                      e.spaceStationName, e.cityName, e.outpostName}) {
            if (p != null && !p.isEmpty() && !parts.contains(p)) parts.add(p);
        }
        return String.join(" > ", parts);
    }
}
