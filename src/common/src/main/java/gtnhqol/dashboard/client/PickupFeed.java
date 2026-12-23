package gtnhqol.dashboard.client;

import gtnhqol.dashboard.hud.DashboardConfig;
import gtnhqol.dashboard.hud.HudBounds;
import gtnhqol.dashboard.hud.HudElement;
import gtnhqol.dashboard.hud.HudLayout;
import gtnhqol.dashboard.hud.HudRegistry;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Items the player picked up, one row each with the newest at the bottom. More of the same item adds to its row and
 * keeps it showing longer.
 */
public final class PickupFeed {

    private static final int MAX_ROWS = 8;
    private static final int ITEM_SIZE = 16;
    private static final int ROW_HEIGHT = ITEM_SIZE + 2;
    private static final int TEXT_GAP = 4;
    private static final int WIDTH = 120;
    private static final int MARGIN = 2;
    private static final int BELOW_MIDDLE = 10;
    public static final int MAX_SECONDS = 30;
    public static final int MAX_SLIDE_OUT_MILLIS = 2000;

    private static final class Row {

        private final ItemStack stack;
        private final int count;
        private final long start;
        private final String text;

        private Row(ItemStack stack, int count, long start) {
            this.stack = stack;
            this.count = count;
            this.start = start;
            this.text = text(stack, count);
        }
    }

    private static final HudElement ELEMENT = new HudElement("dashboard:pickup_feed",
            // Kept on screen: the newest row is at the bottom, so a short screen would otherwise cut it off.
            (screenWidth, screenHeight) -> new HudBounds(screenWidth - WIDTH - MARGIN,
                    Math.min(screenHeight / 2 + BELOW_MIDDLE, screenHeight - MAX_ROWS * ROW_HEIGHT), WIDTH,
                    MAX_ROWS * ROW_HEIGHT));

    private static final List<Row> ROWS = new ArrayList<>();

    private PickupFeed() {
    }

    static void register() {
        ELEMENT.setHiddenByDefault()
                .setDisplayName(() -> Compat.translate("dashboard.element.pickup_feed"))
                .setDescription(() -> Compat.translate("dashboard.element.pickup_feed.description"));
        OwnElements.preview(ELEMENT, PickupFeed::drawSample);
        HudRegistry.register(ELEMENT);
    }

    /** Called by the mixin when the player picks up an item. Ignored while hidden, so nothing piles up. */
    public static void add(ItemStack stack, int count) {
        if (stack.isEmpty() || count <= 0 || !HudLayout.isVisible(ELEMENT)) {
            return;
        }
        long now = System.currentTimeMillis();
        removeExpired(now);
        int total = count;
        for (Iterator<Row> iterator = ROWS.iterator(); iterator.hasNext();) {
            Row row = iterator.next();
            if (isSame(row.stack, stack)) {
                iterator.remove();
                total += row.count;
                break;
            }
        }
        ItemStack icon = stack.copy();
        icon.setCount(1);
        ROWS.add(new Row(icon, total, now));
        if (ROWS.size() > MAX_ROWS) {
            ROWS.remove(0);
        }
    }

    private static boolean isSame(ItemStack one, ItemStack other) {
        //#if 1.20.1
        return ItemStack.isSameItemSameTags(one, other);
        //#else
        return ItemStack.isSameItemSameComponents(one, other);
        //#endif
    }

    static void render(Draw draw) {
        if (ROWS.isEmpty()) {
            return;
        }
        long now = System.currentTimeMillis();
        long showMillis = showMillis();
        int slideOutMillis = slideOutMillis();
        removeExpired(now);
        if (ROWS.isEmpty()) {
            return;
        }
        OwnElements.render(draw, ELEMENT, (d, bounds) -> {
            for (int i = 0; i < ROWS.size(); i++) {
                Row row = ROWS.get(i);
                long slidingFor = Math.max(0, now - row.start - showMillis);
                int slideX = slideOutMillis == 0 ? 0 : (int) (slidingFor * WIDTH / slideOutMillis);
                drawRow(d, bounds, ROWS.size() - 1 - i, row.stack, row.text, slideX);
            }
        });
    }

    private static long showMillis() {
        return Math.max(1, Math.min(MAX_SECONDS, DashboardConfig.get().pickupFeedSeconds)) * 1000L;
    }

    private static int slideOutMillis() {
        return Math.max(0, Math.min(MAX_SLIDE_OUT_MILLIS, DashboardConfig.get().pickupFeedSlideOutMillis));
    }

    /** Also while the HUD is not drawn, so a new item never adds to a row that is gone. */
    private static void removeExpired(long now) {
        long lasts = showMillis() + slideOutMillis();
        ROWS.removeIf(row -> now - row.start >= lasts);
    }

    /** Leaving a world takes its rows with it. */
    public static void clear() {
        ROWS.clear();
    }

    private static void drawSample(Draw draw, HudBounds bounds) {
        ItemStack[] items = { new ItemStack(Items.COBBLESTONE), new ItemStack(Items.COAL),
                new ItemStack(Items.DIAMOND) };
        int[] counts = { 32, 5, 1 };
        for (int i = 0; i < items.length; i++) {
            drawRow(draw, bounds, items.length - 1 - i, items[i], text(items[i], counts[i]), 0);
        }
    }

    private static String text(ItemStack stack, int count) {
        return "+" + count + " " + stack.getHoverName().getString();
    }

    /**
     * Right aligned: the item at the right edge, its count and name left of it. Both move right together by
     * {@code slideX}, since items can not fade like text.
     */
    private static void drawRow(Draw draw, HudBounds bounds, int rowFromBottom, ItemStack stack, String text,
            int slideX) {
        int y = bounds.getBottom() - (rowFromBottom + 1) * ROW_HEIGHT + 1;
        int itemX = bounds.getRight() - ITEM_SIZE + slideX;
        draw.item(stack, itemX, y);
        draw.textShadow(text, itemX - TEXT_GAP - Draw.font().width(text),
                y + (ITEM_SIZE - Draw.font().lineHeight) / 2 + 1, 0xFFFFFF);
    }
}
