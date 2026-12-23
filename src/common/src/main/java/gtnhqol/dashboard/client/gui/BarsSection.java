package gtnhqol.dashboard.client.gui;

import gtnhqol.dashboard.client.BarNumbers;
import gtnhqol.dashboard.client.BarSamples;
import gtnhqol.dashboard.client.BarThemes;
import gtnhqol.dashboard.client.Colors;
import gtnhqol.dashboard.client.Compat;
import gtnhqol.dashboard.client.Draw;
import gtnhqol.dashboard.client.GuiHelpers;
import gtnhqol.dashboard.client.Icons;
import gtnhqol.dashboard.client.ThemedBars;
import gtnhqol.dashboard.hud.BarSlot;
import gtnhqol.dashboard.hud.HudElement;
import gtnhqol.dashboard.hud.HudLayout;
import gtnhqol.dashboard.hud.HudRegistry;
import gtnhqol.dashboard.hud.NumberStyle;
import gtnhqol.dashboard.hud.NumberText;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/**
 * The status bar section of the Customize screen: a line per bar with its theme, a preview and, once opened, its
 * fill direction, decorations and numbers. "All Bars" changes every bar at once.
 */
final class BarsSection {

    private static final int ALL_BARS = -1;
    private static final int THEME_BUTTON_WIDTH = 120;
    private static final int ICON_BUTTON_WIDTH = 20;
    private static final int SETTING_BUTTON_WIDTH = 52;
    private static final int SECTION_BUTTON_WIDTH = 80;
    private static final int GAP = 6;

    /** Kept while the game runs, like the original's. */
    private static boolean showStates;

    /** The settings below an open bar. Number settings name the saturation number as such. */
    private enum Setting {

        FILL_DIRECTION("dashboard.customize.fill_direction", null),
        DECORATIONS("dashboard.customize.decorations", null),
        NUMBER("dashboard.customize.number", "dashboard.customize.saturation"),
        NUMBER_STYLE("dashboard.customize.number_style", "dashboard.customize.saturation_style"),
        DECIMALS("dashboard.customize.number_decimals", "dashboard.customize.saturation_decimals");

        private final String key;
        private final String saturationKey;

        Setting(String key, String saturationKey) {
            this.key = key;
            this.saturationKey = saturationKey;
        }

        private String nameKey(boolean saturation) {
            return saturation && saturationKey != null ? saturationKey : key;
        }

        private String description() {
            return Compat.translate(key + ".description");
        }
    }

    private final CustomizeScreen screen;
    private final Set<Integer> open;
    private final List<HudElement> bars = new ArrayList<>();
    private final List<BarSlot> slots = new ArrayList<>();
    private final List<List<HudElement>> barNumbers = new ArrayList<>();
    private final List<HudElement> numbers = new ArrayList<>();
    private int nameWidth;
    private int numberSampleWidth;
    private int previewWidth;
    private int descriptionWidth;
    private int contentWidth;
    private boolean previewBeside;

    BarsSection(CustomizeScreen screen, Set<Integer> open) {
        this.screen = screen;
        this.open = open;
        for (Map.Entry<String, BarSlot> entry : ThemedBars.slots().entrySet()) {
            bars.add(HudRegistry.getElement("minecraft:" + entry.getKey()));
            slots.add(entry.getValue());
            List<HudElement> own = new ArrayList<>();
            HudElement number = BarNumbers.getNumber(entry.getKey());
            if (number != null) {
                own.add(number);
            }
            if (entry.getValue() == BarSlot.FOOD) {
                own.add(BarNumbers.getSaturationNumber());
            }
            barNumbers.add(own);
            numbers.addAll(own);
        }
    }

    /**
     * Measured over every bar, setting and state, so the columns line up. Returns how wide the whole list is, which
     * every section uses.
     */
    int measure(int maxWidth) {
        nameWidth = width(allBarsName());
        numberSampleWidth = BarThemes.PADDING + width("000 / 000");
        previewWidth = 0;
        for (int i = 0; i < bars.size(); i++) {
            nameWidth = Math.max(nameWidth, width(barName(i)));
            previewWidth = Math.max(previewWidth, slots.get(i).width + numberSampleWidth * barNumbers.get(i).size());
            for (BarSlot state : slots.get(i).getStates()) {
                nameWidth = Math.max(nameWidth, width(stateName(state)));
            }
        }
        descriptionWidth = 0;
        for (Setting setting : Setting.values()) {
            nameWidth = Math.max(nameWidth, width(Compat.translate(setting.nameKey(false))));
            nameWidth = Math.max(nameWidth, width(Compat.translate(setting.nameKey(true))));
            descriptionWidth = Math.max(descriptionWidth, width(setting.description()));
        }
        int besideWidth = besidePreviewX() + previewWidth + BarThemes.PADDING;
        int settingWidth = descriptionX() + descriptionWidth;
        int belowWidth = buttonX() + BarThemes.PADDING + previewWidth + BarThemes.PADDING;
        previewBeside = besideWidth <= maxWidth;
        contentWidth = Math.min(maxWidth, Math.max(previewBeside ? besideWidth : belowWidth, settingWidth));
        return contentWidth;
    }

