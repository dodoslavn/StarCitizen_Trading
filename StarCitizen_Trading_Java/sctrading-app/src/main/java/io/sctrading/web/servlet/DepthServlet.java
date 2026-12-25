package io.sctrading.web.servlet;

import io.sctrading.core.analysis.MarketDepth;
import io.sctrading.webcommon.BaseServlet;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebServlet(name = "desktop-depth", urlPatterns = "/market")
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
