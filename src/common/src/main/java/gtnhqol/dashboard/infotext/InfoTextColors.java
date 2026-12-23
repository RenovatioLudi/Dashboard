package gtnhqol.dashboard.infotext;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The colors and styles lines can use: Minecraft's own, like {dark_red} or {bold}, and the ones GTNH gets from
 * Angelica, like {#FF8800}, {gradient #FF0000 #00FF00} or {rainbow}. A part is written into the drawn text as codes
 * after a section sign, which {@link InfoTextRuns} reads back.
 */
public final class InfoTextColors {

    /** Minecraft's codes, in its order: 16 colors, then the styles and reset. */
    public enum Format {

        BLACK('0', 0x000000),
        DARK_BLUE('1', 0x0000AA),
        DARK_GREEN('2', 0x00AA00),
        DARK_AQUA('3', 0x00AAAA),
        DARK_RED('4', 0xAA0000),
        DARK_PURPLE('5', 0xAA00AA),
        GOLD('6', 0xFFAA00),
        GRAY('7', 0xAAAAAA),
        DARK_GRAY('8', 0x555555),
        BLUE('9', 0x5555FF),
        GREEN('a', 0x55FF55),
        AQUA('b', 0x55FFFF),
        RED('c', 0xFF5555),
        LIGHT_PURPLE('d', 0xFF55FF),
        YELLOW('e', 0xFFFF55),
        WHITE('f', 0xFFFFFF),
        OBFUSCATED('k', -1),
        BOLD('l', -1),
        STRIKETHROUGH('m', -1),
        UNDERLINE('n', -1),
        ITALIC('o', -1),
        RESET('r', -1);

        private final char code;
        private final int rgb;

        Format(char code, int rgb) {
            this.code = code;
            this.rgb = rgb;
        }

        public boolean isColor() {
            return rgb >= 0;
        }

        /** Only for colors. */
        public int getRgb() {
            return rgb;
        }

        public String getCode() {
            return "\u00A7" + code;
        }

        /** How it is written in a line, without braces. */
        public String getName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }

        /** How it is written in a line, like {dark_red}. */
        public String getTag() {
            return "{" + getName() + "}";
        }

        public String getTooltipKey() {
            return "dashboard.info_text." + (this == RESET ? "reset" : isColor() ? "color" : "style");
        }

        /** Null for a letter that is none of them. */
        static Format byCode(char code) {
            char lower = Character.toLowerCase(code);
            for (Format format : values()) {
                if (format.code == lower) {
                    return format;
                }
            }
            return null;
        }
    }

    static final char HEX = 'x';
    static final char GRADIENT = 'g';
    static final char RAINBOW = 'q';
    static final char WAVE = 'z';
    static final char UPSIDE_DOWN = 'v';
    static final char SHADOW = 'u';

    private static final Map<String, Format> BY_NAME = new LinkedHashMap<>();

    static {
        for (Format format : Format.values()) {
            BY_NAME.put(format.getName(), format);
        }
    }

    private InfoTextColors() {
    }

    /** The RGB color of one word in a color part, like red or #FF8800. Null for styles and other words. */
    static Integer getRgb(String word) {
        Format format = BY_NAME.get(word);
        if (format != null) {
            return format.isColor() ? format.getRgb() : null;
        }
        return readHex(word);
    }

    /** Null when the part is no color or style. */
    static Code read(String part) {
        Format format = BY_NAME.get(part);
        if (format != null) {
            return new Code(format.getCode(), format.isColor() || format == Format.RESET);
        }
        if (part.startsWith("#")) {
            Integer rgb = readHex(part);
            return rgb != null ? new Code(hexCode(rgb), true) : Code.broken(new InfoTextMistake("bad_hex", part));
        }
        if (InfoTextLine.startsWithWord(part, "gradient")) {
            return readGradient(part.substring("gradient".length()).trim());
        }
        // Only with a color, since lines already have a shadow
        if (part.startsWith("shadow ")) {
            return readShadow(part.substring("shadow".length()).trim());
        }
        return switch (part) {
            case "rainbow" -> new Code("\u00A7" + RAINBOW, true);
            case "wave" -> new Code("\u00A7" + WAVE, false);
            case "upside_down" -> new Code("\u00A7" + UPSIDE_DOWN, false);
            default -> null;
        };
    }

    /** Like \u00A7x\u00A7f\u00A7f\u00A78\u00A78\u00A70\u00A70, so skipping codes in pairs skips all of it. */
    private static String hexCode(int rgb) {
        StringBuilder code = new StringBuilder("\u00A7").append(HEX);
        for (int shift = 20; shift >= 0; shift -= 4) {
            code.append('\u00A7').append(Character.forDigit(rgb >> shift & 0xF, 16));
        }
        return code.toString();
    }

    /** Two colors after the word, like #FF0000 #0000FF. */
    private static Code readGradient(String colors) {
        String[] typed = colors.split(" +");
        if (typed.length != 2) {
            return Code.broken(new InfoTextMistake("bad_gradient"));
        }
        Integer from = readHex(typed[0]);
        Integer to = readHex(typed[1]);
        if (from == null || to == null) {
            return Code.broken(new InfoTextMistake("bad_hex", from == null ? typed[0] : typed[1]));
        }
        return new Code("\u00A7" + GRADIENT + hexCode(from) + hexCode(to), true);
    }

    /** The shadow in the color after the word. */
    private static Code readShadow(String color) {
        Integer rgb = readHex(color);
        if (rgb == null) {
            return Code.broken(new InfoTextMistake("bad_hex", color));
        }
        return new Code("\u00A7" + SHADOW + hexCode(rgb), false);
    }

    /** Null unless written like #FF8800. */
    private static Integer readHex(String typed) {
        if (typed.length() != 7 || typed.charAt(0) != '#') {
            return null;
        }
        int rgb = 0;
        for (int i = 1; i < 7; i++) {
            int digit = Character.digit(typed.charAt(i), 16);
            if (digit < 0) {
                return null;
            }
            rgb = rgb << 4 | digit;
        }
        return rgb;
    }

    /** What a color part writes into the line. */
    static final class Code {

        private final String text;
        private final boolean startsOver;
        private final InfoTextMistake mistake;

        private Code(String text, boolean startsOver) {
            this(text, startsOver, null);
        }

        private Code(String text, boolean startsOver, InfoTextMistake mistake) {
            this.text = text;
            this.startsOver = startsOver;
            this.mistake = mistake;
        }

        private static Code broken(InfoTextMistake mistake) {
            return new Code("", false, mistake);
        }

        String get() {
            return text;
        }

        boolean startsOver() {
            return startsOver;
        }

        boolean isBroken() {
            return mistake != null;
        }

        InfoTextMistake getMistake() {
            return mistake;
        }
    }
}
