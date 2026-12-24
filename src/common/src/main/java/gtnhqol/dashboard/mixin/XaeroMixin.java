package gtnhqol.dashboard.mixin;

import gtnhqol.dashboard.client.Draw;
import gtnhqol.dashboard.client.ModHud;
//#if <=1.21.1
import net.minecraft.client.gui.GuiGraphics;
//#else
import net.minecraft.client.gui.GuiGraphicsExtractor;
//#endif
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Xaero's minimap. On Fabric it draws from mixins of its own, with no layer to move, and on 1.20.1 and 1.21.1 it
 * sets the pose back to nothing inside its layer. Both end at this method. Its full signature is given, so that a
 * version which changes it is left alone.
 */
@Pseudo
@Mixin(targets = "xaero.hud.render.HudRenderer", remap = false)
public abstract class XaeroMixin {

    //#if <=1.21.1
    @Unique
    private static final String DASHBOARD$DRAW = "render(Lxaero/hud/Hud;Lnet/minecraft/client/gui/GuiGraphics;F)V";
    // Before 26.1 a Fabric game has other names for the game's classes
    @Unique
    private static final String DASHBOARD$FABRIC_DRAW = "render(Lxaero/hud/Hud;Lnet/minecraft/class_332;F)V";
    //#else
    @Unique
    private static final String DASHBOARD$DRAW =
            "render(Lxaero/hud/Hud;Lnet/minecraft/client/gui/GuiGraphicsExtractor;F)V";
    @Unique
    private static final String DASHBOARD$FABRIC_DRAW = DASHBOARD$DRAW;
    //#endif

    @Unique
    private static boolean dashboard$began;

    @Inject(method = { DASHBOARD$DRAW, DASHBOARD$FABRIC_DRAW }, at = @At("HEAD"), require = 0)
    //#if <=1.21.1
    private void dashboard$begin(@Coerce Object hud, GuiGraphics graphics, float partialTick, CallbackInfo ci) {
    //#else
    private void dashboard$begin(@Coerce Object hud, GuiGraphicsExtractor graphics, float partialTick,
            CallbackInfo ci) {
    //#endif
        Draw draw = new Draw(graphics);
        dashboard$began = ModHud.beginUnlessDrawing(draw, "xaerominimap:xaero", "xaerominimap");
        if (!dashboard$began) {
            ModHud.moveAgain(draw);
        }
    }

    @Inject(method = { DASHBOARD$DRAW, DASHBOARD$FABRIC_DRAW }, at = @At("RETURN"), require = 0)
    //#if <=1.21.1
    private void dashboard$end(@Coerce Object hud, GuiGraphics graphics, float partialTick, CallbackInfo ci) {
    //#else
    private void dashboard$end(@Coerce Object hud, GuiGraphicsExtractor graphics, float partialTick,
            CallbackInfo ci) {
    //#endif
        if (dashboard$began) {
            dashboard$began = false;
            ModHud.end(new Draw(graphics));
        }
    }
}
