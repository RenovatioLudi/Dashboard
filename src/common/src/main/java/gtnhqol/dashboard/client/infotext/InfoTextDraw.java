package gtnhqol.dashboard.client.infotext;

import gtnhqol.dashboard.client.Draw;
import gtnhqol.dashboard.infotext.InfoTextRuns;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

/** Draws text with Info Text's color codes, which the game's own text drawing does not all know. */
final class InfoTextDraw {

    private static final int WHITE = 0xFFFFFFFF;
    private static final int MAX_READ_TEXTS = 4096;
    /** The wave of the 1.7.10 mod's font renderer, Angelica. */
    private static final float WAVE_AMPLITUDE = 2;
    private static final float WAVE_FREQUENCY = 0.5f;
    private static final double WAVE_TIME_SCALE = 5e-9;
    /** The height of a letter, which upside down letters turn within. */
    private static final int GLYPH_HEIGHT = 8;

    private static final Map<String, List<InfoTextRuns.Run>> RUNS = new LinkedHashMap<>(16, 0.75F, true) {

        @Override
        protected boolean removeEldestEntry(Map.Entry<String, List<InfoTextRuns.Run>> eldest) {
            return size() > MAX_READ_TEXTS;
        }
    };

    private InfoTextDraw() {
    }

    private static List<InfoTextRuns.Run> runs(String text) {
        List<InfoTextRuns.Run> runs = RUNS.get(text);
        if (runs == null) {
            runs = InfoTextRuns.read(text);
            RUNS.put(text, runs);
        }
        return runs;
    }

    /** The run's text in its styles. A color of -1 leaves it to the draw call. */
    private static MutableComponent styled(InfoTextRuns.Run run, String text, int rgb) {
        Style style = Style.EMPTY.withBold(run.bold).withItalic(run.italic).withUnderlined(run.underline)
                .withStrikethrough(run.strikethrough).withObfuscated(run.obfuscated);
        if (rgb >= 0) {
            style = style.withColor(rgb);
        }
        return Component.literal(text).setStyle(style);
    }

    static int width(String text) {
        int width = 0;
        for (InfoTextRuns.Run run : runs(text)) {
            width += Draw.font().width(styled(run, run.text.toString(), run.rgb));
        }
        return width;
    }

    static void draw(Draw draw, String text, int x, int y) {
        for (InfoTextRuns.Run run : runs(text)) {
            String part = run.text.toString();
            if (!run.wave && !run.upsideDown) {
                x += drawPart(draw, run, part, x, y);
                continue;
            }
            // Letter by letter, since each one moves on its own
            int index = run.firstIndex;
            for (int start = 0; start < part.length(); index++) {
                int end = part.offsetByCodePoints(start, 1);
                draw.push();
                if (run.wave) {
                    double time = (System.nanoTime() & 0xFFFFFFFFFFFFL) * WAVE_TIME_SCALE;
                    draw.translate(0, (float) Math.sin(index * WAVE_FREQUENCY + time) * WAVE_AMPLITUDE);
                }
                String letter = part.substring(start, end);
                x += run.upsideDown ? drawTurned(draw, run, letter, x, y) : drawPart(draw, run, letter, x, y);
                draw.pop();
                start = end;
            }
        }
    }

    /**
     * Half a turn in place, since the game does not draw mirrored text. The shadow is drawn on its own, so that it
     * still falls down and to the right. Returns how wide the letter is.
     */
    private static int drawTurned(Draw draw, InfoTextRuns.Run run, String letter, int x, int y) {
        Component shown = styled(run, letter, run.rgb);
        int width = Draw.font().width(shown);
        // The game's own shadow is a quarter as bright as its text
        int shadow = run.shadowRgb >= 0 ? run.shadowRgb : run.rgb >= 0 ? (run.rgb & 0xFCFCFC) >> 2 : 0x3F3F3F;
        turned(draw, styled(run, letter, shadow), x + 1, y + 1, width);
        turned(draw, shown, x, y, width);
        return width;
    }

    private static void turned(Draw draw, Component text, int x, int y, int width) {
        draw.push();
        draw.translate(2 * x + width, 2 * y + GLYPH_HEIGHT);
        draw.scale(-1, -1);
        draw.text(text, x, y, WHITE, false);
        draw.pop();
    }

    /** Returns how wide it is. */
    private static int drawPart(Draw draw, InfoTextRuns.Run run, String text, int x, int y) {
        Component shown = styled(run, text, run.rgb);
        if (run.shadowRgb >= 0) {
            draw.text(styled(run, text, run.shadowRgb), x + 1, y + 1, WHITE, false);
            draw.text(shown, x, y, WHITE, false);
        } else {
            draw.text(shown, x, y, WHITE, true);
        }
        return Draw.font().width(shown);
    }
}
