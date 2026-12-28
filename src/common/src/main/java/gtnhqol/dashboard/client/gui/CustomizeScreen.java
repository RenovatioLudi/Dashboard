package gtnhqol.dashboard.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import gtnhqol.dashboard.client.Colors;
import gtnhqol.dashboard.client.Compat;
import gtnhqol.dashboard.client.Crosshairs;
import gtnhqol.dashboard.client.Draw;
import gtnhqol.dashboard.client.GuiHelpers;
import gtnhqol.dashboard.client.HiddenHeldItems;
import gtnhqol.dashboard.client.HotbarNumbers;
import gtnhqol.dashboard.client.Icons;
import gtnhqol.dashboard.hud.DashboardConfig;
import gtnhqol.dashboard.hud.HudBounds;
import gtnhqol.dashboard.hud.HudLayout;
import gtnhqol.dashboard.hud.ScreenOverlays;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The Customize screen: one scrolling list with a section per HUD feature, so every setting is in one place. */
public final class CustomizeScreen extends DashboardScreen {

    static final int LINE_HEIGHT = 26;
    private static final int BUTTON_HEIGHT = GuiHelpers.BUTTON_HEIGHT;
    private static final int THEME_BUTTON_WIDTH = 120;
    private static final int ICON_BUTTON_WIDTH = 20;
    private static final int SECTION_BUTTON_WIDTH = 80;
    private static final int BOTTOM_BUTTON_WIDTH = 100;
    private static final int COLUMN_GAP = 6;
    private static final int TITLE_Y = 8;
    private static final int LIST_TOP = 20;
    static final int HEADER_OVERHANG = 6;
    private static final int LIST_BOTTOM_MARGIN = 30;
    private static final int SCREEN_MARGIN = 10;
    private static final int COLUMN_WIDTH = 150;
    private static final int STATUS_COLUMN_GAP = 4;
    private static final int SWATCH_SIZE = 20;
    private static final int SCROLL_STEP = LINE_HEIGHT / 2;
    private static final int SCROLLBAR_X = 6;
    private static final int DIRT_TINT = 0xFF404040;
    /** Light, dark, sky, grass and sand, to show how the crosshair inverts what is behind it. */
    private static final int[] CROSSHAIR_BACKGROUNDS = { 0xFFC6C6C6, 0xFF2B2B2B, 0xFF7BA4FF, 0xFF5D8C3A,
            0xFFDBD3A0 };

    private static final int MAX_SLIDER_WIDTH = 200;
    private static final int SLIDER_COLUMN_GAP = 8;
    private static final int PREVIEW_GAP = 4;
    /** Vanilla's sleep fade at its darkest. */
    private static final int SLEEP_FADE_COLOR = 220 << 24 | 0x101020;
    private static final int WATER_REPEATS = 4;
    private static final int FIRE_FRAMES = 32;

    private static final int GAP = 4;
    private static final int ADD_WIDTH = 40;
    private static final int HELD_WIDTH = 20;
    private static final int REMOVE_WIDTH = 20;
    private static final int MAX_INPUT_WIDTH = 220;
    private static final int MAX_ID_LENGTH = 128;
    private static final int HINT_PADDING = 4;
    private static final String ENTRY_SEPARATOR = "  ";

    /** A button or slider in the list, placed by its line as it scrolls. */
    static final class Control {

        net.minecraft.client.gui.components.AbstractWidget widget;
        private int x;
        private Runnable press;
        Supplier<List<String>> tooltip;
        private int icon = -1;
        /** Greyed out but still clickable, like the preview buttons while off. */
        private boolean clickableWhenGrey;
    }

    class Line {

        final String name;
        final Control[] controls;

        Line(String name, Control... controls) {
            this.name = name;
            this.controls = controls;
        }

        void draw(Draw draw, int y, int mouseX, int mouseY) {
            if (name != null) {
                draw.textShadow(name, nameRight() - Draw.font().width(name), textY(y), Colors.TEXT);
            }
            for (Control control : controls) {
                place(control, y);
                renderControl(draw, control, mouseX, mouseY);
            }
        }

        void click(int y, int mouseX, int mouseY) {
            for (Control control : controls) {
                place(control, y);
                if (press(control, mouseX, mouseY)) {
                    return;
                }
            }
        }
    }

    /** The first line of a section: its title, centered on a gray band. Clicking the band folds the section. */
    private final class HeaderLine extends Line {

        private final String key;

        HeaderLine(String key) {
            super(null);
            this.key = key;
        }

        @Override
        void draw(Draw draw, int y, int mouseX, int mouseY) {
            int left = contentLeft() - HEADER_OVERHANG;
            boolean open = openSections.contains(key);
            boolean hovered = isOverBand(y, mouseX, mouseY);
            int tint = hovered ? Colors.BUTTON_TEXT_HOVERED : Colors.BUTTON_TEXT;
            draw.fill(left, y, left + contentWidth + HEADER_OVERHANG * 2, y + BUTTON_HEIGHT + 2,
                    Colors.SECTION_HEADER);
            Icons.drawSmall(draw, open ? Icons.SMALL_SECTION_OPEN : Icons.SMALL_SECTION_FOLDED,
                    left + HEADER_OVERHANG, y + 1 + (BUTTON_HEIGHT - Icons.SMALL_SIZE) / 2, tint);
            String title = Compat.translate(key);
            draw.textShadow(title, width / 2 - Draw.font().width(title) / 2, textY(y + 1), tint);
            if (hovered) {
                rowTooltip = lines(open ? "dashboard.customize.section.fold" : "dashboard.customize.section.unfold");
            }
        }

