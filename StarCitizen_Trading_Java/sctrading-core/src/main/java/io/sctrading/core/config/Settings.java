package io.sctrading.core.config;

import java.io.IOException;
import java.io.InputStream;
import java.time.Duration;
import java.util.Properties;

/**
 * Runtime settings, read from {@code sctrading.properties} on the classpath
 * and overridable per key by a system property or an environment variable.
 *
 * Precedence: system property, then environment variable (KEY_IN_CAPS with
 * dots as underscores), then the bundled file. That way a deployment can
 * change anything from Tomcat's setenv.sh without repacking a WAR, and there
 * is no config file to install.
 */
public final class Settings {

    private static final String RESOURCE = "/sctrading.properties";

    private final Properties properties = new Properties();

    public Settings() {
        try (InputStream in = Settings.class.getResourceAsStream(RESOURCE)) {
            if (in != null) properties.load(in);
        } catch (IOException e) {
            throw new IllegalStateException("Unreadable " + RESOURCE, e);
        }
    }

    public String get(String key, String fallback) {
        String fromSystem = System.getProperty(key);
        if (fromSystem != null && !fromSystem.isBlank()) return fromSystem;

        String fromEnv = System.getenv(key.toUpperCase().replace('.', '_'));
        if (fromEnv != null && !fromEnv.isBlank()) return fromEnv;

        return properties.getProperty(key, fallback);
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
    public int staleAfterMinutes()      { return getInt("display.stale-after-minutes", 1440); }
    public int veryStaleAfterMinutes()  { return getInt("display.very-stale-after-minutes", 4320); }
    public String capacityUrl() {
        return get("data.capacity-url",
                "https://scpages.github.io/trading_data/data/max_inventory.json");
    }
    public String version()             { return get("app.version", "dev"); }
    public String sentryDsn()           { return get("sentry.dsn", ""); }
    public String sentryFrontendDsn()   { return get("sentry.frontend-dsn", sentryDsn()); }
    public String sentryEnvironment()   { return get("sentry.environment", "production"); }
    public String appAuthor()           { return get("app.author", ""); }
    public String appContact()          { return get("app.contact", ""); }
    public String appSourceUrl()        { return get("app.source-url", ""); }
}
