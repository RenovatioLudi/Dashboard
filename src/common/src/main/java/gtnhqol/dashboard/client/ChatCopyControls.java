package gtnhqol.dashboard.client;

import com.mojang.blaze3d.platform.InputConstants;
import gtnhqol.dashboard.client.infotext.InfoTextElements;
import gtnhqol.dashboard.hud.HudBounds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;

/** Copying Info Text values with |copy by clicking them while chat is open. Other clicks still go to chat. */
public final class ChatCopyControls {

    private static final long COPIED_MILLIS = 1500;
    private static final int MAX_COPIED_WIDTH = 200;

    private static String copied;
    private static long copiedAt;

    private ChatCopyControls() {
    }

    private static InfoTextElements.CopySpot spotAt(double mouseX, double mouseY) {
        if (Compat.isHudHidden()) {
            return null;
        }
        return InfoTextElements.findCopySpot((int) mouseX, (int) mouseY, Hud.screenWidth(), Hud.screenHeight(),
                Compat.isShiftDown());
    }

    public static boolean isOverValue(double mouseX, double mouseY) {
        return spotAt(mouseX, mouseY) != null;
    }

    /** True if it copied something, so chat should not use the click. */
    public static boolean click(double mouseX, double mouseY, int button) {
        InfoTextElements.CopySpot spot = button == InputConstants.MOUSE_BUTTON_LEFT ? spotAt(mouseX, mouseY) : null;
        if (spot == null) {
            return false;
        }
        Minecraft.getInstance().keyboardHandler.setClipboard(spot.text());
        Compat.playClick();
        copied = spot.text();
        copiedAt = System.currentTimeMillis();
        return true;
    }

    /** Outlines what a click would copy, with a tooltip saying so. */
    public static void draw(Draw draw, int mouseX, int mouseY) {
        InfoTextElements.CopySpot spot = spotAt(mouseX, mouseY);
        if (spot == null) {
            return;
        }
        HudBounds text = spot.bounds();
        draw.outline(new HudBounds(text.x - 1, text.y - 1, text.width + 2, text.height + 2), Colors.COPY_LINE);
        List<String> tooltip = new ArrayList<>();
        if (copied != null && System.currentTimeMillis() - copiedAt < COPIED_MILLIS) {
            String shown = Draw.font().width(copied) <= MAX_COPIED_WIDTH ? copied
                    : Draw.font().plainSubstrByWidth(copied, MAX_COPIED_WIDTH - Draw.font().width("...")) + "...";
            tooltip.add("\u00A7a" + Compat.translate("dashboard.info_text.click_copy.done", shown));
        } else if (Compat.isShiftDown()) {
            tooltip.add(Compat.translate("dashboard.info_text.click_copy.line"));
        } else {
            tooltip.add(Compat.translate("dashboard.info_text.click_copy"));
            tooltip.add("\u00A77" + Compat.translate("dashboard.info_text.click_copy.shift"));
        }
        GuiHelpers.wrapTooltip(tooltip, mouseX, Hud.screenWidth());
        draw.tooltip(tooltip, mouseX, mouseY);
    }
}
