package gtnhqol.dashboard.mixin;

import gtnhqol.dashboard.client.ChatClickControls;
import gtnhqol.dashboard.client.ChatImageControls;
import gtnhqol.dashboard.client.Draw;
import gtnhqol.dashboard.hud.HudLayout;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.screens.ChatScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//#if <=1.21.1
import net.minecraft.client.gui.GuiGraphics;
//#else
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
//#endif
//#if >=26.1.2
import gtnhqol.dashboard.client.Hud;
import gtnhqol.dashboard.client.sheep.CountingSheep;
import net.minecraft.client.gui.screens.InBedChatScreen;
import org.spongepowered.asm.mixin.injection.ModifyArg;
//#endif

/**
 * Zooming and moving around in pictures while chat is open, and clicks on the moved chat (older versions do that in
 * the chat itself).
 */
@Mixin(ChatScreen.class)
public abstract class ChatScreenMixin {

    // The command suggestions are drawn over pictures, so they get the mouse first
    @Shadow
    CommandSuggestions commandSuggestions;

    @Inject(method = "removed", at = @At("HEAD"))
    private void dashboard$saveImageViews(CallbackInfo ci) {
        HudLayout.save();
    }

    //#if <=1.21.1
    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void dashboard$imageClick(double mouseX, double mouseY, int button,
            CallbackInfoReturnable<Boolean> cir) {
        if ((ChatClickControls.isOverValue(mouseX, mouseY) || ChatImageControls.isOverPicture(mouseX, mouseY))
                && (commandSuggestions.mouseClicked(mouseX, mouseY, button)
                        || ChatClickControls.click(mouseX, mouseY, button)
                        || ChatImageControls.click(mouseX, mouseY, button))) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void dashboard$imageOutline(GuiGraphics graphics, int mouseX, int mouseY, float partialTick,
            CallbackInfo ci) {
        ChatImageControls.draw(new Draw(graphics), mouseX, mouseY);
        ChatClickControls.draw(new Draw(graphics), mouseX, mouseY);
    }
    //#else
    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void dashboard$imageClick(MouseButtonEvent event, boolean doubleClick,
            CallbackInfoReturnable<Boolean> cir) {
        if ((ChatClickControls.isOverValue(event.x(), event.y())
                || ChatImageControls.isOverPicture(event.x(), event.y()))
                && (commandSuggestions.mouseClicked(event)
                        || ChatClickControls.click(event.x(), event.y(), event.button())
                        || ChatImageControls.click(event.x(), event.y(), event.button()))) {
            cir.setReturnValue(true);
        }
    }
    //#endif
    //#if 26.1.2 26.2 26.3

    /** Before the in-bed screen draws, so its buttons stay on top. It draws as a chat screen. */
    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void dashboard$sheep(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick,
            CallbackInfo ci) {
        if ((Object) this instanceof InBedChatScreen) {
            CountingSheep.draw(new Draw(graphics), graphics.guiWidth(), graphics.guiHeight());
        }
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void dashboard$imageOutline(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick,
            CallbackInfo ci) {
        ChatImageControls.draw(new Draw(graphics), mouseX, mouseY);
        ChatClickControls.draw(new Draw(graphics), mouseX, mouseY);
    }
    //#elif >=26.4

    /** Before the in-bed screen draws, so its buttons stay on top. It draws as a chat screen. */
    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void dashboard$sheep(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        if ((Object) this instanceof InBedChatScreen) {
            CountingSheep.draw(new Draw(graphics), graphics.guiWidth(), graphics.guiHeight());
        }
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void dashboard$imageOutline(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        ChatImageControls.draw(new Draw(graphics), graphics.mouseX(), graphics.mouseY());
        ChatClickControls.draw(new Draw(graphics), graphics.mouseX(), graphics.mouseY());
    }
    //#endif
    //#if 1.20.1

    @Inject(method = "mouseScrolled", at = @At("HEAD"), cancellable = true)
    private void dashboard$imageScroll(double mouseX, double mouseY, double amount,
            CallbackInfoReturnable<Boolean> cir) {
        if (ChatImageControls.isOverPicture(mouseX, mouseY)
                && (commandSuggestions.mouseScrolled(Math.max(-1, Math.min(amount, 1)))
                        || ChatImageControls.scroll(mouseX, mouseY, amount))) {
            cir.setReturnValue(true);
        }
    }
    //#else

    @Inject(method = "mouseScrolled", at = @At("HEAD"), cancellable = true)
    private void dashboard$imageScroll(double mouseX, double mouseY, double scrollX, double scrollY,
            CallbackInfoReturnable<Boolean> cir) {
        double amount = scrollY != 0 ? scrollY : scrollX;
        if (ChatImageControls.isOverPicture(mouseX, mouseY)
                && (commandSuggestions.mouseScrolled(Math.max(-1, Math.min(amount, 1)))
                        || ChatImageControls.scroll(mouseX, mouseY, amount))) {
            cir.setReturnValue(true);
        }
    }
    //#endif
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
