package gtnhqol.dashboard.client;

import gtnhqol.dashboard.hud.HudBounds;
import gtnhqol.dashboard.hud.HudElement;
import gtnhqol.dashboard.hud.HudLayout;
import gtnhqol.dashboard.hud.HudRegistry;
import gtnhqol.dashboard.hud.SeenParts;
import gtnhqol.dashboard.hud.StackedRows;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Other mods' HUD. The loaders call begin and end around each part a mod registered, and ModHudMixin reports what is
 * drawn in between. A part's box is the area it drew, so it gets one once it has drawn something. Parts seen before
 * are listed from the start, with the box they had then, see SeenParts.
 */
public final class ModHud {

    /** A part this much of the screen in both directions is an overlay, which stays where it is. */
    private static final float OVERLAY_SHARE = 0.9F;

    /** Layers a mod draws over a vanilla part. They go where that part goes instead of getting a box. */
    private static final Map<String, String> ADD_ONS = Map.of(
            "appleskin:health_restored", StackedRows.HEALTH,
            "appleskin:hunger_restored", StackedRows.FOOD,
            "appleskin:saturation_level", StackedRows.FOOD,
            "appleskin:exhaustion_level", StackedRows.FOOD);

    private static final class Part {

        private final String id;
        private final String modId;
        /** Null until it has drawn, so that a layer which never draws stays out of the editor's lists. */
        private HudElement element;
        /** Where the mod draws it, before the player's move. Null until it has drawn. */
        private HudBounds bounds;
        /** The screen's size when bounds was measured. */
        private int screenWidth;
        private int screenHeight;
        private boolean overlay;
        /** The box saved last time, until the part draws. */
        private SeenParts.Seen seen;

        private Part(String id, String modId) {
            this.id = id;
            this.modId = modId;
        }

        private HudBounds boundsOn(int screenWidth, int screenHeight) {
            return bounds == null && seen != null ? seen.boundsOn(screenWidth, screenHeight) : bounds;
        }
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
    /** What SeenParts holds, kept up to date. Also has parts of mods that aren't installed now. */
    private static Map<String, SeenParts.Seen> saved = new LinkedHashMap<>();
    /** Whether the movement below has reached the pending picture-in-picture draw. */
    private static boolean pipMoved;
    private static Predicate<String> installed = id -> true;
    private static final Deque<Drawing> OPEN = new ArrayDeque<>();
    /** The scissor in force before 26.1, or null. */
    private static HudBounds clip;

    private ModHud() {
    }

    /** A part cancelled after it began never ends. */
    static void frameStart() {
        OPEN.clear();
        pipMoved = false;
    }

    /** Lists the parts seen before whose mod is installed. */
    public static void restore(Predicate<String> isInstalled) {
        installed = isInstalled;
        saved = SeenParts.load();
        saved.forEach((id, seen) -> {
            // A layer whose namespace isn't its mod's id can't be checked, so it is always listed again
            if (!seen.isMod || installed.test(seen.mod)) {
                Part part = PARTS.computeIfAbsent(id, key -> new Part(key, seen.mod));
                part.seen = seen;
                register(part);
            }
        });
    }

    /** Saves the parts' boxes as they are now. */
    public static void save() {
        for (Part part : PARTS.values()) {
            if (part.bounds != null && !part.overlay) {
                SeenParts.Seen seen = new SeenParts.Seen();
                seen.mod = part.modId;
                seen.x = part.bounds.x;
                seen.y = part.bounds.y;
                seen.width = part.bounds.width;
                seen.height = part.bounds.height;
                seen.screenWidth = part.screenWidth;
                seen.screenHeight = part.screenHeight;
                seen.isMod = installed.test(part.modId);
                saved.put(part.id, seen);
            }
        }
        if (!saved.isEmpty()) {
            SeenParts.save(saved);
        }
    }

    /** True while the part with this id is drawing. */
    public static boolean isOpen(String id) {
        for (Drawing drawing : OPEN) {
            if (drawing.part.id.equals(id)) {
                return true;
            }
        }
        return false;
    }

    /** Ends whatever never got its end, after the whole HUD was drawn. */
    public static void closeAll(Draw draw) {
        while (OPEN.poll() != null) {
            draw.pop();
        }
    }

    /** The vanilla part that the layer with this id draws over, or null. */
    public static String partUnder(String id) {
        return ADD_ONS.get(id);
    }

    /** True while a mod's part is drawing. */
    public static boolean isDrawing() {
        return !OPEN.isEmpty();
    }

    /** Before the mod draws the part with this id, like "jade:overlay". Always pair with end. */
    public static void begin(Draw draw, String id, String modId) {
        Part part = PARTS.computeIfAbsent(id, key -> new Part(key, modId));
        HudRegistry.Transform transform = HudRegistry.Transform.NONE;
        if (part.boundsOn(Hud.screenWidth(), Hud.screenHeight()) != null && !part.overlay) {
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
        part.screenWidth = Hud.screenWidth();
        part.screenHeight = Hud.screenHeight();
        part.overlay = right - left >= Hud.screenWidth() * OVERLAY_SHARE
                && bottom - top >= Hud.screenHeight() * OVERLAY_SHARE;
        // A little off, so that a moved part doesn't grow from rounding
        int x = (int) Math.floor(left + 0.01F);
        int y = (int) Math.floor(top + 0.01F);
        part.bounds = new HudBounds(x, y, (int) Math.ceil(right - 0.01F) - x, (int) Math.ceil(bottom - 0.01F) - y);
        if (!part.overlay) {
            if (part.element == null) {
                register(part);
            }
            part.element.markRendered();
            if (!saved.containsKey(part.id)) {
                save();
            }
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

    /** A rectangle drawn through a pose, which may turn it: the box around its four corners. */
    public static void drawn(Matrix4f pose, float x0, float y0, float x1, float y1) {
        float left = Float.MAX_VALUE;
        float top = Float.MAX_VALUE;
        float right = -Float.MAX_VALUE;
        float bottom = -Float.MAX_VALUE;
        Vector3f corner = new Vector3f();
        for (int i = 0; i < 4; i++) {
            pose.transformPosition(i < 2 ? x0 : x1, i % 2 == 0 ? y0 : y1, 0, corner);
            left = Math.min(left, corner.x);
            top = Math.min(top, corner.y);
            right = Math.max(right, corner.x);
            bottom = Math.max(bottom, corner.y);
        }
        drawn(left, top, right, bottom);
    }

    public static void clip(HudBounds area) {
        clip = area;
    }

    /** A vanilla 3D model draw inside the open part is about to be sent to where the part is. */
    public static void movingModel() {
        pipMoved = isDrawing();
    }

    /** Whether movingModel was called for the model being added. Other models don't move, so they aren't measured. */
    public static boolean takeMovedModel() {
        boolean moved = pipMoved;
        pipMoved = false;
        return moved;
    }

    /** How much the open part is resized. */
    public static float movedScale(float scale) {
        Drawing drawing = OPEN.peek();
        return drawing == null ? scale : scale * drawing.transform.scale;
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

    private static void register(Part part) {
        String name = name(part.id);
        part.element = new HudElement(part.id, part::boundsOn)
                .setModId(part.modId)
                .setDisplayName(() -> name)
                .setActiveCheck(() -> !part.overlay);
        HudRegistry.register(part.element);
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
