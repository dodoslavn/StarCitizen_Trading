package eu.dodoslav.sctrading.touchportal.servlet;

import eu.dodoslav.sctrading.core.analysis.PriceIndex;
import eu.dodoslav.sctrading.webcommon.BaseServlet;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * The two interactive planners. Both re-run their arithmetic on every edit,
 * so they get the price table once and compute in the browser rather than
 * asking the server per keystroke.
 */
@WebServlet(name = "planner", urlPatterns = {"/chain", "/from"})
public class PlannerServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        if (awaitingData(request, response)) return;

        boolean destinationPicker = request.getServletPath().equals("/from");

        request.setAttribute("pageTitle", destinationPicker ? "Best from here" : "Chain planner");
        // Only the destination picker filters by location, so only it pays
        // for those fields in the payload.
        request.setAttribute("priceIndex", PriceIndex.toJson(snapshot(), destinationPicker));
        request.setAttribute("terminals", PriceIndex.terminalLabels(snapshot()));
        request.setAttribute("ships", snapshot().ships());
        render(request, response, destinationPicker ? "from" : "chain");
    }
}
