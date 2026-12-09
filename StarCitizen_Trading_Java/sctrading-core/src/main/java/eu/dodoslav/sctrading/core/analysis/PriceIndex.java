package eu.dodoslav.sctrading.core.analysis;

import com.google.gson.Gson;
import eu.dodoslav.sctrading.core.market.MarketSnapshot;
import eu.dodoslav.sctrading.core.model.PriceQuote;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A compact price table for the browser.
 *
 * The planner tools let the user rearrange stops and re-filter repeatedly;
 * doing that over the network would be a round trip per keystroke, so the
 * whole table is sent once and the arithmetic happens client side. Field
 * names are single letters because this ships to every visitor.
 */
public final class PriceIndex {

    private static final Gson GSON = new Gson();

    private PriceIndex() {}

    /** One terminal's offers. `b` = can buy here, `s` = can sell here. */
    private record Entry(String n, String sys, String planet,
                         Map<String, double[]> b, Map<String, double[]> s) {}

    /**
     * @param withLocation include system and planet, which the destination
     *                     filters need and the chain planner does not
     */
    public static String toJson(MarketSnapshot market, boolean withLocation) {
        Map<String, Entry> index = new LinkedHashMap<>();

        for (PriceQuote quote : market.quotes()) {
            Entry entry = index.computeIfAbsent(quote.terminal().label(), label ->
                    new Entry(quote.terminal().name(),
                            withLocation ? quote.terminal().location().system() : null,
                            withLocation ? quote.terminal().location().planet() : null,
                            new LinkedHashMap<>(), new LinkedHashMap<>()));

            // [price, current stock, capacity] — enough for the client to
            // show a quantity and cap a trade without another request.
            if (quote.buyable() && quote.buyPriceAvg() > 0) {
                entry.b().put(quote.commodity(), new double[]{
                        quote.buyPriceAvg(), quote.buyStock(),
                        market.buySideStock(quote).capacity()});
            }
            if (quote.sellable() && quote.sellPriceAvg() > 0) {
                entry.s().put(quote.commodity(), new double[]{
                        quote.sellPriceAvg(), quote.sellStock(),
                        market.sellSideStock(quote).capacity()});
            }
        }

        // Terminals with nothing to trade would only pad the payload.
        index.values().removeIf(e -> e.b().isEmpty() && e.s().isEmpty());
        return GSON.toJson(index);
    }

    /** Terminal labels for the pickers, sorted. */
    public static List<String> terminalLabels(MarketSnapshot market) {
        List<String> labels = new ArrayList<>(
                market.quotes().stream().map(q -> q.terminal().label()).distinct().toList());
        labels.sort(String::compareTo);
        return labels;
    }
}
