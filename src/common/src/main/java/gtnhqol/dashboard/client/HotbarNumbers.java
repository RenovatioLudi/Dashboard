package gtnhqol.dashboard.client;

import gtnhqol.dashboard.hud.DashboardConfig;
import gtnhqol.dashboard.hud.HudBounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.world.level.GameType;

/** The key bound to each hotbar slot, drawn on the slot so players can learn the shortcuts. */
public final class HotbarNumbers {

    /** Top left, top, top right, left, middle, right, bottom left, bottom, bottom right. */
    public static final int POSITION_COUNT = 9;
    public static final int MIN_SIZE = 50;
    public static final int MAX_SIZE = 100;
    public static final int DEFAULT_SIZE = 75;
    /** The 16 chat colors, black to white. */
    public static final int COLOR_COUNT = 16;
    public static final int DEFAULT_COLOR = 15;

    private static final int SLOTS = 9;
    private static final int SLOT_STEP = 20;
    private static final int ITEM_OFFSET = 3;
    private static final int ITEM_SIZE = 16;

    private HotbarNumbers() {
    }

    public static int getPosition() {
        return clamp(DashboardConfig.get().hotbarNumberPosition, 0, POSITION_COUNT - 1);
    }

    public static int getSize() {
        return clamp(DashboardConfig.get().hotbarNumberSize, MIN_SIZE, MAX_SIZE);
    }

    public static int getColor() {
        return clamp(DashboardConfig.get().hotbarNumberColor, 0, COLOR_COUNT - 1);
    }

    /** The color code that starts a text of this color. */
    public static String colorCode(int color) {
        return "§" + "0123456789abcdef".charAt(color);
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    /** From the hotbar mixin, after the hotbar background and before the items. */
    public static void drawUnderItems(Draw draw) {
        if (DashboardConfig.get().hotbarNumberUnderItems) {
            drawOnHud(draw);
        }
    }

    /** As the hotbar is done drawing. */
    static void drawOverItems(Draw draw) {
        if (!DashboardConfig.get().hotbarNumberUnderItems && DashboardConfig.get().hotbarNumbers) {
            draw.startLayer();
            drawOnHud(draw);
            draw.endLayer();
        }
    }

    /** At the hotbar's default place, since its move and resize are already applied. */
    private static void drawOnHud(Draw draw) {
        var gameMode = Minecraft.getInstance().gameMode;
        if (gameMode == null || gameMode.getPlayerMode() == GameType.SPECTATOR) {
            return;
        }
        draw(draw, new HudBounds(Hud.screenWidth() / 2 - 91, Hud.screenHeight() - 22, 182, 22));
    }

    public static void draw(Draw draw, HudBounds hotbar) {
        if (!DashboardConfig.get().hotbarNumbers) {
            return;
        }
        Font font = Draw.font();
        float scale = getSize() / 100f;
        int position = getPosition();
        int column = position % 3;
        int row = position / 3;
        float height = (font.lineHeight - 1) * scale;
        String color = colorCode(getColor());
        for (int slot = 0; slot < SLOTS; slot++) {
            String name = name(slot);
            float width = font.width(name) * scale;
            float x = hotbar.x + ITEM_OFFSET + slot * SLOT_STEP + (ITEM_SIZE - width) * column / 2;
            float y = hotbar.y + ITEM_OFFSET + (ITEM_SIZE - height) * row / 2;
            draw.push();
            draw.translate(x, y);
            draw.scale(scale);
            draw.textShadow(color + name, 0, 0, 0xFFFFFF);
            draw.pop();
        }
    }

    /** "Keypad 1" becomes N1, and long names are cut to fit the slot. */
    private static String name(int slot) {
        String name = DashboardConfig.get().hotbarNumberBoundKey
                ? Minecraft.getInstance().options.keyHotbarSlots[slot].getTranslatedKeyMessage().getString()
                        .replace("Keypad ", "N")
                : String.valueOf(slot + 1);
        return Draw.font().plainSubstrByWidth(name, (int) (ITEM_SIZE / (getSize() / 100f)));
    }
}
