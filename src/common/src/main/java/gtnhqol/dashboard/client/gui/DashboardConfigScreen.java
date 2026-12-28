package gtnhqol.dashboard.client.gui;

import gtnhqol.dashboard.client.Compat;
import gtnhqol.dashboard.client.PickupFeed;
import gtnhqol.dashboard.hud.DashboardConfig;
import gtnhqol.dashboard.hud.HudLayout;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
//#if 1.20.1
import net.minecraft.client.gui.GuiGraphics;
//#endif

/**
 * What the mod list's config button opens (NeoForge, Forge, and Mod Menu on Fabric): the editor, and the settings of
 * the 1.7.10 mod's screen that this port has so far.
 */
public final class DashboardConfigScreen extends Screen {

    private static final String EDITOR_PREFIX = "dashboard.config.editor.";
    private static final String OTHER_PREFIX = "dashboard.config.other.";
    private static final String LAYOUT_KEY = "dashboard.config.other.active_layout";
    private static final int ROW_HEIGHT = 24;
    private static final int HALF_WIDTH = 150;
    private static final int FULL_WIDTH = HALF_WIDTH * 2 + 10;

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
                .bounds(width / 2 - 100, height / 6, 200, 20)
                .tooltip(Tooltip.create(Component.translatable("dashboard.config.open_editor.tooltip")))
                .build();
        // Only in a world, since the editor shows the HUD
        open.active = Minecraft.getInstance().level != null;
        addRenderableWidget(open);

        DashboardConfig config = DashboardConfig.get();
        int left = width / 2 - FULL_WIDTH / 2;
        int right = width / 2 + 5;
        int y = height / 6 + ROW_HEIGHT + 4;
        addToggle(left, y, HALF_WIDTH, "show_grid", () -> config.showGrid, () -> config.showGrid = !config.showGrid);
        addToggle(right, y, HALF_WIDTH, "show_preview", () -> config.showPreview,
                () -> config.showPreview = !config.showPreview);
        y += ROW_HEIGHT;
        addToggle(left, y, HALF_WIDTH, "show_labels", () -> config.showLabels,
                () -> config.showLabels = !config.showLabels);
        addToggle(right, y, HALF_WIDTH, "show_positions", () -> config.showPositions,
                () -> config.showPositions = !config.showPositions);
        y += ROW_HEIGHT;
        addToggle(left, y, HALF_WIDTH, "avoid_overlap", () -> config.avoidOverlap,
                () -> config.avoidOverlap = !config.avoidOverlap);
        addRenderableWidget(Button.builder(layoutLabel(), button -> {
            HudLayout.switchToNextLayout();
            button.setMessage(layoutLabel());
        }).bounds(right, y, HALF_WIDTH, 20).tooltip(tooltip(LAYOUT_KEY)).build());
        y += ROW_HEIGHT;
        addToggle(left, y, FULL_WIDTH, "avoid_overlap_auto", () -> config.avoidOverlapAuto,
                () -> config.avoidOverlapAuto = !config.avoidOverlapAuto);

        y += ROW_HEIGHT;
        String images = OTHER_PREFIX + "show_images";
        addRenderableWidget(Button.builder(toggleLabel(images, config.showImages), button -> {
            config.showImages = !config.showImages;
            DashboardConfig.save();
            button.setMessage(toggleLabel(images, config.showImages));
        }).bounds(left, y, HALF_WIDTH, 20).tooltip(tooltip(images)).build());
        addSlider(right, y, "pickup_feed_seconds", 1, PickupFeed.MAX_SECONDS, () -> config.pickupFeedSeconds,
                value -> config.pickupFeedSeconds = value);
        y += ROW_HEIGHT;
        addSlider(left, y, "pickup_feed_slide_out", 0, PickupFeed.MAX_SLIDE_OUT_MILLIS,
                () -> config.pickupFeedSlideOutMillis, value -> config.pickupFeedSlideOutMillis = value);
        addRenderableWidget(Button
                .builder(Component.translatable("dashboard.config.server"),
                        button -> Compat.setScreen(new ServerConfigScreen(this)))
                .bounds(right, y, HALF_WIDTH, 20)
                .tooltip(tooltip("dashboard.config.server"))
                .build());

        addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> onClose())
                .bounds(width / 2 - 100, height - 27, 200, 20)
                .build());
    }
    /** A whole number setting, saved when the screen closes. */
    private void addSlider(int x, int y, String name, int min, int max, IntSupplier get, IntConsumer set) {
        String key = OTHER_PREFIX + name;
        AbstractSliderButton slider = new AbstractSliderButton(x, y, HALF_WIDTH, 20, Component.empty(),
                Math.max(0, Math.min(1, (get.getAsInt() - min) / (double) (max - min)))) {
            {
                updateMessage();
            }

            @Override
            protected void updateMessage() {
                setMessage(CommonComponents.optionNameValue(Component.translatable(key),
                        Component.literal(String.valueOf(get.getAsInt()))));
            }

            @Override
            protected void applyValue() {
                set.accept(min + (int) Math.round(value * (max - min)));
            }
        };
        slider.setTooltip(tooltip(key));
        addRenderableWidget(slider);
    }

    @Override
    public void removed() {
        DashboardConfig.save();
    }

    private void addToggle(int x, int y, int buttonWidth, String name, BooleanSupplier value, Runnable flip) {
        String key = EDITOR_PREFIX + name;
        addRenderableWidget(Button.builder(toggleLabel(key, value.getAsBoolean()), button -> {
            flip.run();
            DashboardConfig.save();
            button.setMessage(toggleLabel(key, value.getAsBoolean()));
        }).bounds(x, y, buttonWidth, 20).tooltip(tooltip(key)).build());
    }

    private static Component toggleLabel(String key, boolean on) {
        return CommonComponents.optionStatus(Component.translatable(key), on);
    }

    private static Component layoutLabel() {
        return CommonComponents.optionNameValue(Component.translatable(LAYOUT_KEY),
                Component.literal(String.valueOf(HudLayout.getActiveLayout())));
    }

    private static Tooltip tooltip(String key) {
        return Tooltip.create(Component.translatable(key + ".tooltip"));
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
