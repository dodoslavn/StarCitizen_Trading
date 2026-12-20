package io.sctrading.webcommon;

import io.sctrading.core.config.Settings;
import io.sentry.Sentry;
import io.sentry.protocol.Request;
import jakarta.servlet.http.HttpServletRequest;

import java.util.logging.Logger;

/**
 * Reports unhandled exceptions to Sentry through the Sentry Java SDK.
 *
 * The SDK jar is not bundled in the WAR: Tomcat mounts it at runtime from the
 * shared-libs directory, so each web application gets its own copy of the
 * SDK classes and therefore its own SDK state.
 *
 * Disabled when {@code sentry.dsn} is blank (the default) or the SDK jar is
 * missing from the runtime, so a Sentry problem never stops the app starting.
 */
public final class SentryReporter {

    private static final Logger log = Logger.getLogger(SentryReporter.class.getName());

    private final boolean enabled;

    private SentryReporter(boolean enabled) {
        this.enabled = enabled;
    }

    public static SentryReporter disabled() {
        return new SentryReporter(false);
    }

    public static SentryReporter from(Settings settings) {
        String dsn = settings.sentryDsn();
        if (dsn == null || dsn.isBlank()) return disabled();

        try {
            Sentry.init(options -> {
                options.setDsn(dsn);
                options.setEnvironment(settings.sentryEnvironment());
                options.setRelease(settings.version());
                options.addInAppInclude("io.sctrading");
                options.setTag("app", "sctrading");
                // Both are JVM-wide hooks that would be shared with every other web app in Tomcat.
                options.setEnableUncaughtExceptionHandler(false);
                options.setEnableShutdownHook(false);
            });
        } catch (LinkageError | IllegalArgumentException e) {
            log.warning("Sentry disabled: " + e);
            return disabled();
        }
        log.info("Sentry enabled, environment " + settings.sentryEnvironment());
        return new SentryReporter(true);
    }

    public void report(Throwable error, HttpServletRequest request) {
        if (!enabled) return;
        Sentry.captureException(error, scope -> {
            Request sentryRequest = new Request();
            sentryRequest.setUrl(request.getRequestURL().toString());
            sentryRequest.setMethod(request.getMethod());
            scope.setRequest(sentryRequest);
        });
    }

    public void close() {
        if (enabled) Sentry.close();
    }
}
