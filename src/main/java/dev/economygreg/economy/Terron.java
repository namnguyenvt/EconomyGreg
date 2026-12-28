package dev.economygreg.economy;

import java.math.BigDecimal;

public final class Terron {

    private Terron() {}

    // ==========================================
    // CURRENCY CONFIGURATION
    // ==========================================

    public static final String NAME = "Terron";

    public static final String SYMBOL = "Ŧ";

    public static final long CENTS_PER_TERRON = 100L;

    public static final long MINIMUM_AMOUNT = 5L;

    public static final long STARTING_BALANCE = 0L;

    // ==========================================
    // DENOMINATIONS
    // ==========================================

    private static final int[] VALUES = {

            // Banknotes
            10000,
            5000,
            2000,
            1000,
            500,

            // Coins
            200,
            100,
            50,
            20,
            10,
            5
    };

    // ==========================================
    // DENOMINATION ACCESS
    // ==========================================

    public static int count() {
        return VALUES.length;
    }

    public static int cents(int index) {
        return VALUES[index];
    }

    public static int[] denominations() {
        return VALUES.clone();
    }

    // ==========================================
    // DISPLAY FORMATTING
    // ==========================================

    public static String display(long cents) {

        return SYMBOL
                + BigDecimal.valueOf(cents, 2)
                .toPlainString();
    }

    // ==========================================
    // AMOUNT PARSING
    // ==========================================

    public static long parse(String input) {

        if (!input.matches(
                "[0-9]{1,17}([.][0-9]{1,2})?"
        )) {

            throw new IllegalArgumentException(
                    "Invalid Terron amount"
            );
        }

        long cents = new BigDecimal(input)
                .movePointRight(2)
                .longValueExact();

        validate(cents);

        return cents;
    }

    // ==========================================
    // AMOUNT VALIDATION
    // ==========================================

    public static void validate(long cents) {

        if (cents <= 0
                || cents % MINIMUM_AMOUNT != 0) {

            throw new IllegalArgumentException(
                    "Amount must be a positive multiple of Ŧ0.05"
            );
        }
    }

    // ==========================================
    // DENOMINATION KEY
    // ==========================================

    public static String key(int cents) {

        if (cents >= 100) {

            return Integer.toString(
                    cents / 100
            );
        }

        return cents + "c";
    }

    // ==========================================
    // ITEM REGISTRY NAME
    // ==========================================

    public static String item(int cents) {

        String type = cents >= 500
                ? "note_"
                : "coin_";

        return "terron_" + type + key(cents);
    }

    // ==========================================
    // STACK VALUE
    // ==========================================

    public static int value(
            int index,
            int count
    ) {

        if (index < 0
                || index >= VALUES.length
                || count < 1
                || count > 64) {

            throw new IllegalArgumentException(
                    "Invalid denomination or quantity"
            );
        }

        return VALUES[index] * count;
    }
}