package eu.dodoslav.sctrading.model.view;

import java.util.List;

/**
 * One commodity's table on the main page. Presentation-only — all the
 * conditional logic (row tinting, max-capacity flooring, depth cell colours)
 * is resolved here so the template stays declarative.
 */
public class CommodityView {

    public final String name;
    public final String anchorId;
    public final String profitText;
    public final List<TerminalRow> sellRows;
    public final List<TerminalRow> buyRows;
    public final BestRoutes bestRoutes;
    public final Depth depth;

    public CommodityView(String name, String profitText, List<TerminalRow> sellRows,
                         List<TerminalRow> buyRows, BestRoutes bestRoutes, Depth depth) {
        this.name = name;
        this.anchorId = "comm-" + name;
        this.profitText = profitText;
        this.sellRows = sellRows;
        this.buyRows = buyRows;
        this.bestRoutes = bestRoutes;
        this.depth = depth;
    }

    /** A terminal row inside the buy or sell sub-table. */
    public static class TerminalRow {
        public final String terminalName;
        public final String locationDetail;
        public final String tooltip;
        public final String rowClass;
        public final String priceText;
        public final String stockText;
        public final String maxTitle;

        public TerminalRow(String terminalName, String locationDetail, String tooltip,
                           String rowClass, String priceText, String stockText, String maxTitle) {
            this.terminalName = terminalName;
            this.locationDetail = locationDetail;
            this.tooltip = tooltip;
            this.rowClass = rowClass;
            this.priceText = priceText;
            this.stockText = stockText;
            this.maxTitle = maxTitle;
        }
    }

    /** The two best-route summary lines: latest reported data, and averages. */
    public static class BestRoutes {
        public final RouteLine latest;
        public final RouteLine average;

        public BestRoutes(RouteLine latest, RouteLine average) {
            this.latest = latest;
            this.average = average;
        }
    }

    public static class RouteLine {
        public final String buyLabel;
        public final String sellLabel;
        public final String profitText;
        public final String amountText;
        public final String investmentText;

        public RouteLine(String buyLabel, String sellLabel, String profitText,
                         String amountText, String investmentText) {
            this.buyLabel = buyLabel;
            this.sellLabel = sellLabel;
            this.profitText = profitText;
            this.amountText = amountText;
            this.investmentText = investmentText;
        }
    }

    /** Market-depth summary row: four value cells each with a percentage cell. */
    public static class Depth {
        public final String demandTitle;
        public final String supplyTitle;
        public final String tradeableTitle;
        public final String potentialTitle;
        public final Cell demand;
        public final Cell supply;
        public final Cell tradeable;
        public final Cell potential;

        public Depth(String demandTitle, String supplyTitle, String tradeableTitle,
                     String potentialTitle, Cell demand, Cell supply, Cell tradeable, Cell potential) {
            this.demandTitle = demandTitle;
            this.supplyTitle = supplyTitle;
            this.tradeableTitle = tradeableTitle;
            this.potentialTitle = potentialTitle;
            this.demand = demand;
            this.supply = supply;
            this.tradeable = tradeable;
            this.potential = potential;
        }
    }

    /** `pct` is null when max is unknown — the template renders an empty cell. */
    public static class Cell {
        public final String valueText;
        public final String valueColor;
        public final Integer pct;
        public final String pctColor;

        public Cell(String valueText, String valueColor, Integer pct, String pctColor) {
            this.valueText = valueText;
            this.valueColor = valueColor;
            this.pct = pct;
            this.pctColor = pctColor;
        }
    }
}
