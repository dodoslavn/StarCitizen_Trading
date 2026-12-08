package eu.dodoslav.sctrading.util;

import eu.dodoslav.sctrading.model.InitEntry;

import java.util.Map;
import java.util.Objects;

public final class TravelTime {

    private static final double APPROACH_STATION = 3;
    private static final double APPROACH_CITY = 8;
    private static final double APPROACH_MOON = 10;
    private static final double APPROACH_OUTPOST = 15;
    private static final double APPROACH_UNKNOWN = 8;

    private static final double AUTO_LOAD_MIN = 4;
    private static final double MANUAL_LOAD_SETUP_MIN = 3;
    private static final double MANUAL_LOAD_MIN_PER_SCU = 0.15;

    // Rough average QT cruise speed in m/s
    private static final double QT_SPEED_MPS = 150_000_000;
    private static final double GM_TO_METERS = 1_000_000_000;

    private TravelTime() {}

    public static String classifyTerminal(InitEntry entry) {
        if (entry == null) return "unknown";
        if (entry.spaceStationName != null) return "station";
        if (entry.cityName != null) return "city";
        if (entry.moonName != null) return "moon";
        if (entry.outpostName != null) return "outpost";
        return "unknown";
    }

    private static double approachTime(InitEntry entry) {
        return switch (classifyTerminal(entry)) {
            case "station" -> APPROACH_STATION;
            case "city" -> APPROACH_CITY;
            case "moon" -> APPROACH_MOON;
            case "outpost" -> APPROACH_OUTPOST;
            default -> APPROACH_UNKNOWN;
        };
    }

    public static double loadTimeMin(InitEntry entry, int scuAmount) {
        if (entry != null && entry.isAutoLoad) return AUTO_LOAD_MIN;
        return MANUAL_LOAD_SETUP_MIN + scuAmount * MANUAL_LOAD_MIN_PER_SCU;
    }

    public static double travelTimeMin(InitEntry from, InitEntry to, int fromId, int toId,
                                        Map<String, Double> distances) {
        if (distances != null && fromId > 0 && toId > 0) {
            Double distGm = distances.get(fromId + "_" + toId);
            if (distGm == null) distGm = distances.get(toId + "_" + fromId);
            if (distGm != null) {
                double seconds = (distGm * GM_TO_METERS) / QT_SPEED_MPS;
                return seconds / 60.0;
            }
        }

        String fromSystem = from != null ? from.systemName : null;
        String toSystem = to != null ? to.systemName : null;
        if (!Objects.equals(fromSystem, toSystem)) return 20; // cross-system

        String fromPlanet = from != null ? from.planetName : null;
        String toPlanet = to != null ? to.planetName : null;
        if (!Objects.equals(fromPlanet, toPlanet)) return 10; // cross-planet

        return 5; // same orbit
    }

    public static double estimateTripTimeMin(InitEntry buyEntry, InitEntry sellEntry, int amount,
                                              int buyTerminalId, int sellTerminalId,
                                              Map<String, Double> distances) {
        return approachTime(buyEntry)
            + loadTimeMin(buyEntry, amount)
            + travelTimeMin(buyEntry, sellEntry, buyTerminalId, sellTerminalId, distances)
            + approachTime(sellEntry)
            + loadTimeMin(sellEntry, amount);
    }
}
