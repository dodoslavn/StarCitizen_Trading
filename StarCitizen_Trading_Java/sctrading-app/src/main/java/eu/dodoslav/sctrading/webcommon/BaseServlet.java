package eu.dodoslav.sctrading.webcommon;

import eu.dodoslav.sctrading.core.config.Settings;
import eu.dodoslav.sctrading.core.market.MarketContext;
import eu.dodoslav.sctrading.core.market.MarketSnapshot;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Shared plumbing for all page servlets: access to market data, JSP rendering,
 * a holding page while the first refresh completes, and Sentry error reporting.
 */
public abstract class BaseServlet extends HttpServlet {

    protected MarketContext market() {
        return MarketContextListener.marketOf(getServletContext());
    }

    protected MarketSnapshot snapshot() {
        return market().snapshot();
    }

    protected Settings settings() {
        return market().settings();
    }

    private SentryReporter sentry() {
        return MarketContextListener.sentryOf(getServletContext());
    }

    @Override
    protected void service(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            super.service(request, response);
        } catch (ServletException | IOException | RuntimeException e) {
            sentry().report(e, request);
            throw e;
        }
    }

    /**
     * Renders a view under /WEB-INF/views. Those are not directly reachable
     * by URL, so a page can only be produced by a servlet that prepared it.
     */
    protected void render(HttpServletRequest request, HttpServletResponse response, String view)
            throws ServletException, IOException {
        response.setContentType("text/html; charset=UTF-8");
        request.setAttribute("ctx", request.getContextPath());
        request.getRequestDispatcher("/WEB-INF/views/" + view + ".jsp").forward(request, response);
    }

    /**
     * True when there is no data yet; the caller should stop. Startup takes a
     * few seconds, and a self-refreshing holding page beats an empty table.
     */
    protected boolean awaitingData(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!snapshot().isEmpty()) return false;
        response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
        request.setAttribute("pageTitle", "Loading");
        render(request, response, "loading");
        return true;
    }

    /** A query parameter restricted to digits, with bounds and a fallback. */
    protected static int intParam(HttpServletRequest request, String name,
                                  int fallback, int min, int max) {
        String raw = request.getParameter(name);
        if (raw == null || raw.isBlank()) return fallback;
        try {
            long value = Long.parseLong(raw.trim());
            return value < min || value > max ? fallback : (int) value;
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    protected static long longParam(HttpServletRequest request, String name, long fallback) {
        String raw = request.getParameter(name);
        if (raw == null || raw.isBlank()) return fallback;
        try {
            long value = Long.parseLong(raw.trim());
            return value < 0 ? fallback : value;
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    protected static boolean flagParam(HttpServletRequest request, String name) {
        return "1".equals(request.getParameter(name));
    }

    /**
     * A name echoed back into links or markup. Restricting it to letters,
     * digits, spaces and hyphens means nothing user-supplied can carry markup
     * or a quote into a page, whatever the view does with it.
     */
    protected static String nameParam(HttpServletRequest request, String name) {
        String raw = request.getParameter(name);
        return sanitiseName(raw);
    }

    protected static String sanitiseName(String raw) {
        if (raw == null) return "";
        String cleaned = raw.replaceAll("[^A-Za-z0-9 \\-]", "");
        return cleaned.length() > 50 ? cleaned.substring(0, 50) : cleaned;
    }

    /** A UEX slug: lowercase letters, digits and hyphens only. */
    protected static String slugParam(HttpServletRequest request, String name) {
        String raw = request.getParameter(name);
        if (raw == null) return "";
        String cleaned = raw.toLowerCase().replaceAll("[^a-z0-9\\-]", "");
        return cleaned.length() > 50 ? cleaned.substring(0, 50) : cleaned;
    }
}
