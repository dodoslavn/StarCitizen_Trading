package eu.dodoslav.sctrading.core.model;

import java.util.HashSet;
import java.util.Set;

/** A cargo-capable ship, as far as route feasibility is concerned. */
public record Ship(
        String slug,
        String name,
        String manufacturer,
        int capacityScu,
        String padType,
        String containerSizes) {

    private static final Set<String> LANDING_PADS = Set.of("XS", "S", "M", "L");

    /** Above this, shifting cargo by hand stops being realistic. */
    private static final int MANUAL_LOADING_LIMIT_SCU = 400;

    public boolean canLandOnPad() {
        return padType != null && LANDING_PADS.contains(padType);
    }

    public boolean requiresAutoLoad() {
        return capacityScu >= MANUAL_LOADING_LIMIT_SCU;
    }

    /** Can this ship actually use the terminal at all? */
    public boolean canUse(Terminal terminal) {
        if (!canLandOnPad()) {
            // No landing gear for a pad: needs a station or a docking port.
            return terminal.location().spaceStation() != null || terminal.dockingPort();
        }
        return !requiresAutoLoad() || terminal.autoLoad();
    }

    /** Do the ship's box sizes overlap the terminal's? Unknown means yes. */
    public boolean boxesFit(String terminalContainerSizes) {
        if (containerSizes == null || containerSizes.isBlank()) return true;
        if (terminalContainerSizes == null || terminalContainerSizes.isBlank()) return true;

        // A HashSet, not Set.of: the CSV may repeat a size, which Set.of rejects.
        Set<String> mine = new HashSet<>();
        for (String size : containerSizes.split(",")) mine.add(size.trim());

        for (String size : terminalContainerSizes.split(",")) {
            if (mine.contains(size.trim())) return true;
        }
        return false;
    }
}
