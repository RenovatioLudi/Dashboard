package gtnhqol.dashboard.forge.mixin;

import gtnhqol.dashboard.hud.DashboardConfig;
import gtnhqol.dashboard.hud.ScreenOverlays;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Forge draws the sleep fade with its own copy of vanilla's code. */
@Mixin(value = ForgeGui.class, remap = false)
public abstract class SleepFadeMixin {

    @ModifyArg(method = "renderSleepFade", at = @At(value = "INVOKE", remap = true,
            target = "Lnet/minecraft/client/gui/GuiGraphics;fill(Lnet/minecraft/client/renderer/RenderType;IIIII)V"),
            index = 5)
    private int dashboard$sleepFade(int color) {
        return ScreenOverlays.scaleAlpha(color, ScreenOverlays.fraction(DashboardConfig.get().sleepFadeStrength));
    }
}
