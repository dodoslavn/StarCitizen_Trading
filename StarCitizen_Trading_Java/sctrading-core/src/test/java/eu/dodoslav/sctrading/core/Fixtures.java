package eu.dodoslav.sctrading.core;

import eu.dodoslav.sctrading.core.market.MarketSnapshot;
import eu.dodoslav.sctrading.core.model.Location;
import eu.dodoslav.sctrading.core.model.PriceQuote;
import eu.dodoslav.sctrading.core.model.Ship;
import eu.dodoslav.sctrading.core.model.Terminal;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/** Builders for the domain objects the tests need. */
public final class Fixtures {

    private Fixtures() {}

    public static long now() {
        return System.currentTimeMillis() / 1000;
    }

    public static long daysAgo(double days) {
        return now() - (long) (days * 86_400);
    }

    public static Location location(String system, String code) {
        return new Location(system, code, null, null, null, null, null, null);
    }

    public static Location station(String system, String code, String planet, String station) {
        return new Location(system, code, planet, null, null, station, null, null);
    }

    public static Location outpost(String system, String code, String planet, String outpost) {
        return new Location(system, code, planet, null, null, null, null, outpost);
    }

    public static Terminal terminal(int id, String name, Location location) {
        return new Terminal(id, name, location, false, false, false);
    }

    public static Terminal autoLoadTerminal(int id, String name, Location location) {
        return new Terminal(id, name, location, true, false, true);
    }

    /** A terminal the player can sell to: revenue side. */
    public static PriceQuote sellTo(String commodity, Terminal terminal,
                                    double price, long stock, long updatedAt) {
        return new PriceQuote(commodity.hashCode(), commodity, terminal, null,
                0, 0, 0, 0, 0,
                price, price, stock, stock, 0,
                updatedAt);
    }

    /** A terminal the player can buy from: cost side. */
    public static PriceQuote buyFrom(String commodity, Terminal terminal,
                                     double price, long stock, long updatedAt) {
        return new PriceQuote(commodity.hashCode(), commodity, terminal, null,
                price, price, stock, stock, 0,
                0, 0, 0, 0, 0,
                updatedAt);
    }

    public static Ship ship(String slug, int scu, String padType) {
        return new Ship(slug, slug, "Test Corp", scu, padType, null);
    }

    public static MarketSnapshot market(List<PriceQuote> quotes) {
        return new MarketSnapshot(quotes, List.of(), Map.of(), Map.of(), "4.0", Instant.now());
    }

    public static MarketSnapshot market(List<PriceQuote> quotes, List<Ship> ships) {
        return new MarketSnapshot(quotes, ships, Map.of(), Map.of(), "4.0", Instant.now());
    }
}
