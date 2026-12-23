package gtnhqol.dashboard.forge.mixin;

import gtnhqol.dashboard.hud.DashboardConfig;
import gtnhqol.dashboard.hud.ScreenOverlays;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Forge's water overlay, which other fluids can reuse. */
@Mixin(value = ScreenEffectRenderer.class, remap = false)
public abstract class FluidOverlayMixin {

    @ModifyArg(method = "renderFluid", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lcom/mojang/blaze3d/systems/RenderSystem;setShaderColor(FFFF)V"), index = 3)
    private static float dashboard$waterOpacity(float alpha) {
        return alpha * ScreenOverlays.fraction(DashboardConfig.get().waterOpacity);
    }
}
