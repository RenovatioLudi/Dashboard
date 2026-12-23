package gtnhqol.dashboard.hud;

import java.util.HashMap;
import java.util.Map;

/**
 * A see-through background for elements that allow it, changed with the see-through key and scroll in the editor and
 * saved with the layout. The element's own drawing reads it with {@link #get}.
 */
public final class ElementOpacity {

    public static final int STEP = 5;
    private static final int MAX_PERCENT = 100;
    private static final Map<String, Integer> DEFAULT_PERCENTS = new HashMap<>();

    private ElementOpacity() {
    }

    public static void allow(HudElement element, int defaultPercent) {
        DEFAULT_PERCENTS.put(element.getId(), defaultPercent);
    }

    public static boolean isAllowed(HudElement element) {
        return DEFAULT_PERCENTS.containsKey(element.getId());
    }

    public static int getPercent(HudElement element) {
        Integer saved = HudLayout.getOpacity(element);
        return saved != null ? saved : DEFAULT_PERCENTS.getOrDefault(element.getId(), MAX_PERCENT);
    }

    /** From 0 for an invisible background to 1 for a solid one. */
    public static float get(HudElement element) {
        return getPercent(element) / (float) MAX_PERCENT;
    }

    /** The element's default is saved as nothing, so untouched elements stay out of the layout file. */
    public static void change(HudElement element, int steps) {
        int percent = Math.max(0, Math.min(MAX_PERCENT, getPercent(element) + steps * STEP));
        HudLayout.setOpacity(element,
                Integer.valueOf(percent).equals(DEFAULT_PERCENTS.get(element.getId())) ? null : percent);
    }

    public static void reset(HudElement element) {
        HudLayout.setOpacity(element, null);
    }
}
