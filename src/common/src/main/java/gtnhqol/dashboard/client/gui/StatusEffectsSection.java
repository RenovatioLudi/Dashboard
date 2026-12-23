package gtnhqol.dashboard.client.gui;

import gtnhqol.dashboard.client.Compat;
import gtnhqol.dashboard.client.Draw;
import gtnhqol.dashboard.client.StatusEffects;
import gtnhqol.dashboard.hud.DashboardConfig;
import java.util.List;
import java.util.function.Supplier;

/** The status effect settings in the Customize screen, in three titled groups with a preview below. */
final class StatusEffectsSection {

    private static final String PREFIX = "dashboard.status_effects.";
    private static final String[] LEVEL_NAMES = { "name", "icon", "hidden" };
    private static final int SORT_TIME = 1;
    private static final int SORT_LEVEL = 2;
    private static final String[] SORT_NAMES = { "added", "time", "level" };
    private static final String[] CORNER_NAMES = { "top_left", "top_right", "bottom_left", "bottom_right",
            "middle" };
    private static final int SIZE_STEP = 25;

    private final CustomizeScreen screen;
    private final DashboardConfig config = DashboardConfig.get();

    StatusEffectsSection(CustomizeScreen screen) {
        this.screen = screen;
    }

    void addLines(List<CustomizeScreen.Line> lines) {
        lines.add(screen.title(Compat.translate(PREFIX + "title.shown")));
        lines.add(row(shownPart(screen.leftColumn(), "background", () -> config.statusEffectBackground,
                () -> config.statusEffectBackground = !config.statusEffectBackground),
                shownPart(screen.rightColumn(), "icon", () -> config.statusEffectIcon,
                        () -> config.statusEffectIcon = !config.statusEffectIcon)));
        lines.add(row(shownPart(screen.leftColumn(), "name", () -> config.statusEffectName,
                () -> config.statusEffectName = !config.statusEffectName),
                shownPart(screen.rightColumn(), "time", () -> config.statusEffectTime,
                        () -> config.statusEffectTime = !config.statusEffectTime)));
        lines.add(row(button(screen.leftColumn(), "permanent",
                () -> translate(config.statusEffectPermanent ? "permanent.show" : "permanent.hide"),
                () -> config.statusEffectPermanent = !config.statusEffectPermanent),
                screen.slider(screen.rightColumn(), screen.columnWidth(), 0,
                        StatusEffects.MAX_PULSE_SECONDS / StatusEffects.PULSE_STEP_SECONDS,
                        () -> config.statusEffectPulseSeconds / StatusEffects.PULSE_STEP_SECONDS,
                        value -> config.statusEffectPulseSeconds = value * StatusEffects.PULSE_STEP_SECONDS,
                        this::pulseLabel)));

        lines.add(screen.title(Compat.translate(PREFIX + "title.layout")));
        lines.add(row(button(screen.leftColumn(), "stack",
                () -> translate(config.statusEffectHorizontal ? "stack.horizontal" : "stack.vertical"),
                () -> config.statusEffectHorizontal = !config.statusEffectHorizontal),
                screen.slider(screen.rightColumn(), screen.columnWidth(), StatusEffects.MIN_SPACING,
                        StatusEffects.MAX_SPACING, () -> config.statusEffectSpacing,
                        value -> config.statusEffectSpacing = value,
                        () -> CustomizeScreen.named(PREFIX + "spacing", config.statusEffectSpacing + " px"))));
        lines.add(row(button(screen.leftColumn(), "group", () -> CustomizeScreen.onOff(config.statusEffectGroup),
                () -> config.statusEffectGroup = !config.statusEffectGroup),
                button(screen.rightColumn(), "sort", () -> translate("sort." + SORT_NAMES[sortIndex()]), () -> {
                    int sort = CustomizeScreen.wrap(sortIndex() + screen.clickStep(), SORT_NAMES.length);
                    config.statusEffectSortByTime = sort == SORT_TIME;
                    config.statusEffectSortByLevel = sort == SORT_LEVEL;
                })));
        CustomizeScreen.Control textGap = screen.slider(screen.leftColumn(), screen.columnWidth(),
                StatusEffects.MIN_TEXT_GAP, StatusEffects.MAX_TEXT_GAP, StatusEffects::getTextGap,
                value -> config.statusEffectTextGap = value,
                () -> CustomizeScreen.named(PREFIX + "text_gap", StatusEffects.getTextGap() + " px"));
        textGap.widget.active = config.statusEffectIcon && isTextShown();
        CustomizeScreen.Control textOutline = button(screen.rightColumn(), "text_outline",
                () -> CustomizeScreen.onOff(config.statusEffectTextOutline),
                () -> config.statusEffectTextOutline = !config.statusEffectTextOutline);
        textOutline.widget.active = isTextShown();
        lines.add(row(textGap, textOutline));
        CustomizeScreen.Control textSize = button(screen.leftColumn(), "text_size",
                () -> StatusEffects.getTextSize() + "%",
                () -> config.statusEffectTextSize = nextSize(StatusEffects.getTextSize()));
        textSize.widget.active = isTextShown();
        lines.add(row(textSize));

        addLevel(lines);
        addPreview(lines);
        addReset(lines);
    }

