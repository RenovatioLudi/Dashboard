package gtnhqol.dashboard.hud;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Every element the editor knows, and whether and where each one is drawn. */
public final class HudRegistry {

    /** Draws everything off screen, for content that has to be drawn but not seen. */
    private static final float OFF_SCREEN = 100_000;

    /** A move and resize to apply to an element's drawing: translate(x, y), scale, translate(backX, backY). */
    public static final class Transform {

        public static final Transform NONE = new Transform(0, 0, 1, 0, 0);
        public static final Transform INVISIBLE = new Transform(OFF_SCREEN, OFF_SCREEN, 1, 0, 0);

        public final float x;
        public final float y;
        public final float scale;
        public final float backX;
        public final float backY;

        public Transform(float x, float y, float scale, float backX, float backY) {
            this.x = x;
            this.y = y;
            this.scale = scale;
            this.backX = backX;
            this.backY = backY;
        }
    }

    private static final Map<String, HudElement> ELEMENTS = new LinkedHashMap<>();
    private static final Collection<HudElement> ELEMENTS_VIEW = Collections.unmodifiableCollection(ELEMENTS.values());
    private static final List<Runnable> LAYOUT_LISTENERS = new ArrayList<>();

    private static boolean drawingPreview;

    private HudRegistry() {
    }

    public static HudElement register(HudElement element) {
        if (ELEMENTS.putIfAbsent(element.getId(), element) != null) {
            throw new IllegalArgumentException("HUD element " + element.getId() + " is already registered");
        }
        return element;
    }

    public static Collection<HudElement> getElements() {
        return ELEMENTS_VIEW;
    }

    /** Null if no element with this id is registered. */
    public static HudElement getElement(String id) {
        return ELEMENTS.get(id);
    }

    /** For tests. */
    static void clear() {
        ELEMENTS.clear();
    }

    public static void addLayoutListener(Runnable listener) {
        LAYOUT_LISTENERS.add(listener);
    }

    static void notifyLayoutChanged() {
        for (Runnable listener : LAYOUT_LISTENERS) {
            listener.run();
        }
    }

    /**
     * In the editor, the element's own drawing is left out when Preview is turned off or its mod is unticked in the
     * Mods list, so only its box is shown, or nothing.
     */
    public static boolean isHidingContent(HudElement element) {
        return !drawingPreview && HudEnv.editorOpen.getAsBoolean()
            && (!DashboardConfig.get().showPreview || !EditorModFilter.isShown(element));
    }

    /** Call when the element is about to draw. False if it should not be drawn. */
    public static boolean shouldRender(HudElement element) {
        if (!element.isActive()) {
            return false;
        }
        if (!drawingPreview) {
            element.markRendered();
        }
        return HudLayout.isVisible(element) && !isHidingContent(element);
    }

    /** True while a sample is being drawn, which does not count as the element showing. */
    public static void setDrawingPreview(boolean drawing) {
        drawingPreview = drawing;
    }

    /** From the element's default position and size to the player's. */
    public static Transform getTransform(HudElement element, int screenWidth, int screenHeight) {
        HudBounds defaultBounds = element.getDefaultBounds(screenWidth, screenHeight);
        HudBounds bounds = HudLayout.getBounds(element, defaultBounds, screenWidth, screenHeight);
        float scale = HudLayout.getScale(element);
        if (bounds == defaultBounds && scale == 1) {
            return Transform.NONE;
        }
        if (scale == 1) {
            return new Transform(bounds.x - defaultBounds.x, bounds.y - defaultBounds.y, 1, 0, 0);
        }
        return new Transform(bounds.x, bounds.y, scale, -defaultBounds.x, -defaultBounds.y);
    }
}
