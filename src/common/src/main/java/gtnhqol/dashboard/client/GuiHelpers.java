package gtnhqol.dashboard.client;

import java.util.List;
import net.minecraft.client.gui.Font;

/** Small pieces shared by the editor screens. */
public final class GuiHelpers {

    public static final int BUTTON_HEIGHT = 20;
    public static final String BULLET = " - ";
    private static final String BULLET_INDENT = "   ";
    private static final int MIN_TOOLTIP_WIDTH = 100;

    private GuiHelpers() {
    }

    /** The widest a line of a tooltip may be for the mouse there. */
    public static int getTooltipWidth(int mouseX, int screenWidth) {
        return Math.max(MIN_TOOLTIP_WIDTH, Math.max(screenWidth - mouseX - 16, mouseX - 20));
    }

    /**
     * Splits lines too wide for the screen. A tooltip is drawn right of the mouse, or left of it when it does not fit
     * there, so the wider side counts. The rest of a bullet line is indented under its text.
     */
    public static void wrapTooltip(List<String> lines, int mouseX, int screenWidth) {
        Font font = Draw.font();
        int maxWidth = getTooltipWidth(mouseX, screenWidth);
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (font.width(line) <= maxWidth) {
                continue;
            }
            String indent = TextFit.plain(line).startsWith(BULLET) ? BULLET_INDENT : "";
            List<String> parts = TextFit.wrap(font::width, line, maxWidth - font.width(indent));
            lines.set(i, parts.get(0));
            for (int part = 1; part < parts.size(); part++) {
                lines.add(++i, indent + parts.get(part));
            }
        }
    }
}
