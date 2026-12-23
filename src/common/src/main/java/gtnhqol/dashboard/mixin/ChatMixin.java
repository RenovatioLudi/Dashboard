package gtnhqol.dashboard.mixin;

import gtnhqol.dashboard.client.Draw;
import gtnhqol.dashboard.client.Hud;
import net.minecraft.client.gui.components.ChatComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//#if <=1.21.1
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
//#else
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
//#endif

@Mixin(ChatComponent.class)
public abstract class ChatMixin {

    //#if 1.20.1
    @Inject(method = "render", at = @At("HEAD"))
    private void dashboard$move(GuiGraphics graphics, int ticks, int mouseX, int mouseY, CallbackInfo ci) {
        Hud.move(new Draw(graphics), "chat");
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void dashboard$moveBack(GuiGraphics graphics, int ticks, int mouseX, int mouseY, CallbackInfo ci) {
        Hud.end(new Draw(graphics), "chat");
    }
    //#elif 1.21.1
    @Inject(method = "render", at = @At("HEAD"))
    private void dashboard$move(GuiGraphics graphics, int ticks, int mouseX, int mouseY, boolean focused,
            CallbackInfo ci) {
        Hud.move(new Draw(graphics), "chat");
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void dashboard$moveBack(GuiGraphics graphics, int ticks, int mouseX, int mouseY, boolean focused,
            CallbackInfo ci) {
        Hud.end(new Draw(graphics), "chat");
    }
    //#elif <=26.3
    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;III"
            + "Lnet/minecraft/client/gui/components/ChatComponent$DisplayMode;Z)V", at = @At("HEAD"))
    private void dashboard$move(GuiGraphicsExtractor graphics, Font font, int ticks, int mouseX, int mouseY,
            ChatComponent.DisplayMode displayMode, boolean changeCursor, CallbackInfo ci) {
        Hud.move(new Draw(graphics), "chat");
    }

    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;III"
            + "Lnet/minecraft/client/gui/components/ChatComponent$DisplayMode;Z)V", at = @At("RETURN"))
    private void dashboard$moveBack(GuiGraphicsExtractor graphics, Font font, int ticks, int mouseX, int mouseY,
            ChatComponent.DisplayMode displayMode, boolean changeCursor, CallbackInfo ci) {
        Hud.end(new Draw(graphics), "chat");
    }
    //#else
    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;I"
            + "Lnet/minecraft/client/gui/components/ChatComponent$DisplayMode;Z)V", at = @At("HEAD"))
    private void dashboard$move(GuiGraphicsExtractor graphics, Font font, int ticks,
            ChatComponent.DisplayMode displayMode, boolean changeCursor, CallbackInfo ci) {
        Hud.move(new Draw(graphics), "chat");
    }

    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;I"
            + "Lnet/minecraft/client/gui/components/ChatComponent$DisplayMode;Z)V", at = @At("RETURN"))
    private void dashboard$moveBack(GuiGraphicsExtractor graphics, Font font, int ticks,
            ChatComponent.DisplayMode displayMode, boolean changeCursor, CallbackInfo ci) {
        Hud.end(new Draw(graphics), "chat");
    }
    //#endif

    // Clicks and hover text are worked out from where the chat was, so the mouse is moved back there
    //#if <=1.21.1
    @ModifyVariable(method = "screenToChatX", at = @At("HEAD"), argsOnly = true)
    private double dashboard$mouseX(double x) {
        return Hud.chatX(x);
    }

    @ModifyVariable(method = "screenToChatY", at = @At("HEAD"), argsOnly = true)
    private double dashboard$mouseY(double y) {
        return Hud.chatY(y);
    }
    //#endif
}
