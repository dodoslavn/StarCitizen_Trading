package eu.dodoslav.sctrading.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import eu.dodoslav.sctrading.config.AppConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

@Service
public class UexApiService {

    private static final Logger log = LoggerFactory.getLogger(UexApiService.class);

    private final AppConfig config;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public UexApiService(AppConfig config, ObjectMapper objectMapper) {
        this.config = config;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofMillis(config.getApi().getTimeoutMs()))
            .build();
    }

    public JsonNode fetchPrices() throws IOException {
        return fetch(config.getApi().buildUrl("prices-all"));
    }

    public JsonNode fetchGameVersion() throws IOException {
        return fetch(config.getApi().buildUrl("game-versions"));
    }

    public JsonNode fetchSolarSystems() throws IOException {
        return fetch(config.getApi().buildUrl("solar-systems"));
    }

    public JsonNode fetchTerminals() throws IOException {
        return fetch(config.getApi().buildUrl("terminals"));
    }

    public JsonNode fetchVehicles() throws IOException {
        return fetch(config.getApi().buildUrl("vehicles"));
    }

    public JsonNode fetchStockHistory(int idCommodity, int idTerminal) throws IOException {
        String url = config.getApi().buildUrl("prices-history")
            + "?id_commodity=" + idCommodity + "&id_terminal=" + idTerminal;
        return fetch(url);
    }

    public JsonNode fetchTerminalDistance(int originId, int destId) throws IOException {
        String url = config.getApi().buildUrl("terminal-distances")
            + "?id_terminal_origin=" + originId + "&id_terminal_destination=" + destId;
        return fetch(url);
    }

    private JsonNode fetch(String url) throws IOException {
        int maxRetries = config.getApi().getRetries();
        IOException lastError = null;

        for (int attempt = 1; attempt <= maxRetries; attempt++) {
            try {
                log.debug("Fetching {} (attempt {}/{})", url, attempt, maxRetries);

                HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofMillis(config.getApi().getTimeoutMs()))
                    .GET()
                    .build();

                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

                if (response.statusCode() != 200) {
                    throw new IOException("HTTP " + response.statusCode() + " for " + url);
                }

                return objectMapper.readTree(response.body());

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException("Request interrupted", e);
            } catch (IOException e) {
                lastError = e;
                log.warn("Fetch attempt {}/{} failed for {}: {}", attempt, maxRetries, url, e.getMessage());

                if (attempt < maxRetries) {
                    long delayMs = Math.min(1000L * (1L << (attempt - 1)), 10000L);
                    try {
                        Thread.sleep(delayMs);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        throw new IOException("Retry interrupted", ie);
                    }
                }
            }
        }

        log.error("All {} attempts failed for {}", maxRetries, url);
        throw lastError;
    }
}
