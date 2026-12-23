package gtnhqol.dashboard.mixin;

import gtnhqol.dashboard.hud.DashboardConfig;
import gtnhqol.dashboard.hud.ScreenOverlays;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** The fire drawn in front of the camera at the chosen opacity and height. The water is in WaterMixin. */
@Mixin(ScreenEffectRenderer.class)
public abstract class ScreenEffectMixin {

    //#if 1.20.1
    @ModifyArg(method = "renderFire", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/vertex/VertexConsumer;color(FFFF)Lcom/mojang/blaze3d/vertex/VertexConsumer;"),
            index = 3)
    private static float dashboard$fireOpacity(float alpha) {
        return alpha * ScreenOverlays.fraction(DashboardConfig.get().fireOpacity);
    }
    //#elif <=26.1.2
    @ModifyArg(method = "renderFire", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/vertex/VertexConsumer;setColor(FFFF)Lcom/mojang/blaze3d/vertex/VertexConsumer;"),
            index = 3)
    private static float dashboard$fireOpacity(float alpha) {
        return alpha * ScreenOverlays.fraction(DashboardConfig.get().fireOpacity);
    }
    //#else
    @ModifyArg(method = "buildFireQuad", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/ScreenEffectRenderer;buildSpriteQuad(Lcom/mojang/blaze3d/vertex/VertexConsumer;Lorg/joml/Matrix4f;Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;FFFFFI)V"),
            index = 8)
    private static int dashboard$fireOpacity(int color) {
        return ScreenOverlays.scaleAlpha(color, ScreenOverlays.fraction(DashboardConfig.get().fireOpacity));
    }
    //#endif

    //#if <=26.1.2
    @ModifyArg(method = "renderFire", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V"), index = 1)
    //#else
    @ModifyArg(method = "lambda$submitFire$0", at = @At(value = "INVOKE",
            target = "Lorg/joml/Matrix4f;translate(FFF)Lorg/joml/Matrix4f;"), index = 1)
    //#endif
    private static float dashboard$lowerFire(float y) {
        return y - ScreenOverlays.fireDrop();
    }
}
