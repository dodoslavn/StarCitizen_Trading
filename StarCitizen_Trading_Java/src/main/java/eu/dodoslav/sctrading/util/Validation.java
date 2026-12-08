package eu.dodoslav.sctrading.util;

public final class Validation {

    private static final int SCU_DEFAULT = 50;
    private static final int SCU_MIN = 1;
    private static final int SCU_MAX = 10000;
    private static final long WALLET_MAX = 1_000_000_000L;
    private static final java.util.Set<String> VALID_SHIP_BRACKETS =
        java.util.Set.of("small", "medium", "large", "very-large");

    private Validation() {}

    public static int validateSCU(String input) {
        return validateSCU(input, SCU_DEFAULT, SCU_MIN, SCU_MAX);
    }

    public static int validateSCU(String input, int defaultValue, int min, int max) {
        if (input == null || input.isBlank()) return defaultValue;
        try {
            int v = Integer.parseInt(input.trim());
            if (v < min || v > max) return defaultValue;
            return v;
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    public static String validateSystemName(String input) {
        if (input == null) return "";
        String sanitized = input.replaceAll("[^a-zA-Z0-9\\-]", "");
        return sanitized.length() > 50 ? sanitized.substring(0, 50) : sanitized;
    }

    public static String validateShipId(String input) {
        if (input == null) return "";
        String sanitized = input.toLowerCase().replaceAll("[^a-z0-9\\-]", "");
        return sanitized.length() > 50 ? sanitized.substring(0, 50) : sanitized;
    }

    public static long validateWallet(String input) {
        if (input == null || input.isBlank()) return 0;
        try {
            long v = Long.parseLong(input.trim());
            if (v < 0) return 0;
            return Math.min(v, WALLET_MAX);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public static String validateShipBracket(String input) {
        return VALID_SHIP_BRACKETS.contains(input) ? input : "";
    }
}
