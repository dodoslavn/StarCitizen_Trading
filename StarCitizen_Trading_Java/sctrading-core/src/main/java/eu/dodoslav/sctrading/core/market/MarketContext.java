package eu.dodoslav.sctrading.core.market;

import eu.dodoslav.sctrading.core.config.Settings;
import eu.dodoslav.sctrading.core.uex.UexClient;

/**
 * Wires the core services together and holds them for the lifetime of an
 * application.
 *
 * This is the whole of the "dependency injection" here: the object graph is
 * four objects deep and built in one place, which a framework would not
 * improve on.
 */
public final class MarketContext {

    private final Settings settings;
    private final MarketService market;

    public MarketContext() {
        this.settings = new Settings();
        this.market = new MarketService(settings, new UexClient(settings));
    }

    public void start() {
        market.start();
    }

    public void stop() {
        market.stop();
    }

    public Settings settings() {
        return settings;
    }

    public MarketService market() {
        return market;
    }

    public MarketSnapshot snapshot() {
        return market.snapshot();
    }
}
