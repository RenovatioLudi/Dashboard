package gtnhqol.dashboard.hud;

import java.math.RoundingMode;
import java.text.DecimalFormat;

/** The text of a bar number, rounded and grouped the way GTNH writes numbers. */
public final class NumberText {

    public static final int MAX_DECIMALS = 2;

    private NumberText() {
    }

    public static String format(NumberStyle style, float current, float max, int decimals) {
        float percent = max > 0 ? current / max * 100 : 0;
        return switch (style) {
            case SLASH -> number(current, decimals) + "/" + number(max, decimals);
            case SPACED_SLASH -> number(current, decimals) + " / " + number(max, decimals);
            case CURRENT -> number(current, decimals);
            case MAX -> number(max, decimals);
            case PERCENT -> number(percent, 0) + "%";
        };
    }

    /** Whole numbers without grouping, like the armor durability. */
    public static String plain(NumberStyle style, int current, int max) {
        return switch (style) {
            case SLASH -> current + "/" + max;
            case SPACED_SLASH -> current + " / " + max;
            case CURRENT -> String.valueOf(current);
            case MAX -> String.valueOf(max);
            case PERCENT -> Math.round(current * 100f / max) + "%";
        };
    }

    /** How a style looks, for its button. */
    public static String sample(NumberStyle style) {
        return format(style, 13, 20, 0);
    }

    /** Trailing zeros are left off. */
    private static String number(float value, int decimals) {
        DecimalFormat format = new DecimalFormat("#,##0");
        format.setMaximumFractionDigits(decimals);
        format.setRoundingMode(RoundingMode.HALF_UP);
        return format.format(value);
    }
}
