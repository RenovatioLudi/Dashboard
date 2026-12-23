package gtnhqol.dashboard.mixin;

import org.spongepowered.asm.mixin.Mixin;
//#if <=26.1.2
import net.minecraft.client.gui.Gui;
//#else
import net.minecraft.client.gui.Hud;
//#endif
//#if 1.20.1
import gtnhqol.dashboard.client.Draw;
import gtnhqol.dashboard.client.Hud;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//#endif

/**
 * On 1.20.1 the XP level number is drawn by the XP bar itself, so it is moved from inside. Newer versions draw it on
 * its own.
 */
//#if <=26.1.2
@Mixin(Gui.class)
//#else
@Mixin(Hud.class)
//#endif
public abstract class ExperienceLevelMixin {

    //#if 1.20.1
    @Unique
    private boolean dashboard$levelMoved;

    @Inject(method = "renderExperienceBar", at = @At(value = "INVOKE_STRING",
            target = "Lnet/minecraft/util/profiling/ProfilerFiller;push(Ljava/lang/String;)V", args = "ldc=expLevel"))
    private void dashboard$move(GuiGraphics graphics, int x, CallbackInfo ci) {
        dashboard$levelMoved = true;
        Hud.move(new Draw(graphics), "experience_level");
    }

    @Inject(method = "renderExperienceBar", at = @At("RETURN"))
    private void dashboard$moveBack(GuiGraphics graphics, int x, CallbackInfo ci) {
        if (dashboard$levelMoved) {
            dashboard$levelMoved = false;
            Hud.end(new Draw(graphics), "experience_level");
        }
    }
    //#endif
}
