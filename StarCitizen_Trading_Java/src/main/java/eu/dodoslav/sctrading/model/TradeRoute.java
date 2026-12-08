package eu.dodoslav.sctrading.model;

/** Result of TradingService.calculateBestRoutes (legacy simple profit ranking). */
public class TradeRoute {

    public final String commodity;
    public final double profit;
    public final double profitPerScu;
    public final double investment;
    public final long amount;
    public final String buyLocation;
    public final String buySystem;
    public final String sellLocation;
    public final String sellSystem;
    public final double buyPrice;
    public final double sellPrice;

    public TradeRoute(String commodity, double profit, double profitPerScu, double investment,
                      long amount, String buyLocation, String buySystem,
                      String sellLocation, String sellSystem, double buyPrice, double sellPrice) {
        this.commodity = commodity;
        this.profit = profit;
        this.profitPerScu = profitPerScu;
        this.investment = investment;
        this.amount = amount;
        this.buyLocation = buyLocation;
        this.buySystem = buySystem;
        this.sellLocation = sellLocation;
        this.sellSystem = sellSystem;
        this.buyPrice = buyPrice;
        this.sellPrice = sellPrice;
    }
}
