package gtnhqol.dashboard.mixin;

import gtnhqol.dashboard.hud.DashboardConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
//#if 1.20.1
import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.injection.ModifyArg;
//#else
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.scores.PlayerScoreEntry;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//#endif

/**
 * Hides the red score numbers on the scoreboard sidebar. With no number to measure, the sidebar gets as narrow as its
 * names.
 */
//#if 1.20.1
@Mixin(Gui.class)
public abstract class ScoreMixin {

    // ": " and the number, when the rows are measured
    @ModifyArg(method = "displayScoreboardSidebar",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Font;width(Ljava/lang/String;)I"),
            index = 0)
    private String dashboard$measureNoNumber(String text) {
        return DashboardConfig.get().scoreboardNumbers ? text : "";
    }

    @ModifyArg(method = "displayScoreboardSidebar", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Ljava/lang/String;IIIZ)I"),
            index = 1)
    private String dashboard$drawNoNumber(String score) {
        return DashboardConfig.get().scoreboardNumbers ? score : "";
    }
}
//#else
@Mixin(PlayerScoreEntry.class)
public abstract class ScoreMixin {

    // Only the sidebar formats scores through this
    @Inject(method = "formatValue", at = @At("HEAD"), cancellable = true)
    private void dashboard$noNumber(CallbackInfoReturnable<MutableComponent> cir) {
        if (!DashboardConfig.get().scoreboardNumbers) {
            cir.setReturnValue(Component.empty());
        }
    }
}
//#endif
