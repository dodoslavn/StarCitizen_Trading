package io.sctrading.web.servlet;

import io.sctrading.core.analysis.DataConfidence;
import io.sctrading.core.analysis.MarketDepth;
import io.sctrading.core.market.MarketSnapshot;
import io.sctrading.core.model.PriceQuote;
import io.sctrading.core.model.Ship;
import io.sctrading.core.model.StockLevel;
import io.sctrading.core.model.Terminal;
import io.sctrading.webcommon.BaseServlet;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@WebServlet(name = "desktop-commodity", urlPatterns = "/commodity")
public class CommodityServlet extends BaseServlet {

    public record TerminalRow(
            Terminal terminal,
            double price,
            long stockNow,
            long stockMax,
            DataConfidence confidence,
            long updatedAt) {

        public int fillPercent() {
            return stockMax > 0 ? (int) Math.round((double) stockNow / stockMax * 100) : -1;
        }
    }

    public record SweepSummary(
            long totalSupply,
            long totalDemand,
            double bestBuyPrice,
            double bestSellPrice,
            double sweepProfit,
            long sweepVolume,
            double investment) {

        public double margin() { return bestSellPrice - bestBuyPrice; }
    }

    public record SweepOverview(
            String commodity,
            double margin,
            long totalSupply,
            long totalDemand,
            int buyTerminals,
            int sellTerminals,
            long sweepVolume,
            double sweepProfit,
            double profitPerScu,
            double investment,
            int trips,
            double profitPerTrip) {
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        if (awaitingData(request, response)) return;

        MarketSnapshot market = snapshot();
        String system = nameParam(request, "system");
        String commodity = nameParam(request, "commodity");
        String shipSlug = slugParam(request, "ship");
        long wallet = longParam(request, "wallet", 0);
        String sysFilter = system.isEmpty() ? null : system;

        Ship ship = market.shipBySlug(shipSlug);

        if (!commodity.isEmpty()) {
            List<TerminalRow> buyTerminals = new ArrayList<>();
            List<TerminalRow> sellTerminals = new ArrayList<>();

            for (PriceQuote quote : market.quotes()) {
                if (!commodity.equals(quote.commodity())) continue;
                if (sysFilter != null && !sysFilter.equals(quote.terminal().location().system()))
                    continue;
                if (ship != null && !ship.canUse(quote.terminal())) continue;
                if (ship != null && !ship.boxesFit(quote.containerSizes())) continue;

                if (quote.buyable() && quote.buyStock() > 0) {
                    StockLevel stock = market.buySideStock(quote);
                    buyTerminals.add(new TerminalRow(
                            quote.terminal(), quote.buyPrice(),
                            stock.current(), stock.capacity(),
                            DataConfidence.of(quote.updatedAt()), quote.updatedAt()));
                }
                if (quote.sellable() && quote.sellStock() > 0) {
                    StockLevel stock = market.sellSideStock(quote);
                    sellTerminals.add(new TerminalRow(
                            quote.terminal(), quote.sellPrice(),
                            stock.current(), stock.capacity(),
                            DataConfidence.of(quote.updatedAt()), quote.updatedAt()));
                }
            }

            buyTerminals.sort(Comparator.comparingDouble(TerminalRow::price));
            sellTerminals.sort(Comparator.comparingDouble(TerminalRow::price).reversed());

            SweepSummary summary = calculateSweep(buyTerminals, sellTerminals, ship, wallet);

            request.setAttribute("buyTerminals", buyTerminals);
            request.setAttribute("sellTerminals", sellTerminals);
            request.setAttribute("summary", summary);
        } else {
            request.setAttribute("overview", buildOverview(market, sysFilter, ship, wallet));
        }

        request.setAttribute("commodity", commodity);
        request.setAttribute("commodities", MarketDepth.across(market, sysFilter));
        request.setAttribute("system", system);
        request.setAttribute("systems", market.systems());
        request.setAttribute("ship", ship);
        request.setAttribute("ships", market.ships());
        request.setAttribute("wallet", wallet);
        request.setAttribute("pageTitle", "Commodity");
        render(request, response, "commodity");
    }

