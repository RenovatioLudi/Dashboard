package gtnhqol.dashboard.client;

import gtnhqol.dashboard.hud.HudBounds;
import gtnhqol.dashboard.hud.HudElement;
import gtnhqol.dashboard.hud.HudFrames;
import gtnhqol.dashboard.hud.HudLayout;
import gtnhqol.dashboard.hud.HudRegistry;
import gtnhqol.dashboard.hud.StackedRows;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.client.Minecraft;

/**
 * What the loaders and mixins call around each part of the HUD to move or hide it. Parts are element ids without
 * "minecraft:".
 */
public final class Hud {

    private static final class Open {

        private final String part;
        private final HudRegistry.Transform transform;
        private final int shift;

        private Open(String part, HudRegistry.Transform transform, int shift) {
            this.part = part;
            this.transform = transform;
            this.shift = shift;
        }

        private void apply(Draw draw) {
            draw.push(transform);
            if (shift != 0) {
                draw.translate(0, shift);
            }
        }
    }

    /** The parts being drawn, innermost first. Only the innermost one's move is applied. */
    private static final Deque<Open> OPEN = new ArrayDeque<>();

    private Hud() {
    }

    /** How many follow moves are still on the pose. */
    private static int following;

    /** Before anything of a new frame's HUD is drawn. */
    public static void frameStart() {
        HudFrames.next();
        OPEN.clear();
        following = 0;
        ModHud.frameStart();
        ThemedBars.frameStart();
    }

    public static int screenWidth() {
        return Minecraft.getInstance().getWindow().getGuiScaledWidth();
    }

    public static int screenHeight() {
        return Minecraft.getInstance().getWindow().getGuiScaledHeight();
    }

    private static HudElement element(String part) {
        return HudRegistry.getElement("minecraft:" + part);
    }

    /** How to move the part, or null to leave it out. Also notes that it is showing. */
    private static HudRegistry.Transform transformFor(HudElement element, String part) {
        boolean showing = VanillaHudElements.isShowing(part);
        // Chat stops fading while the editor pauses the game, so the editor shows its sample instead
        if (part.equals("chat") && Compat.screen() instanceof gtnhqol.dashboard.client.gui.GuiHudEditor) {
            return null;
        }
        if (HudRegistry.isHidingContent(element) && HudLayout.isVisible(element)) {
            // Drawn invisibly instead of skipped, so the rows above keep their place
            if (showing) {
                HudRegistry.shouldRender(element);
            }
            return HudRegistry.Transform.INVISIBLE;
        }
        boolean visible = showing ? HudRegistry.shouldRender(element) : HudLayout.isVisible(element);
        return visible ? HudRegistry.getTransform(element, screenWidth(), screenHeight()) : null;
    }

    /** A theme only stands in for a bar that is on screen. What other mods draw for an absent one stays. */
    private static boolean isThemed(String part) {
        return ThemedBars.themeOf(part) != null && VanillaHudElements.isShowing(part);
    }

    private static void open(Draw draw, String part, HudRegistry.Transform transform) {
        // A part drawn inside another one, like the XP level inside the XP bar, moves on its own
        if (!OPEN.isEmpty()) {
            draw.pop();
        }
        // A theme draws the bar itself, and vanilla's icons go off screen
        if (transform != HudRegistry.Transform.INVISIBLE && isThemed(part)) {
            ThemedBars.draw(draw, part, transform);
            transform = HudRegistry.Transform.INVISIBLE;
        }
        Open open = new Open(part, transform, StackedRows.isRow(part) ? StackedRows.getShift(part) : 0);
        open.apply(draw);
        OPEN.push(open);
    }

    /**
     * For hooks that can skip the drawing. False means do not draw the part, and do not call end. Otherwise call end
     * after drawing it.
     */
    public static boolean begin(Draw draw, String part) {
        // Dashboard's own status effects are drawn in place of vanilla's icons
        if (part.equals("status_effects")) {
            StatusEffects.drawHud(draw);
            return false;
        }
        HudElement element = element(part);
        if (element == null) {
            return true;
        }
        HudRegistry.Transform transform = transformFor(element, part);
        if (transform == null) {
            return false;
        }
        open(draw, part, transform);
        return true;
    }