    void addLines(List<CustomizeScreen.Line> lines) {
        addBar(lines, ALL_BARS);
        lines.add(screen.new Line(null));
        for (int i = 0; i < bars.size(); i++) {
            addBar(lines, i);
            if (showStates) {
                for (BarSlot state : slots.get(i).getStates()) {
                    lines.add(stateLine(i, state));
                }
            }
        }
        String label = Compat.translate(showStates ? "dashboard.customize.hide_states"
                : "dashboard.customize.show_states");
        screen.addSectionEnd(CustomizeScreen.button(0, SECTION_BUTTON_WIDTH, label, () -> {
            showStates = !showStates;
            screen.rebuild();
        }));
    }

    // Columns, from the left edge of the list

    private int buttonX() {
        return nameWidth + GAP;
    }

    private int moreSettingsX() {
        return buttonX() + THEME_BUTTON_WIDTH + GAP;
    }

    private int resetX() {
        return moreSettingsX() + ICON_BUTTON_WIDTH + GAP;
    }

    private int besidePreviewX() {
        return resetX() + ICON_BUTTON_WIDTH + GAP + BarThemes.PADDING;
    }

    private int previewX() {
        return previewBeside ? besidePreviewX() : buttonX() + BarThemes.PADDING;
    }

    private int descriptionX() {
        return buttonX() + SETTING_BUTTON_WIDTH + GAP;
    }

    private static int width(String text) {
        return Draw.font().width(text);
    }

    // Lines

    /** The bar's line, its preview below it on narrow screens, then its settings while open. */
    private void addBar(List<CustomizeScreen.Line> lines, int index) {
        lines.add(barLine(index));
        if (!previewBeside && index != ALL_BARS) {
            lines.add(screen.new Line(null) {
                @Override
                void draw(Draw draw, int y, int mouseX, int mouseY) {
                    drawPreview(draw, index, slots.get(index), true, y);
                }
            });
        }
        if (!open.contains(index)) {
            return;
        }
        lines.add(settingLine(index, Setting.FILL_DIRECTION, null));
        lines.add(settingLine(index, Setting.DECORATIONS, null));
        // Under All Bars one line stands for every number
        for (HudElement number : index == ALL_BARS ? Arrays.asList((HudElement) null) : barNumbers.get(index)) {
            lines.add(settingLine(index, Setting.NUMBER, number));
            lines.add(settingLine(index, Setting.NUMBER_STYLE, number));
            lines.add(settingLine(index, Setting.DECIMALS, number));
        }
    }

    private CustomizeScreen.Line barLine(int index) {
        List<HudElement> targets = targets(index);
        String label = themesMatch(targets) ? themeName(HudLayout.getTheme(targets.get(0)))
                : Compat.translate("dashboard.customize.mixed");
        int left = screen.contentLeft();
        CustomizeScreen.Control theme = CustomizeScreen.button(left + buttonX(), THEME_BUTTON_WIDTH, label, () -> {
            stepThemes(targets);
            apply();
        });
        theme.tooltip = () -> theme.widget.getMessage().getString().equals(label) ? null : List.of(label);
        CustomizeScreen.Control more = CustomizeScreen.iconButton(left + moreSettingsX(), ICON_BUTTON_WIDTH,
                Icons.MORE_SETTINGS, () -> {
                    if (!open.remove(index)) {
                        open.add(index);
                    }
                    screen.rebuild();
                });
        more.tooltip = () -> {
            String title = Compat.translate("dashboard.customize.more_settings");
            return index == ALL_BARS ? new ArrayList<>(List.of(title))
                    : new ArrayList<>(List.of(title,
                            "§7" + Compat.translate("dashboard.customize.more_settings.hint")));
        };
        CustomizeScreen.Control reset = CustomizeScreen.iconButton(left + resetX(), ICON_BUTTON_WIDTH, Icons.RESET,
                () -> {
                    reset(index);
                    apply();
                });
        reset.widget.active = isChanged(index);
        reset.tooltip = () -> CustomizeScreen.lines("dashboard.customize.reset_bar");
        return screen.new Line(null, theme, more, reset) {
            @Override
            void draw(Draw draw, int y, int mouseX, int mouseY) {
                drawName(draw, barName(index), y, Colors.TEXT);
                super.draw(draw, y, mouseX, mouseY);
                if (previewBeside && index != ALL_BARS) {
                    drawPreview(draw, index, slots.get(index), true, y);
                }
            }
        };
    }

