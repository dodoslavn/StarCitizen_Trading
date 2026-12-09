package eu.dodoslav.sctrading.core.uex;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import eu.dodoslav.sctrading.core.config.Settings;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.logging.Logger;

/**
 * HTTP access to the UEX Corp API, using the JDK's own client — no third
 * party HTTP library. Every call retries with exponential backoff, because
 * UEX sits behind Cloudflare and intermittent failures are normal.
 */
public final class UexClient {

    private static final Logger log = Logger.getLogger(UexClient.class.getName());

    private final Settings settings;
    private final HttpClient http;
    private final Gson gson = new Gson();

    public UexClient(Settings settings) {
        this.settings = settings;
        this.http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(settings.httpTimeoutMs()))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    /** Bulk commodity prices — the one call made every refresh cycle. */
    public JsonArray prices() throws IOException {
        return dataArray("/commodities_prices_all");
    }

    public JsonArray terminals() throws IOException {
        return dataArray("/terminals");
    }

    public JsonArray starSystems() throws IOException {
        return dataArray("/star_systems");
    }

    public JsonArray vehicles() throws IOException {
        return dataArray("/vehicles");
    }

    /** Live game version, or null when UEX will not say. */
    public String liveGameVersion() {
        try {
            JsonObject body = getJson(settings.uexBaseUrl() + "/game_versions");
            JsonElement data = body.get("data");
            if (data == null || !data.isJsonObject()) return null;
            JsonElement live = data.getAsJsonObject().get("live");
            return live != null && live.isJsonPrimitive() ? live.getAsString() : null;
        } catch (IOException e) {
            log.warning("Could not read live game version: " + e.getMessage());
            return null;
        }
    }

    /** Arbitrary JSON document, used for the externally hosted capacity file. */
    public JsonObject getJson(String url) throws IOException {
        return gson.fromJson(fetch(url), JsonObject.class);
    }

    private JsonArray dataArray(String path) throws IOException {
        JsonObject body = getJson(settings.uexBaseUrl() + path);
        JsonElement data = body.get("data");
        if (data == null || !data.isJsonArray()) {
            throw new IOException("Expected a data array from " + path);
        }
        return data.getAsJsonArray();
    }

    private String fetch(String url) throws IOException {
        int attempts = Math.max(1, settings.httpRetries());
        IOException last = null;

        for (int attempt = 1; attempt <= attempts; attempt++) {
            try {
                HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                        .timeout(Duration.ofMillis(settings.httpTimeoutMs()))
                        .header("Accept", "application/json")
                        .GET()
                        .build();

                HttpResponse<String> response =
                        http.send(request, HttpResponse.BodyHandlers.ofString());

                if (response.statusCode() != 200) {
                    throw new IOException("HTTP " + response.statusCode() + " from " + url);
                }
                return response.body();

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException("Interrupted fetching " + url, e);
            } catch (IOException e) {
                last = e;
                log.warning("Attempt " + attempt + "/" + attempts + " failed for " + url
                        + ": " + e.getMessage());
                if (attempt < attempts) backoff(attempt);
            }
        }
        throw last;
    }

    private static void backoff(int attempt) throws IOException {
        try {
            Thread.sleep(Math.min(1000L << (attempt - 1), 10_000L));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted during backoff", e);
        }
    }
}
