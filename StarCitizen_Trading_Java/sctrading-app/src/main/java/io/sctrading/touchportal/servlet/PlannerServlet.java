package io.sctrading.touchportal.servlet;

import io.sctrading.core.analysis.PriceIndex;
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
@WebServlet(name = "tp-planner", urlPatterns = {"/touchportal/chain", "/touchportal/best-from", "/tp/chain", "/tp/from"})
public class PlannerServlet extends TpBaseServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        if (awaitingData(request, response)) return;

        String path = request.getServletPath();
        boolean destinationPicker = path.equals("/touchportal/best-from") || path.equals("/tp/from");

        request.setAttribute("pageTitle", destinationPicker ? "Best from here" : "Chain planner");
        // Only the destination picker filters by location, so only it pays
        // for those fields in the payload.
        request.setAttribute("priceIndex", PriceIndex.toJson(snapshot(), destinationPicker));
        request.setAttribute("terminals", PriceIndex.terminalLabels(snapshot()));
        request.setAttribute("ships", snapshot().ships());
        render(request, response, destinationPicker ? "tp/from" : "tp/chain");
    }
}
