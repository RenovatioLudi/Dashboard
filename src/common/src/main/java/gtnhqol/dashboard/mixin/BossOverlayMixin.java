package gtnhqol.dashboard.mixin;

import gtnhqol.dashboard.client.Draw;
import gtnhqol.dashboard.client.Hud;
import net.minecraft.client.gui.components.BossHealthOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//#if <=1.21.1
import net.minecraft.client.gui.GuiGraphics;
//#else
import net.minecraft.client.gui.GuiGraphicsExtractor;
//#endif

@Mixin(BossHealthOverlay.class)
public abstract class BossOverlayMixin {

    //#if <=1.21.1
    @Inject(method = "render", at = @At("HEAD"))
    private void dashboard$move(GuiGraphics graphics, CallbackInfo ci) {
        Hud.move(new Draw(graphics), "boss_health");
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void dashboard$moveBack(GuiGraphics graphics, CallbackInfo ci) {
        Hud.end(new Draw(graphics), "boss_health");
    }
    //#else
    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void dashboard$move(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        Hud.move(new Draw(graphics), "boss_health");
    }

    @Inject(method = "extractRenderState", at = @At("RETURN"))
    private void dashboard$moveBack(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        Hud.end(new Draw(graphics), "boss_health");
    }
    //#endif
}
