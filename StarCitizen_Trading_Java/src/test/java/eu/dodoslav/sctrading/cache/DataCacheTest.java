package eu.dodoslav.sctrading.cache;

import eu.dodoslav.sctrading.model.CommodityPrice;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static eu.dodoslav.sctrading.Fixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class DataCacheTest {

    @Test
    void startsEmpty() {
        DataCache cache = new DataCache();
        assertTrue(cache.getPrices().isEmpty());
        assertTrue(cache.getInitData().isEmpty());
        assertTrue(cache.getVehicles().isEmpty());
        assertTrue(cache.getTerminalDistances().isEmpty());
        assertNull(cache.getGameVersion());
        assertNull(cache.getLastUpdate());
        assertFalse(cache.hasData());
    }

    @Test
    void hasDataRequiresBothPricesAndInitData() {
        DataCache cache = new DataCache();
        cache.setPrices(List.of(sellRow("Aluminum", "A", 100, 10, now())));
        assertFalse(cache.hasData(), "prices alone are not enough");

        cache.setInitData(Map.of("A", entry().system("Stanton").build()));
        assertTrue(cache.hasData());
    }

    @Test
    void setPricesStampsLastUpdate() {
        DataCache cache = new DataCache();
        assertNull(cache.getLastUpdate());
        cache.setPrices(List.of(sellRow("Aluminum", "A", 100, 10, now())));
        assertNotNull(cache.getLastUpdate());
    }

    @Test
    void storedCollectionsAreUnmodifiable() {
        DataCache cache = new DataCache();
        cache.setPrices(new java.util.ArrayList<>(List.of(sellRow("Aluminum", "A", 100, 10, now()))));
        assertThrows(UnsupportedOperationException.class,
            () -> cache.getPrices().add(new CommodityPrice()));
    }

    @Test
    void confirmedMaxIsKeyedByPairAndSide() {
        DataCache cache = new DataCache();
        cache.setConfirmedMax("5_12", "sell", 300);
        cache.setConfirmedMax("5_12", "buy", 150);

        assertEquals(300L, cache.getConfirmedMax("5_12", "sell"));
        assertEquals(150L, cache.getConfirmedMax("5_12", "buy"));
        assertNull(cache.getConfirmedMax("5_12", "other"));
        assertNull(cache.getConfirmedMax("9_99", "sell"));
    }

    @Test
    void importConfirmedMaxReplacesPreviousContents() {
        DataCache cache = new DataCache();
        cache.setConfirmedMax("1_1", "sell", 10);
        cache.importConfirmedMax(Map.of("2_2", Map.of("buy", 20L)));

        assertNull(cache.getConfirmedMax("1_1", "sell"));
        assertEquals(20L, cache.getConfirmedMax("2_2", "buy"));
    }

    @Test
    void importConfirmedMaxToleratesNull() {
        DataCache cache = new DataCache();
        cache.setConfirmedMax("1_1", "sell", 10);
        cache.importConfirmedMax(null);
        assertTrue(cache.exportConfirmedMax().isEmpty());
    }

    @Test
    void terminalDistanceLookupIsOrderIndependent() {
        DataCache cache = new DataCache();
        cache.setTerminalDistances(Map.of("12_466", 99.0));

        assertEquals(99.0, cache.getTerminalDistance(12, 466));
        assertEquals(99.0, cache.getTerminalDistance(466, 12));
        assertNull(cache.getTerminalDistance(1, 2));
    }

    @Test
    void getInitEntryReturnsNullForUnknownTerminal() {
        DataCache cache = new DataCache();
        cache.setInitData(Map.of("A", entry().system("Stanton").build()));

        assertNotNull(cache.getInitEntry("A"));
        assertNull(cache.getInitEntry("Nope"));
    }
}
