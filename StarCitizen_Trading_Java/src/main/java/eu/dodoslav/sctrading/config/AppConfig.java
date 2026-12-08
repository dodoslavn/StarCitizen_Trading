package eu.dodoslav.sctrading.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@ConfigurationProperties(prefix = "sctrading")
public class AppConfig {

    private Api api = new Api();
    private Cache cache = new Cache();
    private Data data = new Data();

    public Api getApi() { return api; }
    public void setApi(Api api) { this.api = api; }

    public Cache getCache() { return cache; }
    public void setCache(Cache cache) { this.cache = cache; }

    public Data getData() { return data; }
    public void setData(Data data) { this.data = data; }

    public static class Api {
        private String baseUrl = "https://api.uexcorp.space/2.0";
        private Map<String, String> endpoints = Map.of(
            "prices-all", "/commodities_prices_all",
            "prices-history", "/commodities_prices_history",
            "game-versions", "/game_versions",
            "solar-systems", "/star_systems",
            "terminals", "/terminals",
            "vehicles", "/vehicles",
            "terminal-distances", "/terminals_distances"
        );
        private int timeoutMs = 10000;
        private int retries = 3;

        public String getBaseUrl() { return baseUrl; }
        public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }

        public Map<String, String> getEndpoints() { return endpoints; }
        public void setEndpoints(Map<String, String> endpoints) { this.endpoints = endpoints; }

        public int getTimeoutMs() { return timeoutMs; }
        public void setTimeoutMs(int timeoutMs) { this.timeoutMs = timeoutMs; }

        public int getRetries() { return retries; }
        public void setRetries(int retries) { this.retries = retries; }

        public String buildUrl(String endpointKey) {
            return baseUrl + endpoints.getOrDefault(endpointKey, "");
        }
    }

    public static class Cache {
        private int refreshIntervalMinutes = 1;
        private int staleAfterMinutes = 1440;
        private int veryStaleAfterMinutes = 4320;

        public int getRefreshIntervalMinutes() { return refreshIntervalMinutes; }
        public void setRefreshIntervalMinutes(int v) { this.refreshIntervalMinutes = v; }

        public int getStaleAfterMinutes() { return staleAfterMinutes; }
        public void setStaleAfterMinutes(int v) { this.staleAfterMinutes = v; }

        public int getVeryStaleAfterMinutes() { return veryStaleAfterMinutes; }
        public void setVeryStaleAfterMinutes(int v) { this.veryStaleAfterMinutes = v; }
    }

    public static class Data {
        private String maxInventoryUrl = "https://scpages.github.io/trading_data/data/max_inventory.json";
        private int maxInventoryRefreshMinutes = 30;

        public String getMaxInventoryUrl() { return maxInventoryUrl; }
        public void setMaxInventoryUrl(String v) { this.maxInventoryUrl = v; }

        public int getMaxInventoryRefreshMinutes() { return maxInventoryRefreshMinutes; }
        public void setMaxInventoryRefreshMinutes(int v) { this.maxInventoryRefreshMinutes = v; }
    }
}
