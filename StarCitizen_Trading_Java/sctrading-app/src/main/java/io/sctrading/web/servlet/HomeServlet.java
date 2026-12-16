package io.sctrading.web.servlet;

import io.sctrading.core.market.MarketSnapshot;
import io.sctrading.core.model.PriceQuote;
import io.sctrading.web.view.CommodityTable;
import io.sctrading.webcommon.BaseServlet;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** The front page: every commodity, and the best spread on each. */
@WebServlet(name = "home", urlPatterns = "")
public class HomeServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        if (awaitingData(request, response)) return;

        // Market data refreshes every minute; allow Cloudflare / Apache to cache the page accordingly.
        response.setHeader("Cache-Control", "public, max-age=60");

        MarketSnapshot market = snapshot();
        List<CommodityTable> tables = new ArrayList<>();

        for (Map.Entry<String, List<PriceQuote>> entry : market.byCommodity().entrySet()) {
            tables.add(CommodityTable.of(market, settings(), entry.getKey(), entry.getValue()));
        }

        // The side panels rank the same tables two ways, so they are derived
        // here rather than recomputed.
        List<CommodityTable> tradeable = tables.stream().filter(CommodityTable::isTradeable).toList();

        List<CommodityTable> byValue = new ArrayList<>(tradeable);
        byValue.sort(Comparator.comparingDouble(
                (CommodityTable t) -> t.getSpread().perScu()).reversed());

        List<CommodityTable> byMargin = new ArrayList<>(tradeable);
        byMargin.sort(Comparator.comparingDouble(
                (CommodityTable t) -> t.getSpread().percent()).reversed());

        request.setAttribute("tables", tables);
        request.setAttribute("byValue", byValue);
        request.setAttribute("byMargin", byMargin);
        render(request, response, "home");
    }
}
