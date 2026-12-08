package eu.dodoslav.sctrading.util;

import eu.dodoslav.sctrading.Fixtures;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RiskTest {

    @Test
    void returnsKnownSurvivalForSameSystemRoute() {
        assertEquals(Risk.SYSTEM_SURVIVAL.get("Stanton"), Risk.routeSurvival(
            Fixtures.entry().system("Stanton").build(),
            Fixtures.entry().system("Stanton").build()));
    }

    @Test
    void returnsLowerOfTheTwoSides() {
        assertEquals(Risk.SYSTEM_SURVIVAL.get("Pyro"), Risk.routeSurvival(
            Fixtures.entry().system("Stanton").build(),
            Fixtures.entry().system("Pyro").build()));
        assertEquals(Risk.SYSTEM_SURVIVAL.get("Pyro"), Risk.routeSurvival(
            Fixtures.entry().system("Pyro").build(),
            Fixtures.entry().system("Stanton").build()));
        assertEquals(Math.min(Risk.SYSTEM_SURVIVAL.get("Nyx"), Risk.SYSTEM_SURVIVAL.get("Pyro")),
            Risk.routeSurvival(
                Fixtures.entry().system("Nyx").build(),
                Fixtures.entry().system("Pyro").build()));
    }

    @Test
    void fallsBackToDefaultForUnknownOrMissingSystem() {
        assertEquals(Risk.DEFAULT_SURVIVAL, Risk.routeSurvival(
            Fixtures.entry().system("SomeNewSystem").build(),
            Fixtures.entry().system("Stanton").build()));
        assertEquals(Risk.DEFAULT_SURVIVAL, Risk.routeSurvival(
            null, Fixtures.entry().system("Stanton").build()));
        // A terminal with no system must not blow up on the immutable-map lookup
        assertEquals(Risk.DEFAULT_SURVIVAL, Risk.routeSurvival(
            Fixtures.entry().build(), Fixtures.entry().build()));
    }
}
