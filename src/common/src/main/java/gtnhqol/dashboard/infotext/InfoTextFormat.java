package gtnhqol.dashboard.infotext;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/**
 * How a part's number is written, from the formats after its |, like {x|decimals=1} or {x|short|percent}. Grouped and
 * short numbers are written the way GTNH writes them.
 */
final class InfoTextFormat {

    static final InfoTextFormat PLAIN = new InfoTextFormat(2, RoundingMode.HALF_UP, false, false, false, false, null);
    private static final int MAX_DECIMALS = 10;
    private static final int SECONDS_PER_MINUTE = 60;
    private static final int SECONDS_PER_HOUR = 3600;
    private static final BigDecimal THOUSAND = BigDecimal.valueOf(1_000);
    /** From here on numbers are written like 1.5e12. */
    private static final BigDecimal EXPONENTIAL = BigDecimal.valueOf(1_000_000_000_000L);
    private static final String[] SUFFIXES = { "K", "M", "B" };

    private final int decimals;
    private final RoundingMode rounding;
    private final boolean separators;
    private final boolean isShort;
    private final boolean percent;
    private final boolean time;
    private final InfoTextMistake mistake;

    private InfoTextFormat(int decimals, RoundingMode rounding, boolean separators, boolean isShort, boolean percent,
            boolean time, InfoTextMistake mistake) {
        this.decimals = decimals;
        this.rounding = rounding;
        this.separators = separators;
        this.isShort = isShort;
        this.percent = percent;
        this.time = time;
        this.mistake = mistake;
    }

    private static InfoTextFormat broken(InfoTextMistake mistake) {
        return new InfoTextFormat(0, RoundingMode.HALF_UP, false, false, false, false, mistake);
    }

    /** The | in the part, leaving out any inside "text". -1 when it has no formats. */
    static int findStart(String part) {
        boolean inText = false;
        for (int i = 0; i < part.length(); i++) {
            char character = part.charAt(i);
            if (character == '"') {
                inText = !inText;
            } else if (character == '|' && !inText) {
                return i;
            }
        }
        return -1;
    }

    /** The formats after the |, each split by another |. */
    static InfoTextFormat read(String formats) {
        Integer typedDecimals = null;
        int defaultDecimals = 2;
        RoundingMode rounding = RoundingMode.HALF_UP;
        boolean separators = false;
        boolean isShort = false;
        boolean percent = false;
        boolean time = false;
        for (String typed : formats.split("\\|", -1)) {
            String name = typed.replace(" ", "");
            if (name.startsWith("decimals=")) {
                typedDecimals = readDecimals(name.substring("decimals=".length()));
                if (typedDecimals == null) {
                    return broken(new InfoTextMistake("bad_decimals", String.valueOf(MAX_DECIMALS)));
                }
                continue;
            }
            switch (name) {
                case "round" -> defaultDecimals = 0;
                case "floor" -> {
                    defaultDecimals = 0;
                    rounding = RoundingMode.FLOOR;
                }
                case "separators" -> separators = true;
                case "short" -> isShort = true;
                case "percent" -> percent = true;
                case "time" -> time = true;
                case "" -> {
                    return broken(new InfoTextMistake("empty_format"));
                }
                default -> {
                    return broken(new InfoTextMistake("unknown_format", name));
                }
            }
        }
        int decimals = typedDecimals != null ? typedDecimals : defaultDecimals;
        return new InfoTextFormat(decimals, rounding, separators, isShort, percent, time, null);
    }

    /** Null unless a whole number from 0 to the most decimals. */
    private static Integer readDecimals(String text) {
        try {
            int decimals = Integer.parseInt(text);
            return decimals >= 0 && decimals <= MAX_DECIMALS ? decimals : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    boolean isBroken() {
        return mistake != null;
    }

    /** Null when written right. */
    InfoTextMistake getMistake() {
        return mistake;
    }

    /** Null while there is no value, or the number can not be written, like after dividing by zero. */
    String apply(Object value) {
        if (!(value instanceof Number)) {
            return value != null ? value.toString() : null;
        }
        double number = ((Number) value).doubleValue();
        if (percent && !time) {
            number *= 100;
        }
        if (Double.isNaN(number) || Double.isInfinite(number)) {
            return null;
        }
        if (time) {
            return getTime((long) number);
        }
        String text;
        if (isShort) {
            text = shortened(BigDecimal.valueOf(number));
        } else if (separators) {
            text = grouped(BigDecimal.valueOf(number));
        } else {
            text = BigDecimal.valueOf(number).setScale(decimals, rounding).stripTrailingZeros().toPlainString();
        }
        return percent ? text + "%" : text;
    }

    /** Like 12,345.6, with trailing zeros left off. */
    private String grouped(BigDecimal value) {
        if (value.signum() == 0) {
            return "0";
        }
        if (value.abs().compareTo(EXPONENTIAL) >= 0) {
            DecimalFormatSymbols symbols = DecimalFormatSymbols.getInstance(Locale.getDefault(Locale.Category.FORMAT));
            symbols.setExponentSeparator("e");
            DecimalFormat format = new DecimalFormat("0." + "#".repeat(Math.max(1, decimals)) + "E0", symbols);
            format.setRoundingMode(rounding);
            return format.format(value.round(new MathContext(decimals + 1, rounding)));
        }
        DecimalFormat format = new DecimalFormat("#,##0");
        format.setMaximumFractionDigits(decimals);
        format.setRoundingMode(rounding);
        // Some languages group with a no-break space, which the game's font lacks
        return format.format(value).replace('\u202F', ' ').replace('\u00A0', ' ');
    }

    /** Like 12.35K. */
    private String shortened(BigDecimal value) {
        BigDecimal size = value.abs();
        if (size.compareTo(THOUSAND) < 0 || size.compareTo(EXPONENTIAL) >= 0) {
            return grouped(value);
        }
        int step = 0;
        BigDecimal divisor = THOUSAND;
        while (step + 1 < SUFFIXES.length && size.compareTo(divisor.multiply(THOUSAND)) >= 0) {
            divisor = divisor.multiply(THOUSAND);
            step++;
        }
        BigDecimal rounded = value.divide(divisor).setScale(decimals, rounding);
        // Rounding alone never reaches 1000 of a unit
        if (rounded.abs().compareTo(THOUSAND) >= 0 && size.compareTo(divisor.multiply(THOUSAND)) < 0) {
            BigDecimal most = THOUSAND.subtract(BigDecimal.ONE.scaleByPowerOfTen(-decimals)).setScale(decimals);
            rounded = rounded.signum() < 0 ? most.negate() : most;
        }
        return grouped(rounded.stripTrailingZeros()) + SUFFIXES[step];
    }

    /** Seconds as 1:30, or 1:02:05 from an hour on. Parts of a second are left out. */
    private static String getTime(long seconds) {
        String sign = seconds < 0 ? "-" : "";
        long left = Math.abs(seconds);
        long hours = left / SECONDS_PER_HOUR;
        long minutes = left % SECONDS_PER_HOUR / SECONDS_PER_MINUTE;
        long rest = left % SECONDS_PER_MINUTE;
        return hours > 0 ? String.format("%s%d:%02d:%02d", sign, hours, minutes, rest)
                : String.format("%s%d:%02d", sign, minutes, rest);
    }
}
