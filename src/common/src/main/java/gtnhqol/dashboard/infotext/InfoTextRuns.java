package gtnhqol.dashboard.infotext;

import java.util.ArrayList;
import java.util.List;

/** A drawn line's text cut where its look changes, from the codes after section signs. */
public final class InfoTextRuns {

    private static final int RAINBOW_STEPS = 24;

    /** A stretch of text that looks the same. */
    public static final class Run {

        public final StringBuilder text = new StringBuilder();
        /** -1 for the text's own color. */
        public int rgb = -1;
        public int shadowRgb = -1;
        public boolean bold;
        public boolean italic;
        public boolean underline;
        public boolean strikethrough;
        public boolean obfuscated;
        public boolean wave;
        public boolean upsideDown;
        /** For a wave: how many characters come before this run. */
        public int firstIndex;

        private Run copy() {
            Run run = new Run();
            run.rgb = rgb;
            run.shadowRgb = shadowRgb;
            run.bold = bold;
            run.italic = italic;
            run.underline = underline;
            run.strikethrough = strikethrough;
            run.obfuscated = obfuscated;
            run.wave = wave;
            run.upsideDown = upsideDown;
            return run;
        }
    }

    private final List<Run> runs = new ArrayList<>();
    private Run style = new Run();
    /** Null while the next character starts a new run. */
    private Run current;
    private int visible;

    private InfoTextRuns() {
    }

    public static List<Run> read(String text) {
        InfoTextRuns reader = new InfoTextRuns();
        reader.readAll(text);
        return reader.runs;
    }

    private void readAll(String text) {
        boolean rainbow = false;
        int rainbowIndex = 0;
        // Null outside a gradient
        int[] gradient = null;
        int gradientIndex = 0;
        int gradientLength = 0;
        int index = 0;
        while (index < text.length()) {
            char character = text.charAt(index);
            if (character == '\u00A7') {
                if (index + 1 >= text.length()) {
                    break;
                }
                char code = Character.toLowerCase(text.charAt(index + 1));
                index += 2;
                if (code == InfoTextColors.HEX) {
                    int rgb = readRgb(text, index);
                    if (rgb >= 0) {
                        index += 12;
                        startOver(rgb);
                        rainbow = false;
                        gradient = null;
                    }
                } else if (code == InfoTextColors.GRADIENT) {
                    int from = readHexCode(text, index);
                    int to = readHexCode(text, index + 14);
                    if (from >= 0 && to >= 0) {
                        index += 28;
                        startOver(from);
                        rainbow = false;
                        gradient = new int[] { from, to };
                        gradientIndex = 0;
                        gradientLength = countToNextColor(text, index);
                    }
                } else if (code == InfoTextColors.RAINBOW) {
                    startOver(-1);
                    rainbow = true;
                    rainbowIndex = 0;
                    gradient = null;
                } else if (code == InfoTextColors.WAVE) {
                    style.wave = !style.wave;
                    current = null;
                } else if (code == InfoTextColors.UPSIDE_DOWN) {
                    style.upsideDown = !style.upsideDown;
                    current = null;
                } else if (code == InfoTextColors.SHADOW) {
                    int rgb = readHexCode(text, index);
                    if (rgb >= 0) {
                        index += 14;
                        style.shadowRgb = rgb;
                        current = null;
                    }
                } else {
                    InfoTextColors.Format format = InfoTextColors.Format.byCode(code);
                    if (format == null) {
                        continue;
                    }
                    if (format.isColor() || format == InfoTextColors.Format.RESET) {
                        rainbow = false;
                        gradient = null;
                    }
                    apply(format);
                }
                continue;
            }
            int points = Character.charCount(text.codePointAt(index));
            if (rainbow) {
                setColor(hue(rainbowIndex++ % RAINBOW_STEPS * (360 / RAINBOW_STEPS)));
            } else if (gradient != null) {
                float along = gradientLength > 1 ? Math.min(gradientIndex / (float) (gradientLength - 1), 1) : 0;
                gradientIndex++;
                setColor(mix(gradient[0], gradient[1], along));
            }
            add(text.substring(index, index + points));
            index += points;
        }
    }