        @Override
        void click(int y, int mouseX, int mouseY) {
            if (isOverBand(y, mouseX, mouseY)) {
                if (!openSections.remove(key)) {
                    openSections.add(key);
                }
                Compat.playClick();
                rebuild();
            }
        }

        private boolean isOverBand(int y, int mouseX, int mouseY) {
            int left = contentLeft() - HEADER_OVERHANG;
            return mouseX >= left && mouseX < left + contentWidth + HEADER_OVERHANG * 2 && mouseY >= y
                    && mouseY < y + BUTTON_HEIGHT + 2;
        }
    }

    /** A centered title inside a section. */
    private final class TextLine extends Line {

        private final String text;

        TextLine(String text) {
            super(null);
            this.text = text;
        }

        @Override
        void draw(Draw draw, int y, int mouseX, int mouseY) {
            draw.centered(text, width / 2, textY(y), Colors.TEXT);
        }
    }

    private final Screen parent;
    private final Set<String> openSections = new HashSet<>();
    /** The bars whose settings are open. */
    private final Set<Integer> openBars = new HashSet<>();
    private final List<Line> listLines = new ArrayList<>();
    private final Scrollbar scrollbar = new Scrollbar();
    private boolean rebuildNeeded;
    private List<String> rowTooltip;
    private int contentWidth;
    private int crosshairLeft;
    private Control done;
    private ValueSlider dragged;
    /** The slider whose overlay is previewed, or null. */
    private String previewed;
    private EditBox input;
    private String typedItem = "";
    private boolean inputDrawn;
    private boolean scrollbarDragged;
    private boolean listDragged;
    private int dragY;

    public CustomizeScreen(Screen parent) {
        this.parent = parent;
    }

    @Override
    protected void init() {
        previewed = null;
        build();
    }

    private DashboardConfig config() {
        return DashboardConfig.get();
    }

    private void build() {
        // Kept while the section is folded
        if (input != null) {
            typedItem = input.getValue();
        }
        boolean inputFocused = input != null && input.isFocused();
        listLines.clear();
        dragged = null;
        input = null;
        // The bars are the widest section, and every section is as wide as they are
        BarsSection bars = new BarsSection(this, openBars);
        contentWidth = bars.measure(width - SCREEN_MARGIN * 2);

        if (header("dashboard.customize.section.bars")) {
            bars.addLines(listLines);
        }
        if (header("dashboard.customize.crosshair")) {
            addCrosshair();
        }
        if (header("dashboard.customize.hotbar")) {
            addHotbar();
        }
        if (header("dashboard.customize.status_effects")) {
            new StatusEffectsSection(this).addLines(listLines);
        }
        if (header("dashboard.customize.screen_overlays")) {
            addScreenOverlays();
        }
        if (header("dashboard.customize.rendering")) {
            addRendering(typedItem, inputFocused);
        }
        if (header("dashboard.customize.scoreboard")) {
            addScoreboard();
        }
        if (header("dashboard.customize.armor")) {
            new ArmorSection(this).addLines(listLines);
        }
        if (header("dashboard.customize.placement")) {
            addPlacement();
        }

        String text = Compat.translate("dashboard.editor.button.done");
        int doneWidth = Math.max(BOTTOM_BUTTON_WIDTH, Draw.font().width(text) + 12);
        done = button(width / 2 - doneWidth / 2, doneWidth, text, this::onClose);
    }

    /** Makes the lines again before the next frame. */
    void rebuild() {
        previewed = null;
        rebuildNeeded = true;
    }

    /** A section's title, with a gap below while open. False while folded, so its lines are left out. */
    private boolean header(String key) {
        listLines.add(new HeaderLine(key));
        boolean open = openSections.contains(key);
        if (open) {
            listLines.add(new Line(null));
        }
        return open;
    }

    /** A section's last buttons centered, usually its Reset, with a gap below. */
    void addSectionEnd(Control... buttons) {
        listLines.add(centeredLine(buttons));
        listLines.add(new Line(null));
    }

    /** Centers a single control in the screen. */
    void center(Control control) {
        control.x = width / 2 - control.widget.getWidth() / 2;
    }

    private Line centeredLine(Control... buttons) {
        int rowWidth = -COLUMN_GAP;
        for (Control control : buttons) {
            rowWidth += control.widget.getWidth() + COLUMN_GAP;
        }
        int x = width / 2 - rowWidth / 2;
        for (Control control : buttons) {
            control.x = x;
            x += control.widget.getWidth() + COLUMN_GAP;
        }
        return new Line(null, buttons);
    }

    int screenWidth() {
        return width;
    }

    int contentLeft() {
        return (width - contentWidth) / 2;
    }

    private int nameRight() {
        return width / 2 - COLUMN_GAP;
    }

    static int textY(int lineY) {
        return lineY + (BUTTON_HEIGHT - Draw.font().lineHeight) / 2 + 1;
    }

    /** A centered title inside a section. */
    Line title(String text) {
        return new TextLine(text);
    }

    // Controls

    static Control button(int x, int buttonWidth, String label, Runnable press) {
        Control control = new Control();
        control.x = x;
        control.widget = Button.builder(Component.literal(fit(label, buttonWidth)), pressed -> { })
                .bounds(x, 0, buttonWidth, BUTTON_HEIGHT).build();
        control.press = press;
        return control;
    }

    static Control iconButton(int x, int buttonWidth, int icon, Runnable press) {
        Control control = button(x, buttonWidth, "", press);
        control.icon = icon;
        return control;
    }

    private static void setLabel(Control control, String label) {
        control.widget.setMessage(Component.literal(fit(label, control.widget.getWidth())));
    }

