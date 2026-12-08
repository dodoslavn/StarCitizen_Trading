package eu.dodoslav.sctrading;

import eu.dodoslav.sctrading.model.CommodityPrice;
import eu.dodoslav.sctrading.model.InitEntry;
import eu.dodoslav.sctrading.model.SolarSystem;
import eu.dodoslav.sctrading.model.TerminalMeta;
import eu.dodoslav.sctrading.model.Vehicle;

/** Builders for the UEX-shaped objects the tests need. */
public final class Fixtures {

    private Fixtures() {}

    public static long now() {
        return System.currentTimeMillis() / 1000;
    }

    public static long daysAgo(double n) {
        return now() - (long) (n * 24 * 60 * 60);
    }

    public static EntryBuilder entry() {
        return new EntryBuilder();
    }

    public static class EntryBuilder {
        private final SolarSystem system = new SolarSystem();
        private final TerminalMeta terminal = new TerminalMeta();

        public EntryBuilder system(String name) { system.name = name; return this; }
        public EntryBuilder code(String code) { system.code = code; return this; }
        public EntryBuilder planet(String v) { terminal.planetName = v; return this; }
        public EntryBuilder moon(String v) { terminal.moonName = v; return this; }
        public EntryBuilder orbit(String v) { terminal.orbitName = v; return this; }
        public EntryBuilder station(String v) { terminal.spaceStationName = v; return this; }
        public EntryBuilder city(String v) { terminal.cityName = v; return this; }
        public EntryBuilder outpost(String v) { terminal.outpostName = v; return this; }
        public EntryBuilder dockingPort(boolean v) { terminal.hasDockingPort = v; return this; }
        public EntryBuilder autoLoad(boolean v) { terminal.isAutoLoad = v; return this; }

        public InitEntry build() {
            return new InitEntry(system, terminal);
        }
    }

    /** A row where the player SELLS (revenue side): priceSell / scuSellStock. */
    public static CommodityPrice sellRow(String commodity, String terminal, double priceSell,
                                          long scuSellStock, long dateModified) {
        CommodityPrice p = new CommodityPrice();
        p.commodityName = commodity;
        p.terminalName = terminal;
        p.priceSell = priceSell;
        p.scuSellStock = scuSellStock;
        p.dateModified = dateModified;
        return p;
    }

    /** A row where the player BUYS (cost side): priceBuy / scuBuy. */
    public static CommodityPrice buyRow(String commodity, String terminal, double priceBuy,
                                         long scuBuy, long dateModified) {
        CommodityPrice p = new CommodityPrice();
        p.commodityName = commodity;
        p.terminalName = terminal;
        p.priceBuy = priceBuy;
        p.scuBuy = scuBuy;
        p.dateModified = dateModified;
        return p;
    }

    public static Vehicle ship(String slug, String name, int scu, String padType,
                                String containerSizes, boolean isSpaceship) {
        Vehicle v = new Vehicle();
        v.slug = slug;
        v.name = name;
        v.scu = scu;
        v.padType = padType;
        v.containerSizes = containerSizes;
        v.isSpaceship = isSpaceship;
        v.isQuantumCapable = true;
        return v;
    }

    /** 20 SCU, S pad: lands anywhere, no auto-load requirement. */
    public static Vehicle smallShip() {
        return ship("small-ship", "Small Ship", 20, "S", "1,2,4", true);
    }

    /** 500 SCU, L pad: lands, but needs auto-load (>= 400 SCU). */
    public static Vehicle bigManualShip() {
        return ship("big-ship", "Big Ship", 500, "L", "1,2,4,8,16", true);
    }

    /** 1000 SCU, XL pad: cannot land, needs a station or docking port. */
    public static Vehicle capitalShip() {
        return ship("capital-ship", "Capital Ship", 1000, "XL", "1,2,4,8,16", true);
    }
}
