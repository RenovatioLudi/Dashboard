package gtnhqol.dashboard.client;

import gtnhqol.dashboard.Dashboard;

/**
 * Icons in textures/gui/icons.png: two rows of 16 x 16 cells for buttons, a 1 pixel gap, then rows of 12 x 12 cells
 * for smaller ones. Painted white with a text shadow, then tinted with the button text color.
 */
public final class Icons {

    public static final int PREVIEW = 0;
    public static final int ARROW_RIGHT = 1;
    public static final int ARROW_LEFT = 2;
    public static final int RESET = 5;
    public static final int REMOVE = 6;
    public static final int HELD = 7;
    public static final int HELP = 8;
    public static final int MORE_SETTINGS = 9;
    public static final int ARROW_UP = 3;
    public static final int ARROW_DOWN = 4;
    public static final int ADD_LINE = 10;
    public static final int RENAME = 11;
    public static final int EXPANDED_VIEW = 12;
    public static final int PREVIEW_VIEW = 13;
    public static final int SYNTAX_VIEW = 14;

    public static final int SMALL_TICK_BOX = 0;
    public static final int SMALL_TICK_BOX_TICKED = 1;
    public static final int SMALL_LOCK = 2;
    public static final int SMALL_ATTACH = 3;
    public static final int SMALL_AVOID = 4;
    public static final int SMALL_SECTION_FOLDED = 5;
    public static final int SMALL_SECTION_OPEN = 6;

    public static final int SMALL_SIZE = 12;
    private static final int CELL_SIZE = 16;
    private static final int CELLS_PER_ROW = 16;
    private static final int SMALL_TOP = CELL_SIZE * 2 + 1;
    private static final int SMALL_PER_ROW = 256 / SMALL_SIZE;

    private Icons() {
    }

    public static void drawCentered(Draw draw, int icon, int centerX, int centerY, int color) {
        draw(draw, centerX - CELL_SIZE / 2, centerY - CELL_SIZE / 2, icon % CELLS_PER_ROW * CELL_SIZE,
                icon / CELLS_PER_ROW * CELL_SIZE, CELL_SIZE, color);
    }

    /** Drawn at its top left corner, since small icons sit in rows of the same height. */
    public static void drawSmall(Draw draw, int icon, int x, int y, int color) {
        draw(draw, x, y, icon % SMALL_PER_ROW * SMALL_SIZE, SMALL_TOP + icon / SMALL_PER_ROW * SMALL_SIZE, SMALL_SIZE,
                color);
    }

    private static void draw(Draw draw, int x, int y, int u, int v, int size, int color) {
        draw.texture(Draw.id(Dashboard.MODID, "textures/gui/icons.png"), x, y, u, v, size, size, 256, 256,
                color | 0xFF000000);
    }
}
