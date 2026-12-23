package gtnhqol.dashboard.client.gui;

import gtnhqol.dashboard.client.ArmorHud;
import gtnhqol.dashboard.client.Compat;
import gtnhqol.dashboard.hud.DashboardConfig;
import gtnhqol.dashboard.hud.HudElement;
import gtnhqol.dashboard.hud.HudLayout;
import gtnhqol.dashboard.hud.NumberStyle;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

/** The armor slot settings in the Customize screen. */
final class ArmorSection {

    private static final String PREFIX = "dashboard.armor.";
    private static final String[] PIECE_NAMES = { "helmet", "chestplate", "leggings", "boots" };

    private final CustomizeScreen screen;
    private final DashboardConfig config = DashboardConfig.get();
    private final HudElement[] durabilities = ArmorHud.getDurabilityElements();

    ArmorSection(CustomizeScreen screen) {
        this.screen = screen;
    }

    void addLines(List<CustomizeScreen.Line> lines) {
        lines.add(screen.new Line(null,
                toggle(screen.leftColumn(), "background", () -> config.armorSlotBackground,
                        () -> config.armorSlotBackground = !config.armorSlotBackground),
                toggle(screen.rightColumn(), "empty_icon", () -> config.armorEmptyIcon,
                        () -> config.armorEmptyIcon = !config.armorEmptyIcon)));
        CustomizeScreen.Control style = button(screen.rightColumn(), "durability_style",
                ArmorHud::getSampleDurability, () -> {
                    NumberStyle[] styles = NumberStyle.values();
                    config.armorDurabilityStyle = styles[CustomizeScreen
                            .wrap(config.armorDurabilityStyle.ordinal() + screen.clickStep(), styles.length)];
                    screen.changed();
                });
        style.tooltip = () -> List.of(Compat.translate(PREFIX + "durability_style.tooltip"),
                "§7" + Compat.translate("dashboard.customize.number_style."
                        + config.armorDurabilityStyle.name().toLowerCase(Locale.ROOT)));
        lines.add(screen.new Line(null,
                toggle(screen.leftColumn(), "damage_bar", () -> config.armorDamageBar,
                        () -> config.armorDamageBar = !config.armorDamageBar),
                style));
        lines.add(screen.new Line(null));
        lines.add(screen.new Line(null, durability(screen.leftColumn(), 0), durability(screen.rightColumn(), 1)));
        lines.add(screen.new Line(null, durability(screen.leftColumn(), 2), durability(screen.rightColumn(), 3)));

        CustomizeScreen.Control reset = screen.resetButton(this::reset);
        reset.widget.active = !isDefault();
        screen.addSectionEnd(reset);
    }

    private CustomizeScreen.Control button(int x, String name, Supplier<String> value, Runnable press) {
        return CustomizeScreen.button(x, screen.columnWidth(), CustomizeScreen.named(PREFIX + name, value.get()),
                press);
    }

    private CustomizeScreen.Control toggle(int x, String name, Supplier<Boolean> on, Runnable flip) {
        CustomizeScreen.Control control = button(x, name, () -> CustomizeScreen.onOff(on.get()), () -> {
            flip.run();
            screen.changed();
        });
        control.tooltip = () -> CustomizeScreen.lines(PREFIX + name + ".tooltip");
        return control;
    }

    private CustomizeScreen.Control durability(int x, int piece) {
        HudElement element = durabilities[piece];
        CustomizeScreen.Control control = button(x, PIECE_NAMES[piece] + "_durability",
                () -> CustomizeScreen.onOff(HudLayout.isVisible(element)), () -> {
                    HudLayout.setVisible(element, !HudLayout.isVisible(element));
                    screen.changed();
                });
        control.tooltip = () -> CustomizeScreen.lines(PREFIX + "durability.tooltip");
        return control;
    }

    private boolean isDefault() {
        for (HudElement element : durabilities) {
            if (HudLayout.isVisible(element)) {
                return false;
            }
        }
        return config.armorSlotBackground && config.armorEmptyIcon && config.armorDamageBar
                && config.armorDurabilityStyle == NumberStyle.PERCENT;
    }

    private void reset() {
        config.armorSlotBackground = true;
        config.armorEmptyIcon = true;
        config.armorDamageBar = true;
        config.armorDurabilityStyle = NumberStyle.PERCENT;
        for (HudElement element : durabilities) {
            HudLayout.setVisible(element, false);
        }
    }
}
