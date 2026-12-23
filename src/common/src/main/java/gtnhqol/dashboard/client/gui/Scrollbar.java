package gtnhqol.dashboard.client.gui;

import gtnhqol.dashboard.client.Colors;
import gtnhqol.dashboard.client.Draw;
import gtnhqol.dashboard.hud.HudBounds;

/**
 * A scrollbar for something counted in steps, like rows: a track, a handle as big as the part in view, dragging the
 * handle and clicking the track to jump there. Placed again every frame with place.
 */
final class Scrollbar {

    static final int WIDTH = 4;
    private static final int MIN_HANDLE_HEIGHT = 8;

    private HudBounds track = new HudBounds(0, 0, WIDTH, 0);
    private int total;
    private int visible;
    private int first;
    private boolean dragging;
    private int grabOffset;

    private static int clamp(int value, int max) {
        return Math.max(0, Math.min(value, max));
    }

    void place(int x, int y, int height, int total, int visible) {
        track = new HudBounds(x, y, WIDTH, height);
        this.total = total;
        this.visible = visible;
        first = clamp(first, getLastFirst());
    }

    /** Only when there is more than fits. */
    boolean isNeeded() {
        return total > visible;
    }

    int getFirst() {
        return first;
    }

    void scroll(int steps) {
        first = clamp(first + steps, getLastFirst());
    }

    /** Scrolls the least needed for this step to be in view. */
    void scrollTo(int step) {
        if (step < first) {
            first = step;
        } else if (step >= first + visible) {
            first = step - visible + 1;
        }
        first = clamp(first, getLastFirst());
    }

    boolean contains(int mouseX, int mouseY) {
        return isNeeded() && track.contains(mouseX, mouseY);
    }

    void scrollToTop() {
        first = 0;
    }

    void draw(Draw draw, int mouseX, int mouseY) {
        if (!isNeeded()) {
            return;
        }
        draw.fill(track.x, track.y, track.getRight(), track.getBottom(), Colors.SCROLLBAR_TRACK);
        HudBounds handle = getHandleBounds();
        boolean hovered = dragging || handle.contains(mouseX, mouseY);
        draw.fill(handle.x, handle.y, handle.getRight(), handle.getBottom(),
                hovered ? Colors.SCROLLBAR_HANDLE_HOVERED : Colors.SCROLLBAR_HANDLE);
    }

    /** Grabs the handle where it was clicked, or by its middle after jumping it to a click on the track. */
    void grab(int mouseX, int mouseY) {
        HudBounds handle = getHandleBounds();
        grabOffset = handle.contains(mouseX, mouseY) ? mouseY - handle.y : handle.height / 2;
        dragging = true;
        updateDrag(mouseY, true);
    }

    /** Call every frame, so a grabbed handle follows the mouse until the button is let go. */
    void updateDrag(int mouseY, boolean buttonDown) {
        if (!dragging) {
            return;
        }
        if (!buttonDown) {
            dragging = false;
            return;
        }
        int handleTravel = track.height - getHandleBounds().height;
        if (handleTravel > 0) {
            float fraction = (mouseY - grabOffset - track.y) / (float) handleTravel;
            first = clamp(Math.round(fraction * getLastFirst()), getLastFirst());
        }
    }

    void release() {
        dragging = false;
    }

    private int getLastFirst() {
        return Math.max(0, total - visible);
    }

    /** As big as the part in view, and as far down as it is scrolled. */
    private HudBounds getHandleBounds() {
        int height = Math.max(MIN_HANDLE_HEIGHT, track.height * visible / Math.max(1, total));
        int top = track.y + (track.height - height) * first / Math.max(1, getLastFirst());
        return new HudBounds(track.x, top, track.width, height);
    }
}
