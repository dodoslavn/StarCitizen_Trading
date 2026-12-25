package io.sctrading.web.servlet;

import io.sctrading.core.analysis.RouteFinder;
import io.sctrading.core.market.MarketSnapshot;
import io.sctrading.core.model.Ship;
import io.sctrading.webcommon.BaseServlet;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebServlet(name = "desktop-trades", urlPatterns = "/trades")
public class TradesServlet extends BaseServlet {

    private static final int DEFAULT_SCU = 50;
    private static final int MAX_SCU = 10_000;
    private static final int MAX_RESULTS = 100;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        if (awaitingData(request, response)) return;

        MarketSnapshot market = snapshot();
        int scu = intParam(request, "scu", DEFAULT_SCU, 1, MAX_SCU);
        String system = nameParam(request, "system");

        Ship phantom = new Ship("custom", scu + " SCU", "", scu, "XS", null);

        RouteFinder.Criteria criteria = new RouteFinder.Criteria(
                phantom, 0, system.isEmpty() ? null : system,
                false, false,
                MAX_RESULTS, RouteFinder.Sort.EXPECTED_PROFIT);

        request.setAttribute("pageTitle", "Best Trades");
        request.setAttribute("routes", new RouteFinder(market).find(criteria));
        request.setAttribute("scu", scu);
        request.setAttribute("system", system);
        request.setAttribute("systems", market.systems());
        render(request, response, "trades");
    }
}
