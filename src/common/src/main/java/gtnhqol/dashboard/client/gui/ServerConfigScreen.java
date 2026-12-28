package gtnhqol.dashboard.client.gui;

import gtnhqol.dashboard.client.Compat;
import gtnhqol.dashboard.server.ServerConfig;
import java.util.function.BooleanSupplier;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
//#if 1.20.1
import net.minecraft.client.gui.GuiGraphics;
//#endif

/** The settings read by the server, which is your own world's in singleplayer. */
final class ServerConfigScreen extends Screen {

    private static final String PREFIX = "dashboard.config.server.";
    private static final int ROW_HEIGHT = 24;
    private static final int BUTTON_WIDTH = 200;

    private final Screen parent;

    ServerConfigScreen(Screen parent) {
        super(Component.translatable("dashboard.config.server"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int titleWidth = font.width(title);
        addRenderableWidget(new StringWidget((width - titleWidth) / 2, 15, titleWidth, 9, title, font));
        ServerConfig config = ServerConfig.get();
        int y = height / 6;
        addToggle(y, "server_tags", () -> config.serverTags, () -> config.serverTags = !config.serverTags);
        y += ROW_HEIGHT;
        addToggle(y, "debug_tags", () -> config.debugTags, () -> config.debugTags = !config.debugTags);
        y += ROW_HEIGHT;
        addToggle(y, "debug_tags_ops_only", () -> config.debugTagsOpsOnly,
                () -> config.debugTagsOpsOnly = !config.debugTagsOpsOnly);
        y += ROW_HEIGHT;
        addToggle(y, "share_seed", () -> config.shareSeed, () -> config.shareSeed = !config.shareSeed);
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> onClose())
                .bounds(width / 2 - 100, height - 27, 200, 20)
                .build());
    }

    private void addToggle(int y, String name, BooleanSupplier value, Runnable flip) {
        Component label = Component.translatable(PREFIX + name);
        addRenderableWidget(Button.builder(CommonComponents.optionStatus(label, value.getAsBoolean()), button -> {
            flip.run();
            ServerConfig.save();
            button.setMessage(CommonComponents.optionStatus(label, value.getAsBoolean()));
        }).bounds(width / 2 - BUTTON_WIDTH / 2, y, BUTTON_WIDTH, 20)
                .tooltip(Tooltip.create(Component.translatable(PREFIX + name + ".tooltip")))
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