    private static List<SweepOverview> buildOverview(
            MarketSnapshot market, String sysFilter, Ship ship, long wallet) {

        Map<String, List<TerminalRow>> buySide = new LinkedHashMap<>();
        Map<String, List<TerminalRow>> sellSide = new LinkedHashMap<>();

        for (PriceQuote quote : market.quotes()) {
            if (sysFilter != null && !sysFilter.equals(quote.terminal().location().system()))
                continue;
            if (ship != null && !ship.canUse(quote.terminal())) continue;
            if (ship != null && !ship.boxesFit(quote.containerSizes())) continue;

            if (quote.buyable() && quote.buyStock() > 0) {
                StockLevel stock = market.buySideStock(quote);
                buySide.computeIfAbsent(quote.commodity(), k -> new ArrayList<>())
                        .add(new TerminalRow(quote.terminal(), quote.buyPrice(),
                                stock.current(), stock.capacity(),
                                DataConfidence.of(quote.updatedAt()), quote.updatedAt()));
            }
            if (quote.sellable() && quote.sellStock() > 0) {
                StockLevel stock = market.sellSideStock(quote);
                sellSide.computeIfAbsent(quote.commodity(), k -> new ArrayList<>())
                        .add(new TerminalRow(quote.terminal(), quote.sellPrice(),
                                stock.current(), stock.capacity(),
                                DataConfidence.of(quote.updatedAt()), quote.updatedAt()));
            }
        }

        List<SweepOverview> overview = new ArrayList<>();
        for (String comm : buySide.keySet()) {
            List<TerminalRow> buys = buySide.get(comm);
            List<TerminalRow> sells = sellSide.get(comm);
            if (sells == null || sells.isEmpty()) continue;

            buys.sort(Comparator.comparingDouble(TerminalRow::price));
            sells.sort(Comparator.comparingDouble(TerminalRow::price).reversed());

            SweepSummary sweep = calculateSweep(buys, sells, ship, wallet);
            if (sweep.sweepProfit() <= 0 || sweep.sweepVolume() <= 0) continue;

            double profitPerScu = sweep.sweepProfit() / sweep.sweepVolume();
            int shipScu = ship != null ? ship.capacityScu() : 0;
            int trips = shipScu > 0 ? (int) Math.ceil((double) sweep.sweepVolume() / shipScu) : 0;
            double profitPerTrip = trips > 0 ? sweep.sweepProfit() / trips : 0;

            overview.add(new SweepOverview(
                    comm, sweep.margin(), sweep.totalSupply(), sweep.totalDemand(),
                    buys.size(), sells.size(), sweep.sweepVolume(),
                    sweep.sweepProfit(), profitPerScu, sweep.investment(),
                    trips, profitPerTrip));
        }

        if (ship != null) {
            overview.sort(Comparator.comparingDouble(SweepOverview::profitPerTrip).reversed());
        } else {
            overview.sort(Comparator.comparingDouble(SweepOverview::sweepProfit).reversed());
        }
        return List.copyOf(overview);
    }

    private static SweepSummary calculateSweep(
            List<TerminalRow> buyTerminals, List<TerminalRow> sellTerminals,
            Ship ship, long wallet) {

        long totalSupply = buyTerminals.stream().mapToLong(TerminalRow::stockNow).sum();
        long totalDemand = sellTerminals.stream().mapToLong(TerminalRow::stockNow).sum();
        double bestBuy = buyTerminals.isEmpty() ? 0 : buyTerminals.getFirst().price();
        double bestSell = sellTerminals.isEmpty() ? 0 : sellTerminals.getFirst().price();

        double profit = 0;
        double investment = 0;
        long volume = 0;
        int bi = 0, si = 0;
        long bRemain = buyTerminals.isEmpty() ? 0 : buyTerminals.getFirst().stockNow();
        long sRemain = sellTerminals.isEmpty() ? 0 : sellTerminals.getFirst().stockNow();

        while (bi < buyTerminals.size() && si < sellTerminals.size()) {
            double buyPrice = buyTerminals.get(bi).price();
            double sellPrice = sellTerminals.get(si).price();
            if (sellPrice <= buyPrice) break;

            long matched = Math.min(bRemain, sRemain);

            if (wallet > 0) {
                long affordable = buyPrice > 0 ? (long) ((wallet - investment) / buyPrice) : matched;
                if (affordable <= 0) break;
                matched = Math.min(matched, affordable);
            }

            profit += matched * (sellPrice - buyPrice);
            investment += matched * buyPrice;
            volume += matched;
            bRemain -= matched;
            sRemain -= matched;

            if (bRemain == 0 && ++bi < buyTerminals.size())
                bRemain = buyTerminals.get(bi).stockNow();
            if (sRemain == 0 && ++si < sellTerminals.size())
                sRemain = sellTerminals.get(si).stockNow();
        }

        return new SweepSummary(totalSupply, totalDemand, bestBuy, bestSell, profit, volume, investment);
    }
}
