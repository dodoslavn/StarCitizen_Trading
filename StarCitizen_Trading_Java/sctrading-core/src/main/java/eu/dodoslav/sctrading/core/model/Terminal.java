package eu.dodoslav.sctrading.core.model;

/**
 * A trading terminal. The three loading flags are independent, not synonyms:
 * a freight elevator moves cargo, a docking port admits capital ships, and
 * auto-load spawns cargo straight into the hold.
 */
public record Terminal(
        int id,
        String name,
        Location location,
        boolean freightElevator,
        boolean dockingPort,
        boolean autoLoad) {

    /** Display form used throughout both applications. */
    public String label() {
        return "(" + location.systemCode() + ") " + name;
    }
}
