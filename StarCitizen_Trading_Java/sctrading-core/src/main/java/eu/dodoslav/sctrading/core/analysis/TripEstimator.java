package eu.dodoslav.sctrading.core.analysis;

import eu.dodoslav.sctrading.core.market.MarketSnapshot;
import eu.dodoslav.sctrading.core.model.Location;
import eu.dodoslav.sctrading.core.model.Terminal;

/**
 * Door-to-door trip time: approach and load at the origin, travel, then
 * approach and unload at the destination.
 *
 * Quantum speed is one shared figure for every ship on purpose. UEX exposes
 * no per-ship QT speed, and inventing ~124 numbers from the wiki would look
 * precise while being made up — so estimated time varies with real distance
 * but not with the ship chosen.
 */
public final class TripEstimator {

    private static final double QUANTUM_SPEED_MPS = 150_000_000;
    private static final double METRES_PER_GM = 1_000_000_000;

    private static final double AUTO_LOAD_MINUTES = 4;
    private static final double MANUAL_LOAD_SETUP_MINUTES = 3;
    private static final double MANUAL_LOAD_MINUTES_PER_SCU = 0.15;

    private TripEstimator() {}

    public static double minutes(MarketSnapshot market, Terminal from, Terminal to, long scu) {
        return approachMinutes(from)
                + loadMinutes(from, scu)
                + travelMinutes(market, from, to)
                + approachMinutes(to)
                + loadMinutes(to, scu);
    }

    private static double approachMinutes(Terminal terminal) {
        return switch (terminal.location().kind()) {
            case STATION -> 3;
            case CITY -> 8;
            case MOON -> 10;
            case OUTPOST -> 15;
            case UNKNOWN -> 8;
        };
    }

    private static double loadMinutes(Terminal terminal, long scu) {
        if (terminal.autoLoad()) return AUTO_LOAD_MINUTES;
        return MANUAL_LOAD_SETUP_MINUTES + scu * MANUAL_LOAD_MINUTES_PER_SCU;
    }

    /** Real scanned distance when we have it, otherwise a coarse heuristic. */
    private static double travelMinutes(MarketSnapshot market, Terminal from, Terminal to) {
        double gm = market.distanceGm(from.id(), to.id());
        if (gm >= 0) {
            return (gm * METRES_PER_GM / QUANTUM_SPEED_MPS) / 60.0;
        }

        Location a = from.location();
        Location b = to.location();
        if (!java.util.Objects.equals(a.system(), b.system())) return 20;
        if (!java.util.Objects.equals(a.planet(), b.planet())) return 10;
        return 5;
    }
}
