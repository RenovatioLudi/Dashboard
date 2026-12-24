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
//#if 1.20.1
import org.spongepowered.asm.mixin.injection.Coerce;
//#endif
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Jade's box. On NeoForge and Forge, Jade draws it from an event for the whole HUD, so there is no layer to move. The
 * method's full signature is given, so that a Jade which changes it is left alone.
 */
@Pseudo
@Mixin(targets = "snownee.jade.overlay.OverlayRenderer", remap = false)
public abstract class JadeMixin {

    //#if 1.20.1
    @Unique
    private static final String DASHBOARD$DRAW = "renderOverlay478757(Lnet/minecraft/client/gui/GuiGraphics;)V";
    //#elif 1.21.1
    @Unique
    private static final String DASHBOARD$DRAW = "renderOverlay478757(Lnet/minecraft/client/gui/GuiGraphics;F)V";
    //#else
    @Unique
    private static final String DASHBOARD$DRAW =
            "renderOverlay478757(Lnet/minecraft/client/gui/GuiGraphicsExtractor;F)V";
    //#endif

    @Unique
    private static boolean dashboard$began;
    //#if 1.20.1

    // Jade's frame here is drawn from plain vertices, which aren't measured, so its place is taken from the call
    @Inject(method = {
            "drawTooltipBox(Lnet/minecraft/client/gui/GuiGraphics;IIIIFZLsnownee/jade/overlay/TooltipRenderer;)V",
            "drawTooltipBox(Lnet/minecraft/class_332;IIIIFZLsnownee/jade/overlay/TooltipRenderer;)V" },
            at = @At("HEAD"), require = 0)
    private static void dashboard$frame(GuiGraphics graphics, int x, int y, int width, int height, float alpha,
            boolean square, @Coerce Object tooltip, CallbackInfo ci) {
        if (ModHud.isDrawing()) {
            ModHud.drawn(graphics.pose().last().pose(), x, y, x + width, y + height);
        }
    }
    //#endif

    @Inject(method = DASHBOARD$DRAW, at = @At("HEAD"), require = 0)
    //#if 1.20.1
    private static void dashboard$begin(GuiGraphics graphics, CallbackInfo ci) {
    //#elif 1.21.1
    private static void dashboard$begin(GuiGraphics graphics, float partialTick, CallbackInfo ci) {
    //#else
    private static void dashboard$begin(GuiGraphicsExtractor graphics, float partialTick, CallbackInfo ci) {
    //#endif
        dashboard$began = ModHud.beginUnlessDrawing(new Draw(graphics), "jade:block_info", "jade");
    }

    @Inject(method = DASHBOARD$DRAW, at = @At("RETURN"), require = 0)
    //#if 1.20.1
    private static void dashboard$end(GuiGraphics graphics, CallbackInfo ci) {
    //#elif 1.21.1
    private static void dashboard$end(GuiGraphics graphics, float partialTick, CallbackInfo ci) {
    //#else
    private static void dashboard$end(GuiGraphicsExtractor graphics, float partialTick, CallbackInfo ci) {
    //#endif
        if (dashboard$began) {
            dashboard$began = false;
            ModHud.end(new Draw(graphics));
        }
    }
}
