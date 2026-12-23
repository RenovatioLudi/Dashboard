package gtnhqol.dashboard.mixin;

import gtnhqol.dashboard.client.Draw;
import gtnhqol.dashboard.client.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//#if <=1.21.1
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.ToastComponent;
//#else
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.ToastManager;
//#endif

/** The popups, like advancements, which were the achievement popup in 1.7.10. */
//#if <=1.21.1
@Mixin(ToastComponent.class)
//#else
@Mixin(ToastManager.class)
//#endif
public abstract class ToastMixin {

    //#if <=1.21.1
    @Inject(method = "render", at = @At("HEAD"))
    private void dashboard$move(GuiGraphics graphics, CallbackInfo ci) {
        Hud.move(new Draw(graphics), "achievement");
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void dashboard$moveBack(GuiGraphics graphics, CallbackInfo ci) {
        Hud.end(new Draw(graphics), "achievement");
    }
    //#else
    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void dashboard$move(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        Hud.move(new Draw(graphics), "achievement");
    }

    @Inject(method = "extractRenderState", at = @At("RETURN"))
    private void dashboard$moveBack(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        Hud.end(new Draw(graphics), "achievement");
    }
    //#endif
}
