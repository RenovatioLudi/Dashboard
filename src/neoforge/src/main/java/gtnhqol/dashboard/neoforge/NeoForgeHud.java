package gtnhqol.dashboard.neoforge;

import gtnhqol.dashboard.client.Compat;
import gtnhqol.dashboard.client.Draw;
import gtnhqol.dashboard.client.Hud;
import gtnhqol.dashboard.client.ModHud;
import gtnhqol.dashboard.client.OwnElements;
import gtnhqol.dashboard.client.ThemedBars;
import gtnhqol.dashboard.hud.StackedRows;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
//#if <=1.21.1
import net.minecraft.resources.ResourceLocation;
//#else
import net.minecraft.resources.Identifier;
//#endif
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Moves the parts of the HUD that NeoForge draws as separate layers. The chat, boss bars, subtitles, toasts, off hand
 * and the newer versions' info bars are handled by the shared mixins.
 */
final class NeoForgeHud {

    //#if <=1.21.1
    private static final Map<ResourceLocation, String> PARTS = new HashMap<>();
    //#else
    private static final Map<Identifier, String> PARTS = new HashMap<>();
    //#endif

    static {
        PARTS.put(VanillaGuiLayers.HOTBAR, "hotbar");
        PARTS.put(VanillaGuiLayers.PLAYER_HEALTH, StackedRows.HEALTH);
        PARTS.put(VanillaGuiLayers.ARMOR_LEVEL, StackedRows.ARMOR);
        PARTS.put(VanillaGuiLayers.FOOD_LEVEL, StackedRows.FOOD);
        PARTS.put(VanillaGuiLayers.VEHICLE_HEALTH, StackedRows.MOUNT_HEALTH);
        PARTS.put(VanillaGuiLayers.AIR_LEVEL, StackedRows.AIR);
        //#if <=1.21.1
        PARTS.put(VanillaGuiLayers.JUMP_METER, "jump_bar");
        PARTS.put(VanillaGuiLayers.EXPERIENCE_BAR, "experience");
        //#endif
        PARTS.put(VanillaGuiLayers.EXPERIENCE_LEVEL, "experience_level");
        PARTS.put(VanillaGuiLayers.SELECTED_ITEM_NAME, "item_name");
        PARTS.put(VanillaGuiLayers.EFFECTS, "status_effects");
        PARTS.put(VanillaGuiLayers.SCOREBOARD_SIDEBAR, "scoreboard");
        PARTS.put(VanillaGuiLayers.OVERLAY_MESSAGE, "action_bar");
        PARTS.put(VanillaGuiLayers.TITLE, "title");
    }

    /** The stack's height before the row being drawn. */
    private static int heightBefore;