    /** One of a bar's states, like poisoned, shown as a preview only. */
    private CustomizeScreen.Line stateLine(int index, BarSlot state) {
        return screen.new Line(null) {
            @Override
            void draw(Draw draw, int y, int mouseX, int mouseY) {
                drawName(draw, stateName(state), y, Colors.TEXT_STATE);
                drawPreview(draw, index, state, false, y);
            }
        };
    }

    /** One setting of an open bar, or of every bar under All Bars: its name, its button, then what it does. */
    private CustomizeScreen.Line settingLine(int index, Setting setting, HudElement number) {
        List<HudElement> targets = targets(index);
        List<HudElement> targetNumbers = number != null ? List.of(number) : numbers;
        boolean themed = count(targets, bar -> HudLayout.getTheme(bar) != null) > 0;
        int x = screen.contentLeft() + buttonX();
        CustomizeScreen.Control control;
        if (setting == Setting.FILL_DIRECTION) {
            boolean fromRight = index == ALL_BARS ? count(targets, HudLayout::isFlipped) == targets.size()
                    : BarThemes.fillsFromRight(targets.get(0), slots.get(index));
            control = CustomizeScreen.iconButton(x, ICON_BUTTON_WIDTH,
                    fromRight ? Icons.ARROW_LEFT : Icons.ARROW_RIGHT, () -> {
                        boolean flip = !screen.control()
                                && count(targets, HudLayout::isFlipped) < targets.size();
                        targets.forEach(bar -> HudLayout.setFlipped(bar, flip));
                        apply();
                    });
            control.widget.active = themed;
        } else {
            String value = value(setting, targets, targetNumbers);
            control = CustomizeScreen.button(x, SETTING_BUTTON_WIDTH,
                    value != null ? value : Compat.translate("dashboard.customize.mixed"), () -> {
                        press(setting, targets, targetNumbers);
                        apply();
                    });
            control.widget.active = setting == Setting.DECORATIONS ? themed
                    : setting == Setting.NUMBER || count(targetNumbers, HudLayout::isNumberOn) > 0;
        }
        boolean saturation = number != null && number == BarNumbers.getSaturationNumber();
        String nameKey = setting.nameKey(saturation);
        control.tooltip = () -> tooltip(setting, index, targets, targetNumbers, nameKey);
        return screen.new Line(null, control) {
            @Override
            void draw(Draw draw, int y, int mouseX, int mouseY) {
                // A whole line high, so the settings of a bar share one background
                int left = screen.contentLeft() - CustomizeScreen.HEADER_OVERHANG;
                int top = y - (CustomizeScreen.LINE_HEIGHT - GuiHelpers.BUTTON_HEIGHT) / 2;
                draw.fill(left, top, left + contentWidth + CustomizeScreen.HEADER_OVERHANG * 2,
                        top + CustomizeScreen.LINE_HEIGHT, Colors.BAR_SETTINGS);
                drawName(draw, Compat.translate(nameKey), y, Colors.TEXT_STATE);
                super.draw(draw, y, mouseX, mouseY);
                // Only under All Bars
                if (index == ALL_BARS) {
                    int textX = screen.contentLeft() + descriptionX();
                    draw.textShadow(CustomizeScreen.fitToWidth(setting.description(),
                            screen.contentLeft() + contentWidth - textX), textX, CustomizeScreen.textY(y),
                            Colors.TEXT_STATE);
                }
            }
        };
    }

    private void drawName(Draw draw, String name, int lineY, int color) {
        draw.textShadow(name, screen.contentLeft() + nameWidth - width(name), CustomizeScreen.textY(lineY), color);
    }