    private void add(String character) {
        if (current == null) {
            current = style.copy();
            current.firstIndex = visible;
            runs.add(current);
        }
        current.text.append(character);
        visible++;
    }

    private void setColor(int rgb) {
        if (style.rgb != rgb) {
            style.rgb = rgb;
            current = null;
        }
    }

    /** A new color ends the styles before it, but not the wave or upside down. */
    private void startOver(int rgb) {
        Run next = new Run();
        next.rgb = rgb;
        next.wave = style.wave;
        next.upsideDown = style.upsideDown;
        next.shadowRgb = style.shadowRgb;
        style = next;
        current = null;
    }

    private void apply(InfoTextColors.Format format) {
        switch (format) {
            case RESET -> {
                style = new Run();
                current = null;
                return;
            }
            case OBFUSCATED -> style.obfuscated = true;
            case BOLD -> style.bold = true;
            case STRIKETHROUGH -> style.strikethrough = true;
            case UNDERLINE -> style.underline = true;
            case ITALIC -> style.italic = true;
            default -> {
                startOver(format.getRgb());
                return;
            }
        }
        current = null;
    }

    /** The RGB of the six digit pairs after a section sign x, or -1. */
    private static int readRgb(String text, int start) {
        if (start + 12 > text.length()) {
            return -1;
        }
        int rgb = 0;
        for (int i = start; i < start + 12; i += 2) {
            int digit = Character.digit(text.charAt(i + 1), 16);
            if (text.charAt(i) != '\u00A7' || digit < 0) {
                return -1;
            }
            rgb = rgb << 4 | digit;
        }
        return rgb;
    }

    /** The same with the section sign x in front. */
    private static int readHexCode(String text, int start) {
        boolean starts = start + 2 <= text.length() && text.charAt(start) == '\u00A7'
                && text.charAt(start + 1) == InfoTextColors.HEX;
        return starts ? readRgb(text, start + 2) : -1;
    }

    /** A gradient runs up to the next color, reset, rainbow or gradient. */
    private static int countToNextColor(String text, int start) {
        int count = 0;
        int index = start;
        while (index < text.length()) {
            if (text.charAt(index) == '\u00A7' && index + 1 < text.length()) {
                char code = Character.toLowerCase(text.charAt(index + 1));
                InfoTextColors.Format format = InfoTextColors.Format.byCode(code);
                if (code == InfoTextColors.HEX || code == InfoTextColors.GRADIENT || code == InfoTextColors.RAINBOW
                        || format != null && (format.isColor() || format == InfoTextColors.Format.RESET)) {
                    break;
                }
                index += 2;
                if (code == InfoTextColors.SHADOW && readHexCode(text, index) >= 0) {
                    index += 14;
                }
                continue;
            }
            index += Character.charCount(text.codePointAt(index));
            count++;
        }
        return count;
    }

    private static int mix(int from, int to, float along) {
        int rgb = 0;
        for (int shift = 16; shift >= 0; shift -= 8) {
            rgb |= (int) ((from >> shift & 0xFF) * (1 - along) + (to >> shift & 0xFF) * along) << shift;
        }
        return rgb;
    }

    /** The fully saturated color at that angle of the color wheel. */
    private static int hue(int degrees) {
        float sector = degrees / 60f;
        float rising = sector % 1;
        int up = Math.round(rising * 255);
        int down = Math.round((1 - rising) * 255);
        return switch ((int) sector % 6) {
            case 0 -> 0xFF0000 | up << 8;
            case 1 -> down << 16 | 0x00FF00;
            case 2 -> 0x00FF00 | up;
            case 3 -> down << 8 | 0x0000FF;
            case 4 -> up << 16 | 0x0000FF;
            default -> 0xFF0000 | down;
        };
    }
}
