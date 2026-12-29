package gtnhqol.dashboard.mixin;

import gtnhqol.dashboard.client.sheep.CountingSheep;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * In bed Minecraft draws your own body in first person too, and with a wide view, like from Speed, you see it from the
 * inside, so it hides while sheep are counted.
 */
@Mixin(EntityRenderDispatcher.class)
public class OwnBodyMixin {

    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    //#if <=26.2
    private void dashboard$hideOwnBody(Entity entity, Frustum frustum, double x, double y, double z,
            CallbackInfoReturnable<Boolean> cir) {
    //#else
    private void dashboard$hideOwnBody(Entity entity, Frustum frustum, double x, double y, double z,
            float partialTick, CallbackInfoReturnable<Boolean> cir) {
    //#endif
        Minecraft mc = Minecraft.getInstance();
        if (CountingSheep.isCounting() && entity == mc.player && mc.options.getCameraType().isFirstPerson()) {
            cir.setReturnValue(false);
        }
    }
}
