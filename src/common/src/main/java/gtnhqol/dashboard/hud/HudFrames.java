package gtnhqol.dashboard.hud;

/** Counts HUD frames, so Avoid Overlap knows which elements are on screen right now. */
public final class HudFrames {

    private static int current;

    private HudFrames() {
    }

    public static int current() {
        return current;
    }

    public static void next() {
        current++;
    }
}
