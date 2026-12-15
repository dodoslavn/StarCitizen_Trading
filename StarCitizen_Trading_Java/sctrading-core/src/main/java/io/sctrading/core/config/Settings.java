package io.sctrading.core.config;

import java.io.IOException;
import java.io.InputStream;
import java.time.Duration;
import java.util.Properties;
import java.util.logging.Logger;
import javax.naming.Context;
import javax.naming.InitialContext;
import javax.naming.NameClassPair;
import javax.naming.NamingEnumeration;
import javax.naming.NamingException;

// Precedence: system property > JNDI (context.xml) > bundled defaults.
// Deploy config via /etc/tomcat10/Catalina/localhost/<appName>.xml.
public final class Settings {

    private static final Logger log = Logger.getLogger(Settings.class.getName());
    private static final String RESOURCE = "/sctrading.properties";

    private final Properties bundled = new Properties();
    private final Properties jndi    = new Properties();

    public Settings() {
        try (InputStream in = Settings.class.getResourceAsStream(RESOURCE)) {
            if (in != null) bundled.load(in);
        } catch (IOException e) {
            throw new IllegalStateException("Unreadable " + RESOURCE, e);
        }

        // Load all String entries from java:comp/env at startup so lookups are free at runtime.
        try {
            Context env = (Context) new InitialContext().lookup("java:comp/env");
            NamingEnumeration<NameClassPair> entries = env.list("");
            while (entries.hasMore()) {
                String name = entries.next().getName();
                Object val = env.lookup(name);
                if (val instanceof String s) jndi.setProperty(name, s);
            }
            if (!jndi.isEmpty()) log.info("Loaded " + jndi.size() + " JNDI config entries");
        } catch (NamingException ignored) {}
    }

    public String get(String key, String fallback) {
        String fromSystem = System.getProperty(key);
        if (fromSystem != null && !fromSystem.isBlank()) return fromSystem;

        String fromJndi = jndi.getProperty(key);
        if (fromJndi != null && !fromJndi.isBlank()) return fromJndi;

        return bundled.getProperty(key, fallback);
    }

    public int getInt(String key, int fallback) {
        try {
            return Integer.parseInt(get(key, String.valueOf(fallback)).trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public Duration getMinutes(String key, int fallbackMinutes) {
        return Duration.ofMinutes(getInt(key, fallbackMinutes));
    }

    // Named accessors keep the key strings in one place.

    public String uexBaseUrl()          { return get("uex.base-url", "https://api.uexcorp.space/2.0"); }
    public int httpTimeoutMs()          { return getInt("http.timeout-ms", 10_000); }
    public int httpRetries()            { return getInt("http.retries", 3); }
    public Duration priceRefresh()      { return getMinutes("refresh.prices-minutes", 1); }
    public Duration referenceRefresh()  { return getMinutes("refresh.reference-minutes", 60); }
    public Duration capacityRefresh()   { return getMinutes("refresh.capacity-minutes", 30); }
    public Duration distancesRefresh()  { return getMinutes("refresh.distances-minutes", 1440); }
    public int staleAfterMinutes()      { return getInt("display.stale-after-minutes", 1440); }
    public int veryStaleAfterMinutes()  { return getInt("display.very-stale-after-minutes", 4320); }
    public String capacityUrl() {
        return get("data.capacity-url",
                "https://scpages.github.io/trading_data/data/max_inventory.json");
    }
    public String distancesUrl() {
        return get("data.distances-url",
                "https://scpages.github.io/trading_data/data/terminal-distances.json");
    }
    public String version()             { return get("app.version", "dev"); }
    public String sentryDsn()           { return get("sentry.dsn", ""); }
    public String sentryFrontendDsn()   { return get("sentry.frontend-dsn", sentryDsn()); }
    public String sentryEnvironment()   { return get("sentry.environment", "production"); }
}
