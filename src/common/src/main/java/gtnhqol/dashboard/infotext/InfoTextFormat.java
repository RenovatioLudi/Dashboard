package gtnhqol.dashboard.infotext;

import gtnhqol.dashboard.hud.EffectMath;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import java.util.function.UnaryOperator;

/**
 * How a part's value is written, from the formats after its |, like {x|decimals=1} or {x|short|percent}. Grouped and
 * short numbers are written the way GTNH writes them.
 */
final class InfoTextFormat {

    static final InfoTextFormat PLAIN = new InfoTextFormat(new Builder(), 2, false, null);
    static final int MAX_DECIMALS = 10;
    private static final int SECONDS_PER_MINUTE = 60;
    private static final int SECONDS_PER_HOUR = 3600;
    private static final BigDecimal THOUSAND = BigDecimal.valueOf(1_000);
    /** From here on numbers are written like 1.5e12. */
    private static final BigDecimal EXPONENTIAL = BigDecimal.valueOf(1_000_000_000_000L);
    private static final String[] SUFFIXES = { "K", "M", "B" };

    private final int decimals;
    /** With decimals typed, like {x|decimals=2}, zeros at the end stay. */
    private final boolean keepZeros;
    private final RoundingMode rounding;
    private final boolean separators;
    private final boolean isShort;
    private final boolean percent;
    private final boolean time;
    private final boolean roman;
    private final UnaryOperator<String> textCase;
    private final boolean copyable;
    private final String command;
    private final InfoTextMistake mistake;

    /** The formats read so far. */
    private static final class Builder {

        private RoundingMode rounding = RoundingMode.HALF_UP;
        private boolean separators;
        private boolean isShort;
        private boolean percent;
        private boolean time;
        private boolean roman;
        private UnaryOperator<String> textCase = text -> text;
        private boolean copyable;
        private String command;

        private void changeCase(UnaryOperator<String> next) {
            UnaryOperator<String> first = textCase;
            textCase = text -> next.apply(first.apply(text));
        }
    }

    private InfoTextFormat(Builder read, int decimals, boolean keepZeros, InfoTextMistake mistake) {
        this.decimals = decimals;
        this.keepZeros = keepZeros;
        this.rounding = read.rounding;
        this.separators = read.separators;
        this.isShort = read.isShort;
        this.percent = read.percent;
        this.time = read.time;
        this.roman = read.roman;
        this.textCase = read.textCase;
        this.copyable = read.copyable;
        this.command = read.command;
        this.mistake = mistake;
    }

    private static InfoTextFormat broken(InfoTextMistake mistake) {
        return new InfoTextFormat(new Builder(), 0, false, mistake);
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
        Builder read = new Builder();
        for (String typed : formats.split("\\|", -1)) {
            String name = typed.replace(" ", "");
            if (name.startsWith("run=")) {
                if (read.command != null) {
                    return broken(new InfoTextMistake("two_commands"));
                }
                read.command = typed.substring(typed.indexOf('=') + 1).trim();
                String mistake = findCommandMistake(read.command);
                if (mistake != null) {
                    return broken(new InfoTextMistake(mistake));
                }
                continue;
            }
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
                    read.rounding = RoundingMode.FLOOR;
                }
                case "separators" -> read.separators = true;
                case "short" -> read.isShort = true;
                case "percent" -> read.percent = true;
                case "time" -> read.time = true;
                case "roman" -> read.roman = true;
                case "lowercase" -> read.changeCase(text -> text.toLowerCase(Locale.ROOT));
                case "uppercase" -> read.changeCase(text -> text.toUpperCase(Locale.ROOT));
                case "capitalize" -> read.changeCase(InfoTextFormat::capitalize);
                case "copy" -> read.copyable = true;
                case "" -> {
                    return broken(new InfoTextMistake("empty_format"));
                }
                default -> {
                    return broken(new InfoTextMistake("unknown_format", name));
                }
            }
        }
        if (read.copyable && read.command != null) {
            return broken(new InfoTextMistake("copy_and_run"));
        }
        boolean typed = typedDecimals != null;
        return new InfoTextFormat(read, typed ? typedDecimals : defaultDecimals, typed, null);
    }

    /**
     * Without a / at the start it would be a chat message, and servers kick players who send characters chat does not
     * let you type. Null when the command is fine.
     */
    private static String findCommandMistake(String command) {
        if (!command.startsWith("/") || command.length() == 1) {
            return "bad_command";
        }
        // What vanilla's chat box lets you type
        return command.chars().allMatch(c -> c != '\u00A7' && c >= ' ' && c != 127) ? null : "command_character";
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

    /** Whether its value can be copied by clicking it in chat. */
    boolean isCopyable() {
        return copyable;
    }

    /** The command a click in chat runs, or null. */
    String getCommand() {
        return command;
    }

    /** Null while there is no value, or the number can not be written, like after dividing by zero. */
    String apply(Object value) {
        String text = write(value);
        return text != null ? textCase.apply(text) : null;
    }

    private String write(Object value) {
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
        long whole = Math.round(number);
        if (roman && whole > 0) {
            return EffectMath.roman((int) Math.min(whole, Integer.MAX_VALUE));
        }
        String text;
        if (isShort) {
            text = shortened(BigDecimal.valueOf(number));
        } else if (separators) {
            text = grouped(BigDecimal.valueOf(number));
        } else {
            BigDecimal rounded = BigDecimal.valueOf(number).setScale(decimals, rounding);
            text = (keepZeros ? rounded : rounded.stripTrailingZeros()).toPlainString();
        }
        return percent ? text + "%" : text;
    }

    private static String capitalize(String text) {
        return text.isEmpty() ? text : Character.toTitleCase(text.charAt(0)) + text.substring(1);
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
