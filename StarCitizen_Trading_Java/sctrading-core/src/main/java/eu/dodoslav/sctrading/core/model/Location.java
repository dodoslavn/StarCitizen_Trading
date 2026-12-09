package eu.dodoslav.sctrading.core.model;

/**
 * Where a terminal physically sits. Every field below the system may be
 * absent — a Lagrange station has no planet, an orbital platform no city.
 */
public record Location(
        String system,
        String systemCode,
        String planet,
        String moon,
        String orbit,
        String spaceStation,
        String city,
        String outpost) {

    public static final Location UNKNOWN =
            new Location("", "?", null, null, null, null, null, null);

    /** Approach difficulty differs by what kind of place this is. */
    public Kind kind() {
        if (spaceStation != null) return Kind.STATION;
        if (city != null) return Kind.CITY;
        if (moon != null) return Kind.MOON;
        if (outpost != null) return Kind.OUTPOST;
        return Kind.UNKNOWN;
    }

    public enum Kind { STATION, CITY, MOON, OUTPOST, UNKNOWN }

    /** Most specific human label for the site itself, or null. */
    public String site() {
        return city != null ? city : outpost != null ? outpost : spaceStation;
    }

    /** "Stanton > ArcCorp > Area 18", repeats collapsed. */
    public String trail() {
        StringBuilder sb = new StringBuilder();
        for (String part : new String[]{system, planet, moon, orbit, spaceStation, city, outpost}) {
            if (part == null || part.isEmpty()) continue;
            if (sb.indexOf(part) >= 0) continue;
            if (sb.length() > 0) sb.append(" > ");
            sb.append(part);
        }
        return sb.toString();
    }
}
