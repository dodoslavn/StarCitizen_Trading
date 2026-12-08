package eu.dodoslav.sctrading.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import eu.dodoslav.sctrading.cache.DataCache;
import eu.dodoslav.sctrading.config.AppConfig;
import eu.dodoslav.sctrading.model.CommodityPrice;
import eu.dodoslav.sctrading.model.InitEntry;
import eu.dodoslav.sctrading.model.SolarSystem;
import eu.dodoslav.sctrading.model.TerminalMeta;
import eu.dodoslav.sctrading.model.Vehicle;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.*;

@Service
public class DataRefreshService {

    private static final Logger log = LoggerFactory.getLogger(DataRefreshService.class);

    private final DataCache cache;
    private final UexApiService api;
    private final AppConfig config;
    private final ObjectMapper objectMapper;

    public DataRefreshService(DataCache cache, UexApiService api, AppConfig config, ObjectMapper objectMapper) {
        this.cache = cache;
        this.api = api;
        this.config = config;
        this.objectMapper = objectMapper;
    }

    @PostConstruct
    public void initialize() {
        log.info("Initializing application data...");
        try {
            String version = fetchGameVersion();
            cache.setGameVersion(version);
            log.info("Live game version: {}", version != null ? version : "unknown");

            fetchMaxInventory();
            loadTerminalDistances();
            initSystemsAndTerminals();
            refreshPrices();

            log.info("Initial data loaded successfully");
        } catch (Exception e) {
            log.error("Failed to initialize data — server will continue but data may be unavailable", e);
        }
    }

    @Scheduled(fixedRateString = "#{${sctrading.cache.refresh-interval-minutes} * 60000}")
    public void scheduledPriceRefresh() {
        log.debug("Running scheduled commodity price refresh");
        try {
            refreshPrices();
        } catch (Exception e) {
            log.error("Scheduled price refresh failed", e);
        }
    }

    @Scheduled(fixedRateString = "#{${sctrading.data.max-inventory-refresh-minutes} * 60000}")
    public void scheduledMaxInventoryRefresh() {
        log.debug("Running scheduled max inventory refresh");
        try {
            fetchMaxInventory();
        } catch (Exception e) {
            log.warn("Scheduled max inventory refresh failed: {}", e.getMessage());
        }
    }

    public void refreshPrices() throws IOException {
        log.info("Refreshing commodity prices from UEX API...");
        JsonNode resp = api.fetchPrices();
        JsonNode data = resp.get("data");

        if (data == null || !data.isArray()) {
            throw new IOException("Invalid price API response: missing data array");
        }

        List<CommodityPrice> prices = new ArrayList<>();
        for (JsonNode item : data) {
            CommodityPrice p = objectMapper.treeToValue(item, CommodityPrice.class);
            normalizePriceItem(p);
            prices.add(p);
        }

        cache.setPrices(prices);
        log.info("Prices refreshed ({} entries)", prices.size());
    }

    private void normalizePriceItem(CommodityPrice p) {
        p.priceBuy = Math.max(0, p.priceBuy);
        p.priceBuyAvg = Math.max(0, p.priceBuyAvg);
        p.priceSell = Math.max(0, p.priceSell);
        p.priceSellAvg = Math.max(0, p.priceSellAvg);
        p.scuBuy = Math.max(0, p.scuBuy);
        p.scuBuyAvg = Math.max(0, p.scuBuyAvg);
        p.scuSellStock = Math.max(0, p.scuSellStock);
        p.scuSellStockAvg = Math.max(0, p.scuSellStockAvg);
        p.scuSell = Math.max(0, p.scuSell);
        p.scuSellAvg = Math.max(0, p.scuSellAvg);
    }

    private String fetchGameVersion() {
        try {
            JsonNode resp = api.fetchGameVersion();
            JsonNode live = resp.path("data").path("live");
            return live.isTextual() ? live.asText() : null;
        } catch (Exception e) {
            log.warn("Failed to fetch game version: {}", e.getMessage());
            return null;
        }
    }

