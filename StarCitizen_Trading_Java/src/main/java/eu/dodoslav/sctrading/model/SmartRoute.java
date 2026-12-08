package eu.dodoslav.sctrading.model;

/** Result of TradingService.calculateSmartRoutes — ranked by aUEC/hour by default. */
public class SmartRoute {

    public final String commodity;
    public final String buyTerminal;
    public final String buyCode;
    public final String buySystem;
    public final String sellTerminal;
    public final String sellCode;
    public final String sellSystem;
    public final double priceDelta;
    public final long amount;
    public final double rawProfit;
    public final double confidence;
    public final double discountedProfit;
    public final double investment;
    public final double roi;
    public final double tripTimeMin;
    public final double survival;
    public final double expectedProfit;
    public final double capitalAtRisk;
    public final double perHour;

    public SmartRoute(String commodity, String buyTerminal, String buyCode, String buySystem,
                      String sellTerminal, String sellCode, String sellSystem,
                      double priceDelta, long amount, double rawProfit, double confidence,
                      double discountedProfit, double investment, double roi, double tripTimeMin,
                      double survival, double expectedProfit, double capitalAtRisk, double perHour) {
        this.commodity = commodity;
        this.buyTerminal = buyTerminal;
        this.buyCode = buyCode;
        this.buySystem = buySystem;
        this.sellTerminal = sellTerminal;
        this.sellCode = sellCode;
        this.sellSystem = sellSystem;
        this.priceDelta = priceDelta;
        this.amount = amount;
        this.rawProfit = rawProfit;
        this.confidence = confidence;
        this.discountedProfit = discountedProfit;
        this.investment = investment;
        this.roi = roi;
        this.tripTimeMin = tripTimeMin;
        this.survival = survival;
        this.expectedProfit = expectedProfit;
        this.capitalAtRisk = capitalAtRisk;
        this.perHour = perHour;
    }
}
