package eu.dodoslav.sctrading.webcommon;

import eu.dodoslav.sctrading.core.market.MarketContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

/**
 * Ties the market data lifecycle to the web application's.
 *
 * Both applications declare this listener, so each runs its own refresh loop
 * and holds its own snapshot — they share code, not state, and either can be
 * deployed, restarted or removed without touching the other.
 */
@WebListener
public class MarketContextListener implements ServletContextListener {

    public static final String ATTRIBUTE = "sctrading.market";

    private MarketContext context;

    @Override
    public void contextInitialized(ServletContextEvent event) {
        context = new MarketContext();
        event.getServletContext().setAttribute(ATTRIBUTE, context);
        context.start();
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        if (context != null) context.stop();
        event.getServletContext().removeAttribute(ATTRIBUTE);
    }

    /** The context for this application, never null once started. */
    public static MarketContext of(jakarta.servlet.ServletContext servletContext) {
        return (MarketContext) servletContext.getAttribute(ATTRIBUTE);
    }
}
