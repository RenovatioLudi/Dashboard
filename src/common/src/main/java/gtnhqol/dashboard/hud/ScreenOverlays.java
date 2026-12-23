package gtnhqol.dashboard.hud;

/** Turns the overlay percentages into what the mixins need, like an opacity from 0 to 1. */
public final class ScreenOverlays {

    public static final int MAX_PERCENT = 100;
    /** How far down the flames go at 0% height. */
    private static final float MAX_FIRE_DROP = 0.5f;

    private ScreenOverlays() {
    }

    public static float fraction(int percent) {
        return Math.max(0, Math.min(MAX_PERCENT, percent)) / (float) MAX_PERCENT;
    }

    public static float fireDrop() {
        return (1 - fraction(DashboardConfig.get().fireHeight)) * MAX_FIRE_DROP;
    }

    /** The color with its alpha multiplied. */
    public static int scaleAlpha(int color, float scale) {
        int alpha = Math.round((color >>> 24) * scale);
        return alpha << 24 | color & 0xFFFFFF;
    }
}
