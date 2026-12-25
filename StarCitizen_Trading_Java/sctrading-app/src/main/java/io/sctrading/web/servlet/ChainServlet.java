package io.sctrading.web.servlet;

import io.sctrading.core.analysis.PriceIndex;
import io.sctrading.webcommon.BaseServlet;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebServlet(name = "desktop-chain", urlPatterns = "/chain")
public class ChainServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        if (awaitingData(request, response)) return;

        request.setAttribute("pageTitle", "Chain planner");
        request.setAttribute("priceIndex", PriceIndex.toJson(snapshot(), false));
        request.setAttribute("terminals", PriceIndex.terminalLabels(snapshot()));
        request.setAttribute("ships", snapshot().ships());
        render(request, response, "chain");
    }
}
