package io.sctrading.web.servlet;

import io.sctrading.core.analysis.RouteFinder;
import io.sctrading.core.market.MarketSnapshot;
import io.sctrading.core.model.Ship;
import io.sctrading.touchportal.view.Filters;
import io.sctrading.webcommon.BaseServlet;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebServlet(name = "desktop-routes", urlPatterns = "/routes")
public class RoutesServlet extends BaseServlet {

    private static final int MAX_RESULTS = 100;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        if (awaitingData(request, response)) return;

        MarketSnapshot market = snapshot();
        Filters filters = Filters.from(request, market, "routes");

        Ship ship = market.shipBySlug(filters.shipSlug());
        RouteFinder.Criteria criteria = new RouteFinder.Criteria(
                ship, filters.wallet(), filters.system(),
                filters.safeOnly(), filters.sameSystemOnly(),
                MAX_RESULTS, RouteFinder.Sort.fromKey(filters.sort()));

        request.setAttribute("pageTitle", "Routes");
        request.setAttribute("routes", new RouteFinder(market).find(criteria));
        request.setAttribute("filters", filters);
        request.setAttribute("ship", ship);
        request.setAttribute("ships", market.ships());
        request.setAttribute("systems", market.systems());
        request.setAttribute("showRisked", filters.wallet() > 0);
        render(request, response, "routes");
    }
}
