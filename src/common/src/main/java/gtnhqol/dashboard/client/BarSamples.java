package gtnhqol.dashboard.client;

import gtnhqol.dashboard.hud.BarSlot;
import gtnhqol.dashboard.hud.HudBounds;
import gtnhqol.dashboard.hud.HudElement;
import gtnhqol.dashboard.hud.HudLayout;

/** Bars two thirds full, for the editor and the Customize screen: vanilla's look or the element's theme. */
public final class BarSamples {

    private static final int BAR_WIDTH = 182;
    private static final int ROW_WIDTH = 81;
    private static final int ICON_SIZE = 9;
    private static final int ICON_STEP = 8;
    /** How far the regeneration wave lifts a heart. */
    private static final int LIFT = 2;

    private BarSamples() {
    }

    /** The bar or one of its states, as the element is set to look. */
    public static void draw(Draw draw, HudElement element, BarSlot bar, BarSlot slot, int x, int y) {
        String theme = HudLayout.getTheme(element);
        if (theme == null) {
            drawVanilla(draw, slot, x, y);
        } else {
            BarThemes.drawSample(draw, theme, slot, x, y, BarThemes.fillsFromRight(element, bar),
                    !HudLayout.isDecorationHidden(element));
        }
    }

    /** The XP level as it sits over the experience bar. */
    public static void drawLevel(Draw draw, int x, int y) {
        VanillaHudElements.drawLevel(draw, new HudBounds(x, y - 6, BAR_WIDTH, BarSlot.EXPERIENCE.height),
                VanillaHudElements.SAMPLE_LEVEL);
    }

    static void drawVanilla(Draw draw, BarSlot slot, int x, int y) {
        switch (slot) {
            case EXPERIENCE -> drawBar(draw, "experience", 64, x, y);
            case JUMP_BAR -> drawBar(draw, "jump", 84, x, y);
            case BOSS_HEALTH -> drawBossBar(draw, x, y);
            case HEALTH -> row(draw, x, y, false, "heart/container", "heart/full", "heart/half", 16, 52, 61, 0);
            case HEALTH_POISONED -> row(draw, x, y, false, "heart/container", "heart/poisoned_full",
                    "heart/poisoned_half", 16, 88, 97, 0);
            case HEALTH_WITHERED -> row(draw, x, y, false, "heart/container", "heart/withered_full",
                    "heart/withered_half", 16, 124, 133, 0);
            case HEALTH_ABSORPTION -> row(draw, x, y, false, "heart/container", "heart/absorbing_full",
                    "heart/absorbing_half", 16, 160, 169, 0);
            case HEALTH_FLASH -> row(draw, x, y, false, "heart/container_blinking", "heart/full_blinking",
                    "heart/half_blinking", 25, 70, 79, 0);
            case HEALTH_FLASH_POISONED -> row(draw, x, y, false, "heart/container_blinking",
                    "heart/poisoned_full_blinking", "heart/poisoned_half_blinking", 25, 106, 115, 0);
            case HEALTH_FLASH_WITHERED -> row(draw, x, y, false, "heart/container_blinking",
                    "heart/withered_full_blinking", "heart/withered_half_blinking", 25, 142, 151, 0);
            case HEALTH_REGEN -> row(draw, x, y, false, "heart/container", "heart/full", "heart/half", 16, 52, 61, 0,
                    BarThemes.sampleRegenStep());
            case HEALTH_HARDCORE -> row(draw, x, y, false, "heart/container_hardcore", "heart/hardcore_full",
                    "heart/hardcore_half", 16, 52, 61, 45);
            case ARMOR -> row(draw, x, y, false, "armor_empty", "armor_full", "armor_half", 16, 34, 25, 9);
            case FOOD -> row(draw, x, y, true, "food_empty", "food_full", "food_half", 16, 52, 61, 27);
            case FOOD_HUNGER -> row(draw, x, y, true, "food_empty_hunger", "food_full_hunger", "food_half_hunger",
                    133, 88, 97, 27);
            case AIR -> row(draw, x, y, true, null, "air", "air", -1, 16, 16, 18);
            case AIR_POP -> row(draw, x, y, true, null, "air", "air_bursting", -1, 16, 25, 18);
            case MOUNT_HEALTH -> row(draw, x, y, true, "heart/vehicle_container", "heart/vehicle_full",
                    "heart/vehicle_half", 52, 88, 97, 9);
        }
    }

    /** The experience or jump bar. The last number is its height on the old icon sheet. */
    private static void drawBar(Draw draw, String bar, int v, int x, int y) {
        int filled = Math.round(BAR_WIDTH * BarThemes.PREVIEW_FILL);
        //#if 1.20.1
        draw.texture(Draw.id("minecraft", "textures/gui/icons.png"), x, y, 0, v, BAR_WIDTH, 5, 256, 256, -1);
        draw.texture(Draw.id("minecraft", "textures/gui/icons.png"), x, y, 0, v + 5, filled, 5, 256, 256, -1);
        //#else
        draw.sprite("hud/" + bar + "_bar_background", x, y, BAR_WIDTH, 5);
        draw.spritePart("hud/" + bar + "_bar_progress", BAR_WIDTH, 5, x, y, filled);
        //#endif
    }

    private static void drawBossBar(Draw draw, int x, int y) {
        int filled = Math.round(BAR_WIDTH * BarThemes.PREVIEW_FILL);
        //#if 1.20.1
        draw.texture(Draw.id("minecraft", "textures/gui/bars.png"), x, y, 0, 50, BAR_WIDTH, 5, 256, 256, -1);
        draw.texture(Draw.id("minecraft", "textures/gui/bars.png"), x, y, 0, 55, filled, 5, 256, 256, -1);
        //#else
        draw.sprite("boss_bar/purple_background", x, y, BAR_WIDTH, 5);
        draw.spritePart("boss_bar/purple_progress", BAR_WIDTH, 5, x, y, filled);
        //#endif
    }

    private static void row(Draw draw, int left, int y, boolean fromRight, String empty, String full, String half,
            int emptyU, int fullU, int halfU, int v) {
        row(draw, left, y, fromRight, empty, full, half, emptyU, fullU, halfU, v, -1);
    }

    /**
     * Ten icons worth two points each. Sprites are named for the newer versions, the places on the old icon sheet for
     * 1.20.1. A null empty icon leaves the gaps blank.
     */
    private static void row(Draw draw, int left, int y, boolean fromRight, String empty, String full, String half,
            int emptyU, int fullU, int halfU, int v, int lifted) {
        int points = Math.round(BarThemes.PREVIEW_FILL * 20);
        for (int i = 0; i < 10; i++) {
            int x = fromRight ? left + ROW_WIDTH - ICON_SIZE - i * ICON_STEP : left + i * ICON_STEP;
            int top = i == lifted ? y - LIFT : y;
            if (empty != null) {
                icon(draw, empty, emptyU, v, x, top);
            }
            if (i * 2 + 2 <= points) {
                icon(draw, full, fullU, v, x, top);
            } else if (i * 2 + 1 == points) {
                icon(draw, half, halfU, v, x, top);
            }
        }
    }

    private static void icon(Draw draw, String sprite, int u, int v, int x, int y) {
        //#if 1.20.1
        draw.texture(Draw.id("minecraft", "textures/gui/icons.png"), x, y, u, v, ICON_SIZE, ICON_SIZE, 256, 256, -1);
        //#else
        draw.sprite("hud/" + sprite, x, y, ICON_SIZE, ICON_SIZE);
        //#endif
    }
}
