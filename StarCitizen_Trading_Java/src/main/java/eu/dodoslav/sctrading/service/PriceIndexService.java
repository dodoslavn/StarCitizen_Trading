package eu.dodoslav.sctrading.service;

import eu.dodoslav.sctrading.cache.DataCache;
import eu.dodoslav.sctrading.model.CommodityPrice;
import eu.dodoslav.sctrading.model.InitEntry;
import eu.dodoslav.sctrading.util.Formatters;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Compact price index embedded into the Chain Route Planner and Best From
 * Here pages, which do all of their computation in the browser.
 *
 * Shape (keys kept short — this ships to every client):
 *   index["(ST) Area 18"] = {
 *     b: { "Aluminum": { p, cur, scu, max } },   // player CAN BUY here
 *     s: { "Aluminum": { p, cur, scu, max } },   // player CAN SELL here
 *     sys, planet                                // location pages only
 *   }
 */
@Service
public class PriceIndexService {

    private final DataCache cache;

    public PriceIndexService(DataCache cache) {
        this.cache = cache;
    }

    public Map<String, Object> build(boolean withLocation) {
        Map<String, Object> index = new LinkedHashMap<>();

        for (CommodityPrice item : cache.getPrices()) {
            if (item.terminalName == null || item.commodityName == null) continue;

            InitEntry meta = cache.getInitEntry(item.terminalName);
            String code = meta != null && meta.systemCode != null ? meta.systemCode : "?";
            String key = "(" + code + ") " + item.terminalName;

            @SuppressWarnings("unchecked")
            Map<String, Object> entry = (Map<String, Object>) index.computeIfAbsent(key, k -> {
                Map<String, Object> e = new LinkedHashMap<>();
                e.put("b", new LinkedHashMap<String, Object>());
                e.put("s", new LinkedHashMap<String, Object>());
                if (withLocation) {
                    e.put("sys", meta != null && meta.systemName != null ? meta.systemName : "");
                    e.put("planet", meta != null && meta.planetName != null ? meta.planetName : "");
                }
                return e;
            });

            if (item.priceBuyAvg > 0) {
                side(entry, "b").put(item.commodityName,
                    quote(item.priceBuyAvg, item.scuBuy, item.scuBuyAvg,
                        Formatters.estimateMaxInventory(item.scuBuyAvg, item.statusBuy)));
            }
            if (item.priceSellAvg > 0) {
                side(entry, "s").put(item.commodityName,
                    quote(item.priceSellAvg, item.scuSellStock, item.scuSellStockAvg,
                        Formatters.estimateMaxInventory(item.scuSellStockAvg, item.statusSell)));
            }
        }

        return index;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> side(Map<String, Object> entry, String key) {
        return (Map<String, Object>) entry.get(key);
    }

    private static Map<String, Object> quote(double price, long current, long avg, long max) {
        Map<String, Object> q = new LinkedHashMap<>();
        q.put("p", price);
        q.put("cur", current);
        q.put("scu", avg);
        q.put("max", max);
        return q;
    }

    /** Terminal names for the datalist dropdowns, sorted. */
    public List<String> terminalNames(Map<String, Object> index) {
        List<String> names = new ArrayList<>(index.keySet());
        names.sort(String::compareTo);
        return names;
    }
}
