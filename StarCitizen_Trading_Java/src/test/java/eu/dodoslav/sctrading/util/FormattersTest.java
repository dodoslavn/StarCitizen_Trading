package eu.dodoslav.sctrading.util;

import eu.dodoslav.sctrading.util.Formatters.Staleness;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FormattersTest {

    private static long now() {
        return System.currentTimeMillis() / 1000;
    }

    private static long daysAgo(double n) {
        return now() - (long) (n * 24 * 60 * 60);
    }

    @Test
    void readableNumberGroupsThousandsWithSpaces() {
        assertEquals("12 345", Formatters.readableNumber(12345L));
        assertEquals("12 345", Formatters.readableNumber(12345.0));
    }

    @Test
    void readableNumberKeepsFractionDigits() {
        assertEquals("1 234.567", Formatters.readableNumber(1234.567));
    }

    @Test
    void stalenessTreatsMissingTimestampAsFresh() {
        assertEquals(Staleness.FRESH, Formatters.getStalenessLevel(0, 1440, 4320));
    }

    @Test
    void stalenessClassifiesByAge() {
        assertEquals(Staleness.FRESH, Formatters.getStalenessLevel(now(), 1440, 4320));
        assertEquals(Staleness.STALE, Formatters.getStalenessLevel(daysAgo(2), 1440, 4320));
        assertEquals(Staleness.VERY_STALE, Formatters.getStalenessLevel(daysAgo(10), 1440, 4320));
    }

    @Test
    void dataAgeConfidenceTreatsMissingTimestampAsLowest() {
        assertEquals(0.05, Formatters.dataAgeConfidence(0));
    }

    @Test
    void dataAgeConfidenceTiers() {
        assertEquals(1.0, Formatters.dataAgeConfidence(now()));
        assertEquals(1.0, Formatters.dataAgeConfidence(daysAgo(0.5)));
        assertEquals(0.7, Formatters.dataAgeConfidence(daysAgo(3)));
        assertEquals(0.7, Formatters.dataAgeConfidence(daysAgo(6)));
        assertEquals(0.3, Formatters.dataAgeConfidence(daysAgo(7)));
        assertEquals(0.3, Formatters.dataAgeConfidence(daysAgo(29)));
        assertEquals(0.05, Formatters.dataAgeConfidence(daysAgo(30)));
        assertEquals(0.05, Formatters.dataAgeConfidence(daysAgo(100)));
    }

    @Test
    void formatDateTimeReturnsUnknownForMissingTimestamp() {
        assertEquals("Unknown", Formatters.formatDateTime(0));
    }

    @Test
    void formatDateTimeFormatsUtcSlovakStyle() {
        // 2026-01-01 00:00:00 UTC
        assertEquals("1. 1. 2026 00:00 UTC", Formatters.formatDateTime(1767225600L));
    }

    @Test
    void formatContainerSizes() {
        assertEquals("Unknown", Formatters.formatContainerSizes(""));
        assertEquals("Unknown", Formatters.formatContainerSizes(null));
        assertEquals("1, 2, 4, 8 SCU", Formatters.formatContainerSizes("1,2,4,8"));
    }

    @Test
    void estimateMaxInventoryReturnsZeroWithoutSignal() {
        assertEquals(0, Formatters.estimateMaxInventory(0, 5));
        assertEquals(0, Formatters.estimateMaxInventory(100, 0));
    }

    @Test
    void estimateMaxInventoryScalesLinearlyWithStatusTier() {
        assertEquals(700, Formatters.estimateMaxInventory(700, 7));
        assertEquals(350, Formatters.estimateMaxInventory(350, 7));
        assertEquals(700, Formatters.estimateMaxInventory(100, 1));
        assertEquals(700, Formatters.estimateMaxInventory(200, 2));
    }

    @Test
    void estimateMaxInventoryClampsStatusAboveMaxTier() {
        assertEquals(Formatters.estimateMaxInventory(500, 7), Formatters.estimateMaxInventory(500, 99));
    }

    @Test
    void stockUsageClassIsEmptyWhenStaleOrMaxUnknown() {
        assertEquals("", Formatters.stockUsageClass(10, 100, "buy", Staleness.STALE));
        assertEquals("", Formatters.stockUsageClass(10, 100, "buy", Staleness.VERY_STALE));
        assertEquals("", Formatters.stockUsageClass(10, 0, "buy", Staleness.FRESH));
    }

    @Test
    void stockUsageClassBuySide() {
        assertEquals("stock-orange", Formatters.stockUsageClass(10, 100, "buy", Staleness.FRESH));
        assertEquals("stock-orange", Formatters.stockUsageClass(30, 100, "buy", Staleness.FRESH));
        assertEquals("", Formatters.stockUsageClass(50, 100, "buy", Staleness.FRESH));
        assertEquals("stock-green", Formatters.stockUsageClass(70, 100, "buy", Staleness.FRESH));
        assertEquals("stock-green", Formatters.stockUsageClass(100, 100, "buy", Staleness.FRESH));
    }

    @Test
    void stockUsageClassSellSide() {
        assertEquals("stock-green", Formatters.stockUsageClass(10, 100, "sell", Staleness.FRESH));
        assertEquals("stock-green", Formatters.stockUsageClass(30, 100, "sell", Staleness.FRESH));
        assertEquals("", Formatters.stockUsageClass(50, 100, "sell", Staleness.FRESH));
        assertEquals("stock-red", Formatters.stockUsageClass(70, 100, "sell", Staleness.FRESH));
        assertEquals("stock-red", Formatters.stockUsageClass(100, 100, "sell", Staleness.FRESH));
    }

    @Test
    void escapeHtmlEscapesTheFiveDangerousCharacters() {
        assertEquals("a &amp; b", Formatters.escapeHtml("a & b"));
        assertEquals("&lt;script&gt;", Formatters.escapeHtml("<script>"));
        assertEquals("&quot;quoted&quot;", Formatters.escapeHtml("\"quoted\""));
        assertEquals("it&#39;s", Formatters.escapeHtml("it's"));
    }

    @Test
    void escapeHtmlNeutralisesHostileTerminalName() {
        String escaped = Formatters.escapeHtml("Foo\"><img src=x onerror=alert(1)>");
        assertFalse(escaped.contains("<"));
        assertFalse(escaped.contains("\""));
        assertTrue(escaped.contains("&lt;img"));
    }

    @Test
    void escapeHtmlLeavesPlainStringsAndCoercesNullish() {
        assertEquals("Aluminum", Formatters.escapeHtml("Aluminum"));
        assertEquals("", Formatters.escapeHtml(null));
        assertEquals("42", Formatters.escapeHtml(42));
    }

    @Test
    void decodeHtmlEntitiesHandlesUexBakedEntities() {
        assertEquals("Grey's Market", Formatters.decodeHtmlEntities("Grey&apos;s Market"));
        assertEquals("a & b", Formatters.decodeHtmlEntities("a &amp; b"));
        assertEquals("<script>", Formatters.decodeHtmlEntities("&lt;script&gt;"));
        assertEquals("Aegis Dynamics", Formatters.decodeHtmlEntities("Aegis Dynamics"));
        assertEquals("", Formatters.decodeHtmlEntities(null));
    }

    @Test
    void decodeThenEscapeRoundTripsToOriginalText() {
        String decoded = Formatters.decodeHtmlEntities("Grey&apos;s Market");
        assertEquals("Grey&#39;s Market", Formatters.escapeHtml(decoded));
    }

    @Test
    void formatDuration() {
        assertEquals("~18 min", Formatters.formatDuration(18));
        assertEquals("~59 min", Formatters.formatDuration(59));
        assertEquals("~1h 15m", Formatters.formatDuration(75));
        assertEquals("~2h 30m", Formatters.formatDuration(150));
        assertEquals("~2h", Formatters.formatDuration(120));
        assertEquals("~18 min", Formatters.formatDuration(18.4));
        assertEquals("~19 min", Formatters.formatDuration(18.6));
    }
}
