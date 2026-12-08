package eu.dodoslav.sctrading.service;

import eu.dodoslav.sctrading.model.MarketDepthRow;
import eu.dodoslav.sctrading.util.Formatters;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Row rendering data for the sortable Market Depth table. */
@Service
public class MarketPageService {

    /** Only the outer edges get colour; the middle stays neutral. */
    private static final double EDGE = 0.15;
    private static final int[] NEUTRAL = {210, 210, 210};
    private static final int[] LOW = {204, 80, 80};
    private static final int[] HIGH = {80, 180, 100};

    public record Row(
        String commodity,
        String marginVal, String marginText, String marginColor,
        String profitPercVal, String profitPercText, String profitPercColor,
        String supplyColor, String buyCurrentVal, String buyCurrentText,
        String buyMaxVal, String buyMaxText, String supplyPercVal, String supplyPercText,
        String supplyCombined,
        String demandColor, String sellCurrentVal, String sellCurrentText,
        String sellMaxVal, String sellMaxText, String demandPercVal, String demandPercText,
        String demandCombined,
        String tradeableVal, String tradeableText, String tradeableColor,
        String potentialVal, String potentialText, String potentialColor) {}

    public List<Row> rows(List<MarketDepthRow> depth) {
        Map<String, Double> profitPerc = new HashMap<>();
        for (MarketDepthRow d : depth) {
            profitPerc.put(d.commodity, d.bestBuy > 0 ? d.margin / d.bestBuy * 100 : 0);
        }

        Map<String, Double> marginRank = rankFractions(depth, d -> d.margin);
        Map<String, Double> percRank = rankFractions(depth, d -> profitPerc.get(d.commodity));
        Map<String, Double> tradeRank = rankFractions(depth, d -> (double) d.tradeableCurrent);
        Map<String, Double> potRank = rankFractions(depth, d -> d.potentialCurrent);

        List<Row> rows = new ArrayList<>();
        for (MarketDepthRow d : depth) {
            Integer supplyPct = pct(d.buyCurrent, d.buyMax);
            Integer demandPct = pct(d.sellCurrent, d.sellMax);

            // Supply: high % = well stocked = green. Demand uses the same scale.
            String supplyColor = spectrumColor(supplyPct != null ? supplyPct / 100.0 : 0.5);
            String demandColor = spectrumColor(demandPct != null ? demandPct / 100.0 : 0.5);

            double pp = profitPerc.get(d.commodity);

            rows.add(new Row(
                d.commodity,
                trimNumber(d.margin), Formatters.readableNumber(d.margin),
                spectrumColor(marginRank.get(d.commodity)),
                String.format(Locale.US, "%.2f", pp), String.format(Locale.US, "%.1f", pp) + "%",
                spectrumColor(percRank.get(d.commodity)),
                supplyColor,
                String.valueOf(d.buyCurrent), Formatters.readableNumber(d.buyCurrent),
                String.valueOf(d.buyMax), Formatters.readableNumber(d.buyMax),
                String.valueOf(supplyPct != null ? supplyPct : -1),
                supplyPct != null ? supplyPct + "%" : "-",
                combined(d.buyCurrent, d.buyMax, supplyPct),
                demandColor,
                String.valueOf(d.sellCurrent), Formatters.readableNumber(d.sellCurrent),
                String.valueOf(d.sellMax), Formatters.readableNumber(d.sellMax),
                String.valueOf(demandPct != null ? demandPct : -1),
                demandPct != null ? demandPct + "%" : "-",
                combined(d.sellCurrent, d.sellMax, demandPct),
                String.valueOf(d.tradeableCurrent), Formatters.readableNumber(d.tradeableCurrent),
                spectrumColor(tradeRank.get(d.commodity)),
                trimNumber(d.potentialCurrent), Formatters.readableNumber(d.potentialCurrent),
                spectrumColor(potRank.get(d.commodity))));
        }
        return rows;
    }

    private static String combined(long current, long max, Integer percentage) {
        if (current <= 0) return "-";
        if (max <= 0) return Formatters.readableNumber(current);
        return Formatters.readableNumber(current) + " / " + Formatters.readableNumber(max)
            + (percentage != null ? " (" + percentage + "%)" : "");
    }

    private static Integer pct(long current, long max) {
        return max > 0 ? (int) Math.round((double) current / max * 100) : null;
    }

    /** Position of each commodity within the sorted range, 0..1. */
    private static Map<String, Double> rankFractions(List<MarketDepthRow> items,
                                                      java.util.function.ToDoubleFunction<MarketDepthRow> key) {
        List<MarketDepthRow> sorted = new ArrayList<>(items);
        sorted.sort(Comparator.comparingDouble(key));
        Map<String, Double> map = new HashMap<>();
        for (int i = 0; i < sorted.size(); i++) {
            map.put(sorted.get(i).commodity, sorted.size() > 1 ? i / (double) (sorted.size() - 1) : 0.5);
        }
        return map;
    }

    static String spectrumColor(double fraction) {
        int[] rgb;
        if (fraction <= EDGE) {
            double t = fraction / EDGE;
            rgb = blend(LOW, NEUTRAL, t);
        } else if (fraction >= 1 - EDGE) {
            double t = (fraction - (1 - EDGE)) / EDGE;
            rgb = blend(NEUTRAL, HIGH, t);
        } else {
            rgb = NEUTRAL;
        }
        return "rgb(" + rgb[0] + "," + rgb[1] + "," + rgb[2] + ")";
    }

    private static int[] blend(int[] from, int[] to, double t) {
        int[] out = new int[3];
        for (int i = 0; i < 3; i++) {
            out[i] = (int) Math.round(from[i] + (to[i] - from[i]) * t);
        }
        return out;
    }

    /** Raw numeric form for the data-val sort attribute. */
    private static String trimNumber(double v) {
        return v == Math.floor(v) && !Double.isInfinite(v)
            ? String.valueOf((long) v)
            : String.valueOf(v);
    }
}