    private NeoForgeHud() {
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (RenderGuiEvent.Pre e) -> {
            Hud.frameStart();
            OwnElements.renderBefore(new Draw(e.getGuiGraphics()));
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, NeoForgeHud::beforeOthers);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, true, RenderGuiLayerEvent.Pre.class,
                NeoForgeHud::afterOthers);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, NeoForgeHud::before);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, NeoForgeHud::afterPart);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, NeoForgeHud::after);
        NeoForge.EVENT_BUS.addListener((RenderGuiEvent.Post e) -> {
            Draw draw = new Draw(e.getGuiGraphics());
            ModHud.closeAll(draw);
            Hud.closeAll(draw);
            OwnElements.renderAfter(draw);
        });
    }

    // Other mods may draw around a part while its Pre event runs, or draw their own in its place and cancel it. These
    // two move that with the part. The part's own move starts after them, at LOWEST.

    private static boolean movingOthers;
    private static int heightAtPre;

    private static void beforeOthers(RenderGuiLayerEvent.Pre e) {
        String part = PARTS.get(e.getName());
        movingOthers = part != null;
        if (movingOthers) {
            heightAtPre = measures(part) ? height(part) : 0;
            // Also for a replacement that sends the Post event itself
            heightBefore = heightAtPre;
            Hud.follow(new Draw(e.getGuiGraphics()), part);
        }
    }

    private static void afterOthers(RenderGuiLayerEvent.Pre e) {
        if (!movingOthers) {
            return;
        }
        movingOthers = false;
        Draw draw = new Draw(e.getGuiGraphics());
        Hud.unfollow(draw);
        String part = PARTS.get(e.getName());
        if (!e.isCanceled()) {
            return;
        }
        if (measures(part)) {
            StackedRows.before(part, heightAtPre);
        }
        Hud.replaced(draw, part);
        if (measures(part)) {
            setHeight(part, Hud.replacedHeight(part, heightAtPre, height(part)));
            StackedRows.after(part, height(part));
        }
    }

    /** The rows end last, so that what other mods draw on top of them moves too. The rest end first. */
    private static void afterPart(RenderGuiLayerEvent.Post e) {
        String part = PARTS.get(e.getName());
        if (part != null && !StackedRows.isRow(part)) {
            Hud.end(new Draw(e.getGuiGraphics()), part);
        }
    }

    /**
     * Whether the stack's height says where the row is. Not in creative or spectator, where no rows are drawn, except
     * the mount's hearts, which NeoForge draws there too.
     */
    private static boolean measures(String part) {
        var gameMode = Minecraft.getInstance().gameMode;
        return StackedRows.isRow(part)
                && (part.equals(StackedRows.MOUNT_HEALTH) || gameMode != null && gameMode.canHurtPlayer());
    }

    private static boolean isLeft(String part) {
        return part.equals(StackedRows.HEALTH) || part.equals(StackedRows.ARMOR);
    }

    /** How high the stack of rows is on the part's side of the hotbar. */
    private static int height(String part) {
        //#if <=26.1.2
        var hud = Minecraft.getInstance().gui;
        //#else
        var hud = Minecraft.getInstance().gui.hud;
        //#endif
        return isLeft(part) ? hud.leftHeight : hud.rightHeight;
    }

    private static void setHeight(String part, int height) {
        //#if <=26.1.2
        var hud = Minecraft.getInstance().gui;
        //#else
        var hud = Minecraft.getInstance().gui.hud;
        //#endif
        if (isLeft(part)) {
            hud.leftHeight = height;
        } else {
            hud.rightHeight = height;
        }
    }

    /** A part another mod added, which gets a box of its own. */
    private static boolean isOtherMods(String namespace) {
        return !namespace.equals("minecraft") && !namespace.equals("neoforge") && !namespace.equals("dashboard");
    }

    private static void before(RenderGuiLayerEvent.Pre e) {
        String part = PARTS.get(e.getName());
        if (part == null) {
            String under = ModHud.partUnder(e.getName().toString());
            if (under != null) {
                Hud.follow(new Draw(e.getGuiGraphics()), under);
            } else if (isOtherMods(e.getName().getNamespace())) {
                ModHud.begin(new Draw(e.getGuiGraphics()), e.getName().toString(), e.getName().getNamespace());
            }
            return;
        }
        if (measures(part)) {
            heightBefore = height(part);
            StackedRows.before(part, heightBefore);
        } else if (part.equals("item_name") || part.equals("action_bar")) {
            StackedRows.setTallest(Math.max(height(StackedRows.HEALTH), height(StackedRows.FOOD)));
        }
        Draw draw = new Draw(e.getGuiGraphics());
        // The hotbar holds the off hand, which may show while the hotbar is hidden, and other mods draw after it and
        // the XP bar
        if (part.equals("hotbar") || part.equals("experience")) {
            Hud.move(draw, part);
        } else if (!Hud.begin(draw, part)) {
            e.setCanceled(true);
        }
    }

    private static void after(RenderGuiLayerEvent.Post e) {
        String part = PARTS.get(e.getName());
        if (part == null) {
            if (ModHud.partUnder(e.getName().toString()) != null) {
                Hud.unfollow(new Draw(e.getGuiGraphics()));
            } else if (isOtherMods(e.getName().getNamespace())) {
                ModHud.end(new Draw(e.getGuiGraphics()));
            }
            return;
        }
        if (!StackedRows.isRow(part)) {
            return;
        }
        if (measures(part)) {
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
