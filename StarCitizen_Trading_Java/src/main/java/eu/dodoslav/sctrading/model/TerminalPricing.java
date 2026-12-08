package eu.dodoslav.sctrading.model;

/**
 * One terminal's pricing for a commodity, on a single side of the trade.
 * Which side it represents is carried by the map it lives in
 * (TradingService.generateSellData vs generateBuyData), so the fields are
 * named neutrally rather than duplicated per side.
 *
 * A value of 0 for price/scu means "absent" — the view renders '-'.
 */
public class TerminalPricing {

    public final String terminalName;
    public final String containerSizes;
    public final String locationDetail;
    public final double price;
    public final double priceAvg;
    public final long scu;
    public final long scuAvg;
    public final long scuMax;
    public final boolean scuMaxIsEstimate;
    public final int status;
    public final long dateModified;
    public final int idTerminal;
    public final int idCommodity;

    public TerminalPricing(String terminalName, String containerSizes, String locationDetail,
                           double price, double priceAvg, long scu, long scuAvg,
                           long scuMax, boolean scuMaxIsEstimate, int status, long dateModified,
                           int idTerminal, int idCommodity) {
        this.terminalName = terminalName;
        this.containerSizes = containerSizes;
        this.locationDetail = locationDetail;
        this.price = price;
        this.priceAvg = priceAvg;
        this.scu = scu;
        this.scuAvg = scuAvg;
        this.scuMax = scuMax;
        this.scuMaxIsEstimate = scuMaxIsEstimate;
        this.status = status;
        this.dateModified = dateModified;
        this.idTerminal = idTerminal;
        this.idCommodity = idCommodity;
    }
}
