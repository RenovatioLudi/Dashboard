package gtnhqol.dashboard.mixin;

import gtnhqol.dashboard.client.sheep.CountingSheep;
import net.minecraft.client.gui.screens.InBedChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//#if <=1.21.1
import gtnhqol.dashboard.client.Draw;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
//#endif

/** Counting Sheep on the screen you see in bed (newer versions draw it from ChatScreenMixin). */
@Mixin(InBedChatScreen.class)
public abstract class InBedChatScreenMixin extends Screen {

    private InBedChatScreenMixin(Component title) {
        super(title);
    }

    /** Also runs when the window is resized. */
    @Inject(method = "init", at = @At("TAIL"))
    private void dashboard$sheepButton(CallbackInfo ci) {
        CountingSheep.onBedScreen(this, this::addRenderableWidget);
    }
    //#if <=1.21.1

    @Inject(method = "render", at = @At("HEAD"))
    private void dashboard$sheep(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        CountingSheep.draw(new Draw(graphics), width, height);
        Minecraft mc = Minecraft.getInstance();
        if (!mc.getChatStatus().isChatAllowed(mc.isLocalServer())) {
            CountingSheep.drawButtonAlone(graphics, mouseX, mouseY, partialTick);
        }
    }
    //#endif
}
