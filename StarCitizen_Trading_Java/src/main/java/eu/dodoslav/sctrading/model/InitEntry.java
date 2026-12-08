package eu.dodoslav.sctrading.model;

public class InitEntry {
    public final String systemName;
    public final String systemCode;
    public final String planetName;
    public final String moonName;
    public final String orbitName;
    public final String spaceStationName;
    public final String cityName;
    public final String outpostName;
    public final boolean hasFreightElevator;
    public final boolean hasDockingPort;
    public final boolean isAutoLoad;

    public InitEntry(SolarSystem system, TerminalMeta terminal) {
        this.systemName = system.name;
        this.systemCode = system.code;
        this.planetName = terminal.planetName;
        this.moonName = terminal.moonName;
        this.orbitName = terminal.orbitName;
        this.spaceStationName = terminal.spaceStationName;
        this.cityName = terminal.cityName;
        this.outpostName = terminal.outpostName;
        this.hasFreightElevator = terminal.hasFreightElevator;
        this.hasDockingPort = terminal.hasDockingPort;
        this.isAutoLoad = terminal.isAutoLoad;
    }

    public String locationLabel() {
        StringBuilder sb = new StringBuilder(systemName);
        if (planetName != null) {
            sb.append(" › ").append(planetName);
        } else if (orbitName != null) {
            sb.append(" › ").append(orbitName);
        }
        if (moonName != null) sb.append(" › ").append(moonName);
        String terminal = cityName != null ? cityName
            : outpostName != null ? outpostName
            : spaceStationName;
        if (terminal != null) sb.append(" › ").append(terminal);
        return sb.toString();
    }
}