    /** The bar or one of its states, then the bar's number samples after it. */
    private void drawPreview(Draw draw, int index, BarSlot slot, boolean withNumbers, int lineY) {
        int x = screen.contentLeft() + previewX();
        int y = lineY + (GuiHelpers.BUTTON_HEIGHT - slot.height) / 2;
        BarSamples.draw(draw, bars.get(index), slots.get(index), slot, x, y);
        if (slot == BarSlot.EXPERIENCE) {
            BarSamples.drawLevel(draw, x, y);
        }
        if (!withNumbers) {
            return;
        }
        int numberX = x + slot.width + BarThemes.PADDING;
        for (HudElement number : barNumbers.get(index)) {
            if (HudLayout.isNumberOn(number)) {
                draw.textShadow(BarNumbers.getSampleText(number), numberX, CustomizeScreen.textY(lineY), Colors.TEXT);
            }
            numberX += numberSampleWidth;
        }
    }

    // Names

    private static String allBarsName() {
        return Compat.translate("dashboard.customize.all_bars");
    }

    private String barName(int index) {
        return index == ALL_BARS ? allBarsName() : bars.get(index).getDisplayName();
    }

    private static String stateName(BarSlot state) {
        return Compat.translate("dashboard.customize.state." + state.name().toLowerCase(Locale.ROOT));
    }

    private static String themeName(String theme) {
        return theme == null ? Compat.translate("dashboard.theme.vanilla") : BarThemes.getDisplayName(theme);
    }

    // Settings

    private List<HudElement> targets(int index) {
        return index == ALL_BARS ? bars : List.of(bars.get(index));
    }

    /** All bars' numbers, or one bar's. */
    private List<HudElement> numbersOf(int index) {
        return index == ALL_BARS ? numbers : barNumbers.get(index);
    }

    private void apply() {
        HudLayout.markChanged();
        screen.rebuild();
    }

    /** Theme, fill direction, decorations and its numbers back to how they start. */
    private void reset(int index) {
        for (HudElement bar : targets(index)) {
            HudLayout.setTheme(bar, null);
            HudLayout.setFlipped(bar, false);
            HudLayout.setDecorationHidden(bar, false);
        }
        for (HudElement number : numbersOf(index)) {
            HudLayout.setNumberOn(number, false);
            HudLayout.setNumberStyle(number, NumberStyle.SLASH);
            HudLayout.setNumberDecimals(number, null);
        }
    }

    private boolean isChanged(int index) {
        for (HudElement bar : targets(index)) {
            if (HudLayout.getTheme(bar) != null || HudLayout.isFlipped(bar) || HudLayout.isDecorationHidden(bar)) {
                return true;
            }
        }
        for (HudElement number : numbersOf(index)) {
            if (HudLayout.isNumberOn(number) || HudLayout.getNumberStyle(number) != NumberStyle.SLASH
                    || HudLayout.getNumberDecimals(number) != null) {
                return true;
            }
        }
        return false;
    }

    private static int count(List<HudElement> elements, Predicate<HudElement> check) {
        return (int) elements.stream().filter(check).count();
    }

    private static boolean themesMatch(List<HudElement> bars) {
        String first = HudLayout.getTheme(bars.get(0));
        return bars.stream().allMatch(bar -> java.util.Objects.equals(first, HudLayout.getTheme(bar)));
    }

    /** Vanilla, then each theme in order, either way. Ctrl goes back to vanilla. Mixed bars start over. */
    private void stepThemes(List<HudElement> bars) {
        String theme = null;
        if (!screen.control()) {
            String current = themesMatch(bars) ? HudLayout.getTheme(bars.get(0)) : null;
            List<String> themes = BarThemes.getThemes();
            int index = Math.floorMod(themes.indexOf(current) + 1 + screen.clickStep(), themes.size() + 1);
            theme = index == 0 ? null : themes.get(index - 1);
        }
        for (HudElement bar : bars) {
            HudLayout.setTheme(bar, theme);
        }
    }

    /** On or Off on the button, Shown or Hidden in the tooltip, null when mixed. */
    private static String allOrNone(List<HudElement> elements, Predicate<HudElement> check, boolean onOff) {
        int count = count(elements, check);
        if (count != 0 && count != elements.size()) {
            return null;
        }
        boolean all = count != 0;
        if (onOff) {
            return Compat.translate(all ? "dashboard.customize.number.on" : "dashboard.customize.number.off");
        }
        return Compat.translate(all ? "dashboard.customize.shown" : "dashboard.customize.hidden");
    }

    /** Null if the numbers use different styles. */
    private static NumberStyle commonStyle(List<HudElement> numbers) {
        NumberStyle first = HudLayout.getNumberStyle(numbers.get(0));
        return numbers.stream().allMatch(number -> HudLayout.getNumberStyle(number) == first) ? first : null;
    }

