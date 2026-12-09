package eu.dodoslav.sctrading.core;

import eu.dodoslav.sctrading.core.analysis.DataConfidence;
import eu.dodoslav.sctrading.core.analysis.RouteFinder;
import eu.dodoslav.sctrading.core.analysis.TradeRoute;
import eu.dodoslav.sctrading.core.market.MarketSnapshot;
import eu.dodoslav.sctrading.core.model.Location;
import eu.dodoslav.sctrading.core.model.Terminal;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static eu.dodoslav.sctrading.core.Fixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class RouteFinderTest {

    private static final Location STANTON = location("Stanton", "ST");
    private static final Location PYRO = location("Pyro", "PY");

    private static List<TradeRoute> find(MarketSnapshot market, RouteFinder.Criteria criteria) {
        return new RouteFinder(market).find(criteria);
    }

    @Test
    void pairsASourceAndADestinationOfTheSameCommodity() {
        Terminal source = terminal(1, "Source", STANTON);
        Terminal sink = terminal(2, "Sink", STANTON);

        List<TradeRoute> routes = find(market(List.of(
                sellTo("Aluminum", source, 100, 50, now()),
                buyFrom("Aluminum", sink, 40, 80, now()))),
                RouteFinder.Criteria.defaults());

        assertEquals(1, routes.size());
        TradeRoute route = routes.get(0);
        assertEquals("Aluminum", route.commodity());
        assertEquals(60, route.marginPerScu());
        assertEquals(50, route.quantityScu(), "capped by the stock on offer");
        assertEquals(3000, route.profit());
        assertEquals(2000, route.investment());
        assertEquals(150, route.roiPercent());
    }

    @Test
    void doesNotPairDifferentCommodities() {
        assertTrue(find(market(List.of(
                sellTo("Aluminum", terminal(1, "A", STANTON), 100, 50, now()),
                buyFrom("Titanium", terminal(2, "B", STANTON), 40, 80, now()))),
                RouteFinder.Criteria.defaults()).isEmpty());
    }

    @Test
    void rejectsRoutesThatDoNotProfit() {
        assertTrue(find(market(List.of(
                sellTo("Aluminum", terminal(1, "A", STANTON), 40, 50, now()),
                buyFrom("Aluminum", terminal(2, "B", STANTON), 100, 80, now()))),
                RouteFinder.Criteria.defaults()).isEmpty());
    }

    @Test
    void confidenceFollowsTheWeakerOfTheTwoQuotes() {
        TradeRoute route = find(market(List.of(
                sellTo("Aluminum", terminal(1, "A", STANTON), 100, 50, now()),
                buyFrom("Aluminum", terminal(2, "B", STANTON), 40, 80, daysAgo(10)))),
                RouteFinder.Criteria.defaults()).get(0);

        assertEquals(DataConfidence.AGING, route.confidence());
        assertEquals(3000, route.profit(), "raw profit is undiscounted");
        assertEquals(3000 * 0.30 * route.survival(), route.expectedProfit(), 1e-9);
    }

    @Test
    void capsQuantityByShipCapacity() {
        TradeRoute route = find(market(List.of(
                sellTo("Aluminum", terminal(1, "A", STANTON), 100, 5000, now()),
                buyFrom("Aluminum", terminal(2, "B", STANTON), 40, 5000, now()))),
                RouteFinder.Criteria.defaults().withShip(ship("small", 20, "S"))).get(0);

        assertEquals(20, route.quantityScu());
    }

    @Test
    void capsQuantityByWallet() {
        RouteFinder.Criteria criteria = new RouteFinder.Criteria(
                ship("small", 20, "S"), 100, null, false, false, 30,
                RouteFinder.Sort.PROFIT_PER_HOUR);

        TradeRoute route = find(market(List.of(
                sellTo("Aluminum", terminal(1, "A", STANTON), 100, 5000, now()),
                buyFrom("Aluminum", terminal(2, "B", STANTON), 40, 5000, now()))),
                criteria).get(0);

        assertEquals(2, route.quantityScu(), "floor(100/40), tighter than the hold");
    }

    @Test
    void dropsTheRouteWhenNothingIsAffordable() {
        RouteFinder.Criteria criteria = new RouteFinder.Criteria(
                ship("small", 20, "S"), 10, null, false, false, 30,
                RouteFinder.Sort.PROFIT_PER_HOUR);

        assertTrue(find(market(List.of(
                sellTo("Aluminum", terminal(1, "A", STANTON), 100, 5000, now()),
                buyFrom("Aluminum", terminal(2, "B", STANTON), 40, 5000, now()))),
                criteria).isEmpty());
    }

    @Test
    void systemFilterRequiresBothEndsInThatSystem() {
        MarketSnapshot market = market(List.of(
                sellTo("Aluminum", terminal(1, "StantonSink", STANTON), 100, 50, now()),
                buyFrom("Aluminum", terminal(2, "StantonSource", STANTON), 40, 80, now()),
                buyFrom("Aluminum", terminal(3, "PyroSource", PYRO), 40, 80, now())));

        RouteFinder.Criteria criteria = new RouteFinder.Criteria(
                null, 0, "Stanton", false, false, 30, RouteFinder.Sort.PROFIT_PER_HOUR);

        List<TradeRoute> routes = find(market, criteria);
        assertEquals(1, routes.size());
        assertEquals("StantonSource", routes.get(0).buyAt().name());
    }

    @Test
    void safeOnlyDropsRoutesTouchingARiskySystem() {
        MarketSnapshot market = market(List.of(
                sellTo("Aluminum", terminal(1, "StantonSink", STANTON), 100, 50, now()),
                buyFrom("Aluminum", terminal(2, "StantonSource", STANTON), 40, 80, now()),
                buyFrom("Aluminum", terminal(3, "PyroSource", PYRO), 40, 80, now())));

        RouteFinder.Criteria criteria = new RouteFinder.Criteria(
                null, 0, null, true, false, 30, RouteFinder.Sort.PROFIT_PER_HOUR);

        List<TradeRoute> routes = find(market, criteria);
        assertEquals(1, routes.size());
        assertEquals("StantonSource", routes.get(0).buyAt().name());
        assertEquals(0.98, routes.get(0).survival());
    }

    @Test
    void sameSystemOnlyDropsCrossSystemRoutes() {
        MarketSnapshot market = market(List.of(
                sellTo("Aluminum", terminal(1, "StantonSink", STANTON), 100, 50, now()),
                buyFrom("Aluminum", terminal(2, "StantonSource", STANTON), 40, 80, now()),
                buyFrom("Aluminum", terminal(3, "PyroSource", PYRO), 40, 80, now())));

        RouteFinder.Criteria criteria = new RouteFinder.Criteria(
                null, 0, null, false, true, 30, RouteFinder.Sort.PROFIT_PER_HOUR);

        List<TradeRoute> routes = find(market, criteria);
        assertEquals(1, routes.size());
        assertFalse(routes.get(0).crossesSystems());
    }

    @Test
    void honoursTheResultLimitAndSortsBestFirst() {
        List<eu.dodoslav.sctrading.core.model.PriceQuote> quotes = new ArrayList<>();
        for (int i = 0; i < 40; i++) {
            quotes.add(sellTo("C" + i, terminal(i * 2, "Sink" + i, STANTON), 100 + i, 50, now()));
            quotes.add(buyFrom("C" + i, terminal(i * 2 + 1, "Source" + i, STANTON), 10, 80, now()));
        }
        RouteFinder.Criteria criteria = new RouteFinder.Criteria(
                null, 0, null, false, false, 30, RouteFinder.Sort.EXPECTED_PROFIT);

        List<TradeRoute> routes = find(market(quotes), criteria);
        assertEquals(30, routes.size());
        for (int i = 1; i < routes.size(); i++) {
            assertTrue(routes.get(i - 1).expectedProfit() >= routes.get(i).expectedProfit());
        }
    }

    @Test
    void rankingByProfitPerHourPrefersTheQuickerRun() {
        Terminal slowSink = terminal(1, "SlowSink", outpost("Pyro", "PY", "Bloom", "Remote"));
        Terminal slowSource = terminal(2, "SlowSource", outpost("Stanton", "ST", "ArcCorp", "Far"));
        Terminal fastSink = autoLoadTerminal(3, "FastSink", station("Stanton", "ST", "ArcCorp", "A"));
        Terminal fastSource = autoLoadTerminal(4, "FastSource", station("Stanton", "ST", "ArcCorp", "B"));

        List<TradeRoute> routes = find(market(List.of(
                sellTo("Slow", slowSink, 200, 50, now()),
                buyFrom("Slow", slowSource, 100, 80, now()),
                sellTo("Fast", fastSink, 200, 50, now()),
                buyFrom("Fast", fastSource, 100, 80, now()))),
                RouteFinder.Criteria.defaults());

        assertEquals("Fast", routes.get(0).commodity());
        assertTrue(routes.get(0).profitPerHour() > routes.get(1).profitPerHour());
    }

    @Test
    void everyRouteHasAPositiveTripTime() {
        TradeRoute route = find(market(List.of(
                sellTo("Aluminum", terminal(1, "A", STANTON), 100, 50, now()),
                buyFrom("Aluminum", terminal(2, "B", STANTON), 40, 80, now()))),
                RouteFinder.Criteria.defaults()).get(0);

        assertTrue(route.tripMinutes() > 0);
        assertTrue(route.profitPerHour() > 0);
        assertEquals(route.expectedProfit() / (route.tripMinutes() / 60.0),
                route.profitPerHour(), 1e-9);
    }
}
