package gtnhqol.dashboard.mixin;

import net.minecraft.client.gui.screens.ChatScreen;
import org.spongepowered.asm.mixin.Mixin;
//#if >=26.1.2
import gtnhqol.dashboard.client.Hud;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
//#endif

/** Clicks on the moved chat. Older versions do this in the chat itself. */
@Mixin(ChatScreen.class)
public abstract class ChatScreenMixin {

    //#if >=26.1.2
    @ModifyArg(method = "mouseClicked", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/ActiveTextCollector$ClickableStyleFinder;<init>"
                    + "(Lnet/minecraft/client/gui/Font;II)V"), index = 1)
    private int dashboard$clickX(int x) {
        return (int) Math.floor(Hud.chatX(x));
    }

    @ModifyArg(method = "mouseClicked", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/ActiveTextCollector$ClickableStyleFinder;<init>"
                    + "(Lnet/minecraft/client/gui/Font;II)V"), index = 2)
    private int dashboard$clickY(int y) {
        return (int) Math.floor(Hud.chatY(y));
    }
    //#endif
}