    /** Null if the numbers use different decimals. */
    private static Integer commonDecimals(List<HudElement> numbers) {
        int first = BarNumbers.getDecimals(numbers.get(0));
        return numbers.stream().allMatch(number -> BarNumbers.getDecimals(number) == first) ? first : null;
    }

    private static String value(Setting setting, List<HudElement> targets, List<HudElement> numbers) {
        switch (setting) {
            case DECORATIONS:
                return allOrNone(targets, bar -> !HudLayout.isDecorationHidden(bar), true);
            case NUMBER:
                return allOrNone(numbers, HudLayout::isNumberOn, true);
            case NUMBER_STYLE: {
                NumberStyle style = commonStyle(numbers);
                return style != null ? NumberText.sample(style) : null;
            }
            default: {
                Integer decimals = commonDecimals(numbers);
                return decimals != null ? new String[] { "#", "#.#", "#.##" }[decimals] : null;
            }
        }
    }

    /** Mixed values start over from the first. Ctrl goes back to how they start. */
    private void press(Setting setting, List<HudElement> targets, List<HudElement> numbers) {
        switch (setting) {
            case DECORATIONS -> {
                boolean hide = !screen.control() && count(targets, HudLayout::isDecorationHidden) == 0;
                targets.forEach(bar -> HudLayout.setDecorationHidden(bar, hide));
            }
            case NUMBER -> {
                // All on, unless all are on already. Ctrl turns them off.
                boolean on = !screen.control() && count(numbers, HudLayout::isNumberOn) < numbers.size();
                numbers.forEach(number -> HudLayout.setNumberOn(number, on));
            }
            case NUMBER_STYLE -> {
                NumberStyle common = commonStyle(numbers);
                NumberStyle[] styles = NumberStyle.values();
                NumberStyle style = screen.control() ? NumberStyle.SLASH
                        : styles[Math.floorMod((common != null ? common : NumberStyle.SLASH).ordinal()
                                + screen.clickStep(), styles.length)];
                numbers.forEach(number -> HudLayout.setNumberStyle(number, style));
            }
            default -> {
                Integer common = commonDecimals(numbers);
                int decimals = Math.floorMod((common != null ? common : 0) + screen.clickStep(),
                        NumberText.MAX_DECIMALS + 1);
                for (HudElement number : numbers) {
                    if (screen.control()) {
                        HudLayout.setNumberDecimals(number, null);
                    } else {
                        BarNumbers.setDecimals(number, decimals);
                    }
                }
            }
        }
    }

    /** The setting's name, then its value in gray. */
    private List<String> tooltip(Setting setting, int index, List<HudElement> targets, List<HudElement> numbers,
            String nameKey) {
        String value;
        switch (setting) {
            case FILL_DIRECTION: {
                value = fillDirection(index, targets);
                break;
            }
            case DECORATIONS:
                value = allOrNone(targets, bar -> !HudLayout.isDecorationHidden(bar), false);
                break;
            case NUMBER:
                value = allOrNone(numbers, HudLayout::isNumberOn, false);
                break;
            case NUMBER_STYLE: {
                NumberStyle style = commonStyle(numbers);
                nameKey = "dashboard.customize.number_style";
                value = style == null ? null : Compat.translate(
                        "dashboard.customize.number_style." + style.name().toLowerCase(Locale.ROOT));
                break;
            }
            default: {
                Integer decimals = commonDecimals(numbers);
                nameKey = "dashboard.customize.number_decimals";
                value = decimals == null ? null
                        : Compat.translate("dashboard.customize.number_decimals." + decimals);
            }
        }
        return new ArrayList<>(List.of(Compat.translate(nameKey),
                "§7" + (value != null ? value : Compat.translate("dashboard.customize.mixed"))));
    }

    /** From the left or right for a bar, flipped or not for All Bars, null when mixed. */
    private String fillDirection(int index, List<HudElement> targets) {
        if (index != ALL_BARS) {
            boolean fromRight = BarThemes.fillsFromRight(targets.get(0), slots.get(index));
            return Compat.translate(
                    fromRight ? "dashboard.customize.fill_direction.right" : "dashboard.customize.fill_direction.left");
        }
        int flipped = count(targets, HudLayout::isFlipped);
        if (flipped != 0 && flipped != targets.size()) {
            return null;
        }
        return Compat.translate(flipped != 0 ? "dashboard.customize.fill_direction.flipped"
                : "dashboard.customize.fill_direction.default");
    }
}