    private void addLevel(List<CustomizeScreen.Line> lines) {
        boolean shown = StatusEffects.getLevel() != StatusEffects.LEVEL_HIDDEN;
        boolean onIcon = StatusEffects.isLevelOnIcon();
        lines.add(screen.title(Compat.translate(PREFIX + "title.level")));
        CustomizeScreen.Control level = button(screen.leftColumn(), "level",
                () -> translate("level." + LEVEL_NAMES[StatusEffects.getLevel()]),
                () -> config.statusEffectLevel = CustomizeScreen.wrap(StatusEffects.getLevel() + screen.clickStep(),
                        StatusEffects.LEVEL_MODES));
        CustomizeScreen.Control style = button(screen.rightColumn(), "level_style",
                () -> translate(config.statusEffectRomanLevel ? "level_style.roman" : "level_style.plain"),
                () -> config.statusEffectRomanLevel = !config.statusEffectRomanLevel);
        style.widget.active = shown;
        lines.add(row(level, style));
        CustomizeScreen.Control levelOne = button(screen.leftColumn(), "level_one",
                () -> CustomizeScreen.onOff(config.statusEffectShowLevelOne),
                () -> config.statusEffectShowLevelOne = !config.statusEffectShowLevelOne);
        levelOne.widget.active = shown;
        CustomizeScreen.Control corner = button(screen.rightColumn(), "level_corner",
                () -> translate("level_corner." + CORNER_NAMES[StatusEffects.getLevelCorner()]),
                () -> config.statusEffectLevelCorner = CustomizeScreen
                        .wrap(StatusEffects.getLevelCorner() + screen.clickStep(), StatusEffects.CORNERS));
        corner.widget.active = onIcon;
        lines.add(row(levelOne, corner));
        CustomizeScreen.Control size = button(screen.leftColumn(), "level_size",
                () -> StatusEffects.getLevelSize() + "%",
                () -> config.statusEffectLevelSize = nextSize(StatusEffects.getLevelSize()));
        size.widget.active = onIcon;
        CustomizeScreen.Control outline = button(screen.rightColumn(), "level_outline",
                () -> CustomizeScreen.onOff(config.statusEffectLevelOutline),
                () -> config.statusEffectLevelOutline = !config.statusEffectLevelOutline);
        outline.widget.active = onIcon;
        lines.add(row(size, outline));
    }

    /** The samples span several lines and always take the same room, so each line draws its own slice. */
    private void addPreview(List<CustomizeScreen.Line> lines) {
        int count = (StatusEffects.getMaxSamplesHeight() + CustomizeScreen.LINE_HEIGHT - 1)
                / CustomizeScreen.LINE_HEIGHT;
        for (int i = 0; i < count; i++) {
            int index = i;
            lines.add(screen.new Line(null) {
                @Override
                void draw(Draw draw, int y, int mouseX, int mouseY) {
                    int areaTop = y - index * CustomizeScreen.LINE_HEIGHT;
                    int centeredY = areaTop
                            + (count * CustomizeScreen.LINE_HEIGHT - StatusEffects.getSamplesHeight()) / 2;
                    draw.clip(0, y, screen.screenWidth(), CustomizeScreen.LINE_HEIGHT);
                    StatusEffects.drawSamples(draw, screen.screenWidth() / 2 - StatusEffects.getSamplesWidth() / 2,
                            centeredY);
                    draw.endClip();
                }
            });
        }
    }

    private void addReset(List<CustomizeScreen.Line> lines) {
        CustomizeScreen.Control reset = screen.resetButton(this::reset);
        // Checked as it draws, since dragging a slider changes it
        lines.add(screen.new Line(null, reset) {
            @Override
            void draw(Draw draw, int y, int mouseX, int mouseY) {
                reset.widget.active = !isDefault();
                super.draw(draw, y, mouseX, mouseY);
            }

            @Override
            void click(int y, int mouseX, int mouseY) {
                reset.widget.active = !isDefault();
                super.click(y, mouseX, mouseY);
            }
        });
        screen.center(reset);
        lines.add(screen.new Line(null));
    }

