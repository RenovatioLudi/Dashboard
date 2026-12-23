package gtnhqol.dashboard.mixin;

import gtnhqol.dashboard.client.BarThemes;
import gtnhqol.dashboard.client.Crosshairs;
import gtnhqol.dashboard.client.ImageElements;
import net.minecraft.server.packs.resources.ReloadableResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Reads what resource packs add again when they change. */
@Mixin(ReloadableResourceManager.class)
public abstract class ResourceReloadMixin {

    @Inject(method = "createReload", at = @At("RETURN"))
    private void dashboard$reloaded(CallbackInfoReturnable<?> cir) {
        Crosshairs.invalidate();
        BarThemes.invalidate();
        ImageElements.invalidate();
    }
}
