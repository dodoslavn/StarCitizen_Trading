package eu.dodoslav.sctrading.controller;

import eu.dodoslav.sctrading.cache.DataCache;
import eu.dodoslav.sctrading.service.DataRefreshService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
public class DebugController {

    private final DataCache cache;
    private final DataRefreshService refreshService;

    public DebugController(DataCache cache, DataRefreshService refreshService) {
        this.cache = cache;
        this.refreshService = refreshService;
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
