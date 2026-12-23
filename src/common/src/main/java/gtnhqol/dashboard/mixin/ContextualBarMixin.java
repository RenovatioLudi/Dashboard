package gtnhqol.dashboard.mixin;

import org.spongepowered.asm.mixin.Mixin;
//#if <=1.21.1
import net.minecraft.client.gui.Gui;
//#elif 26.1.2
import gtnhqol.dashboard.client.Draw;
import gtnhqol.dashboard.client.Hud;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.contextualbar.ExperienceBarRenderer;
import net.minecraft.client.gui.contextualbar.JumpableVehicleBarRenderer;
import net.minecraft.client.gui.contextualbar.LocatorBarRenderer;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//#else
import gtnhqol.dashboard.client.Draw;
import gtnhqol.dashboard.client.Hud;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.contextualbar.ExperienceBar;
import net.minecraft.client.gui.contextualbar.JumpableVehicleBar;
import net.minecraft.client.gui.contextualbar.LocatorBar;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//#endif

/**
 * The experience, jump and locator bars of the newer versions, which share one spot. Older versions have nothing to do
 * here.
 */
//#if <=1.21.1
@Mixin(Gui.class)
//#elif 26.1.2
@Mixin({ ExperienceBarRenderer.class, JumpableVehicleBarRenderer.class, LocatorBarRenderer.class })
//#else
@Mixin({ ExperienceBar.class, JumpableVehicleBar.class, LocatorBar.class })
//#endif
public abstract class ContextualBarMixin {

    //#if 26.1.2
    private String dashboard$part() {
        Object bar = this;
        if (bar instanceof ExperienceBarRenderer) {
            return "experience";
        }
        return bar instanceof JumpableVehicleBarRenderer ? "jump_bar" : "locator_bar";
    }
    //#elif >=26.2
    private String dashboard$part() {
        Object bar = this;
        if (bar instanceof ExperienceBar) {
            return "experience";
        }
        return bar instanceof JumpableVehicleBar ? "jump_bar" : "locator_bar";
    }
    //#endif
    //#if 26.1.2 26.2 26.3

    @Inject(method = { "extractBackground", "extractRenderState" }, at = @At("HEAD"))
    private void dashboard$move(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        Hud.move(new Draw(graphics), dashboard$part());
    }

    @Inject(method = { "extractBackground", "extractRenderState" }, at = @At("RETURN"))
    private void dashboard$moveBack(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        Hud.end(new Draw(graphics), dashboard$part());
    }
    //#elif >=26.4

    @Inject(method = { "extractBackground", "extractRenderState" }, at = @At("HEAD"))
    private void dashboard$move(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        Hud.move(new Draw(graphics), dashboard$part());
    }

    @Inject(method = { "extractBackground", "extractRenderState" }, at = @At("RETURN"))
    private void dashboard$moveBack(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        Hud.end(new Draw(graphics), dashboard$part());
    }
    //#endif
}
