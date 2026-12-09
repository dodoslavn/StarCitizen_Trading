package eu.dodoslav.sctrading.core;

import eu.dodoslav.sctrading.core.analysis.DataConfidence;
import eu.dodoslav.sctrading.core.analysis.ReportingPriority;
import eu.dodoslav.sctrading.core.analysis.RiskModel;
import eu.dodoslav.sctrading.core.model.Location;
import eu.dodoslav.sctrading.core.model.Ship;
import eu.dodoslav.sctrading.core.model.StockLevel;
import eu.dodoslav.sctrading.core.model.Terminal;
import eu.dodoslav.sctrading.core.text.Numbers;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static eu.dodoslav.sctrading.core.Fixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class DomainTest {

    // ---------- StockLevel ----------

    @Test
    void capacityIsInferredFromTheStatusTier() {
        // Tier 1 of 7 holding 100 implies roughly 700 in total.
        assertEquals(700, StockLevel.estimated(100, 1).capacity());
        assertEquals(700, StockLevel.estimated(700, 7).capacity());
        assertFalse(StockLevel.estimated(100, 1).confirmed());
    }

    @Test
    void noSignalMeansNoCapacityRatherThanZeroCapacity() {
        assertFalse(StockLevel.estimated(100, 0).known());
        assertFalse(StockLevel.estimated(0, 5).known());
        assertEquals(-1, StockLevel.estimated(100, 0).fillPercent());
    }

    @Test
    void holdingMoreThanEverRecordedRaisesTheCapacity() {
        // A terminal sitting on 900 when history only ever saw 500 is itself
        // evidence of a larger hold; reporting 180% full would be nonsense.
        StockLevel level = StockLevel.confirmed(900, 500);
        assertEquals(900, level.capacity());
        assertEquals(100, level.fillPercent());
    }

    @Test
    void fillRatioReflectsHowFullATerminalIs() {
        StockLevel level = StockLevel.confirmed(250, 1000);
        assertEquals(0.25, level.fillRatio(), 1e-9);
        assertEquals(25, level.fillPercent());
        assertTrue(level.confirmed());
    }

    // ---------- Ship feasibility ----------

    @Test
    void shipsWithoutLandingGearNeedAStationOrDockingPort() {
        Ship capital = new Ship("cap", "Capital", "Corp", 1000, "XL", null);
        Location place = location("Stanton", "ST");

        assertTrue(capital.canUse(new Terminal(1, "Station",
                station("Stanton", "ST", "Hurston", "Everus"), false, false, false)));
        assertTrue(capital.canUse(new Terminal(2, "Docked", place, false, true, false)));
        assertFalse(capital.canUse(new Terminal(3, "Ground", place, false, false, false)));
    }

    @Test
    void bigShipsCannotUseManualLoadingTerminals() {
        Ship big = new Ship("big", "Big", "Corp", 500, "L", null);
        Location place = location("Stanton", "ST");

        assertTrue(big.requiresAutoLoad());
        assertTrue(big.canUse(new Terminal(1, "Auto", place, false, false, true)));
        assertFalse(big.canUse(new Terminal(2, "Manual", place, false, false, false)));
    }

    @Test
    void smallShipsGoAnywhereTheyCanLand() {
        Ship small = new Ship("small", "Small", "Corp", 20, "S", null);
        assertFalse(small.requiresAutoLoad());
        assertTrue(small.canUse(new Terminal(1, "Manual",
                location("Stanton", "ST"), false, false, false)));
    }

    @Test
    void boxSizesMustOverlapAndUnknownCountsAsCompatible() {
        Ship ship = new Ship("s", "S", "Corp", 100, "M", "1,2,4");
        assertTrue(ship.boxesFit("4,8,16"));
        assertFalse(ship.boxesFit("8,16,32"));
        assertTrue(ship.boxesFit(null), "unknown must not hide a trade");
        assertTrue(new Ship("s", "S", "Corp", 100, "M", null).boxesFit("8"));
    }

    @Test
    void repeatedBoxSizesDoNotBreakTheComparison() {
        // Set.of would reject the duplicate; the comparison must survive it.
        assertTrue(new Ship("s", "S", "Corp", 100, "M", "1,1,2").boxesFit("2"));
    }

    // ---------- Location ----------

    @Test
    void locationTrailSkipsBlanksAndRepeats() {
        Location location = new Location("Stanton", "ST", "ArcCorp", null,
                "ArcCorp", null, "Area 18", null);
        assertEquals("Stanton > ArcCorp > Area 18", location.trail());
    }

    @Test
    void locationKindDrivesApproachTime() {
        assertEquals(Location.Kind.STATION,
                station("Stanton", "ST", "Hurston", "Everus").kind());
        assertEquals(Location.Kind.OUTPOST,
                outpost("Stanton", "ST", "Hurston", "HDMS").kind());
        assertEquals(Location.Kind.UNKNOWN, location("Stanton", "ST").kind());
    }

    // ---------- Risk and confidence ----------

    @Test
    void riskFollowsTheMoreDangerousEnd() {
        assertEquals(0.60, RiskModel.survival(
                location("Stanton", "ST"), location("Pyro", "PY")));
        assertEquals(RiskModel.Band.RISKY, RiskModel.band(0.60));
        assertEquals(RiskModel.Band.SAFE, RiskModel.band(0.98));
    }

    @Test
    void unknownSystemsGetTheDefaultAndDoNotThrow() {
        assertEquals(0.90, RiskModel.survival(location("Somewhere New", "XX")));
        assertEquals(0.90, RiskModel.survival((Location) null));
        assertEquals(0.90, RiskModel.survival(
                new Location(null, "?", null, null, null, null, null, null)));
    }

    @Test
    void undatedQuotesAreTrustedLeast() {
        assertEquals(DataConfidence.STALE, DataConfidence.of(0));
        assertEquals(DataConfidence.FRESH, DataConfidence.of(now()));
        assertEquals(DataConfidence.RECENT, DataConfidence.of(daysAgo(3)));
        assertEquals(DataConfidence.AGING, DataConfidence.of(daysAgo(10)));
        assertEquals(DataConfidence.STALE, DataConfidence.of(daysAgo(40)));
    }

    @Test
    void theWeakerConfidenceGoverns() {
        assertEquals(DataConfidence.AGING,
                DataConfidence.weaker(DataConfidence.FRESH, DataConfidence.AGING));
    }

    // ---------- Reporting priorities ----------

    @Test
    void terminalsAreJudgedByTheirNewestReading() {
        Terminal terminal = terminal(1, "Outpost",
                outpost("Stanton", "ST", "Hurston", "HDMS"));

        // Old reading on one commodity, fresh on another: nobody needs to go.
        Map<String, List<ReportingPriority>> groups = ReportingPriority.byPlanet(
                market(List.of(
                        sellTo("Aluminum", terminal, 100, 10, daysAgo(60)),
                        sellTo("Titanium", terminal, 100, 10, now()))),
                null, false);

        ReportingPriority entry = groups.get("Hurston").get(0);
        assertEquals(ReportingPriority.Urgency.FRESH, entry.urgency());
    }

    @Test
    void kiosksAreHiddenUnlessAskedFor() {
        Terminal kiosk = terminal(1, "Platinum CRU-L1",
                station("Stanton", "ST", "Crusader", "CRU-L1"));
        var snapshot = market(List.of(sellTo("Aluminum", kiosk, 100, 10, daysAgo(40))));

        assertTrue(ReportingPriority.byPlanet(snapshot, null, false).isEmpty());
        assertFalse(ReportingPriority.byPlanet(snapshot, null, true).isEmpty());
    }

    @Test
    void urgencyRisesWithAge() {
        Terminal terminal = terminal(1, "T", outpost("Stanton", "ST", "Hurston", "HDMS"));
        assertEquals(ReportingPriority.Urgency.URGENT, ReportingPriority
                .byPlanet(market(List.of(sellTo("A", terminal, 1, 1, daysAgo(40)))), null, false)
                .get("Hurston").get(0).urgency());
        assertEquals(ReportingPriority.Urgency.AGING, ReportingPriority
                .byPlanet(market(List.of(sellTo("A", terminal, 1, 1, daysAgo(10)))), null, false)
                .get("Hurston").get(0).urgency());
    }

    @Test
    void terminalsWithoutAPlanetFallIntoTheCatchAll() {
        Terminal drifting = terminal(1, "Deep Space", location("Pyro", "PY"));
        assertTrue(ReportingPriority
                .byPlanet(market(List.of(sellTo("A", drifting, 1, 1, now()))), null, false)
                .containsKey("Elsewhere"));
    }

    // ---------- Formatting ----------

    @Test
    void numbersGroupThousandsWithSpaces() {
        assertEquals("12 345", Numbers.readable(12345L));
        assertEquals("1 234.567", Numbers.readable(1234.567));
        assertEquals("0", Numbers.readable(0L));
    }

    @Test
    void durationsReadNaturally() {
        assertEquals("~18 min", Numbers.duration(18));
        assertEquals("~1h 15m", Numbers.duration(75));
        assertEquals("~2h", Numbers.duration(120));
        assertEquals("~19 min", Numbers.duration(18.6));
    }
}
