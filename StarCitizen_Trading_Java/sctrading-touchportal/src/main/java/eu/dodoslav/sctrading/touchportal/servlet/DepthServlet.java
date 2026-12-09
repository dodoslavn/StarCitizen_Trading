package eu.dodoslav.sctrading.touchportal.servlet;

import eu.dodoslav.sctrading.core.analysis.MarketDepth;
import eu.dodoslav.sctrading.webcommon.BaseServlet;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Commodities ranked by how much money the market can actually absorb.
 *
 * The Node version shipped every system's table to the browser and swapped
 * them with JavaScript. Here the system is a request parameter and the
 * server sends one table, which is both less markup and one less thing to
 * keep in sync.
 */
@WebServlet(name = "depth", urlPatterns = "/depth")
public class DepthServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        if (awaitingData(request, response)) return;

        String system = nameParam(request, "system");

        request.setAttribute("pageTitle", "Market depth");
        request.setAttribute("rows", MarketDepth.across(snapshot(), system));
        request.setAttribute("system", system);
        request.setAttribute("systems", snapshot().systems());
        render(request, response, "depth");
    }
}
