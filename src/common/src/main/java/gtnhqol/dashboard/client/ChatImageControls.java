package gtnhqol.dashboard.client;

import gtnhqol.dashboard.hud.HudElement;
import gtnhqol.dashboard.hud.HudLayout;
import gtnhqol.dashboard.hud.ImageView;
import gtnhqol.dashboard.mixin.MouseHandlerAccessor;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;

/**
 * Zooming into shown pictures and moving around in them while chat is open. Moving and resizing the elements stays in
 * the editor. Only over a picture, so chat keeps its clicks and scrolling everywhere else.
 */
public final class ChatImageControls {

    private static final ImagePan PAN = new ImagePan();

    private ChatImageControls() {
    }

    private static HudElement imageAt(double mouseX, double mouseY) {
        if (Compat.isHudHidden()) {
            return null;
        }
        return ImageElements.findShownImageAt((int) mouseX, (int) mouseY, Hud.screenWidth(), Hud.screenHeight());
    }

    public static boolean isOverPicture(double mouseX, double mouseY) {
        return imageAt(mouseX, mouseY) != null;
    }

    /** True if a picture used the scroll, so chat should not. */
    public static boolean scroll(double mouseX, double mouseY, double amount) {
        HudElement image = imageAt(mouseX, mouseY);
        if (image == null || amount == 0) {
            return false;
        }
        ImageView.zoom(image, HudLayout.getBounds(image, Hud.screenWidth(), Hud.screenHeight()), (int) mouseX,
                (int) mouseY, amount > 0 ? 1 : -1);
        return true;
    }

    /** True if a picture used the click, so chat should not. */
    public static boolean click(double mouseX, double mouseY, int button) {
        boolean left = button == InputConstants.MOUSE_BUTTON_LEFT;
        boolean middle = button == InputConstants.MOUSE_BUTTON_MIDDLE;
        HudElement image = left || middle ? imageAt(mouseX, mouseY) : null;
        if (image == null) {
            return false;
        }
        PAN.start(image, middle, (int) mouseX, (int) mouseY);
        return true;
    }

    /** Keeps moving around while the button is held, and outlines the picture under the mouse. */
    public static void draw(Draw draw, int mouseX, int mouseY) {
        int screenWidth = Hud.screenWidth();
        int screenHeight = Hud.screenHeight();
        if (PAN.isActive()) {
            boolean held = isHeld(PAN.isMiddle() ? InputConstants.MOUSE_BUTTON_MIDDLE : InputConstants.MOUSE_BUTTON_LEFT);
            PAN.update(held, mouseX, mouseY, screenWidth, screenHeight);
        }
        HudElement outlined = imageAt(mouseX, mouseY);
        if (outlined != null) {
            draw.outline(HudLayout.getBounds(outlined, screenWidth, screenHeight), Colors.HIGHLIGHT_BORDER);
        }
    }

    private static boolean isHeld(int button) {
        MouseHandlerAccessor mouse = (MouseHandlerAccessor) Minecraft.getInstance().mouseHandler;
        //#if <=1.21.1
        return mouse.dashboard$activeButton() == button;
        //#else
        return mouse.dashboard$activeButton() != null && mouse.dashboard$activeButton().button() == button;
        //#endif
    }
}
