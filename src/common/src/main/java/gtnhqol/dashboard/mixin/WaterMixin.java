package gtnhqol.dashboard.mixin;

import gtnhqol.dashboard.hud.DashboardConfig;
import gtnhqol.dashboard.hud.ScreenOverlays;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * The water drawn in front of the camera at the chosen opacity. Up to 26.2 NeoForge and Forge move the
 * drawing into a method of their own, which their FluidOverlayMixin covers, so these hooks are optional.
 */
//#if <=26.2
@Mixin(net.minecraft.client.renderer.ScreenEffectRenderer.class)
//#else
@Mixin(net.minecraft.client.renderer.extract.LevelExtractor.class)
//#endif
public abstract class WaterMixin {

    //#if <=1.21.1
    @ModifyArg(method = "renderWater", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lcom/mojang/blaze3d/systems/RenderSystem;setShaderColor(FFFF)V"), index = 3, require = 0)
    //#elif 26.1.2
    @ModifyArg(method = "renderWater",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/util/ARGB;colorFromFloat(FFFF)I"), index = 0,
            require = 0)
    //#elif 26.2
    @ModifyArg(method = "submitWater",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/util/ARGB;colorFromFloat(FFFF)I"), index = 0,
            require = 0)
    //#else
    @ModifyArg(method = "extractPlayerState",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/util/ARGB;colorFromFloat(FFFF)I"), index = 0)
    //#endif
    //#if <=26.2
    private static float dashboard$waterOpacity(float alpha) {
    //#else
    private float dashboard$waterOpacity(float alpha) {
    //#endif
        return alpha * ScreenOverlays.fraction(DashboardConfig.get().waterOpacity);
    }
}
