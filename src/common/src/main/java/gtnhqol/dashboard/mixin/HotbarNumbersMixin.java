package gtnhqol.dashboard.mixin;

import gtnhqol.dashboard.client.Draw;
import gtnhqol.dashboard.client.HotbarNumbers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//#if <=1.21.1
import net.minecraft.client.gui.GuiGraphics;
//#else
import net.minecraft.client.gui.GuiGraphicsExtractor;
//#endif
//#if 1.21.1 26.1.2 26.2 26.3
import net.minecraft.client.DeltaTracker;
//#endif

/** Hotbar slot numbers set to go under the items: after the hotbar background, before the items. */
//#if <=26.1.2
@Mixin(net.minecraft.client.gui.Gui.class)
//#else
@Mixin(net.minecraft.client.gui.Hud.class)
//#endif
public abstract class HotbarNumbersMixin {

    //#if 1.20.1
    @Inject(method = "renderHotbar", at = @At(value = "INVOKE", ordinal = 0, shift = At.Shift.AFTER,
            target = "Lcom/mojang/blaze3d/vertex/PoseStack;popPose()V"))
    private void dashboard$numbers(float partialTick, GuiGraphics g, CallbackInfo ci) {
    //#elif 1.21.1
    @Inject(method = "renderItemHotbar", at = @At(value = "INVOKE", ordinal = 0, shift = At.Shift.AFTER,
            target = "Lcom/mojang/blaze3d/vertex/PoseStack;popPose()V"))
    private void dashboard$numbers(GuiGraphics g, DeltaTracker delta, CallbackInfo ci) {
    //#elif <=26.2
    // After the second sprite, the selected slot's frame
    @Inject(method = "extractItemHotbar", at = @At(value = "INVOKE", ordinal = 1, shift = At.Shift.AFTER,
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
    private void dashboard$numbers(GuiGraphicsExtractor g, DeltaTracker delta, CallbackInfo ci) {
    //#elif 26.3
    // After the second sprite, the selected slot's frame
    @Inject(method = "extractItemHotbar", at = @At(value = "INVOKE", ordinal = 1, shift = At.Shift.AFTER,
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
    private void dashboard$numbers(GuiGraphicsExtractor g, DeltaTracker delta, CallbackInfo ci) {
    //#else
    @Inject(method = "extractItemHotbar", at = @At(value = "INVOKE", ordinal = 1, shift = At.Shift.AFTER,
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lnet/minecraft/client/gui/GuiPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
    private void dashboard$numbers(GuiGraphicsExtractor g, CallbackInfo ci) {
    //#endif
        HotbarNumbers.drawUnderItems(new Draw(g));
    }
}
