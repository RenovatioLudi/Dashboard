package gtnhqol.dashboard.client;

import com.mojang.blaze3d.platform.InputConstants;
import gtnhqol.dashboard.client.infotext.InfoTextElements;
import gtnhqol.dashboard.hud.HudBounds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;

/**
 * Clicking Info Text values while chat is open: |copy copies them, |run= runs their command. Other clicks still go to
 * chat.
 */
public final class ChatClickControls {

    private static final long COPIED_MILLIS = 1500;
    private static final int MAX_COPIED_WIDTH = 200;
    private static final int TYPING_BAR_HEIGHT = 14;
    /** The longest message vanilla's chat box takes. */
    private static final int MAX_COMMAND_LENGTH = 256;

    private static String copied;
    private static long copiedAt;

    private ChatClickControls() {
    }

    /** Null over chat messages and the typing bar too, so a click meant for chat never runs a command. */
    private static InfoTextElements.ClickSpot spotAt(double mouseX, double mouseY) {
        if (Compat.isHudHidden() || mouseY >= Hud.screenHeight() - TYPING_BAR_HEIGHT) {
            return null;
        }
        InfoTextElements.ClickSpot spot = InfoTextElements.findClickSpot((int) mouseX, (int) mouseY,
                Hud.screenWidth(), Hud.screenHeight(), Compat.isShiftDown());
        return spot != null && ChatText.isUnder(mouseX, mouseY) ? null : spot;
    }

    public static boolean isOverValue(double mouseX, double mouseY) {
        return spotAt(mouseX, mouseY) != null;
    }

    /** True if it was on a value, so chat should not use the click. */
    public static boolean click(double mouseX, double mouseY, int button) {
        InfoTextElements.ClickSpot spot = button == InputConstants.MOUSE_BUTTON_LEFT ? spotAt(mouseX, mouseY) : null;
        if (spot == null) {
            return false;
        }
        if (spot.command() == null) {
            Compat.playClick();
            Minecraft.getInstance().keyboardHandler.setClipboard(spot.text());
            copied = spot.text();
            copiedAt = System.currentTimeMillis();
        } else if (spot.command().length() <= MAX_COMMAND_LENGTH && Compat.screen() instanceof ChatScreen chat) {
            Compat.playClick();
            // Same as typing it, so whoever runs it still checks if the player is allowed to
            chat.handleChatInput(spot.command(), true);
        }
        return true;
    }

    /** Outlines what a click would copy or run, with a tooltip saying so. */
    public static void draw(Draw draw, int mouseX, int mouseY) {
        InfoTextElements.ClickSpot spot = spotAt(mouseX, mouseY);
        if (spot == null) {
            return;
        }
        HudBounds text = spot.bounds();
        draw.outline(new HudBounds(text.x - 1, text.y - 1, text.width + 2, text.height + 2),
                spot.command() != null ? Colors.RUN_LINE : Colors.COPY_LINE);
        List<String> tooltip = new ArrayList<>();
        if (spot.command() != null) {
            if (spot.command().length() <= MAX_COMMAND_LENGTH) {
                tooltip.add(Compat.translate("dashboard.info_text.click_run"));
            } else {
                tooltip.add("\u00A7c"
                        + Compat.translate("dashboard.info_text.click_run.too_long", MAX_COMMAND_LENGTH));
            }
            // Never cut, so a shared layout can not hide what its command does
            tooltip.add("\u00A77" + spot.command());
        } else if (copied != null && System.currentTimeMillis() - copiedAt < COPIED_MILLIS) {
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
