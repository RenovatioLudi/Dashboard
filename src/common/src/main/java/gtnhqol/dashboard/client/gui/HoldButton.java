package gtnhqol.dashboard.client.gui;

import gtnhqol.dashboard.client.Colors;
import gtnhqol.dashboard.client.Compat;
import gtnhqol.dashboard.client.Draw;
import net.minecraft.client.gui.components.Button;

/** Makes a button work only when held down. The screen says when it was clicked and whether it is still held. */
final class HoldButton {

    private static final long HOLD_MILLIS = 750;

    private boolean held;
    private long heldSince;

    void start() {
        held = true;
        heldSince = System.currentTimeMillis();
    }

    boolean isHeld() {
        return held;
    }

    /** Once a frame. True once when held long enough, with the click sound. */
    boolean update(boolean over, boolean leftDown) {
        held &= over && leftDown;
        if (!held || System.currentTimeMillis() - heldSince < HOLD_MILLIS) {
            return false;
        }
        held = false;
        Compat.playClick();
        return true;
    }

    /** Fills the button as the time goes, under its label. Call after the button is drawn. */
    void draw(Draw draw, Button button) {
        if (!held) {
            return;
        }
        int width = button.getWidth() - 2;
        int fill = (int) Math.min(width, width * (System.currentTimeMillis() - heldSince) / HOLD_MILLIS);
        int x = button.getX();
        int y = button.getY();
        draw.fill(x + 1, y + 1, x + 1 + fill, y + button.getHeight() - 1, Colors.HOLD_FILL);
        draw.centered(button.getMessage().getString(), x + button.getWidth() / 2, y + (button.getHeight() - 8) / 2,
                Colors.TEXT);
    }
}
