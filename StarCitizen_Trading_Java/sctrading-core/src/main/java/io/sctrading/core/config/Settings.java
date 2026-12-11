package io.sctrading.core.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Properties;
import java.util.logging.Logger;

// Precedence: system property > external config file > bundled defaults.
// External file path: /etc/sctrading/sctrading.properties (or override with
// -Dsctrading.config=/path/to/file as a JVM argument).
public final class Settings {

    private static final Logger log = Logger.getLogger(Settings.class.getName());
    private static final String RESOURCE = "/sctrading.properties";

    private final Properties bundled  = new Properties();
    private final Properties external = new Properties();

    // appName = WAR file name without .war (e.g. "sctrading")
    public Settings(String appName) {
        try (InputStream in = Settings.class.getResourceAsStream(RESOURCE)) {
            if (in != null) bundled.load(in);
        } catch (IOException e) {
            throw new IllegalStateException("Unreadable " + RESOURCE, e);
        }

        String configPath = System.getProperty("sctrading.config",
                "/etc/tomcat10/" + appName + "/sctrading.properties");
        Path path = Path.of(configPath);
        if (Files.exists(path)) {
            try (InputStream in = Files.newInputStream(path)) {
                external.load(in);
                log.info("Loaded config: " + path);
            } catch (IOException e) {
                log.warning("Could not read config file " + path + ": " + e.getMessage());
            }
        }
    }

    public String get(String key, String fallback) {
        String fromSystem = System.getProperty(key);
        if (fromSystem != null && !fromSystem.isBlank()) return fromSystem;

        String fromFile = external.getProperty(key);
        if (fromFile != null && !fromFile.isBlank()) return fromFile;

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
