package io.sctrading.webcommon;

import io.sctrading.core.config.Settings;
import io.sctrading.core.market.MarketContext;
import io.sctrading.core.market.MarketSnapshot;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.net.URI;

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

    // Views under /WEB-INF are not directly URL-accessible; only servlets can forward to them.
    protected void render(HttpServletRequest request, HttpServletResponse response, String view)
            throws ServletException, IOException {
        response.setContentType("text/html; charset=UTF-8");
        request.setAttribute("ctx", resolveCtx(request));
        request.getRequestDispatcher("/WEB-INF/views/" + view + ".jsp").forward(request, response);
    }

    protected boolean awaitingData(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!snapshot().isEmpty()) return false;
        response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
        render(request, response, "loading");
        return true;
    }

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

    // Restricts to letters, digits, spaces, hyphens — prevents markup injection regardless of how the view uses it.
    protected static String nameParam(HttpServletRequest request, String name) {
        String raw = request.getParameter(name);
        return sanitiseName(raw);
    }

    protected static String sanitiseName(String raw) {
        if (raw == null) return "";
        String cleaned = raw.replaceAll("[^A-Za-z0-9 \\-]", "");
        return cleaned.length() > 50 ? cleaned.substring(0, 50) : cleaned;
    }

    protected static String slugParam(HttpServletRequest request, String name) {
        String raw = request.getParameter(name);
        if (raw == null) return "";
        String cleaned = raw.toLowerCase().replaceAll("[^a-z0-9\\-]", "");
        return cleaned.length() > 50 ? cleaned.substring(0, 50) : cleaned;
    }

    // When accessed via the configured base URL (reverse-proxy mode), the context
    // path is invisible to the browser, so links must not include it.
    private String resolveCtx(HttpServletRequest request) {
        String baseUrl = settings().baseUrl();
        if (baseUrl.isBlank()) return request.getContextPath();
        try {
            String configuredHost = URI.create(baseUrl).getHost();
            return request.getServerName().equalsIgnoreCase(configuredHost)
                    ? "" : request.getContextPath();
        } catch (IllegalArgumentException e) {
            return request.getContextPath();
        }
    }
}