    /** A label too long for its button is cut with "...". */
    private static String fit(String label, int buttonWidth) {
        return fitToWidth(label, buttonWidth - 12);
    }

    static String fitToWidth(String text, int maxWidth) {
        if (Draw.font().width(text) <= maxWidth) {
            return text;
        }
        return Draw.font().plainSubstrByWidth(text, maxWidth - Draw.font().width("...")) + "...";
    }

    Control resetButton(Runnable reset) {
        return button(0, SECTION_BUTTON_WIDTH, Compat.translate("dashboard.customize.reset"), () -> {
            reset.run();
            changed();
        });
    }

    /** Saves and makes the rows again, so every label and greyed button follows. */
    void changed() {
        DashboardConfig.save();
        rebuildNeeded = true;
    }

    private void place(Control control, int y) {
        control.widget.setX(control.x);
        control.widget.setY(y);
    }

    private void renderControl(Draw draw, Control control, int mouseX, int mouseY) {
        renderWidget(draw, control.widget, mouseX, mouseY, 0);
        if (control.icon >= 0) {
            int color = !control.widget.active ? Colors.TEXT_STATE
                    : isOver(control, mouseX, mouseY) ? Colors.BUTTON_TEXT_HOVERED : Colors.BUTTON_TEXT;
            Icons.drawCentered(draw, control.icon, control.widget.getX() + control.widget.getWidth() / 2,
                    control.widget.getY() + BUTTON_HEIGHT / 2, color);
        }
        if (control.tooltip != null && isOver(control, mouseX, mouseY)) {
            List<String> tooltip = control.tooltip.get();
            if (tooltip != null) {
                rowTooltip = new ArrayList<>(tooltip);
            }
        }
    }

    private static boolean isOver(Control control, int mouseX, int mouseY) {
        return new HudBounds(control.widget.getX(), control.widget.getY(), control.widget.getWidth(), BUTTON_HEIGHT)
                .contains(mouseX, mouseY);
    }

    private boolean press(Control control, int mouseX, int mouseY) {
        if (!isOver(control, mouseX, mouseY) || !control.widget.active && !control.clickableWhenGrey) {
            return false;
        }
        if (control.widget instanceof ValueSlider slider) {
            dragged = slider;
            slider.drag(mouseX);
        } else {
            Compat.playClick();
            control.press.run();
        }
        return true;
    }

    static List<String> lines(String... keys) {
        List<String> lines = new ArrayList<>();
        for (String key : keys) {
            lines.add(Compat.translate(key));
        }
        return lines;
    }

    static String onOff(boolean on) {
        return Compat.translate(on ? "dashboard.customize.number.on" : "dashboard.customize.number.off");
    }

    /** Forward, or back with Shift. */
    int clickStep() {
        return shift() ? -1 : 1;
    }

    static int wrap(int value, int count) {
        return Math.floorMod(value, count);
    }

    static String named(String key, String value) {
        return Compat.translate(key) + ": " + value;
    }

    // Crosshair

    private void addCrosshair() {
        String nameKey = "dashboard.customize.crosshair_style";
        int nameWidth = Draw.font().width(Compat.translate(nameKey));
        int rowWidth = nameWidth + COLUMN_GAP + THEME_BUTTON_WIDTH + COLUMN_GAP + ICON_BUTTON_WIDTH + COLUMN_GAP
                + CROSSHAIR_BACKGROUNDS.length * SWATCH_SIZE;
        crosshairLeft = width / 2 - rowWidth / 2;
        int style = Crosshairs.getStyle();
        int size = Crosshairs.getSize();
        Control styleButton = button(crosshairLeft + nameWidth + COLUMN_GAP, THEME_BUTTON_WIDTH,
                style == Crosshairs.VANILLA ? Compat.translate("dashboard.theme.vanilla")
                        : style + " / " + Crosshairs.getStyleCount(),
                () -> {
                    // Ctrl goes back to vanilla
                    config().crosshairStyle = control() ? Crosshairs.VANILLA
                            : wrap(Crosshairs.getStyle() + clickStep(), Crosshairs.getStyleCount() + 1);
                    changed();
                });
        Control sizeButton = button(styleButton.x + THEME_BUTTON_WIDTH + COLUMN_GAP, ICON_BUTTON_WIDTH, "x" + size,
                () -> {
                    config().crosshairSize = control() ? 1
                            : wrap(Crosshairs.getSize() - 1 + clickStep(), Crosshairs.MAX_SIZE) + 1;
                    changed();
                });
        // Its few letters fit the small button, which the margin the other labels get would cut to "..."
        sizeButton.widget.setMessage(Component.literal("x" + size));
        sizeButton.tooltip = () -> lines("dashboard.customize.crosshair_size");
        listLines.add(new Line(null, styleButton, sizeButton) {
            @Override
            void draw(Draw draw, int y, int mouseX, int mouseY) {
                draw.textShadow(Compat.translate(nameKey), crosshairLeft, textY(y), Colors.TEXT);
                super.draw(draw, y, mouseX, mouseY);
                // A few backgrounds, to show the inverting. Always at x1, since x5 would not fit the row.
                int x = sizeButton.x + ICON_BUTTON_WIDTH + COLUMN_GAP;
                for (int background : CROSSHAIR_BACKGROUNDS) {
                    draw.fill(x, y, x + SWATCH_SIZE, y + SWATCH_SIZE, background);
                    Crosshairs.draw(draw, Crosshairs.getStyle(), 1, x + SWATCH_SIZE / 2, y + SWATCH_SIZE / 2);
                    x += SWATCH_SIZE;
                }
            }
        });
        Control reset = resetButton(() -> {
            config().crosshairStyle = Crosshairs.VANILLA;
            config().crosshairSize = 1;
        });
        reset.widget.active = config().crosshairStyle != Crosshairs.VANILLA || config().crosshairSize != 1;
        addSectionEnd(reset);
    }

