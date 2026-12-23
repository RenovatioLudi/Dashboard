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
