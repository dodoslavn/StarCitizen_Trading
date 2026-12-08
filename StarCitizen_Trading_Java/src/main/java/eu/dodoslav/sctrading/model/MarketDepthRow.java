package eu.dodoslav.sctrading.model;

/** Result of TradingService.generateMarketDepth, one row per commodity. */
public class MarketDepthRow {

    public final String commodity;
    public final long buyCurrent;
    public final long buyMax;
    public final int buyTerminals;
    public final long sellCurrent;
    public final long sellMax;
    public final int sellTerminals;
    public final double bestBuy;
    public final double bestSellPrice;
    public final double margin;
    public final long tradeableCurrent;
    public final long tradeableMax;
    public final double potentialCurrent;
    public final double potentialMax;

    public MarketDepthRow(String commodity, long buyCurrent, long buyMax, int buyTerminals,
                          long sellCurrent, long sellMax, int sellTerminals,
                          double bestBuy, double bestSellPrice, double margin,
                          long tradeableCurrent, long tradeableMax,
                          double potentialCurrent, double potentialMax) {
        this.commodity = commodity;
        this.buyCurrent = buyCurrent;
        this.buyMax = buyMax;
        this.buyTerminals = buyTerminals;
        this.sellCurrent = sellCurrent;
        this.sellMax = sellMax;
        this.sellTerminals = sellTerminals;
        this.bestBuy = bestBuy;
        this.bestSellPrice = bestSellPrice;
        this.margin = margin;
        this.tradeableCurrent = tradeableCurrent;
        this.tradeableMax = tradeableMax;
        this.potentialCurrent = potentialCurrent;
        this.potentialMax = potentialMax;
    }
}
