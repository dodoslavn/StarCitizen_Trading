package eu.dodoslav.sctrading.controller;

import eu.dodoslav.sctrading.cache.DataCache;
import eu.dodoslav.sctrading.service.MainPageService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class MainController {

    private final DataCache cache;
    private final MainPageService mainPage;

    public MainController(DataCache cache, MainPageService mainPage) {
        this.cache = cache;
        this.mainPage = mainPage;
    }

    @GetMapping("/")
    public String index(Model model) {
        if (!cache.hasData()) return "loading";

        MainPageService.MainPage page = mainPage.build();
        model.addAttribute("commodities", page.commodities());
        model.addAttribute("byUec", page.byUec());
        model.addAttribute("byPerc", page.byPerc());
        return "main";
    }
}