    // Hotbar

    int columnWidth() {
        return Math.min(COLUMN_WIDTH, (contentWidth - STATUS_COLUMN_GAP) / 2);
    }

    int leftColumn() {
        return width / 2 - columnWidth() - STATUS_COLUMN_GAP / 2;
    }

    int rightColumn() {
        return width / 2 + STATUS_COLUMN_GAP / 2;
    }

    /** A hotbar number setting: greyed while the numbers are off, except the switch itself. */
    private Control hotbarButton(int x, String name, Supplier<String> value, Runnable press) {
        Control control = button(x, columnWidth(), named("dashboard.hotbar." + name, value.get()), () -> {
            press.run();
            changed();
        });
        control.widget.active = config().hotbarNumbers || name.equals("numbers");
        return control;
    }

    private void addHotbar() {
        DashboardConfig config = config();
        // Shift goes back, Ctrl goes to the default
        listLines.add(new Line(null,
                hotbarButton(leftColumn(), "numbers", () -> onOff(config.hotbarNumbers),
                        () -> config.hotbarNumbers = !control() && !config.hotbarNumbers),
                hotbarButton(rightColumn(), "text",
                        () -> Compat.translate(config.hotbarNumberBoundKey ? "dashboard.hotbar.text.bound_key"
                                : "dashboard.hotbar.text.numbers"),
                        () -> config.hotbarNumberBoundKey = control() || !config.hotbarNumberBoundKey)));
        listLines.add(new Line(null,
                hotbarButton(leftColumn(), "position",
                        () -> Compat.translate("dashboard.hotbar.position." + HotbarNumbers.getPosition()),
                        () -> config.hotbarNumberPosition = control() ? 0
                                : wrap(HotbarNumbers.getPosition() + clickStep(), HotbarNumbers.POSITION_COUNT)),
                hotbarButton(rightColumn(), "size", () -> HotbarNumbers.getSize() + "%",
                        () -> config.hotbarNumberSize = control() ? HotbarNumbers.DEFAULT_SIZE : nextSize())));
        listLines.add(new Line(null,
                hotbarButton(leftColumn(), "color",
                        () -> HotbarNumbers.colorCode(HotbarNumbers.getColor())
                                + Compat.translate("dashboard.hotbar.color." + HotbarNumbers.getColor()),
                        () -> config.hotbarNumberColor = control() ? HotbarNumbers.DEFAULT_COLOR
                                : wrap(HotbarNumbers.getColor() + clickStep(), HotbarNumbers.COLOR_COUNT)),
                hotbarButton(rightColumn(), "layer",
                        () -> Compat.translate(config.hotbarNumberUnderItems ? "dashboard.hotbar.layer.under_items"
                                : "dashboard.hotbar.layer.over_items"),
                        () -> config.hotbarNumberUnderItems = !control() && !config.hotbarNumberUnderItems)));
        listLines.add(new Line(null) {
            @Override
            void draw(Draw draw, int y, int mouseX, int mouseY) {
                drawHotbarPreview(draw, width / 2 - 91, y);
            }
        });
        Control reset = resetButton(() -> {
            config.hotbarNumbers = false;
            config.hotbarNumberBoundKey = true;
            config.hotbarNumberUnderItems = false;
            config.hotbarNumberPosition = 0;
            config.hotbarNumberSize = HotbarNumbers.DEFAULT_SIZE;
            config.hotbarNumberColor = HotbarNumbers.DEFAULT_COLOR;
        });
        reset.widget.active = config.hotbarNumbers || !config.hotbarNumberBoundKey || config.hotbarNumberUnderItems
                || config.hotbarNumberPosition != 0 || config.hotbarNumberSize != HotbarNumbers.DEFAULT_SIZE
                || config.hotbarNumberColor != HotbarNumbers.DEFAULT_COLOR;
        addSectionEnd(reset);
    }

    /** In steps of 25 between the smallest and largest size, wrapping around. Back with Shift. */
    private int nextSize() {
        int step = 25;
        int sizes = (HotbarNumbers.MAX_SIZE - HotbarNumbers.MIN_SIZE) / step + 1;
        int index = (HotbarNumbers.getSize() - HotbarNumbers.MIN_SIZE) / step;
        return HotbarNumbers.MIN_SIZE + wrap(index + clickStep(), sizes) * step;
    }

    /** The keys are drawn by the same code as in game, so the preview always matches. */
    private void drawHotbarPreview(Draw draw, int x, int y) {
        draw.hotbar(x, y);
        draw.hotbarSelection(x, y);
        HudBounds bounds = new HudBounds(x, y, 182, 22);
        boolean under = config().hotbarNumberUnderItems;
        if (under) {
            HotbarNumbers.draw(draw, bounds);
        }
        ItemStack[] items = { new ItemStack(Items.DIAMOND_SWORD), new ItemStack(Items.IRON_PICKAXE),
                new ItemStack(Items.BREAD, 16), new ItemStack(Items.TORCH, 64),
                new ItemStack(Items.COBBLESTONE, 32) };
        for (int slot = 0; slot < items.length; slot++) {
            draw.item(items[slot], x + 3 + slot * 20, y + 3);
        }
        if (!under) {
            draw.startLayer();
            HotbarNumbers.draw(draw, bounds);
            draw.endLayer();
        }
    }

    // Screen overlays

    /** A slider of whole numbers, saved when the screen closes. */
    private final class ValueSlider extends AbstractSliderButton {

