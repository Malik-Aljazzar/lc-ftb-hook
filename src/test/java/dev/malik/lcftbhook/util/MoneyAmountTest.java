package dev.malik.lcftbhook.util;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.OptionalLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MoneyAmountTest {
    // Lightman's Currency's chain: copper 1, iron 10, gold 100, emerald 1000, diamond 10000.
    private static final Map<String, Long> UNITS = Map.of(
            "c", 1L, "i", 10L, "g", 100L, "e", 1000L, "d", 10000L, "diamondcoin", 10000L);

    @Test
    void plainNumberIsTheSmallestCoin() {
        assertEquals(OptionalLong.of(24000), MoneyAmount.parse("24000", UNITS));
    }

    @Test
    void parsesTheNotationTheModPrints() {
        assertEquals(OptionalLong.of(24000), MoneyAmount.parse("2d4e", UNITS));
        assertEquals(OptionalLong.of(24000), MoneyAmount.parse("2d 4e", UNITS));
        assertEquals(OptionalLong.of(24000), MoneyAmount.parse(" 2D4E ", UNITS));
        assertEquals(OptionalLong.of(9900), MoneyAmount.parse("9e9g", UNITS));
        assertEquals(OptionalLong.of(20005), MoneyAmount.parse("2d5", UNITS));
        assertEquals(OptionalLong.of(30000), MoneyAmount.parse("3diamondcoin", UNITS));
    }

    @Test
    void rejectsWhatItCannotRead() {
        assertTrue(MoneyAmount.parse("", UNITS).isEmpty());
        assertTrue(MoneyAmount.parse("d", UNITS).isEmpty());
        assertTrue(MoneyAmount.parse("2x", UNITS).isEmpty());
        assertTrue(MoneyAmount.parse("0", UNITS).isEmpty());
        assertTrue(MoneyAmount.parse("-5", UNITS).isEmpty());
        assertTrue(MoneyAmount.parse("2.5d", UNITS).isEmpty());
        assertTrue(MoneyAmount.parse("99999999999999999999", UNITS).isEmpty());
        assertTrue(MoneyAmount.parse("999999999999999d", UNITS).isEmpty());
    }
}