    private void initSystemsAndTerminals() throws IOException {
        log.info("Fetching systems and terminals...");
        JsonNode systemsResp = api.fetchSolarSystems();
        JsonNode terminalsResp = api.fetchTerminals();

        Map<Integer, SolarSystem> systems = new HashMap<>();
        for (JsonNode n : systemsResp.path("data")) {
            SolarSystem s = objectMapper.treeToValue(n, SolarSystem.class);
            if (s.id > 0 && s.name != null && s.code != null) {
                systems.put(s.id, s);
            }
        }

        Map<String, InitEntry> initData = new LinkedHashMap<>();
        for (JsonNode n : terminalsResp.path("data")) {
            TerminalMeta t = objectMapper.treeToValue(n, TerminalMeta.class);
            if (t.nickname == null || t.idStarSystem == 0) continue;
            SolarSystem sys = systems.get(t.idStarSystem);
            if (sys == null) continue;
            initData.put(t.nickname, new InitEntry(sys, t));
        }

        cache.setInitData(initData);
        log.info("Loaded {} terminal entries", initData.size());

        try {
            JsonNode vehiclesResp = api.fetchVehicles();
            List<Vehicle> vehicles = new ArrayList<>();
            for (JsonNode n : vehiclesResp.path("data")) {
                Vehicle v = objectMapper.treeToValue(n, Vehicle.class);
                if (v.isSpaceship && v.isQuantumCapable && v.scu > 0) {
                    vehicles.add(v);
                }
            }
            vehicles.sort(Comparator.comparingInt(v -> v.scu));
            cache.setVehicles(vehicles);
            log.info("Loaded {} vehicles", vehicles.size());
        } catch (Exception e) {
            log.warn("Failed to fetch vehicles, smart routes will show unconstrained: {}", e.getMessage());
        }
    }

    private void fetchMaxInventory() {
        String url = config.getData().getMaxInventoryUrl();
        log.debug("Fetching max inventory from {}", url);
        try {
            HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .build();
            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(15))
                .GET()
                .build();
            HttpResponse<String> resp = client.send(request, HttpResponse.BodyHandlers.ofString());

            if (resp.statusCode() != 200) {
                log.warn("Max inventory fetch returned HTTP {}", resp.statusCode());
                return;
            }

            JsonNode root = objectMapper.readTree(resp.body());
            String remoteVersion = root.path("gameVersion").asText(null);
            String currentVersion = cache.getGameVersion();

            if (currentVersion != null && remoteVersion != null && !remoteVersion.equals(currentVersion)) {
                log.warn("Max inventory is from game version {}, current is {} — skipping", remoteVersion, currentVersion);
                return;
            }

            JsonNode dataNode = root.path("data");
            Map<String, Map<String, Integer>> data = objectMapper.convertValue(
                dataNode, new TypeReference<Map<String, Map<String, Integer>>>() {});
            cache.importConfirmedMax(data);

            log.info("Loaded max inventory from {} ({} pairs)", url, data.size());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("Max inventory fetch interrupted");
        } catch (Exception e) {
            log.warn("Max inventory fetch failed: {}", e.getMessage());
        }
    }

    private void loadTerminalDistances() {
        try (InputStream is = getClass().getResourceAsStream("/terminals_distances.json")) {
            if (is == null) {
                log.info("No terminals_distances.json found in classpath, smart routes will use time heuristic");
                return;
            }
            JsonNode root = objectMapper.readTree(is);
            JsonNode dataNode = root.path("data");
            Map<String, Double> distances = objectMapper.convertValue(
                dataNode, new TypeReference<Map<String, Double>>() {});
            cache.setTerminalDistances(distances);
            log.info("Loaded {} terminal distances", distances.size());
        } catch (Exception e) {
            log.warn("Failed to load terminal distances: {}", e.getMessage());
        }
    }
}
