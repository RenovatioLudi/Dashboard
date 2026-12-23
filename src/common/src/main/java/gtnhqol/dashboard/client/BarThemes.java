package gtnhqol.dashboard.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import gtnhqol.dashboard.hud.BarSlot;
import gtnhqol.dashboard.hud.BarSlot.Layer;
import gtnhqol.dashboard.hud.HudElement;
import gtnhqol.dashboard.hud.HudLayout;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.resources.Resource;

/** Bar looks from resource packs, drawn instead of vanilla's icons. Each theme is a sheet listed in themes.json. */
public final class BarThemes {

    public static final float PREVIEW_FILL = 2 / 3f;
    public static final int PADDING = 8;
    public static final int ROW_HEIGHT = 10;

    private static final int SHEET_SIZE = 512;
    private static final String FOLDER = "textures/gui/";
    /** Not a theme: how many crosshairs crosshairs.png holds. */
    private static final String CROSSHAIRS_KEY = "crosshairs";

    /** Id to display name, or null until read after the last resource reload. */
    private static Map<String, String> themes;

    private BarThemes() {
    }

    /** Resource packs changed, so the themes are read again when next asked for. */
    public static void invalidate() {
        themes = null;
    }

    private static Map<String, String> themes() {
        if (themes == null) {
            themes = load();
        }
        return themes;
    }

    /** Themes whose texture exists, in the order they were listed. */
    public static List<String> getThemes() {
        return new ArrayList<>(themes().keySet());
    }

    public static boolean isAvailable(String theme) {
        return theme != null && themes().containsKey(theme);
    }

    public static String getDisplayName(String theme) {
        return themes().getOrDefault(theme, theme);
    }

    private static Map<String, String> load() {
        Map<String, String> found = new LinkedHashMap<>();
        var resources = Minecraft.getInstance().getResourceManager();
        for (Resource list : resources.getResourceStack(Draw.id("dashboard", FOLDER + "themes.json"))) {
            try (Reader reader = new InputStreamReader(list.open(), StandardCharsets.UTF_8)) {
                for (Map.Entry<String, JsonElement> theme : JsonParser.parseReader(reader).getAsJsonObject()
                        .entrySet()) {
                    String id = theme.getKey();
                    if (!id.equals(CROSSHAIRS_KEY) && resources.getResource(texture(id)).isPresent()) {
                        found.put(id, theme.getValue().getAsString());
                    }
                }
            } catch (Exception e) {
                System.err.println("[Dashboard] Could not read a bar themes.json: " + e);
            }
        }
        return found;
    }

