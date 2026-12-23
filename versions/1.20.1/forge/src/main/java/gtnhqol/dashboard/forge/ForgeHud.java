package gtnhqol.dashboard.forge;

import gtnhqol.dashboard.client.Draw;
import gtnhqol.dashboard.client.Hud;
import gtnhqol.dashboard.hud.StackedRows;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.EventPriority;

/**
 * Moves the parts of the HUD that Forge draws as separate overlays. The chat, boss bars, subtitles, toasts, off hand
 * and XP level are handled by the shared mixins.
 */
final class ForgeHud {

    private static final Map<ResourceLocation, String> PARTS = new HashMap<>();

    static {
        put(VanillaGuiOverlay.HOTBAR, "hotbar");
        put(VanillaGuiOverlay.PLAYER_HEALTH, StackedRows.HEALTH);
        put(VanillaGuiOverlay.ARMOR_LEVEL, StackedRows.ARMOR);
        put(VanillaGuiOverlay.FOOD_LEVEL, StackedRows.FOOD);
        put(VanillaGuiOverlay.MOUNT_HEALTH, StackedRows.MOUNT_HEALTH);
        put(VanillaGuiOverlay.AIR_LEVEL, StackedRows.AIR);
        put(VanillaGuiOverlay.JUMP_BAR, "jump_bar");
        put(VanillaGuiOverlay.EXPERIENCE_BAR, "experience");
        put(VanillaGuiOverlay.ITEM_NAME, "item_name");
        put(VanillaGuiOverlay.POTION_ICONS, "status_effects");
        put(VanillaGuiOverlay.SCOREBOARD, "scoreboard");
        put(VanillaGuiOverlay.RECORD_OVERLAY, "action_bar");
        put(VanillaGuiOverlay.TITLE_TEXT, "title");
    }

    private ForgeHud() {
    }

    private static void put(VanillaGuiOverlay overlay, String part) {
        PARTS.put(overlay.id(), part);
    }

    static void register() {
        MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (RenderGuiEvent.Pre e) -> Hud.frameStart());
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, ForgeHud::before);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, ForgeHud::after);
    }

    /** Not in creative or spectator, where no rows are drawn and the stack's height says nothing about them. */
    private static boolean hasRows() {
        var gameMode = Minecraft.getInstance().gameMode;
        return gameMode != null && gameMode.canHurtPlayer();
    }

    /** How high the stack of rows is on the part's side of the hotbar. */
    private static int height(String part) {
        ForgeGui hud = (ForgeGui) Minecraft.getInstance().gui;
        return part.equals(StackedRows.HEALTH) || part.equals(StackedRows.ARMOR) ? hud.leftHeight : hud.rightHeight;
    }

    private static void before(RenderGuiOverlayEvent.Pre e) {
        String part = PARTS.get(e.getOverlay().id());
        if (part == null) {
            return;
        }
        if (StackedRows.isRow(part) && hasRows()) {
            StackedRows.before(part, height(part));
        } else if (part.equals("item_name") || part.equals("action_bar")) {
            StackedRows.setTallest(Math.max(height(StackedRows.HEALTH), height(StackedRows.FOOD)));
        }
        Draw draw = new Draw(e.getGuiGraphics());
        // The hotbar holds the off hand and the XP bar holds the level, which may show while they are hidden
        if (part.equals("hotbar") || part.equals("experience")) {
            Hud.move(draw, part);
        } else if (!Hud.begin(draw, part)) {
            e.setCanceled(true);
        }
    }

    private static void after(RenderGuiOverlayEvent.Post e) {
        String part = PARTS.get(e.getOverlay().id());
        if (part == null) {
            return;
        }
        if (StackedRows.isRow(part) && hasRows()) {
            StackedRows.after(part, height(part));
        }
        Hud.end(new Draw(e.getGuiGraphics()), part);
    }
}
