package gtnhqol.dashboard.hud;

import java.util.HashMap;
import java.util.Map;

/** The parts of the status effects that do not need the game: texts, pulsing and spotting topped up effects. */
public final class EffectMath {

    /** Roman numerals only go this far, higher levels are written in digits. */
    private static final int MAX_ROMAN = 3999;
    private static final int[] ROMAN_VALUES = { 1000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1 };
    private static final String[] ROMAN_SYMBOLS = { "M", "CM", "D", "CD", "C", "XC", "L", "XL", "X", "IX", "V", "IV",
            "I" };
    private static final int KEPT_UP_MAX_TICKS = 40 * 20;
    private static final int KEPT_UP_RENEWALS = 2;

    private final Map<String, Integer> renewals = new HashMap<>();

    public static String roman(int number) {
        if (number < 1 || number > MAX_ROMAN) {
            return String.valueOf(number);
        }
        StringBuilder result = new StringBuilder();
        int left = number;
        for (int i = 0; i < ROMAN_VALUES.length; i++) {
            while (left >= ROMAN_VALUES[i]) {
                result.append(ROMAN_SYMBOLS[i]);
                left -= ROMAN_VALUES[i];
            }
        }
        return result.toString();
    }

    /** Time left as the old game wrote it: minutes without a leading zero. */
    public static String time(int ticks) {
        int seconds = ticks / 20;
        int minutes = seconds / 60;
        seconds %= 60;
        return minutes + (seconds < 10 ? ":0" : ":") + seconds;
    }

    /** A steady pulse twice a second, between fully and a quarter visible. 1 while not pulsing. */
    public static float pulseAlpha(int ticks, int pulseTicks, boolean permanent) {
        if (pulseTicks == 0 || ticks > pulseTicks || permanent) {
            return 1;
        }
        return 0.625f + 0.375f * (float) Math.cos(ticks * (float) Math.PI / 5f);
    }

    /**
     * Call before an effect from the server is added. Counts how often a short effect gets topped up.
     *
     * @param currentTicks the time left of the effect the player already has, or null when they do not have it
     */
    public void received(String id, Integer currentTicks, int newTicks) {
        if (currentTicks == null) {
            renewals.remove(id);
        } else if (newTicks > currentTicks && newTicks <= KEPT_UP_MAX_TICKS) {
            renewals.merge(id, 1, Integer::sum);
        }
    }

    /** True for effects a beacon, equipment or food keeps topping up. */
    public boolean isKeptUp(String id) {
        return renewals.getOrDefault(id, 0) >= KEPT_UP_RENEWALS;
    }
}