    //#if <=1.21.1
    private static net.minecraft.resources.ResourceLocation texture(String theme) {
    //#else
    private static net.minecraft.resources.Identifier texture(String theme) {
    //#endif
        return Draw.id("dashboard", FOLDER + theme + ".png");
    }

    /** Vanilla's side for the bar, unless the player flipped it. */
    public static boolean fillsFromRight(HudElement element, BarSlot slot) {
        return slot.fromRight != HudLayout.isFlipped(element);
    }

    /**
     * The empty bar, the fill, then one decoration: the active one while the bar is full. Sheets are painted filling
     * from the left, so a bar filling from the right is drawn mirrored.
     */
    public static void drawBar(Draw draw, String theme, BarSlot slot, int x, int y, float fraction,
            boolean fromRight, boolean decorated) {
        drawBarBase(draw, theme, slot, x, y, fraction, fromRight);
        if (decorated) {
            drawDecoration(draw, theme, slot, x, y, slot.isFull(fraction), fromRight);
        }
    }

    public static void drawBarBase(Draw draw, String theme, BarSlot slot, int x, int y, float fraction,
            boolean fromRight) {
        drawWhole(draw, theme, slot, Layer.EMPTY, x, y, fromRight);
        drawFillRange(draw, theme, slot, x, y, 0, fraction, fromRight);
    }

    /**
     * Health in its state, with the flash row and the health just lost while flashing (flash null when not), the
     * hardcore overlay and the regen shine (step -1 for none). In hardcore, the hardcore decoration replaces the
     * state's.
     */
    public static void drawHealth(Draw draw, String theme, BarSlot state, BarSlot flash, int x, int y, float fill,
            float lastFill, boolean hardcore, int regenStep, boolean fromRight, boolean decorated) {
        drawWhole(draw, theme, flash != null ? BarSlot.HEALTH_FLASH : state, Layer.EMPTY, x, y, fromRight);
        if (hardcore) {
            drawWhole(draw, theme, BarSlot.HEALTH_HARDCORE, Layer.EMPTY, x, y, fromRight);
        }
        if (flash != null) {
            drawFillRange(draw, theme, flash, x, y, fill, lastFill, fromRight);
        }
        drawFillRange(draw, theme, state, x, y, 0, fill, fromRight);
        if (hardcore) {
            drawFillRange(draw, theme, BarSlot.HEALTH_HARDCORE, x, y, 0, fill, fromRight);
        }
        drawRegenShine(draw, theme, x, y, regenStep, fromRight);
        if (decorated) {
            drawDecoration(draw, theme, hardcore ? BarSlot.HEALTH_HARDCORE : state, x, y, state.isFull(fill),
                    fromRight);
        }
    }

    /** A layer drawn with its 8 px space, like the empty bar or a single piece. */
    public static void drawWhole(Draw draw, String theme, BarSlot slot, Layer layer, int x, int y,
            boolean mirrored) {
        draw.sheet(texture(theme), x - PADDING, y - PADDING, slot.getU(layer), slot.getV(layer),
                slot.width + PADDING * 2, slot.height + PADDING * 2, SHEET_SIZE, mirrored);
    }

    public static void drawDecoration(Draw draw, String theme, BarSlot slot, int x, int y, boolean active,
            boolean mirrored) {
        drawWhole(draw, theme, slot, active ? Layer.DECORATION_ACTIVE : Layer.DECORATION, x, y, mirrored);
    }

    /** Only part of the fill, like the health lost in a damage flash. */
    public static void drawFillRange(Draw draw, String theme, BarSlot slot, int x, int y, float from, float to,
            boolean fromRight) {
        int start = slot.fillWidth(from);
        int end = slot.fillWidth(to);
        if (end <= start) {
            return;
        }
        draw.sheet(texture(theme), x + (fromRight ? slot.width - end : start), y,
                slot.getU(Layer.FULL) + PADDING + start, slot.getV(Layer.FULL) + PADDING, end - start, slot.height,
                SHEET_SIZE, fromRight);
    }

    /** Overlays like the regen shine sit on a health bar, since on their own they would mean nothing. */
    public static void drawSample(Draw draw, String theme, BarSlot slot, int x, int y, boolean fromRight,
            boolean decorated) {
        switch (slot) {
            case HEALTH_REGEN -> drawHealth(draw, theme, BarSlot.HEALTH, null, x, y, PREVIEW_FILL, 0, false,
                    sampleRegenStep(), fromRight, decorated);
            case HEALTH_HARDCORE -> drawHealth(draw, theme, BarSlot.HEALTH, null, x, y, PREVIEW_FILL, 0, true, -1,
                    fromRight, decorated);
            // The rest of the bar shows as just lost
            case HEALTH_FLASH, HEALTH_FLASH_POISONED, HEALTH_FLASH_WITHERED -> drawHealth(draw, theme,
                    slot == BarSlot.HEALTH_FLASH ? BarSlot.HEALTH
                            : slot == BarSlot.HEALTH_FLASH_POISONED ? BarSlot.HEALTH_POISONED
                                    : BarSlot.HEALTH_WITHERED,
                    slot, x, y, PREVIEW_FILL, 1, false, -1, fromRight, decorated);
            case AIR_POP -> {
                drawBarBase(draw, theme, BarSlot.AIR, x, y, PREVIEW_FILL, fromRight);
                drawAirPop(draw, theme, x, y, PREVIEW_FILL, fromRight);
                if (decorated) {
                    drawDecoration(draw, theme, BarSlot.AIR, x, y, false, fromRight);
                }
            }
            default -> drawBar(draw, theme, slot, x, y, PREVIEW_FILL, fromRight, decorated);
        }
    }

    /** From the clock, since samples have no game ticks. */
    public static int sampleRegenStep() {
        return regenStep((int) (System.currentTimeMillis() / 50 % 100_000));
    }

    /** Same timing as vanilla's regen heart wave. */
    public static int regenStep(int ticks) {
        int step = ticks % 25;
        return step < 10 ? step : -1;
    }

    private static void drawRegenShine(Draw draw, String theme, int barX, int barY, int step, boolean fromRight) {
        if (step < 0) {
            return;
        }
        int offset = step * 8;
        int x = fromRight ? barX + BarSlot.HEALTH.width - BarSlot.HEALTH_REGEN.width - offset : barX + offset;
        drawWhole(draw, theme, BarSlot.HEALTH_REGEN, Layer.EMPTY, x, barY, fromRight);
    }

    public static void drawAirPop(Draw draw, String theme, int barX, int barY, float fill, boolean fromRight) {
        int width = BarSlot.AIR.width;
        int pop = BarSlot.AIR_POP.width;
        int edge = Math.min(BarSlot.AIR.fillWidth(fill), width - pop);
        int x = fromRight ? barX + width - edge - pop : barX + edge;
        drawWhole(draw, theme, BarSlot.AIR_POP, Layer.EMPTY, x, barY, fromRight);
    }
}
