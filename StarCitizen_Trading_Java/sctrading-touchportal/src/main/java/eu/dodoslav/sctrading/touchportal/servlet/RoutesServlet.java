package eu.dodoslav.sctrading.touchportal.servlet;

import eu.dodoslav.sctrading.core.analysis.RouteFinder;
import eu.dodoslav.sctrading.core.market.MarketSnapshot;
import eu.dodoslav.sctrading.core.model.Ship;
import eu.dodoslav.sctrading.touchportal.view.Filters;
import eu.dodoslav.sctrading.webcommon.BaseServlet;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * The route finder.
 *
 * The Node original had two of these — a plain "best routes by SCU" page and
 * a separate "smart routes" page with filters — which ranked the same trades
 * by different rules and disagreed with each other. They are one page here;
 * picking a ship is just another filter, and leaving it unset gives the
 * unconstrained view the old first page offered.
 */
@WebServlet(name = "routes", urlPatterns = "/routes")
public class RoutesServlet extends BaseServlet {

    private static final int MAX_RESULTS = 30;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        if (awaitingData(request, response)) return;

        MarketSnapshot market = snapshot();
        Filters filters = Filters.from(request, market);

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