        private final int min;
        private final int max;
        private final IntSupplier get;
        private final IntConsumer set;
        private final Supplier<String> label;

        ValueSlider(int x, int sliderWidth, int min, int max, IntSupplier get, IntConsumer set,
                Supplier<String> label) {
            super(x, 0, sliderWidth, BUTTON_HEIGHT, Component.empty(),
                    Math.max(0, Math.min(1, (get.getAsInt() - min) / (double) (max - min))));
            this.min = min;
            this.max = max;
            this.get = get;
            this.set = set;
            this.label = label;
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.literal(fit(label.get(), getWidth())));
        }

        @Override
        protected void applyValue() {
            set.accept(min + (int) Math.round(value * (max - min)));
        }

        /** The handle is 8 wide, its middle follows the mouse. */
        void drag(int mouseX) {
            double fraction = Math.max(0, Math.min(1, (mouseX - (getX() + 4)) / (double) (getWidth() - 8)));
            // Onto a whole step, where the handle then sits
            value = Math.round(fraction * (max - min)) / (double) (max - min);
            applyValue();
            updateMessage();
        }

        int current() {
            return get.getAsInt();
        }
    }

    Control slider(int x, int sliderWidth, int min, int max, IntSupplier get, IntConsumer set,
            Supplier<String> label) {
        Control control = new Control();
        control.x = x;
        control.widget = new ValueSlider(x, sliderWidth, min, max, get, set, label);
        return control;
    }

    private Control percentSlider(int x, int sliderWidth, String name, IntSupplier get, IntConsumer set) {
        return slider(x, sliderWidth, 0, ScreenOverlays.MAX_PERCENT, get, set,
                () -> named("dashboard.screen_overlays." + name, get.getAsInt() + "%"));
    }

    private void addScreenOverlays() {
        DashboardConfig config = config();
        int sliderWidth = Math.min(MAX_SLIDER_WIDTH,
                (contentWidth - PREVIEW_GAP - ICON_BUTTON_WIDTH - SLIDER_COLUMN_GAP) / 2);
        int overlaysWidth = sliderWidth + PREVIEW_GAP + ICON_BUTTON_WIDTH;
        int overlaysX = width / 2 - (overlaysWidth + SLIDER_COLUMN_GAP + sliderWidth) / 2;
        int cameraX = overlaysX + overlaysWidth + SLIDER_COLUMN_GAP;
        listLines.add(new Line(null) {
            @Override
            void draw(Draw draw, int y, int mouseX, int mouseY) {
                draw.centered(Compat.translate("dashboard.screen_overlays.overlays"),
                        overlaysX + overlaysWidth / 2, textY(y), Colors.TEXT);
                draw.centered(Compat.translate("dashboard.screen_overlays.camera"), cameraX + sliderWidth / 2,
                        textY(y), Colors.TEXT);
            }
        });
        Control night = button(cameraX, sliderWidth,
                named("dashboard.screen_overlays.night_vision_flicker", onOff(config.nightVisionFlicker)), () -> {
                    config.nightVisionFlicker = !config.nightVisionFlicker;
                    changed();
                });
        Control[] camera = {
                percentSlider(cameraX, sliderWidth, "hurt_shake_strength", () -> config.hurtShakeStrength,
                        value -> config.hurtShakeStrength = value),
                percentSlider(cameraX, sliderWidth, "nausea_strength", () -> config.nauseaStrength,
                        value -> config.nauseaStrength = value),
                night };
        Control[] overlays = {
                percentSlider(overlaysX, sliderWidth, "pumpkin_opacity", () -> config.pumpkinOpacity,
                        value -> config.pumpkinOpacity = value),
                percentSlider(overlaysX, sliderWidth, "portal_opacity", () -> config.portalOpacity,
                        value -> config.portalOpacity = value),
                percentSlider(overlaysX, sliderWidth, "fire_opacity", () -> config.fireOpacity,
                        value -> config.fireOpacity = value),
                percentSlider(overlaysX, sliderWidth, "fire_height", () -> config.fireHeight,
                        value -> config.fireHeight = value),
                percentSlider(overlaysX, sliderWidth, "water_opacity", () -> config.waterOpacity,
                        value -> config.waterOpacity = value),
                percentSlider(overlaysX, sliderWidth, "vignette_strength", () -> config.vignetteStrength,
                        value -> config.vignetteStrength = value),
                percentSlider(overlaysX, sliderWidth, "sleep_fade_strength", () -> config.sleepFadeStrength,
                        value -> config.sleepFadeStrength = value) };
        String[] names = { "pumpkin_opacity", "portal_opacity", "fire_opacity", "fire_height", "water_opacity",
                "vignette_strength", "sleep_fade_strength" };
        for (int row = 0; row < overlays.length; row++) {
            String name = names[row];
            Control preview = iconButton(overlaysX + sliderWidth + PREVIEW_GAP, ICON_BUTTON_WIDTH, Icons.PREVIEW,
                    () -> {
                        previewed = name.equals(previewed) ? null : name;
                        rebuildNeeded = true;
                    });
            preview.widget.active = name.equals(previewed);
            preview.clickableWhenGrey = true;
            preview.tooltip = () -> lines("dashboard.screen_overlays.preview");
            listLines.add(row < camera.length ? new Line(null, overlays[row], preview, camera[row])
                    : new Line(null, overlays[row], preview));
        }
        Control reset = resetButton(() -> {
            config.pumpkinOpacity = ScreenOverlays.MAX_PERCENT;
            config.portalOpacity = ScreenOverlays.MAX_PERCENT;
            config.fireOpacity = ScreenOverlays.MAX_PERCENT;
            config.fireHeight = ScreenOverlays.MAX_PERCENT;
            config.waterOpacity = ScreenOverlays.MAX_PERCENT;
            config.vignetteStrength = ScreenOverlays.MAX_PERCENT;
            config.sleepFadeStrength = ScreenOverlays.MAX_PERCENT;
            config.hurtShakeStrength = ScreenOverlays.MAX_PERCENT;
            config.nauseaStrength = ScreenOverlays.MAX_PERCENT;
            config.nightVisionFlicker = true;
        });
        BooleanSupplier isDefault = () -> {
            int full = ScreenOverlays.MAX_PERCENT;
            return config.pumpkinOpacity == full && config.portalOpacity == full && config.fireOpacity == full
                    && config.fireHeight == full && config.waterOpacity == full && config.vignetteStrength == full
                    && config.sleepFadeStrength == full && config.hurtShakeStrength == full
                    && config.nauseaStrength == full && config.nightVisionFlicker;
        };
        // Checked as it draws, since dragging a slider changes it
        listLines.add(new Line(null, reset) {
            @Override
            void draw(Draw draw, int y, int mouseX, int mouseY) {
                reset.widget.active = !isDefault.getAsBoolean();
                super.draw(draw, y, mouseX, mouseY);
            }
        });
        reset.x = width / 2 - SECTION_BUTTON_WIDTH / 2;
        reset.widget.active = !isDefault.getAsBoolean();
        listLines.add(new Line(null));
    }

    /** Over the world instead of the dark background, so the slider's effect looks like in game. */
    private void drawOverlayPreview(Draw draw) {
        DashboardConfig config = config();
        switch (previewed) {
            case "pumpkin_opacity" -> draw.stretched(Draw.id("minecraft", "textures/misc/pumpkinblur.png"), 0, 0,
                    width, height, 0, 1, white(ScreenOverlays.fraction(config.pumpkinOpacity)));
            case "portal_opacity" -> draw.stretched(Draw.id("minecraft", "textures/block/nether_portal.png"), 0, 0,
                    width, height, Compat.animationFrame(32), 32,
                    white(ScreenOverlays.fraction(config.portalOpacity)));
            case "fire_opacity", "fire_height" -> {
                // A flat copy of the two flames vanilla draws in front of the camera
                int size = height * 10 / 7;
                int y = height / 2 - size / 5 + Math.round(ScreenOverlays.fireDrop() * size);
                int offset = size * 24 / 100;
                int tint = white(0.9f * ScreenOverlays.fraction(config.fireOpacity));
                int frame = Compat.animationFrame(FIRE_FRAMES);
                var flame = Draw.id("minecraft", "textures/block/fire_1.png");
                draw.stretched(flame, width / 2 - offset - size / 2, y, size, size, frame, FIRE_FRAMES, tint);
                draw.stretched(flame, width / 2 + offset - size / 2, y, size, size, frame, FIRE_FRAMES, tint);
            }
            case "water_opacity" -> {
                int tint = white(0.1f * ScreenOverlays.fraction(config.waterOpacity));
                var water = Draw.id("minecraft", "textures/misc/underwater.png");
                for (int column = 0; column < WATER_REPEATS; column++) {
                    for (int row = 0; row < WATER_REPEATS; row++) {
                        int x = width * column / WATER_REPEATS;
                        int y = height * row / WATER_REPEATS;
                        draw.stretched(water, x, y, width * (column + 1) / WATER_REPEATS - x,
                                height * (row + 1) / WATER_REPEATS - y, 0, 1, tint);
                    }
                }
            }
            case "vignette_strength" -> draw.vignette(width, height,
                    ScreenOverlays.fraction(config.vignetteStrength));
            default -> draw.fill(0, 0, width, height, ScreenOverlays.scaleAlpha(SLEEP_FADE_COLOR,
                    ScreenOverlays.fraction(config.sleepFadeStrength)));
        }
    }

    private static int white(float opacity) {
        return ScreenOverlays.scaleAlpha(0xFFFFFFFF, opacity);
    }

    // Rendering: the hidden held items

    private void addRendering(String text, boolean focused) {
        int buttonsWidth = GAP + HELD_WIDTH + GAP + ADD_WIDTH;
        int inputWidth = Math.min(MAX_INPUT_WIDTH, contentWidth - buttonsWidth);
        int inputX = width / 2 - (inputWidth + buttonsWidth) / 2;
        int heldX = inputX + inputWidth + GAP;
        int buttonX = heldX + HELD_WIDTH + GAP;
        int entryWidth = buttonX - GAP - inputX;

        input = new EditBox(Draw.font(), inputX, 0, inputWidth, BUTTON_HEIGHT, Component.empty());
        input.setMaxLength(MAX_ID_LENGTH);
        input.setValue(text);
        input.setFocused(focused);
        updateInputColor();

        Control held = iconButton(heldX, HELD_WIDTH, Icons.HELD, () -> {
            ItemStack stack = heldItem();
            if (!stack.isEmpty()) {
                input.setValue(HiddenHeldItems.toEntry(stack));
                input.setFocused(true);
                updateInputColor();
            }
        });
        held.widget.active = !heldItem().isEmpty();
        held.tooltip = () -> lines("dashboard.rendering.held.tooltip");
        Control add = button(buttonX, ADD_WIDTH, Compat.translate("dashboard.rendering.add"), this::addEntry);

        listLines.add(new TextLine(Compat.translate("dashboard.rendering.hidden_held_items")));
        String hint = Draw.font().plainSubstrByWidth(Compat.translate("dashboard.rendering.hint"),
                inputWidth - HINT_PADDING * 2);
        listLines.add(new Line(null, held, add) {
            @Override
            void draw(Draw draw, int y, int mouseX, int mouseY) {
                input.setY(y);
                renderWidget(draw, input, mouseX, mouseY, 0);
                if (input.getValue().isEmpty() && !input.isFocused()) {
                    draw.text(hint, inputX + HINT_PADDING, textY(y), 0x707070, false);
                }
                inputDrawn = true;
                super.draw(draw, y, mouseX, mouseY);
            }
        });

        String[] entries = config().hiddenHeldItems;
        for (int i = 0; i < entries.length; i++) {
            listLines.add(entryLine(i, inputX, buttonX, entryWidth));
        }
        Control reset = resetButton(() -> {
            // Like 1.7.10, where a change to this list ends the overlay preview
            previewed = null;
            config().hiddenHeldItems = new String[0];
        });
        reset.widget.active = entries.length > 0;
        addSectionEnd(reset);
    }

    /** The id above the item name, both inside the remove button's height. */
    private Line entryLine(int index, int x, int buttonX, int entryWidth) {
        String entry = config().hiddenHeldItems[index];
        Item item = HiddenHeldItems.parse(entry);
        String name = item != null ? new ItemStack(item).getHoverName().getString()
                : Compat.translate("dashboard.rendering.unknown");
        String shownId = fitToWidth(entry, entryWidth);
        String shownName = fitToWidth(name, entryWidth);
        Control remove = iconButton(buttonX, REMOVE_WIDTH, Icons.REMOVE, () -> {
            List<String> entries = new ArrayList<>(List.of(config().hiddenHeldItems));
            entries.remove(index);
            // A new array, so HiddenHeldItems sees the change
            config().hiddenHeldItems = entries.toArray(new String[0]);
            previewed = null;
            changed();
        });
        remove.tooltip = () -> lines("dashboard.rendering.remove");
        return new Line(null, remove) {
            @Override
            void draw(Draw draw, int y, int mouseX, int mouseY) {
                draw.textShadow(shownId, x, y + 1, item != null ? 0xE0E0E0 : 0xFF5555);
                draw.textShadow(shownName, x, y + 1 + Draw.font().lineHeight + 1,
                        item != null ? Colors.TEXT_STATE : 0xFF5555);
                boolean cut = !shownId.equals(entry) || !shownName.equals(name);
                if (cut && new HudBounds(x, y, entryWidth, BUTTON_HEIGHT).contains(mouseX, mouseY)) {
                    rowTooltip = new ArrayList<>(List.of(entry + ENTRY_SEPARATOR + name));
                }
                super.draw(draw, y, mouseX, mouseY);
            }
        };
    }

    private static ItemStack heldItem() {
        var player = Minecraft.getInstance().player;
        return player != null ? player.getMainHandItem() : ItemStack.EMPTY;
    }

    /** Unknown ids are added too, shown in red, in case the mod is only missing for now. */
    private void addEntry() {
        String text = input.getValue().trim();
        if (text.isEmpty()) {
            return;
        }
        List<String> entries = new ArrayList<>(List.of(config().hiddenHeldItems));
        if (!entries.contains(text)) {
            entries.add(text);
            config().hiddenHeldItems = entries.toArray(new String[0]);
            previewed = null;
            changed();
        }
        input.setValue("");
        updateInputColor();
    }

    /** Red while the typed id matches no item. */
    private void updateInputColor() {
        String text = input.getValue().trim();
        boolean unknown = !text.isEmpty() && HiddenHeldItems.parse(text) == null;
        input.setTextColor(unknown ? 0xFFFF5555 : 0xFFE0E0E0);
    }

    // Scoreboard

    private void addScoreboard() {
        boolean shown = config().scoreboardNumbers;
        Control numbers = button(width / 2 - columnWidth() / 2, columnWidth(), named("dashboard.scoreboard.numbers",
                Compat.translate(shown ? "dashboard.customize.shown" : "dashboard.customize.hidden")), () -> {
                    config().scoreboardNumbers = !config().scoreboardNumbers;
                    changed();
                });
        numbers.tooltip = () -> {
            List<String> tooltip = lines("dashboard.scoreboard.numbers.title");
            for (String line : Compat.translate("dashboard.scoreboard.numbers.tooltip").split("\n")) {
                tooltip.add("§7" + line);
            }
            return tooltip;
        };
        listLines.add(new Line(null, numbers));
        Control reset = resetButton(() -> config().scoreboardNumbers = true);
        reset.widget.active = !shown;
        addSectionEnd(reset);
    }

    // Placement

    private void addPlacement() {
        DashboardConfig config = config();
        int buttonWidth = columnWidth();
        Control avoid = button(0, buttonWidth,
                named("dashboard.customize.avoid_overlap", onOff(config.avoidOverlap)), () -> {
                    config.avoidOverlap = !config.avoidOverlap;
                    changed();
                });
        avoid.tooltip = () -> lines("dashboard.customize.avoid_overlap.on", "dashboard.customize.avoid_overlap.off");
        // Only does something while Avoid Overlap is on
        Control auto = button(0, buttonWidth,
                named("dashboard.customize.avoid_overlap_auto", onOff(config.avoidOverlapAuto)), () -> {
                    config.avoidOverlapAuto = !config.avoidOverlapAuto;
                    changed();
                });
        auto.tooltip = () -> lines("dashboard.customize.avoid_overlap_auto.on",
                "dashboard.customize.avoid_overlap_auto.off");
        auto.widget.active = config.avoidOverlap;
        addSectionEnd(avoid, auto);
    }

    // The screen

    private int listBottom() {
        return height - LIST_BOTTOM_MARGIN;
    }

    /** The room for lines, which start 4 pixels down. */
    private int listView() {
        return listBottom() - LIST_TOP - 4;
    }

    /** Centered while everything fits, like the old list. */
    private int firstLineY() {
        return LIST_TOP + 4 + Math.max(0, listView() - listLines.size() * LINE_HEIGHT) / 2 - scrollbar.getFirst();
    }

    private boolean isOverList(int mouseY) {
        return mouseY >= LIST_TOP && mouseY < listBottom();
    }

    @Override
    protected void draw(Draw draw, int mouseX, int mouseY, float partialTick) {
        if (rebuildNeeded) {
            rebuildNeeded = false;
            build();
        }
        drag(mouseX, mouseY);
        rowTooltip = null;
        inputDrawn = false;
        if (previewed != null) {
            drawOverlayPreview(draw);
        } else {
            draw.fillGradient(0, 0, width, height, 0xC0101010, 0xD0101010);
        }

        int bottom = listBottom();
        scrollbar.place(width - SCROLLBAR_X, LIST_TOP, bottom - LIST_TOP, listLines.size() * LINE_HEIGHT,
                listView());
        boolean over = isOverList(mouseY);
        // Out of reach while off the list, so nothing lights up under the strips
        int listMouseY = over ? mouseY : -1000;
        draw.clip(0, LIST_TOP, width, bottom - LIST_TOP);
        int y = firstLineY();
        for (Line line : listLines) {
            if (y + LINE_HEIGHT > LIST_TOP && y < bottom) {
                line.draw(draw, y, mouseX, listMouseY);
            }
            y += LINE_HEIGHT;
        }
        draw.endClip();
        scrollbar.draw(draw, mouseX, mouseY);

        // Left out while previewing, so the whole overlay shows
        if (previewed == null) {
            drawDirt(draw, 0, LIST_TOP);
            drawDirt(draw, bottom, height);
        }
        draw.centered(Compat.translate("dashboard.customize.title"), width / 2, TITLE_Y, Colors.TEXT);
        place(done, bottom + (LIST_BOTTOM_MARGIN - BUTTON_HEIGHT) / 2);
        renderControl(draw, done, mouseX, mouseY);

        if (rowTooltip != null) {
            GuiHelpers.wrapTooltip(rowTooltip, mouseX, width);
            draw.tooltip(rowTooltip, mouseX, mouseY);
        }
    }

    /** The options screen dirt, darkened, above and below the list. */
    private void drawDirt(Draw draw, int top, int bottom) {
        var dirt = Draw.id("minecraft", "textures/block/dirt.png");
        draw.clip(0, top, width, bottom - top);
        draw.push();
        draw.scale(2);
        for (int y = top / 32; y * 32 < bottom; y++) {
            for (int x = 0; x * 32 < width; x++) {
                draw.texture(dirt, x * 16, y * 16, 0, 0, 16, 16, 16, 16, DIRT_TINT);
            }
        }
        draw.pop();
        draw.endClip();
    }

    /** A held slider, scrollbar or list follows the mouse until the button is let go. */
    private void drag(int mouseX, int mouseY) {
        boolean down = isMouseDown(InputConstants.MOUSE_BUTTON_LEFT);
        if (!down) {
            dragged = null;
            listDragged = false;
            scrollbarDragged = false;
        }
        if (dragged != null) {
            dragged.drag(mouseX);
        }
        scrollbar.updateDrag(mouseY, down && scrollbarDragged);
        if (listDragged) {
            scrollbar.scroll(dragY - mouseY);
            dragY = mouseY;
        }
    }

    @Override
    protected void click(int mouseX, int mouseY, int button) {
        if (!isLeft(button)) {
            return;
        }
        if (input != null) {
            if (inputDrawn && isOverList(mouseY)) {
                clickWidget(input);
            } else {
                input.setFocused(false);
            }
        }
        if (press(done, mouseX, mouseY)) {
            return;
        }
        if (!isOverList(mouseY)) {
            return;
        }
        if (scrollbar.isNeeded() && mouseX >= width - SCROLLBAR_X) {
            scrollbar.grab(mouseX, mouseY);
            scrollbarDragged = true;
            return;
        }
        int y = firstLineY();
        for (Line line : listLines) {
            if (mouseY >= y && mouseY < y + LINE_HEIGHT) {
                line.click(y, mouseX, mouseY);
            }
            y += LINE_HEIGHT;
        }
        // Like the old list, holding it anywhere else drags it
        if (dragged == null && !rebuildNeeded) {
            listDragged = true;
            dragY = mouseY;
        }
    }

    @Override
    protected void release(int button) {
        if (isLeft(button)) {
            dragged = null;
            listDragged = false;
            scrollbarDragged = false;
            scrollbar.release();
        }
    }

    @Override
    protected void wheel(int mouseX, int mouseY, int direction) {
        scrollbar.scroll(-direction * SCROLL_STEP);
    }

    @Override
    protected boolean key() {
        if (input != null && input.isFocused() && keyCode() != InputConstants.KEY_ESCAPE) {
            if (keyCode() == InputConstants.KEY_RETURN || keyCode() == InputConstants.KEY_NUMPADENTER) {
                addEntry();
            } else {
                keyWidget(input);
                updateInputColor();
            }
            return true;
        }
        return false;
    }

    @Override
    protected void typed() {
        if (input != null && input.isFocused()) {
            typeWidget(input);
            updateInputColor();
        }
    }

    @Override
    public void onClose() {
        Compat.setScreen(parent);
    }

    @Override
    public void removed() {
        super.removed();
        HudLayout.save();
        // Sliders save once here rather than on every step
        DashboardConfig.save();
    }
}
