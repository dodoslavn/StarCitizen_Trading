package eu.dodoslav.sctrading.webcommon;

import eu.dodoslav.sctrading.core.config.Settings;
import jakarta.servlet.http.HttpServletRequest;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Sends unhandled exceptions to Sentry via the HTTP store API.
 *
 * Disabled when {@code sentry.dsn} is blank — that is the default, so the
 * feature is opt-in and costs nothing at runtime when off.
 *
 * Reports fire and forget on a single background thread so a Sentry outage
 * never delays an error response to the user.
 */
public final class SentryReporter {

    private static final Logger log = Logger.getLogger(SentryReporter.class.getName());

    private final String ingestUrl;
    private final String authHeader;
    private final String environment;
    private final String appVersion;
    private final HttpClient http;
    private final ExecutorService executor;

    private SentryReporter(String ingestUrl, String authHeader, String environment,
                           String appVersion) {
        this.ingestUrl = ingestUrl;
        this.authHeader = authHeader;
        this.environment = environment;
        this.appVersion = appVersion;
        this.http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        this.executor = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "sctrading-sentry");
            t.setDaemon(true);
            return t;
        });
    }

    private SentryReporter() {
        this.ingestUrl = null;
        this.authHeader = null;
        this.environment = null;
        this.appVersion = null;
        this.http = null;
        this.executor = null;
    }

    public boolean isEnabled() { return ingestUrl != null; }

    public static SentryReporter disabled() {
        return new SentryReporter();
    }

    public static SentryReporter from(Settings settings) {
        String dsn = settings.sentryDsn();
        if (dsn == null || dsn.isBlank()) return new SentryReporter();

        try {
            URI uri = URI.create(dsn);
            String userInfo = uri.getUserInfo();
            if (userInfo == null || userInfo.isBlank()) {
                log.warning("sentry.dsn has no key — Sentry disabled");
                return new SentryReporter();
            }
            String host = uri.getScheme() + "://" + uri.getHost()
                    + (uri.getPort() > 0 ? ":" + uri.getPort() : "");
            String path = uri.getPath();
            String projectId = path.startsWith("/") ? path.substring(1) : path;

            String ingestUrl = host + "/api/" + projectId + "/store/";
            String authHeader = "Sentry sentry_version=7, sentry_key=" + userInfo
                    + ", sentry_client=sctrading/" + settings.version();

            log.info("Sentry enabled: " + host + " project " + projectId
                    + " env " + settings.sentryEnvironment());
            return new SentryReporter(ingestUrl, authHeader, settings.sentryEnvironment(),
                    settings.version());
        } catch (IllegalArgumentException e) {
            log.warning("sentry.dsn is not a valid URI — Sentry disabled: " + e.getMessage());
            return new SentryReporter();
        }
    }

    public void report(Throwable error, HttpServletRequest request) {
        if (!isEnabled()) return;
        String url = request.getRequestURL().toString();
        String method = request.getMethod();
        executor.submit(() -> send(error, url, method));
    }

    public void report(Throwable error, String context) {
        if (!isEnabled()) return;
        executor.submit(() -> send(error, context, null));
    }

    private void send(Throwable error, String url, String method) {
        try {
            String body = buildPayload(error, url, method);
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(ingestUrl))
                    .header("Content-Type", "application/json")
                    .header("X-Sentry-Auth", authHeader
                            + ", sentry_timestamp=" + Instant.now().getEpochSecond())
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .timeout(Duration.ofSeconds(10))
                    .build();
            HttpResponse<Void> response = http.send(req, HttpResponse.BodyHandlers.discarding());
            if (response.statusCode() >= 400) {
                log.warning("Sentry rejected event: HTTP " + response.statusCode());
            }
        } catch (Exception e) {
            log.log(Level.FINE, "Could not send Sentry event", e);
        }
    }

    private String buildPayload(Throwable error, String url, String method) {
        StringBuilder sb = new StringBuilder();
        sb.append('{');
        sb.append("\"event_id\":\"").append(UUID.randomUUID().toString().replace("-", "")).append("\",");
        sb.append("\"timestamp\":\"").append(Instant.now()).append("\",");
        sb.append("\"platform\":\"java\",");
        sb.append("\"level\":\"error\",");
        sb.append("\"environment\":\"").append(jsonEscape(environment)).append("\",");
        sb.append("\"release\":\"").append(jsonEscape(appVersion)).append("\",");

        sb.append("\"exception\":{\"values\":[");
        appendException(sb, error, true);
        for (Throwable cause = error.getCause(); cause != null; cause = cause.getCause()) {
            sb.append(',');
            appendException(sb, cause, false);
        }
        sb.append("]},");

        if (url != null) {
            sb.append("\"request\":{");
            sb.append("\"url\":\"").append(jsonEscape(url)).append("\"");
            if (method != null) sb.append(",\"method\":\"").append(jsonEscape(method)).append("\"");
            sb.append("},");
        }

        sb.append("\"tags\":{\"app\":\"sctrading\"}");
        sb.append('}');
        return sb.toString();
    }

    private static void appendException(StringBuilder sb, Throwable t, boolean outermost) {
        sb.append('{');
        sb.append("\"type\":\"").append(jsonEscape(t.getClass().getName())).append("\",");
        sb.append("\"value\":\"").append(jsonEscape(t.getMessage() == null ? "" : t.getMessage())).append("\",");
        if (outermost) sb.append("\"mechanism\":{\"type\":\"generic\",\"handled\":false},");
        sb.append("\"stacktrace\":{\"frames\":[");

        StackTraceElement[] frames = t.getStackTrace();
        for (int i = frames.length - 1; i >= 0; i--) {
            if (i < frames.length - 1) sb.append(',');
            StackTraceElement f = frames[i];
            sb.append('{');
            sb.append("\"module\":\"").append(jsonEscape(f.getClassName())).append("\",");
            sb.append("\"function\":\"").append(jsonEscape(f.getMethodName())).append("\",");
            sb.append("\"lineno\":").append(f.getLineNumber()).append(',');
            sb.append("\"in_app\":").append(f.getClassName().startsWith("eu.dodoslav"));
            sb.append('}');
        }
        sb.append("]}");
        sb.append('}');
    }

    private static String jsonEscape(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    public void close() {
        if (executor == null) return;
        executor.shutdown();
        try {
            if (!executor.awaitTermination(3, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
