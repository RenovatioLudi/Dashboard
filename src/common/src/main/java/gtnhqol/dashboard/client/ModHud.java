package gtnhqol.dashboard.client;

import gtnhqol.dashboard.hud.HudBounds;
import gtnhqol.dashboard.hud.HudElement;
import gtnhqol.dashboard.hud.HudLayout;
import gtnhqol.dashboard.hud.HudRegistry;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Other mods' HUD. The loaders call begin and end around each part a mod registered, and ModHudMixin reports what is
 * drawn in between. A part's box is the area it drew, so it gets one once it has drawn something.
 */
public final class ModHud {

    /** A part this much of the screen in both directions is an overlay, which stays where it is. */
    private static final float OVERLAY_SHARE = 0.9F;

    private static final class Part {

        private HudElement element;
        /** Where the mod draws it, before the player's move. Null until it has drawn. */
        private HudBounds bounds;
        private boolean overlay;
    }

    /** One part being drawn, and the area its draws have covered, in screen coordinates. */
    private static final class Drawing {

        private final Part part;
        private final HudRegistry.Transform transform;
        private float left = Float.MAX_VALUE;
        private float top = Float.MAX_VALUE;
        private float right = -Float.MAX_VALUE;
        private float bottom = -Float.MAX_VALUE;

        private Drawing(Part part, HudRegistry.Transform transform) {
            this.part = part;
            this.transform = transform;
        }
    }

    private static final Map<String, Part> PARTS = new HashMap<>();
    private static final Deque<Drawing> OPEN = new ArrayDeque<>();
    /** The scissor in force before 26.1, or null. */
    private static HudBounds clip;

    private ModHud() {
    }

    /** A part cancelled after it began never ends. */
    static void frameStart() {
        OPEN.clear();
    }

    /** True while a mod's part is drawing. */
    public static boolean isDrawing() {
        return !OPEN.isEmpty();
    }

    /** Before the mod draws the part with this id, like "jade:overlay". Always pair with end. */
    public static void begin(Draw draw, String id, String modId) {
        Part part = PARTS.computeIfAbsent(id, key -> create(key, modId));
        HudRegistry.Transform transform = HudRegistry.Transform.NONE;
        if (part.bounds != null && !part.overlay) {
            // Hidden parts are drawn off screen, so their box stays known and they can be shown again
            transform = HudLayout.isVisible(part.element) && !HudRegistry.isHidingContent(part.element)
                    ? HudRegistry.getTransform(part.element, Hud.screenWidth(), Hud.screenHeight())
                    : HudRegistry.Transform.INVISIBLE;
        }
        draw.push(transform);
        OPEN.push(new Drawing(part, transform));
    }

    public static void end(Draw draw) {
        Drawing drawing = OPEN.poll();
        if (drawing == null) {
            return;
        }
        draw.pop();
        if (drawing.left > drawing.right) {
            return;
        }
        HudRegistry.Transform transform = drawing.transform;
        float left = (drawing.left - transform.x) / transform.scale - transform.backX;
        float top = (drawing.top - transform.y) / transform.scale - transform.backY;
        float right = (drawing.right - transform.x) / transform.scale - transform.backX;
        float bottom = (drawing.bottom - transform.y) / transform.scale - transform.backY;
        Part part = drawing.part;
        part.overlay = right - left >= Hud.screenWidth() * OVERLAY_SHARE
                && bottom - top >= Hud.screenHeight() * OVERLAY_SHARE;
        // A little off, so that a moved part doesn't grow from rounding
        int x = (int) Math.floor(left + 0.01F);
        int y = (int) Math.floor(top + 0.01F);
        part.bounds = new HudBounds(x, y, (int) Math.ceil(right - 0.01F) - x, (int) Math.ceil(bottom - 0.01F) - y);
        if (!part.overlay) {
            part.element.markRendered();
        }
    }

    /** An area the open part drew, in screen coordinates. */
    public static void drawn(float x0, float y0, float x1, float y1) {
        Drawing drawing = OPEN.peek();
        if (drawing == null) {
            return;
        }
        float left = Math.min(x0, x1);
        float top = Math.min(y0, y1);
        float right = Math.max(x0, x1);
        float bottom = Math.max(y0, y1);
        if (clip != null) {
            left = Math.max(left, clip.x);
            top = Math.max(top, clip.y);
            right = Math.min(right, clip.x + clip.width);
            bottom = Math.min(bottom, clip.y + clip.height);
            if (left >= right || top >= bottom) {
                return;
            }
        }
        drawing.left = Math.min(drawing.left, left);
        drawing.top = Math.min(drawing.top, top);
        drawing.right = Math.max(drawing.right, right);
        drawing.bottom = Math.max(drawing.bottom, bottom);
    }

    public static void clip(HudBounds area) {
        clip = area;
    }

    /** Where the open part's move takes a corner of a box the mod asked for, like a scissor. */
    public static int movedX(int x) {
        Drawing drawing = OPEN.peek();
        if (drawing == null) {
            return x;
        }
        HudRegistry.Transform transform = drawing.transform;
        return Math.round(transform.x + transform.scale * (x + transform.backX));
    }

    public static int movedY(int y) {
        Drawing drawing = OPEN.peek();
        if (drawing == null) {
            return y;
        }
        HudRegistry.Transform transform = drawing.transform;
        return Math.round(transform.y + transform.scale * (y + transform.backY));
    }

    private static Part create(String id, String modId) {
        Part part = new Part();
        String name = name(id);
        part.element = new HudElement(id, (width, height) -> part.bounds != null ? part.bounds
                : new HudBounds(0, 0, 0, 0))
                .setModId(modId)
                .setDisplayName(() -> name)
                .setActiveCheck(() -> part.bounds != null && !part.overlay);
        HudRegistry.register(part.element);
        return part;
    }

    /** "jade:block_overlay" shows as "Block Overlay". */
    private static String name(String id) {
        StringBuilder name = new StringBuilder();
        for (String word : id.substring(id.indexOf(':') + 1).split("[_/.\\- ]+")) {
            if (word.isEmpty()) {
                continue;
            }
            if (name.length() > 0) {
                name.append(' ');
            }
            name.append(word.equals("hud") ? "HUD"
                    : word.substring(0, 1).toUpperCase(Locale.ROOT) + word.substring(1));
        }
        return name.length() > 0 ? name.toString() : id;
    }
}
