package gtnhqol.dashboard.forge;

import gtnhqol.dashboard.client.Draw;
import gtnhqol.dashboard.client.Hud;
import gtnhqol.dashboard.client.ModHud;
import gtnhqol.dashboard.client.OwnElements;
import gtnhqol.dashboard.client.ThemedBars;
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

    /** The stack's height before the row being drawn. */
    private static int heightBefore;

    private ForgeHud() {
    }

    private static void put(VanillaGuiOverlay overlay, String part) {
        PARTS.put(overlay.id(), part);
    }

    static void register() {
        MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (RenderGuiEvent.Pre e) -> {
            Hud.frameStart();
            OwnElements.renderBefore(new Draw(e.getGuiGraphics()));
        });
        MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGHEST, ForgeHud::beforeOthers);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOW, true, RenderGuiOverlayEvent.Pre.class,
                ForgeHud::afterOthers);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, ForgeHud::before);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGHEST, ForgeHud::afterPart);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, ForgeHud::after);
        MinecraftForge.EVENT_BUS.addListener((RenderGuiEvent.Post e) -> {
            Draw draw = new Draw(e.getGuiGraphics());
            ModHud.closeAll(draw);
            Hud.closeAll(draw);
            OwnElements.renderAfter(draw);
        });
    }

    /** Not in creative or spectator, where no rows are drawn and the stack's height says nothing about them. */
    private static boolean hasRows() {
        var gameMode = Minecraft.getInstance().gameMode;
        return gameMode != null && gameMode.canHurtPlayer();
    }

    private static boolean isLeft(String part) {
        return part.equals(StackedRows.HEALTH) || part.equals(StackedRows.ARMOR);
    }

    /** How high the stack of rows is on the part's side of the hotbar. */
    private static int height(String part) {
        ForgeGui hud = (ForgeGui) Minecraft.getInstance().gui;
        return isLeft(part) ? hud.leftHeight : hud.rightHeight;
    }

    private static void setHeight(String part, int height) {
        ForgeGui hud = (ForgeGui) Minecraft.getInstance().gui;
        if (isLeft(part)) {
            hud.leftHeight = height;
        } else {
            hud.rightHeight = height;
        }
    }

    /** A part another mod added, which gets a box of its own. */
    private static boolean isOtherMods(String namespace) {
        return !namespace.equals("minecraft") && !namespace.equals("forge") && !namespace.equals("dashboard");
    }

    // Other mods may draw around a part while its Pre event runs, like AppleSkin's exhaustion bar under the food, or
    // draw their own in its place and cancel it. These two move that with the part. The part's own move starts after
    // them, at LOWEST.

    private static boolean movingOthers;
    private static int heightAtPre;

    private static void beforeOthers(RenderGuiOverlayEvent.Pre e) {
        String part = PARTS.get(e.getOverlay().id());
        movingOthers = part != null;
        if (movingOthers) {
            heightAtPre = StackedRows.isRow(part) && hasRows() ? height(part) : 0;
            // Also for a replacement that sends the Post event itself
            heightBefore = heightAtPre;
            Hud.follow(new Draw(e.getGuiGraphics()), part);
        }
    }

    private static void afterOthers(RenderGuiOverlayEvent.Pre e) {
        if (!movingOthers) {
            return;
        }
        movingOthers = false;
        Draw draw = new Draw(e.getGuiGraphics());
        Hud.unfollow(draw);
        String part = PARTS.get(e.getOverlay().id());
        if (!e.isCanceled()) {
            return;
        }
        boolean row = StackedRows.isRow(part) && hasRows();
        if (row) {
            StackedRows.before(part, heightAtPre);
        }
        Hud.replaced(draw, part);
        if (row) {
            setHeight(part, Hud.replacedHeight(part, heightAtPre, height(part)));
            StackedRows.after(part, height(part));
        }
    }

    /** The rows end last, so that what other mods draw on top of them moves too. The rest end first. */
    private static void afterPart(RenderGuiOverlayEvent.Post e) {
        String part = PARTS.get(e.getOverlay().id());
        if (part != null && !StackedRows.isRow(part)) {
            Hud.end(new Draw(e.getGuiGraphics()), part);
        }
    }

    private static void before(RenderGuiOverlayEvent.Pre e) {
        String part = PARTS.get(e.getOverlay().id());
        if (part == null) {
            if (isOtherMods(e.getOverlay().id().getNamespace())) {
                ModHud.begin(new Draw(e.getGuiGraphics()), e.getOverlay().id().toString(), e.getOverlay().id().getNamespace());
            }
            return;
        }
        if (StackedRows.isRow(part) && hasRows()) {
            heightBefore = height(part);
            StackedRows.before(part, heightBefore);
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
            if (isOtherMods(e.getOverlay().id().getNamespace())) {
                ModHud.end(new Draw(e.getGuiGraphics()));
            }
            return;
        }
        if (!StackedRows.isRow(part)) {
            return;
        }
        if (hasRows()) {
            // A themed row is one line, whatever vanilla's icons took
            int themed = ThemedBars.rowHeight(part);
            if (themed >= 0 && height(part) > heightBefore) {
                setHeight(part, heightBefore + themed);
            }
            StackedRows.after(part, height(part));
        }
        Hud.end(new Draw(e.getGuiGraphics()), part);
    }
}
