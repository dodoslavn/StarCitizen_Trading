package io.sctrading.core.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Properties;
import java.util.logging.Logger;

// Precedence: external file → system property → env var → bundled defaults.
// External config: /etc/tomcat10/sctrading/sctrading.properties
public final class Settings {

    private static final Logger log = Logger.getLogger(Settings.class.getName());
    private static final Path PROPS_FILE = Path.of("/etc/tomcat10/sctrading/sctrading.properties");
    private static final String RESOURCE = "/sctrading.properties";

    private final Properties bundled = new Properties();
    private final Properties file    = new Properties();

    public Settings() {
        try (InputStream in = Settings.class.getResourceAsStream(RESOURCE)) {
            if (in != null) bundled.load(in);
        } catch (IOException e) {
            throw new IllegalStateException("Unreadable " + RESOURCE, e);
        }

        try (var in = Files.newInputStream(PROPS_FILE)) {
            file.load(in);
            log.info("Loaded config from " + PROPS_FILE);
        } catch (IOException ignored) {}
    }

    public String get(String key, String fallback) {
        String v = file.getProperty(key);
        if (v != null && !v.isBlank()) return v;

        v = System.getProperty(key);
        if (v != null && !v.isBlank()) return v;

        v = System.getenv(toEnvKey(key));
        if (v != null && !v.isBlank()) return v;

        return bundled.getProperty(key, fallback);
    }

    private static String toEnvKey(String key) {
        return key.toUpperCase().replace('.', '_').replace('-', '_');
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
    public String baseUrl()             { return get("app.base-url", "").replaceAll("/$", ""); }
    public String sentryDsn()           { return get("sentry.dsn", ""); }
    public String sentryFrontendDsn()   { return get("sentry.frontend-dsn", sentryDsn()); }
    public String sentryEnvironment()   { return get("sentry.environment", "production"); }
}
