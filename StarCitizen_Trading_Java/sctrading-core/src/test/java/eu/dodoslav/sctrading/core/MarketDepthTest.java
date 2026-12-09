package eu.dodoslav.sctrading.core;

import eu.dodoslav.sctrading.core.analysis.MarketDepth;
import eu.dodoslav.sctrading.core.model.Location;
import eu.dodoslav.sctrading.core.model.Terminal;
import org.junit.jupiter.api.Test;

import java.util.List;

import static eu.dodoslav.sctrading.core.Fixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class MarketDepthTest {

    private static final Location STANTON = location("Stanton", "ST");
    private static final Location PYRO = location("Pyro", "PY");

    @Test
    void tradeableIsLimitedByTheSmallerSide() {
        Terminal source = terminal(1, "Source", STANTON);
        Terminal sink = terminal(2, "Sink", STANTON);

        // 500 available to buy, but only 80 of demand to sell into.
        List<MarketDepth> depths = MarketDepth.across(market(List.of(
                buyFrom("Aluminum", source, 100, 500, now()),
                sellTo("Aluminum", sink, 150, 80, now()))), null);

        assertEquals(1, depths.size());
        MarketDepth depth = depths.get(0);
        assertEquals(500, depth.supplyNow());
        assertEquals(80, depth.demandNow());
        assertEquals(80, depth.tradeableNow(), "capped by demand, not supply");
        assertEquals(50, depth.margin());
        assertEquals(4000, depth.potentialNow(), "80 x 50");
    }

    @Test
    void marginUsesTheBestPriceOnEachSide() {
        List<MarketDepth> depths = MarketDepth.across(market(List.of(
                buyFrom("Aluminum", terminal(1, "Dear", STANTON), 120, 100, now()),
                buyFrom("Aluminum", terminal(2, "Cheap", STANTON), 90, 100, now()),
                sellTo("Aluminum", terminal(3, "Low", STANTON), 130, 100, now()),
                sellTo("Aluminum", terminal(4, "High", STANTON), 200, 100, now()))), null);

        MarketDepth depth = depths.get(0);
        assertEquals(90, depth.bestBuyPrice());
        assertEquals(200, depth.bestSellPrice());
        assertEquals(110, depth.margin());
        assertEquals(2, depth.supplyTerminals());
        assertEquals(2, depth.demandTerminals());
    }

    @Test
    void commoditiesThatCannotProfitAreExcluded() {
        assertTrue(MarketDepth.across(market(List.of(
                buyFrom("Loss", terminal(1, "A", STANTON), 200, 100, now()),
                sellTo("Loss", terminal(2, "B", STANTON), 50, 100, now()))), null).isEmpty());
    }

    @Test
    void rankedByOpportunityNotMargin() {
        List<MarketDepth> depths = MarketDepth.across(market(List.of(
                // Big margin, almost nothing to trade.
                buyFrom("Thin", terminal(1, "A", STANTON), 100, 2, now()),
                sellTo("Thin", terminal(2, "B", STANTON), 1000, 2, now()),
                // Small margin, plenty of volume.
                buyFrom("Bulk", terminal(3, "C", STANTON), 100, 5000, now()),
                sellTo("Bulk", terminal(4, "D", STANTON), 150, 5000, now()))), null);

        assertEquals("Bulk", depths.get(0).commodity());
        assertTrue(depths.get(0).potentialNow() > depths.get(1).potentialNow());
    }

    @Test
    void systemFilterExcludesOtherSystems() {
        List<MarketDepth> depths = MarketDepth.across(market(List.of(
                buyFrom("Aluminum", terminal(1, "A", STANTON), 100, 100, now()),
                sellTo("Aluminum", terminal(2, "B", STANTON), 150, 100, now()),
                buyFrom("Titanium", terminal(3, "C", PYRO), 100, 100, now()),
                sellTo("Titanium", terminal(4, "D", PYRO), 150, 100, now()))), "Stanton");

        assertEquals(1, depths.size());
        assertEquals("Aluminum", depths.get(0).commodity());
    }

    @Test
    void fillPercentIsUnknownWithoutCapacity() {
        // Status tier 0 means UEX gave no fullness signal at all.
        MarketDepth depth = MarketDepth.across(market(List.of(
                buyFrom("Aluminum", terminal(1, "A", STANTON), 100, 100, now()),
                sellTo("Aluminum", terminal(2, "B", STANTON), 150, 100, now()))), null).get(0);

        assertEquals(-1, depth.supplyFillPercent());
        assertEquals(-1, depth.demandFillPercent());
    }
}
