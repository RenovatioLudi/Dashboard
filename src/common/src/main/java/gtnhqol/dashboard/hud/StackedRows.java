package gtnhqol.dashboard.hud;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;

/**
 * The rows of icons stacked above the hotbar, like the hearts. Where a row is depends on the rows below it, so each one
 * is measured while the HUD is drawn.
 */
public final class StackedRows {

    public static final String HEALTH = "health";
    public static final String ARMOR = "armor";
    public static final String FOOD = "food";
    public static final String AIR = "air";
    public static final String MOUNT_HEALTH = "mount_health";

    private static final int FIRST_HEIGHT = 39;
    private static final int ROW_HEIGHT = 10;
    private static final int ROW_WIDTH = 81;
    private static final int ICON_SIZE = 9;

    private static final Map<String, Row> ROWS = new HashMap<>();
    private static int tallest = FIRST_HEIGHT;

    private StackedRows() {
    }

    private static final class Row {

        private int heightBefore;
        /** How much taller the stack got from this row. */
        private int growth = ROW_HEIGHT;
        /** How far below its usual place vanilla has to draw, for the hidden rows under it. */
        private int shift;

        /** Until it was drawn once, a row sits where it usually does: armor and air on the second line. */
        private Row(String part) {
            heightBefore = ARMOR.equals(part) || AIR.equals(part) ? FIRST_HEIGHT + ROW_HEIGHT : FIRST_HEIGHT;
        }
    }

    private static Row row(String part) {
        return ROWS.computeIfAbsent(part, Row::new);
    }

    public static boolean isRow(String part) {
        return HEALTH.equals(part) || ARMOR.equals(part) || FOOD.equals(part) || AIR.equals(part)
                || MOUNT_HEALTH.equals(part);
    }

    /** The height of the stack right before the row is drawn. */
    public static void before(String part, int heightBefore) {
        row(part).heightBefore = heightBefore;
    }

    /** Right after the row was drawn, with the stack's new height. */
    public static void after(String part, int heightAfter) {
        row(part).growth = heightAfter - row(part).heightBefore;
    }

    /** The higher of both stacks, which the held item's name and the action bar stay above. */
    public static void setTallest(int height) {
        tallest = height;
    }

    public static int getTallest() {
        return tallest;
    }

    public static int getShift(String part) {
        Row row = ROWS.get(part);
        return row != null ? row.shift : 0;
    }

    /** Extra lines, like many hearts, go above the first one. */
    public static HudBounds getBounds(String part, int screenWidth, int screenHeight) {
        boolean right = FOOD.equals(part) || AIR.equals(part) || MOUNT_HEALTH.equals(part);
        Row row = row(part);
        int x = right ? screenWidth / 2 + 91 - ROW_WIDTH : screenWidth / 2 - 91;
        int extra = Math.max(0, row.growth - ROW_HEIGHT);
        return new HudBounds(x, screenHeight - row.heightBefore - extra, ROW_WIDTH, ICON_SIZE + extra);
    }

    /** What vanilla's rows need to know about the player, for versions that do not keep the stack's height. */
    public static final class Vanilla {

        public float maxHealth;
        public int absorption;
        public int armor;
        /** 0 without a mount that has hearts. */
        public int mountHearts;
        public boolean air;
    }

    /**
     * Works out every row's place the way the versions without a stack height draw them, and moves the rows above a
     * hidden one down.
     */
    public static void measureVanilla(Vanilla player, Predicate<String> hidden) {
        measureVanilla(player, hidden, part -> -1);
    }

    /** {@code restyled} gives the height of a row that is not drawn as vanilla's icons, or -1. */
    public static void measureVanilla(Vanilla player, Predicate<String> hidden, ToIntFunction<String> restyled) {
        int heartRows = (int) Math.ceil((player.maxHealth + player.absorption) / 2.0f / 10.0f);
        int rowStep = Math.max(10 - (heartRows - 2), 3);
        int healthGrowth = (heartRows - 1) * rowStep + ROW_HEIGHT;
        int leftShift = 0;
        leftShift = place(HEALTH, FIRST_HEIGHT, healthGrowth, leftShift, hidden, restyled);
        place(ARMOR, FIRST_HEIGHT + healthGrowth, player.armor > 0 ? ROW_HEIGHT : 0, leftShift, hidden, restyled);

        // Food and the mount's hearts take each other's place
        int mountRows = (player.mountHearts + 9) / 10;
        int bottomGrowth = mountRows > 0 ? mountRows * ROW_HEIGHT : ROW_HEIGHT;
        String bottom = mountRows > 0 ? MOUNT_HEALTH : FOOD;
        int rightShift = place(bottom, FIRST_HEIGHT, bottomGrowth, 0, hidden, restyled);
        place(mountRows > 0 ? FOOD : MOUNT_HEALTH, FIRST_HEIGHT, ROW_HEIGHT, 0, hidden, restyled);
        place(AIR, FIRST_HEIGHT + bottomGrowth, player.air ? ROW_HEIGHT : 0, rightShift, hidden, restyled);
        tallest = FIRST_HEIGHT;
    }

    /** Returns how far the rows above have to move down. */
    private static int place(String part, int vanillaHeightBefore, int growth, int shift, Predicate<String> hidden,
            ToIntFunction<String> restyled) {
        int height = restyled.applyAsInt(part);
        int drawn = height >= 0 && growth > 0 ? height : growth;
        Row row = row(part);
        row.heightBefore = vanillaHeightBefore - shift;
        // An empty row keeps a row's size in the editor
        row.growth = drawn > 0 ? drawn : ROW_HEIGHT;
        row.shift = shift;
        return shift + (hidden.test(part) ? growth : growth - drawn);
    }

    /** For tests. */
    static void clear() {
        ROWS.clear();
        tallest = FIRST_HEIGHT;
    }
}
