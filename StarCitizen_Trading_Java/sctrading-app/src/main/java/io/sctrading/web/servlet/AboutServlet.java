package io.sctrading.web.servlet;

import io.sctrading.core.market.MarketSnapshot;
import io.sctrading.webcommon.BaseServlet;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebServlet(name = "about", urlPatterns = "/about")
public class AboutServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.setHeader("Cache-Control", "public, max-age=60");
        MarketSnapshot market = snapshot();
        request.setAttribute("version", settings().version());
        request.setAttribute("gameVersion", market.gameVersion());
        request.setAttribute("coverage", market.capacityCoveragePercent());
        request.setAttribute("terminalCount",
                market.quotes().stream().map(q -> q.terminal().id()).distinct().count());
        request.setAttribute("commodityCount", market.commodities().size());
        request.setAttribute("shipCount", market.ships().size());
        request.setAttribute("quoteCount", market.quotes().size());
        request.setAttribute("systemCount", market.systems().size());
        render(request, response, "about");
    }
}
