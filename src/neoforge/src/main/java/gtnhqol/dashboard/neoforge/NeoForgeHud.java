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
import net.neoforged.bus.api.ICancellableEvent;
// NeoForge 26.4 calls its GUI layers HUD layers
//#if <=26.3
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import static net.neoforged.neoforge.client.gui.VanillaGuiLayers.*;
//#else
import net.neoforged.neoforge.client.event.RenderHudEvent;
import net.neoforged.neoforge.client.event.RenderHudLayerEvent;
import static net.neoforged.neoforge.client.gui.VanillaHudLayers.*;
//#endif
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
        PARTS.put(HOTBAR, "hotbar");
        PARTS.put(PLAYER_HEALTH, StackedRows.HEALTH);
        PARTS.put(ARMOR_LEVEL, StackedRows.ARMOR);
        PARTS.put(FOOD_LEVEL, StackedRows.FOOD);
        PARTS.put(VEHICLE_HEALTH, StackedRows.MOUNT_HEALTH);
        PARTS.put(AIR_LEVEL, StackedRows.AIR);
        //#if <=1.21.1
        PARTS.put(JUMP_METER, "jump_bar");
        PARTS.put(EXPERIENCE_BAR, "experience");
        //#endif
        PARTS.put(EXPERIENCE_LEVEL, "experience_level");
        PARTS.put(SELECTED_ITEM_NAME, "item_name");
        PARTS.put(EFFECTS, "status_effects");
        PARTS.put(SCOREBOARD_SIDEBAR, "scoreboard");
        PARTS.put(OVERLAY_MESSAGE, "action_bar");
        PARTS.put(TITLE, "title");
    }

    /** The stack's height before the row being drawn. */
    private static int heightBefore;

    private NeoForgeHud() {
    }

    static void register() {
        //#if <=26.3
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (RenderGuiEvent.Pre e) ->
                frameStart(new Draw(e.getGuiGraphics())));
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (RenderGuiLayerEvent.Pre e) ->
                beforeOthers(e.getName(), new Draw(e.getGuiGraphics())));
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, true, RenderGuiLayerEvent.Pre.class, e ->
                afterOthers(e.getName(), new Draw(e.getGuiGraphics()), e));
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (RenderGuiLayerEvent.Pre e) ->
                before(e.getName(), new Draw(e.getGuiGraphics()), e));
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (RenderGuiLayerEvent.Post e) ->
                afterPart(e.getName(), new Draw(e.getGuiGraphics())));
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (RenderGuiLayerEvent.Post e) ->
                after(e.getName(), new Draw(e.getGuiGraphics())));
        NeoForge.EVENT_BUS.addListener((RenderGuiEvent.Post e) -> frameEnd(new Draw(e.getGuiGraphics())));
        //#else
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (RenderHudEvent.Pre e) ->
                frameStart(new Draw(e.getGuiGraphics())));
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (RenderHudLayerEvent.Pre e) ->
                beforeOthers(e.getName(), new Draw(e.getGuiGraphics())));
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, true, RenderHudLayerEvent.Pre.class, e ->
                afterOthers(e.getName(), new Draw(e.getGuiGraphics()), e));
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (RenderHudLayerEvent.Pre e) ->
                before(e.getName(), new Draw(e.getGuiGraphics()), e));
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (RenderHudLayerEvent.Post e) ->
                afterPart(e.getName(), new Draw(e.getGuiGraphics())));
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (RenderHudLayerEvent.Post e) ->
                after(e.getName(), new Draw(e.getGuiGraphics())));
        NeoForge.EVENT_BUS.addListener((RenderHudEvent.Post e) -> frameEnd(new Draw(e.getGuiGraphics())));
        //#endif
    }

    private static void frameStart(Draw draw) {
        Hud.frameStart();
        OwnElements.renderBefore(draw);
    }

    private static void frameEnd(Draw draw) {
        ModHud.closeAll(draw);
        Hud.closeAll(draw);
        OwnElements.renderAfter(draw);
    }

    // Other mods may draw around a part while its Pre event runs, or draw their own in its place and cancel it. These
    // two move that with the part. The part's own move starts after them, at LOWEST.

    private static boolean movingOthers;
    private static int heightAtPre;

    //#if <=1.21.1
    private static void beforeOthers(ResourceLocation name, Draw draw) {
    //#else
    private static void beforeOthers(Identifier name, Draw draw) {
    //#endif
        String part = PARTS.get(name);
        movingOthers = part != null;
        if (movingOthers) {
            heightAtPre = measures(part) ? height(part) : 0;
            // Also for a replacement that sends the Post event itself
            heightBefore = heightAtPre;
            Hud.follow(draw, part);
        }
    }

    //#if <=1.21.1
    private static void afterOthers(ResourceLocation name, Draw draw, ICancellableEvent e) {
    //#else
    private static void afterOthers(Identifier name, Draw draw, ICancellableEvent e) {
    //#endif
        if (!movingOthers) {
            return;
        }
        movingOthers = false;
        Hud.unfollow(draw);
        String part = PARTS.get(name);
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
    //#if <=1.21.1
    private static void afterPart(ResourceLocation name, Draw draw) {
    //#else
    private static void afterPart(Identifier name, Draw draw) {
    //#endif
        String part = PARTS.get(name);
        if (part != null && !StackedRows.isRow(part)) {
            Hud.end(draw, part);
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

    //#if <=1.21.1
    private static void before(ResourceLocation name, Draw draw, ICancellableEvent e) {
    //#else
    private static void before(Identifier name, Draw draw, ICancellableEvent e) {
    //#endif
        String part = PARTS.get(name);
        if (part == null) {
            String under = ModHud.partUnder(name.toString());
            if (under != null) {
                Hud.follow(draw, under);
            } else if (isOtherMods(name.getNamespace())) {
                ModHud.begin(draw, name.toString(), name.getNamespace());
            }
            return;
        }
        if (measures(part)) {
            heightBefore = height(part);
            StackedRows.before(part, heightBefore);
        } else if (part.equals("item_name") || part.equals("action_bar")) {
            StackedRows.setTallest(Math.max(height(StackedRows.HEALTH), height(StackedRows.FOOD)));
        }
        // The hotbar holds the off hand, which may show while the hotbar is hidden, and other mods draw after it and
        // the XP bar
        if (part.equals("hotbar") || part.equals("experience")) {
            Hud.move(draw, part);
        } else if (!Hud.begin(draw, part)) {
            e.setCanceled(true);
        }
    }

    //#if <=1.21.1
    private static void after(ResourceLocation name, Draw draw) {
    //#else
    private static void after(Identifier name, Draw draw) {
    //#endif
        String part = PARTS.get(name);
        if (part == null) {
            if (ModHud.partUnder(name.toString()) != null) {
                Hud.unfollow(draw);
            } else if (isOtherMods(name.getNamespace())) {
                ModHud.end(draw);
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
        Hud.end(draw, part);
    }
}