    private CustomizeScreen.Line row(CustomizeScreen.Control... controls) {
        return screen.new Line(null, controls);
    }

    private CustomizeScreen.Control button(int x, String name, Supplier<String> value, Runnable press) {
        return CustomizeScreen.button(x, screen.columnWidth(), CustomizeScreen.named(PREFIX + name, value.get()),
                () -> {
                    press.run();
                    screen.changed();
                });
    }

    /** Icon, name and time can not all be hidden, or the effects would be empty. */
    private CustomizeScreen.Control shownPart(int x, String name, Supplier<Boolean> on, Runnable flip) {
        CustomizeScreen.Control control = button(x, name, () -> CustomizeScreen.onOff(on.get()), flip);
        int parts = (config.statusEffectIcon ? 1 : 0) + (config.statusEffectName ? 1 : 0)
                + (config.statusEffectTime ? 1 : 0);
        control.widget.active = name.equals("background") || !on.get() || parts > 1;
        return control;
    }

    private static String translate(String key) {
        return Compat.translate(PREFIX + key);
    }

    private String pulseLabel() {
        int seconds = config.statusEffectPulseSeconds;
        return CustomizeScreen.named(PREFIX + "pulse",
                seconds == 0 ? CustomizeScreen.onOff(false) : Compat.translate(PREFIX + "pulse.seconds", seconds));
    }

    /** Two settings, level wins over time, like in the sorting. */
    private int sortIndex() {
        return config.statusEffectSortByLevel ? SORT_LEVEL : config.statusEffectSortByTime ? SORT_TIME : 0;
    }

    private boolean isTextShown() {
        return config.statusEffectName || config.statusEffectTime;
    }

    /** In steps of 25 between the smallest and largest size, wrapping around. Back with Shift. */
    private int nextSize(int size) {
        int sizes = (StatusEffects.MAX_SIZE - StatusEffects.MIN_SIZE) / SIZE_STEP + 1;
        int index = (size - StatusEffects.MIN_SIZE) / SIZE_STEP;
        return StatusEffects.MIN_SIZE + CustomizeScreen.wrap(index + screen.clickStep(), sizes) * SIZE_STEP;
    }

    private boolean isDefault() {
        return config.statusEffectBackground && config.statusEffectIcon && config.statusEffectName
                && config.statusEffectTime && !config.statusEffectHorizontal
                && config.statusEffectSpacing == StatusEffects.DEFAULT_SPACING
                && config.statusEffectPulseSeconds == StatusEffects.DEFAULT_PULSE_SECONDS && config.statusEffectGroup
                && !config.statusEffectSortByTime && !config.statusEffectSortByLevel && config.statusEffectPermanent
                && config.statusEffectLevel == StatusEffects.LEVEL_IN_NAME && config.statusEffectRomanLevel
                && config.statusEffectLevelCorner == StatusEffects.CORNER_BOTTOM_RIGHT
                && config.statusEffectLevelSize == StatusEffects.MAX_SIZE && !config.statusEffectShowLevelOne
                && !config.statusEffectLevelOutline && config.statusEffectTextGap == StatusEffects.DEFAULT_TEXT_GAP
                && !config.statusEffectTextOutline && config.statusEffectTextSize == StatusEffects.MAX_SIZE;
    }

    private void reset() {
        config.statusEffectBackground = true;
        config.statusEffectIcon = true;
        config.statusEffectName = true;
        config.statusEffectTime = true;
        config.statusEffectHorizontal = false;
        config.statusEffectSpacing = StatusEffects.DEFAULT_SPACING;
        config.statusEffectPulseSeconds = StatusEffects.DEFAULT_PULSE_SECONDS;
        config.statusEffectGroup = true;
        config.statusEffectSortByTime = false;
        config.statusEffectSortByLevel = false;
        config.statusEffectPermanent = true;
        config.statusEffectLevel = StatusEffects.LEVEL_IN_NAME;
        config.statusEffectRomanLevel = true;
        config.statusEffectLevelCorner = StatusEffects.CORNER_BOTTOM_RIGHT;
        config.statusEffectLevelSize = StatusEffects.MAX_SIZE;
        config.statusEffectShowLevelOne = false;
        config.statusEffectLevelOutline = false;
        config.statusEffectTextGap = StatusEffects.DEFAULT_TEXT_GAP;
        config.statusEffectTextOutline = false;
        config.statusEffectTextSize = StatusEffects.MAX_SIZE;
    }
}
