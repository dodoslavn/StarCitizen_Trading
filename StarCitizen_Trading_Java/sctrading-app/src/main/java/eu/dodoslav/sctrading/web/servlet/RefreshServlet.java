package eu.dodoslav.sctrading.web.servlet;

import eu.dodoslav.sctrading.webcommon.BaseServlet;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Forces a price refresh instead of waiting for the next scheduled one. */
@WebServlet(name = "refresh", urlPatterns = "/refresh")
public class RefreshServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        boolean refreshed = market().market().refreshPrices();

        response.setContentType("text/plain; charset=UTF-8");
        if (!refreshed) response.setStatus(HttpServletResponse.SC_BAD_GATEWAY);
        response.getWriter().println(refreshed
                ? "Refreshed " + snapshot().quotes().size() + " quotes"
                : "Refresh failed; the previous data is still being served");
    }
}
