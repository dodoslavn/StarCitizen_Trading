package eu.dodoslav.sctrading.util;

import eu.dodoslav.sctrading.Fixtures;
import eu.dodoslav.sctrading.model.InitEntry;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class TravelTimeTest {

    private static final InitEntry STANTON_ARCCORP =
        Fixtures.entry().system("Stanton").planet("ArcCorp").build();
    private static final InitEntry STANTON_HURSTON =
        Fixtures.entry().system("Stanton").planet("Hurston").build();
    private static final InitEntry PYRO_BLOOM =
        Fixtures.entry().system("Pyro").planet("Bloom").build();

    @Test
    void classifyTerminalByLocationField() {
        assertEquals("station", TravelTime.classifyTerminal(Fixtures.entry().station("ARC-L1").build()));
        assertEquals("city", TravelTime.classifyTerminal(Fixtures.entry().city("Area 18").build()));
        assertEquals("moon", TravelTime.classifyTerminal(Fixtures.entry().moon("Wala").build()));
        assertEquals("outpost", TravelTime.classifyTerminal(Fixtures.entry().outpost("ArcCorp 045").build()));
        assertEquals("unknown", TravelTime.classifyTerminal(Fixtures.entry().build()));
        assertEquals("unknown", TravelTime.classifyTerminal(null));
    }

    @Test
    void classifyTerminalPrioritisesStation() {
        assertEquals("station",
            TravelTime.classifyTerminal(Fixtures.entry().station("X").city("Y").build()));
    }

    @Test
    void loadTimeIsFixedFourMinutesAtAutoLoadTerminal() {
        InitEntry auto = Fixtures.entry().autoLoad(true).build();
        assertEquals(4, TravelTime.loadTimeMin(auto, 10));
        assertEquals(4, TravelTime.loadTimeMin(auto, 5000));
    }

    @Test
    void loadTimeScalesLinearlyAtManualTerminal() {
        InitEntry manual = Fixtures.entry().autoLoad(false).build();
        assertEquals(3, TravelTime.loadTimeMin(manual, 0));
        assertEquals(3 + 100 * 0.15, TravelTime.loadTimeMin(manual, 100), 1e-9);
        assertEquals(3 + 500 * 0.15, TravelTime.loadTimeMin(Fixtures.entry().build(), 500), 1e-9);
    }

    @Test
    void largeManualLoadFarExceedsAutoLoad() {
        double manual = TravelTime.loadTimeMin(Fixtures.entry().autoLoad(false).build(), 500);
        double auto = TravelTime.loadTimeMin(Fixtures.entry().autoLoad(true).build(), 500);
        assertTrue(manual > auto * 10);
    }

    @Test
    void travelTimeHeuristicBySameOrbitPlanetSystem() {
        assertEquals(5, TravelTime.travelTimeMin(STANTON_ARCCORP, STANTON_ARCCORP, 0, 0, null));
        assertEquals(10, TravelTime.travelTimeMin(STANTON_ARCCORP, STANTON_HURSTON, 0, 0, null));
        assertEquals(20, TravelTime.travelTimeMin(STANTON_ARCCORP, PYRO_BLOOM, 0, 0, null));
    }

    @Test
    void travelTimeTreatsTwoUnknownTerminalsAsSameOrbit() {
        // Both sides have null system and planet, so they compare equal — this
        // matches the JS behaviour and keeps synthetic/incomplete data usable.
        assertEquals(5, TravelTime.travelTimeMin(null, null, 0, 0, Map.of()));
    }

    @Test
    void travelTimeUsesRealDistanceWhenAvailable() {
        // 99 Gm / 150,000,000 m/s = 660s = 11 min, not the flat 20-min heuristic
        double result = TravelTime.travelTimeMin(STANTON_ARCCORP, PYRO_BLOOM, 12, 23, Map.of("12_23", 99.0));
        assertEquals(11, result, 0.5);
        assertNotEquals(20, result);
    }

    @Test
    void travelTimeChecksBothKeyOrders() {
        double result = TravelTime.travelTimeMin(STANTON_ARCCORP, PYRO_BLOOM, 12, 23, Map.of("23_12", 99.0));
        assertEquals(11, result, 0.5);
    }

    @Test
    void travelTimeFallsBackToHeuristicWhenPairMissing() {
        assertEquals(20, TravelTime.travelTimeMin(STANTON_ARCCORP, PYRO_BLOOM, 12, 23, Map.of("999_888", 50.0)));
        assertEquals(20, TravelTime.travelTimeMin(STANTON_ARCCORP, PYRO_BLOOM, 0, 0, null));
    }

    @Test
    void estimateTripTimeSumsApproachLoadTravelAtBothEnds() {
        InitEntry buy = Fixtures.entry().system("Stanton").planet("ArcCorp").station("A").autoLoad(true).build();
        InitEntry sell = Fixtures.entry().system("Stanton").planet("ArcCorp").station("B").autoLoad(true).build();
        // 3 approach + 4 auto-load + 5 travel + 3 approach + 4 auto-load
        assertEquals(19, TravelTime.estimateTripTimeMin(buy, sell, 100, 0, 0, null), 1e-9);
    }

    @Test
    void autoLoadRoutesAreShorterThanManualOnes() {
        InitEntry autoBuy = Fixtures.entry().system("Stanton").planet("ArcCorp").station("A").autoLoad(true).build();
        InitEntry autoSell = Fixtures.entry().system("Stanton").planet("ArcCorp").station("B").autoLoad(true).build();
        InitEntry manBuy = Fixtures.entry().system("Stanton").planet("ArcCorp").outpost("C").autoLoad(false).build();
        InitEntry manSell = Fixtures.entry().system("Stanton").planet("ArcCorp").outpost("D").autoLoad(false).build();

        assertTrue(TravelTime.estimateTripTimeMin(autoBuy, autoSell, 300, 0, 0, null)
            < TravelTime.estimateTripTimeMin(manBuy, manSell, 300, 0, 0, null));
    }

    @Test
    void loadingDominatesTripTimeForBigManualLoad() {
        InitEntry outpost = Fixtures.entry().system("Stanton").planet("ArcCorp")
            .outpost("Remote Mining Site").autoLoad(false).build();
        double total = TravelTime.estimateTripTimeMin(outpost, outpost, 2000, 0, 0, null);
        assertTrue(total > 600, "expected > 600 but was " + total);
        double loadOnly = 2 * (3 + 2000 * 0.15);
        assertTrue(loadOnly / total > 0.9);
    }

    @Test
    void crossSystemTakesLongerThanSameSystem() {
        InitEntry a = Fixtures.entry().system("Stanton").planet("ArcCorp").station("A").autoLoad(true).build();
        InitEntry b = Fixtures.entry().system("Stanton").planet("ArcCorp").station("B").autoLoad(true).build();
        InitEntry pyro = Fixtures.entry().system("Pyro").planet("Bloom").station("C").autoLoad(true).build();

        assertTrue(TravelTime.estimateTripTimeMin(a, pyro, 100, 0, 0, null)
            > TravelTime.estimateTripTimeMin(a, b, 100, 0, 0, null));
    }
}
