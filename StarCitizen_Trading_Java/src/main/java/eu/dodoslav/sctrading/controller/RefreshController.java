package eu.dodoslav.sctrading.controller;

import eu.dodoslav.sctrading.service.DataRefreshService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Manual data refresh, matching the Node app's /refresh endpoint. */
@RestController
public class RefreshController {

    private final DataRefreshService refreshService;

    public RefreshController(DataRefreshService refreshService) {
        this.refreshService = refreshService;
    }

    @GetMapping("/refresh")
    public String refresh() {
        try {
            refreshService.refreshPrices();
            return "Data refresh triggered";
        } catch (Exception e) {
            return "Refresh failed: " + e.getMessage();
        }
    }
}
