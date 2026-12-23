package gtnhqol.dashboard.hud;

import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Which mods' elements the HUD editor shows. Only Minecraft and Dashboard at first, so the editor starts tidy, and
 * players tick the mods they want to arrange. Left out mods' HUD still shows in game.
 */
public final class EditorModFilter {

    private static final String MINECRAFT = "minecraft";
    private static final Set<String> SHOWN = new HashSet<>();
    private static String[] parsedList;

    private EditorModFilter() {
    }

    /** Lower case, since mod ids are matched ignoring case. */
    public static String getModKey(HudElement element) {
        return element.getModId().toLowerCase(Locale.ROOT);
    }

    /** Minecraft and Dashboard first in the editor's lists, then the rest. */
    public static int getModRank(String modKey) {
        if (modKey.equals(MINECRAFT)) {
            return 0;
        }
        return modKey.equals("dashboard") ? 1 : 2;
    }

    public static boolean isShown(HudElement element) {
        return isShown(getModKey(element));
    }

    public static boolean isInEditor(HudElement element) {
        return element.isActive() && isShown(element);
    }

    public static boolean isShown(String modKey) {
        return getShown().contains(modKey);
    }

    /** Several mods at once, so the config is saved once. */
    public static void setShown(Collection<String> modKeys, boolean shown) {
        Set<String> shownMods = new HashSet<>(getShown());
        if (shown) {
            shownMods.addAll(modKeys);
        } else {
            shownMods.removeAll(modKeys);
        }
        DashboardConfig.get().shownEditorMods = shownMods.toArray(new String[0]);
        DashboardConfig.save();
    }

    private static Set<String> getShown() {
        String[] list = DashboardConfig.get().shownEditorMods;
        if (list != parsedList) {
            parsedList = list;
            SHOWN.clear();
            Arrays.stream(list).forEach(id -> SHOWN.add(id.trim().toLowerCase(Locale.ROOT)));
        }
        return SHOWN;
    }
}
