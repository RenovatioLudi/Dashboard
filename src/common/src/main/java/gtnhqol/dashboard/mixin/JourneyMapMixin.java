package gtnhqol.dashboard.mixin;

import gtnhqol.dashboard.client.Draw;
import gtnhqol.dashboard.client.ModHud;
//#if <=1.21.1
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
//#else
import net.minecraft.client.gui.GuiGraphicsExtractor;
//#endif
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * JourneyMap's minimap, which the original moves too. It draws from events for the whole HUD, so there is no layer to
 * move. The method's full signature is given, so that a JourneyMap which changes it is left alone.
 */
@Pseudo
@Mixin(targets = "journeymap.client.ui.UIManager", remap = false)
public abstract class JourneyMapMixin {

    //#if <=1.21.1
    @Unique
    private static final String DASHBOARD$DRAW = "drawMiniMap(Lnet/minecraft/client/gui/GuiGraphics;)V";
    // Before 26.1 a Fabric game has other names for the game's classes
    @Unique
    private static final String DASHBOARD$FABRIC_DRAW = "drawMiniMap(Lnet/minecraft/class_332;)V";
    //#else
    @Unique
    private static final String DASHBOARD$DRAW = "drawMiniMap(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V";
    @Unique
    private static final String DASHBOARD$FABRIC_DRAW = DASHBOARD$DRAW;
    //#endif

    @Unique
    private static boolean dashboard$began;

    @Inject(method = { DASHBOARD$DRAW, DASHBOARD$FABRIC_DRAW }, at = @At("HEAD"), require = 0)
    //#if <=1.21.1
    private void dashboard$begin(GuiGraphics graphics, CallbackInfo ci) {
    //#else
    private void dashboard$begin(GuiGraphicsExtractor graphics, CallbackInfo ci) {
    //#endif
        //#if <=1.21.1
        // Here it draws in the screen's pixels, so the move is made in pixels too
        float units = (float) Minecraft.getInstance().getWindow().getGuiScale();
        //#else
        float units = 1;
        //#endif
        dashboard$began = ModHud.beginUnlessDrawing(new Draw(graphics), "journeymap:minimap", "journeymap", units);
    }

    @Inject(method = { DASHBOARD$DRAW, DASHBOARD$FABRIC_DRAW }, at = @At("RETURN"), require = 0)
    //#if <=1.21.1
    private void dashboard$end(GuiGraphics graphics, CallbackInfo ci) {
    //#else
    private void dashboard$end(GuiGraphicsExtractor graphics, CallbackInfo ci) {
    //#endif
        if (dashboard$began) {
            dashboard$began = false;
            ModHud.end(new Draw(graphics));
        }
    }
}
