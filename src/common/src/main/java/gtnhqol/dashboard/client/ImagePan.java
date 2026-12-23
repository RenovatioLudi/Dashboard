package gtnhqol.dashboard.client;

import gtnhqol.dashboard.hud.HudElement;
import gtnhqol.dashboard.hud.HudLayout;
import gtnhqol.dashboard.hud.ImageView;

/** Moving around inside a zoomed picture while a mouse button is held. A middle click without moving resets it. */
public final class ImagePan {

    private HudElement image;
    private boolean middle;
    private int lastX;
    private int lastY;
    private boolean moved;

    public boolean isActive() {
        return image != null;
    }

    /** True while the middle button moves the picture, false for the left button. */
    public boolean isMiddle() {
        return middle;
    }

    public void start(HudElement image, boolean middle, int mouseX, int mouseY) {
        this.image = image;
        this.middle = middle;
        lastX = mouseX;
        lastY = mouseY;
        moved = false;
    }

    /** Call every frame while active, with whether the button is still held. */
    public void update(boolean held, int mouseX, int mouseY, int screenWidth, int screenHeight) {
        if (!held) {
            if (!moved && middle) {
                ImageView.reset(image);
                Compat.playClick();
            }
            image = null;
            return;
        }
        if (mouseX != lastX || mouseY != lastY) {
            ImageView.pan(image, HudLayout.getBounds(image, screenWidth, screenHeight), mouseX - lastX,
                    mouseY - lastY);
            lastX = mouseX;
            lastY = mouseY;
            moved = true;
        }
    }
}
