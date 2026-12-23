package gtnhqol.dashboard.fabric;

//#if >=26.1.2
import gtnhqol.dashboard.client.Draw;
import gtnhqol.dashboard.client.Hud;
import gtnhqol.dashboard.client.OwnElements;
import gtnhqol.dashboard.client.VanillaHudElements;
import gtnhqol.dashboard.hud.StackedRows;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
//#endif

/**
 * Moves the parts of the HUD that Fabric's layer list holds on 26.x. The chat, boss bars, subtitles, toasts, off hand
 * and info bars are handled by the shared mixins. 1.20.1 and 1.21.1 have no such list and use GuiMixin.
 */
final class FabricHud {

    private FabricHud() {
    }
    //#if >=26.1.2

    static void register() {
        HudElementRegistry.addFirst(Identifier.fromNamespaceAndPath("dashboard", "frame_start"), frameStart());
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("dashboard", "own_elements"), ownElements());
    }

    /** Wraps vanilla's parts. Once every mod has started, so that what one of them put in their place moves too. */
    static void wrapVanilla() {
        // The hotbar holds the off hand, which may show while the hotbar is hidden
        wrap(vanilla("hotbar"), "hotbar", true);
        wrap(vanilla("health_bar"), StackedRows.HEALTH, false);
        wrap(vanilla("armor_bar"), StackedRows.ARMOR, false);
        wrap(vanilla("food_bar"), StackedRows.FOOD, false);
        wrap(vanilla("air_bar"), StackedRows.AIR, false);
        wrap(vanilla("mount_health"), StackedRows.MOUNT_HEALTH, false);
        wrap(vanilla("experience_level"), "experience_level", false);
        wrap(vanilla("held_item_tooltip"), "item_name", false);
        wrap(vanilla("mob_effects"), "status_effects", false);
        wrap(vanilla("scoreboard"), "scoreboard", false);
        wrap(vanilla("overlay_message"), "action_bar", false);
        wrap(vanilla("title_and_subtitle"), "title", false);
    }

    private static void startFrame(GuiGraphicsExtractor graphics) {
        Hud.frameStart();
        VanillaHudElements.measureRows();
        OwnElements.renderBefore(new Draw(graphics));
    }

    private static void draw(HudElement original, String part, boolean alwaysDraw, GuiGraphicsExtractor graphics,
            Runnable vanillaDraw) {
        Draw draw = new Draw(graphics);
        if (alwaysDraw) {
            Hud.move(draw, part);
        } else if (!Hud.begin(draw, part)) {
            return;
        }
        vanillaDraw.run();
        Hud.end(draw, part);
    }
    //#endif
    //#if 26.1.2 26.2 26.3

    private static Identifier vanilla(String path) {
        return Identifier.withDefaultNamespace(path);
    }

    private static HudElement frameStart() {
        return (graphics, delta) -> startFrame(graphics);
    }

    private static HudElement ownElements() {
        return (graphics, delta) -> OwnElements.renderAfter(new Draw(graphics));
    }

    private static void wrap(Identifier id, String part, boolean alwaysDraw) {
        HudElementRegistry.replaceElement(id, original -> (graphics, delta) ->
                draw(original, part, alwaysDraw, graphics, () -> original.extractRenderState(graphics, delta)));
    }
    //#elif >=26.4

    private static Identifier vanilla(String path) {
        return Identifier.withDefaultNamespace(path);
    }

    private static HudElement frameStart() {
        return graphics -> startFrame(graphics);
    }

    private static HudElement ownElements() {
        return graphics -> OwnElements.renderAfter(new Draw(graphics));
    }

    private static void wrap(Identifier id, String part, boolean alwaysDraw) {
        HudElementRegistry.replaceElement(id, original -> new HudElement() {

            @Override
            public void update(DeltaTracker delta) {
                original.update(delta);
            }

            @Override
            public void extractRenderState(GuiGraphicsExtractor graphics) {
                draw(original, part, alwaysDraw, graphics, () -> original.extractRenderState(graphics));
            }
        });
    }
    //#endif
}
