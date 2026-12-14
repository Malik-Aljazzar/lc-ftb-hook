package dev.malik.lcftbhook.util;

import dev.malik.lcftbhook.port.Backends;
import dev.malik.lcftbhook.port.currency.CurrencyPort;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.OptionalLong;

/**
 * Money amounts typed by players in commands, in the same notation the mod prints them
 * ("2d4e", "2d 4e") or as a plain number of the smallest coin ("24000"). Units come from the
 * active currency backend (the suffix its own formatter prints for one coin, and the coin's
 * name), so any backend works without knowing its coin letters.
 */
public final class MoneyAmount {
    private MoneyAmount() {
    }

    /** The amount in the smallest coin, or empty for anything unparseable, unknown units, zero or overflow. */
    public static OptionalLong parse(String input, Map<String, Long> units) {
        String text = input.trim().toLowerCase(Locale.ROOT).replace(" ", "").replace("_", "");
        if (text.isEmpty()) {
            return OptionalLong.empty();
        }
        long total = 0;
        int index = 0;
        try {
            while (index < text.length()) {
                int numberStart = index;
                while (index < text.length() && Character.isDigit(text.charAt(index))) {
                    index++;
                }
                if (numberStart == index) {
                    return OptionalLong.empty(); // a unit without a number
                }
                long count = Long.parseLong(text.substring(numberStart, index));
                int unitStart = index;
                while (index < text.length() && !Character.isDigit(text.charAt(index))) {
                    index++;
                }
                Long unitValue = unitStart == index ? Long.valueOf(1L) : units.get(text.substring(unitStart, index));
                if (unitValue == null) {
                    return OptionalLong.empty();
                }
                total = Math.addExact(total, Math.multiplyExact(count, unitValue));
            }
        } catch (NumberFormatException | ArithmeticException tooLarge) {
            return OptionalLong.empty();
        }
        return total > 0 ? OptionalLong.of(total) : OptionalLong.empty();
    }

    /** Parses with the active currency backend's units. */
    public static OptionalLong parse(String input) {
        return parse(input, backendUnits());
    }

    /** Suffix the backend prints for one coin ("d" for "1d") and the coin's name ("diamondcoin") -> its value. */
    public static Map<String, Long> backendUnits() {
        CurrencyPort currency = Backends.currency();
        Map<String, Long> units = new HashMap<>();
        for (CurrencyPort.Denomination denomination : currency.denominations()) {
            String printed = currency.format(denomination.value()).getString().trim().toLowerCase(Locale.ROOT);
            String suffix = printed.replaceFirst("^[0-9.,\\s]+", "").replace(" ", "");
            if (!suffix.isEmpty()) {
                units.putIfAbsent(suffix, denomination.value());
            }
            String name = denomination.name().getString().trim().toLowerCase(Locale.ROOT).replace(" ", "");
            if (!name.isEmpty()) {
                units.putIfAbsent(name, denomination.value());
            }
        }
        return units;
    }
}
