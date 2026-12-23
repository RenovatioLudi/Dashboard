package gtnhqol.dashboard.client;

import gtnhqol.dashboard.client.infotext.InfoTextElements;
import gtnhqol.dashboard.hud.HudBounds;
import gtnhqol.dashboard.hud.HudElement;
import gtnhqol.dashboard.hud.HudRegistry;
import java.util.function.BiConsumer;

/** Dashboard's own elements: drawn by the mod at the start or end of the HUD, not by vanilla. */
public final class OwnElements {

    private OwnElements() {
    }

    /** Draws the element where the player put it, when it is shown. The drawing uses its default bounds. */
    static void render(Draw draw, HudElement element, BiConsumer<Draw, HudBounds> drawing) {
        if (!HudRegistry.shouldRender(element)) {
            return;
        }
        int screenWidth = Hud.screenWidth();
        int screenHeight = Hud.screenHeight();
        draw.push(HudRegistry.getTransform(element, screenWidth, screenHeight));
        drawing.accept(draw, element.getDefaultBounds(screenWidth, screenHeight));
        draw.pop();
    }

    /** The editor's sample, moved like the real one. */
    static void preview(HudElement element, BiConsumer<Draw, HudBounds> sample) {
        element.setPreview((canvas, screenWidth, screenHeight) -> {
            Draw draw = (Draw) canvas;
            draw.push(HudRegistry.getTransform(element, screenWidth, screenHeight));
            sample.accept(draw, element.getDefaultBounds(screenWidth, screenHeight));
            draw.pop();
        });
    }

    /** At the start of the HUD, so everything else is drawn over it. */
    public static void renderBefore(Draw draw) {
        ImageElements.render(draw);
    }

    /** After the rest of the HUD. */
    public static void renderAfter(Draw draw) {
        if (Compat.isHudHidden()) {
            return;
        }
        InventoryHud.render(draw);
        ArmorHud.render(draw);
        PickupFeed.render(draw);
        InfoTextElements.render(draw);
        BarNumbers.draw(draw);
    }
}
