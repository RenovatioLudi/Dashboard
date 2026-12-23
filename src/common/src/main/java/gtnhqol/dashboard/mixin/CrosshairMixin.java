package gtnhqol.dashboard.mixin;

import gtnhqol.dashboard.client.Crosshairs;
import gtnhqol.dashboard.client.Draw;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//#if <=1.21.1
import net.minecraft.client.gui.GuiGraphics;
//#else
import net.minecraft.client.gui.GuiGraphicsExtractor;
//#endif
//#if 1.21.1 26.1.2 26.2 26.3
import net.minecraft.client.DeltaTracker;
//#endif

/** Draws the chosen crosshair where vanilla's would be. The attack indicator stays vanilla's. */
//#if <=26.1.2
@Mixin(net.minecraft.client.gui.Gui.class)
//#else
@Mixin(net.minecraft.client.gui.Hud.class)
//#endif
public abstract class CrosshairMixin {

    // The vanilla crosshair is the first thing the method draws. No width draws nothing of it.
    //#if 1.20.1
    @ModifyArg(method = "renderCrosshair", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/client/gui/GuiGraphics;blit(Lnet/minecraft/resources/ResourceLocation;IIIIII)V"),
            index = 5)
    //#elif 1.21.1
    @ModifyArg(method = "renderCrosshair", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lnet/minecraft/resources/ResourceLocation;IIII)V"),
            index = 3)
    //#elif <=26.2
    @ModifyArg(method = "extractCrosshair", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"),
            index = 4)
    //#elif 26.3
    @ModifyArg(method = "extractCrosshair", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"),
            index = 4)
    //#else
    @ModifyArg(method = "extractCrosshair", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lnet/minecraft/client/gui/GuiPipeline;Lnet/minecraft/resources/Identifier;IIII)V"),
            index = 4)
    //#endif
    private int dashboard$hideVanillaCrosshair(int width) {
        return Crosshairs.isCustom() ? 0 : width;
    }

    //#if 1.20.1
    @Inject(method = "renderCrosshair", at = @At(value = "INVOKE", ordinal = 0, shift = At.Shift.AFTER,
            target = "Lnet/minecraft/client/gui/GuiGraphics;blit(Lnet/minecraft/resources/ResourceLocation;IIIIII)V"))
    private void dashboard$crosshair(GuiGraphics g, CallbackInfo ci) {
    //#elif 1.21.1
    @Inject(method = "renderCrosshair", at = @At(value = "INVOKE", ordinal = 0, shift = At.Shift.AFTER,
            target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lnet/minecraft/resources/ResourceLocation;IIII)V"))
    private void dashboard$crosshair(GuiGraphics g, DeltaTracker delta, CallbackInfo ci) {
    //#elif <=26.2
    @Inject(method = "extractCrosshair", at = @At(value = "INVOKE", ordinal = 0, shift = At.Shift.AFTER,
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
    private void dashboard$crosshair(GuiGraphicsExtractor g, DeltaTracker delta, CallbackInfo ci) {
    //#elif 26.3
    @Inject(method = "extractCrosshair", at = @At(value = "INVOKE", ordinal = 0, shift = At.Shift.AFTER,
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
    private void dashboard$crosshair(GuiGraphicsExtractor g, DeltaTracker delta, CallbackInfo ci) {
    //#else
    @Inject(method = "extractCrosshair", at = @At(value = "INVOKE", ordinal = 0, shift = At.Shift.AFTER,
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lnet/minecraft/client/gui/GuiPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
    private void dashboard$crosshair(GuiGraphicsExtractor g, CallbackInfo ci) {
    //#endif
        if (Crosshairs.isCustom()) {
            Draw draw = new Draw(g);
            Crosshairs.drawOnHud(draw);
            //#if <=1.21.1
            // Vanilla draws the attack indicator inverted too
            draw.startInvert();
            //#endif
        }
    }
}
