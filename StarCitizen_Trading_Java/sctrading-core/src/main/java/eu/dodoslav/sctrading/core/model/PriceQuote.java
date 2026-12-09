package eu.dodoslav.sctrading.core.model;

/**
 * One commodity's prices at one terminal.
 *
 * UEX names these fields from the *player's* point of view, which is the
 * single easiest thing to get wrong here:
 *   buyPrice  / buyStock      — the player buys, so this is the player's COST
 *   sellPrice / sellStock     — the player sells, so this is the player's REVENUE
 * Profit is therefore sellPrice - buyPrice. It only looks inverted if you
 * read the names as the terminal's side of the trade.
 *
 * SCU figures are long because real UEX values exceed int range.
 */
public record PriceQuote(
        int commodityId,
        String commodity,
        Terminal terminal,
        String containerSizes,

        double buyPrice,
        double buyPriceAvg,
        long buyStock,
        long buyStockAvg,
        int buyStatus,

        double sellPrice,
        double sellPriceAvg,
        long sellStock,
        long sellStockAvg,
        int sellStatus,

        long updatedAt) {

    public boolean sellable() { return sellPrice > 0; }
    public boolean buyable()  { return buyPrice > 0; }

    /** Identity of a commodity/terminal pair, used to key observed maxima. */
    public String pairKey() {
        return commodityId + "_" + terminal.id();
    }
}
