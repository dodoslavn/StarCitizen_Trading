package eu.dodoslav.sctrading.controller;

import eu.dodoslav.sctrading.service.TradingService;
import eu.dodoslav.sctrading.service.VersionService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AboutController {

    private final VersionService versionService;
    private final TradingService trading;

    public AboutController(VersionService versionService, TradingService trading) {
        this.versionService = versionService;
        this.trading = trading;
    }

    @GetMapping("/about")
    public String about(Model model) {
        model.addAttribute("version", versionService.getVersion());
        model.addAttribute("coverage", trading.maxInventoryCoveragePercent());
        return "about";
    }
}
