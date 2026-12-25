package io.sctrading.webcommon;

import io.sctrading.core.market.MarketContext;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import jakarta.servlet.jsp.JspFactory;

/**
 * Ties the market data lifecycle and Sentry reporter to the web application's.
 */
@WebListener
public class MarketContextListener implements ServletContextListener {

    private static final String MARKET_ATTR = "sctrading.market";
    private static final String SENTRY_ATTR = "sctrading.sentry";

    private MarketContext context;
    private SentryReporter sentry;

    @Override
    public void contextInitialized(ServletContextEvent event) {
        // Must happen before any JSP is compiled, which is why it lives here
        // rather than in a servlet's init.
        JspFactory.getDefaultFactory()
                .getJspApplicationContext(event.getServletContext())
                .addELResolver(new ValueELResolver());

        String appName = event.getServletContext().getContextPath().replaceFirst("^/", "");
        event.getServletContext().setAttribute("appName", appName.isEmpty() ? "ROOT" : appName);

        event.getServletContext().setAttribute("v", System.currentTimeMillis() / 1000);

        context = new MarketContext();
        sentry = SentryReporter.from(context.settings());
        event.getServletContext().setAttribute(MARKET_ATTR, context);
        event.getServletContext().setAttribute(SENTRY_ATTR, sentry);
        String feDsn = context.settings().sentryFrontendDsn();
        if (!feDsn.isBlank()) {
            event.getServletContext().setAttribute("sentryFrontendDsn", feDsn);
            event.getServletContext().setAttribute("sentryEnvironment",
                    context.settings().sentryEnvironment());
        }
        context.start();
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        if (context != null) context.stop();
        if (sentry != null) sentry.close();
        event.getServletContext().removeAttribute(MARKET_ATTR);
        event.getServletContext().removeAttribute(SENTRY_ATTR);
    }

    public static MarketContext marketOf(ServletContext sc) {
        return (MarketContext) sc.getAttribute(MARKET_ATTR);
    }

    public static SentryReporter sentryOf(ServletContext sc) {
        SentryReporter reporter = (SentryReporter) sc.getAttribute(SENTRY_ATTR);
        return reporter != null ? reporter : SentryReporter.disabled();
    }
}
