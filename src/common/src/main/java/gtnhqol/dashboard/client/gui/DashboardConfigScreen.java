package gtnhqol.dashboard.client.gui;

import gtnhqol.dashboard.client.Compat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
//#if 1.20.1
import net.minecraft.client.gui.GuiGraphics;
//#endif

/** What the mod list's config button opens (NeoForge, Forge, and Mod Menu on Fabric). */
public final class DashboardConfigScreen extends Screen {

    private final Screen parent;

    public DashboardConfigScreen(Screen parent) {
        super(Component.translatable("dashboard.config.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int titleWidth = font.width(title);
        addRenderableWidget(new StringWidget((width - titleWidth) / 2, 15, titleWidth, 9, title, font));
        Button open = Button.builder(Component.translatable("dashboard.config.open_editor"),
                button -> Compat.setScreen(new GuiHudEditor()))
                .bounds(width / 2 - 100, height / 6 + 24, 200, 20)
                .tooltip(Tooltip.create(Component.translatable("dashboard.config.open_editor.tooltip")))
                .build();
        // Only in a world, since the editor shows the HUD
        open.active = Minecraft.getInstance().level != null;
        addRenderableWidget(open);
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> onClose())
                .bounds(width / 2 - 100, height - 27, 200, 20)
                .build());
    }
    //#if 1.20.1

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
    }
    //#endif

    @Override
    public void onClose() {
        Compat.setScreen(parent);
    }
}
