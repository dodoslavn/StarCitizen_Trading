package eu.dodoslav.sctrading.core.market;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import eu.dodoslav.sctrading.core.config.Settings;
import eu.dodoslav.sctrading.core.model.PriceQuote;
import eu.dodoslav.sctrading.core.model.Ship;
import eu.dodoslav.sctrading.core.model.Terminal;
import eu.dodoslav.sctrading.core.uex.UexClient;
import eu.dodoslav.sctrading.core.uex.UexMapper;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Owns the market data: holds the current snapshot and keeps it fresh.
 *
 * Reference data (terminals, systems, ships) changes on game patches, prices
 * every minute, and observed capacities a few times a day — so each is on its
 * own schedule rather than refetching everything on the fastest one.
 *
 * Lifecycle is explicit ({@link #start()} / {@link #stop()}) so the web layer
 * can tie it to the servlet context without this class knowing what a servlet
 * is.
 */
public final class MarketService {

    private static final Logger log = Logger.getLogger(MarketService.class.getName());

    private final Settings settings;
    private final UexClient uex;

    private final AtomicReference<MarketSnapshot> snapshot = new AtomicReference<>(MarketSnapshot.EMPTY);

    /** Reference data survives a failed price refresh, so it is held separately. */
    private volatile Map<String, Terminal> terminals = Map.of();
    private volatile List<Ship> ships = List.of();
    private volatile Map<String, Long> sellCapacity = Map.of();
    private volatile Map<String, Long> buyCapacity = Map.of();
    private volatile Map<String, Double> distances = Map.of();
    private volatile String gameVersion;

    private ScheduledExecutorService scheduler;

    public MarketService(Settings settings, UexClient uex) {
        this.settings = settings;
        this.uex = uex;
    }

    public MarketSnapshot snapshot() {
        return snapshot.get();
    }

    /** Loads bundled data, then starts the refresh schedules. Non-blocking. */
    public void start() {
        distances = loadBundledDistances();

        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "sctrading-market-refresh");
            t.setDaemon(true);   // never hold up a Tomcat shutdown
            return t;
        });

        // Reference data first; prices are useless without terminals to place them.
        scheduler.execute(() -> {
            refreshReferenceData();
            refreshCapacities();
            refreshPrices();
        });

        scheduler.scheduleWithFixedDelay(this::refreshPrices,
                settings.priceRefresh().toMillis(), settings.priceRefresh().toMillis(), TimeUnit.MILLISECONDS);
        scheduler.scheduleWithFixedDelay(this::refreshReferenceData,
                settings.referenceRefresh().toMillis(), settings.referenceRefresh().toMillis(), TimeUnit.MILLISECONDS);
        scheduler.scheduleWithFixedDelay(this::refreshCapacities,
                settings.capacityRefresh().toMillis(), settings.capacityRefresh().toMillis(), TimeUnit.MILLISECONDS);
    }

    public void stop() {
        if (scheduler == null) return;
        scheduler.shutdownNow();
        try {
            if (!scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                log.warning("Refresh scheduler did not stop within 5s");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** Refetches prices now. Returns false if UEX could not be reached. */
    public boolean refreshPrices() {
        if (terminals.isEmpty() && !refreshReferenceData()) return false;
        try {
            List<PriceQuote> quotes = UexMapper.quotes(uex.prices(), terminals);
            snapshot.set(new MarketSnapshot(quotes, ships, sellCapacity, buyCapacity,
                    distances, gameVersion, Instant.now()));
            log.info("Prices refreshed: " + quotes.size() + " quotes");
            return true;
        } catch (IOException | RuntimeException e) {
            log.log(Level.WARNING, "Price refresh failed", e);
            return false;
        }
    }

    private boolean refreshReferenceData() {
        try {
            Map<Integer, String[]> systems = UexMapper.systems(uex.starSystems());
            Map<String, Terminal> loaded = UexMapper.terminals(uex.terminals(), systems);
            if (loaded.isEmpty()) {
                log.warning("UEX returned no terminals; keeping previous reference data");
                return false;
            }
            terminals = loaded;
            gameVersion = uex.liveGameVersion();
            log.info("Reference data refreshed: " + loaded.size() + " terminals");
        } catch (IOException | RuntimeException e) {
            log.log(Level.WARNING, "Terminal refresh failed", e);
            return false;
        }

        // Ships only drive the route planner's filters; losing them must not
        // take the whole refresh down with it.
        try {
            ships = UexMapper.ships(uex.vehicles());
            log.info("Ships refreshed: " + ships.size());
        } catch (IOException | RuntimeException e) {
            log.warning("Ship refresh failed, route filters will be unconstrained: " + e.getMessage());
        }
        return true;
    }

    /**
     * Capacities come from a file a scheduled job publishes elsewhere; this
     * application only ever reads it. A mismatched game version is discarded
     * because a patch can move terminals and resize their holds.
     */
    private void refreshCapacities() {
        String url = settings.capacityUrl();
        try {
            JsonObject body = uex.getJson(url);

            String fileVersion = body.has("gameVersion") && !body.get("gameVersion").isJsonNull()
                    ? body.get("gameVersion").getAsString() : null;
            if (gameVersion != null && fileVersion != null && !fileVersion.equals(gameVersion)) {
                log.warning("Capacity data is for game " + fileVersion + ", live is "
                        + gameVersion + "; ignoring");
                return;
            }

            JsonElement data = body.get("data");
            if (data == null || !data.isJsonObject()) return;

            Map<String, Long> sell = new HashMap<>();
            Map<String, Long> buy = new HashMap<>();
            for (Map.Entry<String, JsonElement> pair : data.getAsJsonObject().entrySet()) {
                if (!pair.getValue().isJsonObject()) continue;
                JsonObject sides = pair.getValue().getAsJsonObject();
                readSide(sides, "sell", pair.getKey(), sell);
                readSide(sides, "buy", pair.getKey(), buy);
            }
            sellCapacity = Map.copyOf(sell);
            buyCapacity = Map.copyOf(buy);
            log.info("Capacities refreshed: " + sell.size() + " sell, " + buy.size() + " buy");

        } catch (IOException | RuntimeException e) {
            log.warning("Capacity refresh failed, falling back to estimates: " + e.getMessage());
        }
    }

    private static void readSide(JsonObject sides, String side, String key, Map<String, Long> into) {
        JsonElement value = sides.get(side);
        if (value == null || value.isJsonNull()) return;
        try {
            long scu = value.getAsLong();   // real values exceed int range
            if (scu > 0) into.put(key, scu);
        } catch (NumberFormatException ignored) {
            // a malformed entry should not discard the whole file
        }
    }

    /** Terminal-to-terminal distances, scanned offline and shipped in the jar. */
    private Map<String, Double> loadBundledDistances() {
        try (InputStream in = MarketService.class.getResourceAsStream("/terminal-distances.json")) {
            if (in == null) {
                log.info("No bundled distances; trip times will use the fallback heuristic");
                return Map.of();
            }
            JsonObject root = com.google.gson.JsonParser
                    .parseReader(new InputStreamReader(in, StandardCharsets.UTF_8))
                    .getAsJsonObject();
            JsonElement data = root.get("data");
            if (data == null || !data.isJsonObject()) return Map.of();

            Map<String, Double> loaded = new HashMap<>();
            for (Map.Entry<String, JsonElement> e : data.getAsJsonObject().entrySet()) {
                try {
                    loaded.put(e.getKey(), e.getValue().getAsDouble());
                } catch (NumberFormatException ignored) {
                    // skip the bad pair, keep the rest
                }
            }
            log.info("Loaded " + loaded.size() + " terminal distances");
            return Map.copyOf(loaded);
        } catch (IOException | RuntimeException e) {
            log.warning("Could not read bundled distances: " + e.getMessage());
            return Map.of();
        }
    }
}
