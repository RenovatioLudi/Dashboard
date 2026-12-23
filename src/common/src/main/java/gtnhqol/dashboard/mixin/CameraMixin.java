package gtnhqol.dashboard.mixin;

import gtnhqol.dashboard.hud.DashboardConfig;
import gtnhqol.dashboard.hud.ScreenOverlays;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The camera's tilt when hurt, the nausea wobble and the flicker as night vision ends. */
@Mixin(GameRenderer.class)
public abstract class CameraMixin {

    // The third turn is the tilt, the ones around it point it at where the damage came from
    //#if <=26.2
    @ModifyArg(method = "bobHurt", at = @At(value = "INVOKE", ordinal = 2,
            target = "Lcom/mojang/math/Axis;rotationDegrees(F)Lorg/joml/Quaternionf;"), index = 0)
    //#else
    @ModifyArg(method = "bobHurt", at = @At(value = "INVOKE", ordinal = 2,
            target = "Lcom/mojang/blaze3d/vertex/PoseStack;rotateDegrees(Lcom/mojang/math/Axis;F)V"), index = 1)
    //#endif
    private float dashboard$hurtShake(float angle) {
        return angle * ScreenOverlays.fraction(DashboardConfig.get().hurtShakeStrength);
    }

    //#if 1.20.1
    @ModifyArg(method = "renderLevel",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;scale(FFF)V"), index = 0)
    //#else
    @ModifyArg(method = "renderLevel",
            at = @At(value = "INVOKE", target = "Lorg/joml/Matrix4f;scale(FFF)Lorg/joml/Matrix4f;"), index = 0)
    //#endif
    private float dashboard$nausea(float stretch) {
        return 1 + (stretch - 1) * ScreenOverlays.fraction(DashboardConfig.get().nauseaStrength);
    }

    //#if <=26.1.2
    @Inject(method = "getNightVisionScale", at = @At("HEAD"), cancellable = true)
    //#else
    @Inject(method = "nightVisionScale", at = @At("HEAD"), cancellable = true)
    //#endif
    private static void dashboard$noNightVisionFlicker(LivingEntity entity, float partialTick,
            CallbackInfoReturnable<Float> cir) {
        if (!DashboardConfig.get().nightVisionFlicker) {
            cir.setReturnValue(1.0f);
        }
    }
}
