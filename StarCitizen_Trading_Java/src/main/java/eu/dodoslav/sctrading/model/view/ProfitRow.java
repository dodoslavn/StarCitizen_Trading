package eu.dodoslav.sctrading.model.view;

/**
 * One row in a side profit panel. The "real" figures come from terminals that
 * actually report stock; they fall back to the "-" placeholder when the best
 * real pairing would be a loss.
 */
public class ProfitRow {

    public final String commodity;
    public final String anchorId;
    public final double uec;
    public final String uecText;
    public final String uecRealText;
    public final double perc;
    public final String percText;
    public final String percRealText;

    public ProfitRow(String commodity, double uec, String uecText, String uecRealText,
                     double perc, String percText, String percRealText) {
        this.commodity = commodity;
        this.anchorId = "comm-" + commodity;
        this.uec = uec;
        this.uecText = uecText;
        this.uecRealText = uecRealText;
        this.perc = perc;
        this.percText = percText;
        this.percRealText = percRealText;
    }
}
