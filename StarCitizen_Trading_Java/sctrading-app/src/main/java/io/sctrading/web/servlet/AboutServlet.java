package io.sctrading.web.servlet;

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
        request.setAttribute("version", settings().version());
        request.setAttribute("gameVersion", snapshot().gameVersion());
        request.setAttribute("coverage", snapshot().capacityCoveragePercent());
        request.setAttribute("terminalCount",
                snapshot().quotes().stream().map(q -> q.terminal().id()).distinct().count());
        request.setAttribute("commodityCount", snapshot().commodities().size());
        render(request, response, "about");
    }
}
