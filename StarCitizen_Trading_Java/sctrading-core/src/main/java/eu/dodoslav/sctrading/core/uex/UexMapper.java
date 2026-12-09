package eu.dodoslav.sctrading.core.uex;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import eu.dodoslav.sctrading.core.model.Location;
import eu.dodoslav.sctrading.core.model.PriceQuote;
import eu.dodoslav.sctrading.core.model.Ship;
import eu.dodoslav.sctrading.core.model.Terminal;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Translates UEX's JSON into the domain model, and is the only place that
 * knows UEX's field names. Everything it returns is already validated and
 * normalised, so nothing downstream has to defend against UEX's quirks.
 */
public final class UexMapper {

    /** Above this SCU a ship is cargo-relevant; below it UEX lists fighters etc. */
    private static final int MIN_CARGO_SCU = 1;

    private UexMapper() {}

    /** Star system id to its name and short code. */
    public static Map<Integer, String[]> systems(JsonArray rows) {
        Map<Integer, String[]> byId = new HashMap<>();
        for (JsonElement row : rows) {
            JsonObject o = row.getAsJsonObject();
            int id = asInt(o, "id");
            String name = asString(o, "name");
            String code = asString(o, "code");
            if (id > 0 && name != null && code != null) {
                byId.put(id, new String[]{name, code});
            }
        }
        return byId;
    }

    /** Terminals keyed by the nickname that price rows refer to. */
    public static Map<String, Terminal> terminals(JsonArray rows, Map<Integer, String[]> systems) {
        Map<String, Terminal> byNickname = new LinkedHashMap<>();
        for (JsonElement row : rows) {
            JsonObject o = row.getAsJsonObject();
            String nickname = asString(o, "nickname");
            int systemId = asInt(o, "id_star_system");
            String[] system = systems.get(systemId);
            if (nickname == null || system == null) continue;

            Location location = new Location(
                    system[0], system[1],
                    asString(o, "planet_name"),
                    asString(o, "moon_name"),
                    asString(o, "orbit_name"),
                    asString(o, "space_station_name"),
                    asString(o, "city_name"),
                    asString(o, "outpost_name"));

            byNickname.put(nickname, new Terminal(
                    asInt(o, "id"), nickname, location,
                    asBool(o, "has_freight_elevator"),
                    asBool(o, "has_docking_port"),
                    asBool(o, "is_auto_load")));
        }
        return byNickname;
    }

    /**
     * Price rows, dropping any whose terminal is unknown — without a terminal
     * there is no location, so such a row cannot be placed or routed.
     */
    public static List<PriceQuote> quotes(JsonArray rows, Map<String, Terminal> terminals) {
        List<PriceQuote> quotes = new ArrayList<>(rows.size());
        for (JsonElement row : rows) {
            JsonObject o = row.getAsJsonObject();
            String terminalName = asString(o, "terminal_name");
            String commodity = asString(o, "commodity_name");
            if (terminalName == null || commodity == null) continue;

            Terminal terminal = terminals.get(terminalName);
            if (terminal == null) continue;

            quotes.add(new PriceQuote(
                    asInt(o, "id_commodity"), commodity, terminal,
                    asString(o, "container_sizes"),
                    nonNegative(asDouble(o, "price_buy")),
                    nonNegative(asDouble(o, "price_buy_avg")),
                    nonNegative(asLong(o, "scu_buy")),
                    nonNegative(asLong(o, "scu_buy_avg")),
                    asInt(o, "status_buy"),
                    nonNegative(asDouble(o, "price_sell")),
                    nonNegative(asDouble(o, "price_sell_avg")),
                    nonNegative(asLong(o, "scu_sell_stock")),
                    nonNegative(asLong(o, "scu_sell_stock_avg")),
                    asInt(o, "status_sell"),
                    asLong(o, "date_modified")));
        }
        return quotes;
    }

    /** Cargo-capable ships, smallest first so the first entry is a safe default. */
    public static List<Ship> ships(JsonArray rows) {
        List<Ship> ships = new ArrayList<>();
        for (JsonElement row : rows) {
            JsonObject o = row.getAsJsonObject();
            if (!asBool(o, "is_spaceship") || !asBool(o, "is_quantum_capable")) continue;

            int scu = asInt(o, "scu");
            if (scu < MIN_CARGO_SCU) continue;

            String fullName = asString(o, "name_full");
            String name = fullName != null ? fullName : asString(o, "name");
            if (name == null) continue;

            ships.add(new Ship(
                    asString(o, "slug"), name,
                    decodeEntities(asString(o, "company_name")),
                    scu,
                    asString(o, "pad_type"),
                    asString(o, "container_sizes")));
        }
        ships.sort(Comparator.comparingInt(Ship::capacityScu));
        return ships;
    }

    /**
     * UEX occasionally stores a field already HTML-encoded (a manufacturer
     * arriving as "Grey&apos;s Market"). Decoding here means the rest of the
     * system holds plain text and the view layer escapes exactly once.
     */
    static String decodeEntities(String value) {
        if (value == null || value.isBlank()) return "Unknown";
        return value.replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&apos;", "'")
                .replace("&#39;", "'");
    }

    // UEX is inconsistent about numbers vs strings vs nulls, so every read is defensive.

    private static JsonElement field(JsonObject o, String name) {
        JsonElement e = o.get(name);
        return e == null || e.isJsonNull() ? null : e;
    }

    private static String asString(JsonObject o, String name) {
        JsonElement e = field(o, name);
        if (e == null || !e.isJsonPrimitive()) return null;
        String s = e.getAsString();
        return s.isEmpty() ? null : s;
    }

    private static int asInt(JsonObject o, String name) {
        JsonElement e = field(o, name);
        try {
            return e == null ? 0 : e.getAsInt();
        } catch (NumberFormatException | UnsupportedOperationException ex) {
            return 0;
        }
    }

    private static long asLong(JsonObject o, String name) {
        JsonElement e = field(o, name);
        try {
            return e == null ? 0L : e.getAsLong();
        } catch (NumberFormatException | UnsupportedOperationException ex) {
            return 0L;
        }
    }

    private static double asDouble(JsonObject o, String name) {
        JsonElement e = field(o, name);
        try {
            return e == null ? 0d : e.getAsDouble();
        } catch (NumberFormatException | UnsupportedOperationException ex) {
            return 0d;
        }
    }

    private static boolean asBool(JsonObject o, String name) {
        JsonElement e = field(o, name);
        if (e == null || !e.isJsonPrimitive()) return false;
        try {
            return e.getAsInt() != 0;
        } catch (NumberFormatException ex) {
            return e.getAsBoolean();
        }
    }

    private static double nonNegative(double v) { return Math.max(0, v); }
    private static long nonNegative(long v) { return Math.max(0, v); }
}
