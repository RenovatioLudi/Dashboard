package gtnhqol.dashboard.mixin;

import gtnhqol.dashboard.hud.DashboardConfig;
import gtnhqol.dashboard.hud.ScreenOverlays;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
//#if <=1.21.1
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
//#else
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
//#endif

/** The pumpkin, portal, vignette and sleep overlays at the chosen strength. */
//#if <=26.1.2
@Mixin(net.minecraft.client.gui.Gui.class)
//#else
@Mixin(net.minecraft.client.gui.Hud.class)
//#endif
public abstract class OverlayMixin {

    //#if <=1.21.1
    @ModifyVariable(method = "renderTextureOverlay", at = @At("HEAD"), argsOnly = true)
    private float dashboard$pumpkin(float alpha, GuiGraphics g, ResourceLocation texture) {
    //#else
    @ModifyVariable(method = "extractTextureOverlay", at = @At("HEAD"), argsOnly = true)
    private float dashboard$pumpkin(float alpha, GuiGraphicsExtractor g, Identifier texture) {
    //#endif
        // The powder snow frost is drawn by the same method
        return texture.getPath().endsWith("pumpkinblur.png")
                ? alpha * ScreenOverlays.fraction(DashboardConfig.get().pumpkinOpacity) : alpha;
    }

    //#if <=1.21.1
    @ModifyArg(method = "renderPortalOverlay", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/client/gui/GuiGraphics;setColor(FFFF)V"), index = 3)
    //#else
    @ModifyArg(method = "extractPortalOverlay",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/util/ARGB;white(F)I"), index = 0)
    //#endif
    private float dashboard$portal(float alpha) {
        return alpha * ScreenOverlays.fraction(DashboardConfig.get().portalOpacity);
    }

    // The vignette's color is how much it darkens. On the older versions it is set in one of two places, one for the
    // world border's warning, and a third setColor puts white back.
    //#if <=1.21.1
    @ModifyArg(method = "renderVignette", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/client/gui/GuiGraphics;setColor(FFFF)V"), index = 0)
    private float dashboard$borderVignetteRed(float value) {
        return value * ScreenOverlays.fraction(DashboardConfig.get().vignetteStrength);
    }

    @ModifyArg(method = "renderVignette", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/client/gui/GuiGraphics;setColor(FFFF)V"), index = 1)
    private float dashboard$borderVignetteGreen(float value) {
        return value * ScreenOverlays.fraction(DashboardConfig.get().vignetteStrength);
    }

    @ModifyArg(method = "renderVignette", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/client/gui/GuiGraphics;setColor(FFFF)V"), index = 2)
    private float dashboard$borderVignetteBlue(float value) {
        return value * ScreenOverlays.fraction(DashboardConfig.get().vignetteStrength);
    }

    @ModifyArg(method = "renderVignette", at = @At(value = "INVOKE", ordinal = 1,
            target = "Lnet/minecraft/client/gui/GuiGraphics;setColor(FFFF)V"), index = 0)
    private float dashboard$lightVignetteRed(float value) {
        return value * ScreenOverlays.fraction(DashboardConfig.get().vignetteStrength);
    }

    @ModifyArg(method = "renderVignette", at = @At(value = "INVOKE", ordinal = 1,
            target = "Lnet/minecraft/client/gui/GuiGraphics;setColor(FFFF)V"), index = 1)
    private float dashboard$lightVignetteGreen(float value) {
        return value * ScreenOverlays.fraction(DashboardConfig.get().vignetteStrength);
    }

    @ModifyArg(method = "renderVignette", at = @At(value = "INVOKE", ordinal = 1,
            target = "Lnet/minecraft/client/gui/GuiGraphics;setColor(FFFF)V"), index = 2)
    private float dashboard$lightVignetteBlue(float value) {
        return value * ScreenOverlays.fraction(DashboardConfig.get().vignetteStrength);
    }
    //#else
    @ModifyArg(method = "extractVignette",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/util/ARGB;colorFromFloat(FFFF)I"), index = 1)
    private float dashboard$vignetteRed(float value) {
        return value * ScreenOverlays.fraction(DashboardConfig.get().vignetteStrength);
    }

    @ModifyArg(method = "extractVignette",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/util/ARGB;colorFromFloat(FFFF)I"), index = 2)
    private float dashboard$vignetteGreen(float value) {
        return value * ScreenOverlays.fraction(DashboardConfig.get().vignetteStrength);
    }

    @ModifyArg(method = "extractVignette",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/util/ARGB;colorFromFloat(FFFF)I"), index = 3)
    private float dashboard$vignetteBlue(float value) {
        return value * ScreenOverlays.fraction(DashboardConfig.get().vignetteStrength);
    }
    //#endif

    //#if 1.20.1
    @ModifyArg(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphics;fill(Lnet/minecraft/client/renderer/RenderType;IIIII)V"),
            index = 5)
    //#elif 1.21.1
    @ModifyArg(method = "renderSleepOverlay", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphics;fill(Lnet/minecraft/client/renderer/RenderType;IIIII)V"),
            index = 5)
    //#else
    @ModifyArg(method = "extractSleepOverlay", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V"), index = 4)
    //#endif
    private int dashboard$sleepFade(int color) {
        return ScreenOverlays.scaleAlpha(color, ScreenOverlays.fraction(DashboardConfig.get().sleepFadeStrength));
    }
}
