package eu.dodoslav.sctrading.core.analysis;

import eu.dodoslav.sctrading.core.model.Terminal;

/**
 * One buy-here sell-there opportunity, already costed.
 *
 * `profit` is the raw margin for the quantity; `expectedProfit` discounts it
 * for how old the underlying quotes are and for the chance of not surviving
 * the trip. Ranking on expected profit per hour is what stops a stale,
 * dangerous, slow route from topping the list on paper.
 */
public record TradeRoute(
        String commodity,
        Terminal buyAt,
        Terminal sellAt,
        double buyPrice,
        double sellPrice,
        long quantityScu,
        double investment,
        double profit,
        DataConfidence confidence,
        double survival,
        double tripMinutes) {

    public double marginPerScu() {
        return sellPrice - buyPrice;
    }

    public double roiPercent() {
        return buyPrice > 0 ? marginPerScu() / buyPrice * 100 : 0;
    }

    /** Profit after discounting for data age and route risk. */
    public double expectedProfit() {
        return profit * confidence.multiplier() * survival;
    }

    public double profitPerHour() {
        return tripMinutes > 0 ? expectedProfit() / (tripMinutes / 60.0) : 0;
    }

    /** Capital you stand to lose if the run goes wrong. */
    public double capitalAtRisk() {
        return investment * (1 - survival);
    }

    public RiskModel.Band riskBand() {
        return RiskModel.band(survival);
    }

    public boolean crossesSystems() {
        return !java.util.Objects.equals(
                buyAt.location().system(), sellAt.location().system());
    }
}