    /** For hooks that can not skip the drawing: a hidden part is drawn off screen. Always pair with end. */
    public static void move(Draw draw, String part) {
        HudElement element = element(part);
        if (element == null) {
            return;
        }
        HudRegistry.Transform transform = transformFor(element, part);
        open(draw, part, transform != null ? transform : HudRegistry.Transform.INVISIBLE);
    }

    /**
     * Sends what another mod draws around a part to wherever the part is. It is left out with a hidden part, and with a
     * themed bar, since it was made for vanilla's icons. Call unfollow after drawing.
     */
    public static void follow(Draw draw, String part) {
        HudElement element = element(part);
        HudRegistry.Transform transform = HudRegistry.Transform.NONE;
        if (element != null) {
            boolean gone = !HudLayout.isVisible(element) || HudRegistry.isHidingContent(element)
                    || isThemed(part);
            transform = gone ? HudRegistry.Transform.INVISIBLE
                    : HudRegistry.getTransform(element, screenWidth(), screenHeight());
        }
        new Open(part, transform, StackedRows.isRow(part) ? StackedRows.getShift(part) : 0).apply(draw);
        following++;
    }

    public static void unfollow(Draw draw) {
        if (following > 0) {
            following--;
            draw.pop();
        }
    }

    /**
     * For after another mod drew the part in place of vanilla. It still counts as showing, a chosen theme is drawn over
     * the replacement, which follow has hidden, and Dashboard's status effects are drawn all the same.
     */
    public static void replaced(Draw draw, String part) {
        if (part.equals("status_effects")) {
            begin(draw, part);
        } else if (VanillaHudElements.isShowing(part)) {
            // Not begin and end for the hotbar, which would add the slot numbers to the other mod's
            if (part.equals("hotbar")) {
                HudElement element = element(part);
                if (element != null) {
                    HudRegistry.shouldRender(element);
                }
            } else if (begin(draw, part)) {
                end(draw, part);
            }
        }
    }

    /** The stack's height after another mod drew a row itself: nothing for a hidden row, one line for a themed one. */
    public static int replacedHeight(String part, int before, int now) {
        HudElement element = element(part);
        if (element == null) {
            return now;
        }
        if (!HudLayout.isVisible(element)) {
            return before;
        }
        int themed = ThemedBars.rowHeight(part);
        return themed >= 0 && VanillaHudElements.isShowing(part) ? before + themed : now;
    }

    /** Ends whatever never got its end, after the whole HUD was drawn. */
    public static void closeAll(Draw draw) {
        while (following > 0) {
            unfollow(draw);
        }
        if (!OPEN.isEmpty()) {
            OPEN.clear();
            draw.pop();
        }
    }

    /** Also closes anything still open inside the part. */
    public static void end(Draw draw, String part) {
        if (OPEN.stream().noneMatch(open -> open.part.equals(part))) {
            return;
        }
        if (part.equals("hotbar")) {
            HotbarNumbers.drawOverItems(draw);
        }
        draw.pop();
        while (!OPEN.pop().part.equals(part)) {
            // Inner parts have no move of their own left to undo
        }
        if (!OPEN.isEmpty()) {
            OPEN.peek().apply(draw);
        }
    }

    /** Where a mouse position on the drawn chat is on the chat vanilla thinks it drew. */
    public static double chatX(double x) {
        HudElement chat = element("chat");
        if (chat == null) {
            return x;
        }
        if (!HudLayout.isVisible(chat)) {
            return -10_000;
        }
        HudBounds from = chat.getDefaultBounds(screenWidth(), screenHeight());
        HudBounds to = HudLayout.getBounds(chat, from, screenWidth(), screenHeight());
        return from.x + (x - to.x) / HudLayout.getScale(chat);
    }

    public static double chatY(double y) {
        HudElement chat = element("chat");
        if (chat == null) {
            return y;
        }
        if (!HudLayout.isVisible(chat)) {
            return -10_000;
        }
        HudBounds from = chat.getDefaultBounds(screenWidth(), screenHeight());
        HudBounds to = HudLayout.getBounds(chat, from, screenWidth(), screenHeight());
        return from.y + (y - to.y) / HudLayout.getScale(chat);
    }
}
