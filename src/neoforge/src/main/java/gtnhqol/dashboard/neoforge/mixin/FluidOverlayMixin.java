package gtnhqol.dashboard.neoforge.mixin;

import net.minecraft.client.renderer.ScreenEffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
//#if <=26.2
import gtnhqol.dashboard.hud.DashboardConfig;
import gtnhqol.dashboard.hud.ScreenOverlays;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
//#endif

/** NeoForge's water overlay, which other fluids can reuse. From 26.3 the shared WaterMixin is enough. */
@Mixin(ScreenEffectRenderer.class)
public abstract class FluidOverlayMixin {

    //#if <=1.21.1
    @ModifyArg(method = "renderFluid", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lcom/mojang/blaze3d/systems/RenderSystem;setShaderColor(FFFF)V"), index = 3)
    private static float dashboard$waterOpacity(float alpha) {
        return alpha * ScreenOverlays.fraction(DashboardConfig.get().waterOpacity);
    }
    //#elif 26.1.2
    @ModifyArg(method = "renderFluid",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/util/ARGB;colorFromFloat(FFFF)I"), index = 0)
    private static float dashboard$waterOpacity(float alpha) {
        return alpha * ScreenOverlays.fraction(DashboardConfig.get().waterOpacity);
    }
    //#elif 26.2
    @ModifyArg(method = "submitFluid",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/util/ARGB;colorFromFloat(FFFF)I"), index = 0)
    private static float dashboard$waterOpacity(float alpha) {
        return alpha * ScreenOverlays.fraction(DashboardConfig.get().waterOpacity);
    }
    //#endif
}
