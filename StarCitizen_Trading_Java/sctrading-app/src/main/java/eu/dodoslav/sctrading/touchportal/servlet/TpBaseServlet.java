package eu.dodoslav.sctrading.touchportal.servlet;

import eu.dodoslav.sctrading.webcommon.BaseServlet;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Base for all Touch Portal servlets: uses the TP-styled loading page. */
abstract class TpBaseServlet extends BaseServlet {

    @Override
    protected boolean awaitingData(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!snapshot().isEmpty()) return false;
        response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
        request.setAttribute("pageTitle", "Loading");
        render(request, response, "tp/loading");
        return true;
    }
}
