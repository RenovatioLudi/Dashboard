package gtnhqol.dashboard.mixin;

import gtnhqol.dashboard.client.Compat;
import gtnhqol.dashboard.client.gui.GuiHudEditor;
import gtnhqol.dashboard.hud.DashboardConfig;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The button at the bottom of the Esc menu that opens the HUD editor. */
@Mixin(PauseScreen.class)
public abstract class PauseScreenMixin extends Screen {

    /** Off for the bare pause of F3+Esc. */
    @Shadow
    @Final
    private boolean showPauseMenu;

    private PauseScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void dashboard$editorButton(CallbackInfo ci) {
        if (showPauseMenu && DashboardConfig.get().escMenuButton) {
            addRenderableWidget(Button.builder(Component.translatable("dashboard.config.open_editor"),
                    button -> Compat.setScreen(new GuiHudEditor()))
                    .bounds(width / 2 - 49, height - 24, 98, 20)
                    .build());
        }
    }
}
