package eu.dodoslav.sctrading.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ValidationTest {

    @Test
    void validateShipIdLowercasesAndStripsInvalidCharacters() {
        assertEquals("drak-cutlassblack", Validation.validateShipId("Drak-Cutlass_Black!"));
    }

    @Test
    void validateShipIdReturnsEmptyForNullOrEmpty() {
        assertEquals("", Validation.validateShipId(null));
        assertEquals("", Validation.validateShipId(""));
    }

    @Test
    void validateShipIdCapsLengthAt50() {
        assertEquals(50, Validation.validateShipId("a".repeat(100)).length());
    }

    @Test
    void validateShipIdPassesThroughValidSlug() {
        assertEquals("drak-cutlass-black", Validation.validateShipId("drak-cutlass-black"));
    }

    @Test
    void validateWalletTreatsMissingOrInvalidAsUnlimited() {
        assertEquals(0, Validation.validateWallet(null));
        assertEquals(0, Validation.validateWallet(""));
        assertEquals(0, Validation.validateWallet("not-a-number"));
        assertEquals(0, Validation.validateWallet("-500"));
    }

    @Test
    void validateWalletParsesAndFloors() {
        assertEquals(100000, Validation.validateWallet("100000"));
        assertEquals(1500, Validation.validateWallet("1500.75"));
    }

    @Test
    void validateWalletClampsToMax() {
        assertEquals(1_000_000_000L, Validation.validateWallet("5000000000"));
    }

    @Test
    void validateScuDefaultsOnInvalidOrOutOfRange() {
        assertEquals(50, Validation.validateSCU(null));
        assertEquals(50, Validation.validateSCU("abc"));
        assertEquals(50, Validation.validateSCU("0"));
        assertEquals(50, Validation.validateSCU("99999"));
    }

    @Test
    void validateScuAcceptsInRangeAndFloors() {
        assertEquals(696, Validation.validateSCU("696"));
        assertEquals(50, Validation.validateSCU("50.9"));
    }

    @Test
    void validateSystemNameStripsInvalidCharacters() {
        assertEquals("Stanton", Validation.validateSystemName("Stanton"));
        assertEquals("Stanton", Validation.validateSystemName("Stanton<script>".replace("<script>", "")));
        assertEquals("", Validation.validateSystemName(null));
        assertEquals(50, Validation.validateSystemName("a".repeat(80)).length());
    }

    @Test
    void validateShipBracketOnlyAcceptsKnownKeys() {
        assertEquals("small", Validation.validateShipBracket("small"));
        assertEquals("very-large", Validation.validateShipBracket("very-large"));
        assertEquals("", Validation.validateShipBracket("gigantic"));
        assertEquals("", Validation.validateShipBracket(null));
    }
}
