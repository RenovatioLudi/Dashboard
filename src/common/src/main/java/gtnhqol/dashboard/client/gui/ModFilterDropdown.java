package gtnhqol.dashboard.client.gui;

import gtnhqol.dashboard.client.Colors;
import gtnhqol.dashboard.client.Compat;
import gtnhqol.dashboard.client.Draw;
import gtnhqol.dashboard.client.Icons;
import gtnhqol.dashboard.hud.EditorModFilter;
import gtnhqol.dashboard.hud.HudElement;
import gtnhqol.dashboard.hud.HudRegistry;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The HUD editor's mod list, with a tick box per mod that shows or leaves out its elements in the editor. */
final class ModFilterDropdown extends ScrollingDropdown {

    private static final int BOX_GAP = 3;

    private static final Comparator<Entry> ORDER = Comparator
            .comparingInt((Entry entry) -> EditorModFilter.getModRank(entry.key))
            .thenComparing(entry -> entry.name, String.CASE_INSENSITIVE_ORDER);

    private final DashboardScreen screen;
    private final List<Entry> entries = new ArrayList<>();
    private final int width;

    ModFilterDropdown(DashboardScreen screen) {
        this.screen = screen;
        Map<String, String> names = new LinkedHashMap<>();
        for (HudElement element : HudRegistry.getElements()) {
            names.putIfAbsent(EditorModFilter.getModKey(element), element.getDisplayModName());
        }
        int nameWidth = 0;
        for (Map.Entry<String, String> mod : names.entrySet()) {
            entries.add(new Entry(mod.getKey(), mod.getValue()));
            nameWidth = Math.max(nameWidth, Draw.font().width(mod.getValue()));
        }
        entries.sort(ORDER);
        width = PADDING * 2 + Icons.SMALL_SIZE + BOX_GAP + nameWidth;
    }

    @Override
    int getRowCount() {
        return entries.size();
    }

    @Override
    int getRowsWidth() {
        return width;
    }

    @Override
    void drawRow(Draw draw, int row, int rowX, int rowY, boolean hovered) {
        Entry entry = entries.get(row);
        boolean shown = EditorModFilter.isShown(entry.key);
        Icons.drawSmall(draw, shown ? Icons.SMALL_TICK_BOX_TICKED : Icons.SMALL_TICK_BOX, rowX, rowY,
                hovered ? Colors.BUTTON_TEXT_HOVERED : Colors.BUTTON_TEXT);
        int textColor = shown ? Colors.TEXT : Colors.TEXT_STATE;
        int textY = rowY + (ROW_HEIGHT - Draw.font().lineHeight) / 2 + 1;
        draw.textShadow(entry.name, rowX + Icons.SMALL_SIZE + BOX_GAP, textY, textColor);
    }

    /** Ticks or unticks the mod, Ctrl+click all the others. Any mouse button. */
    @Override
    void clickRow(int row, int mouseButton) {
        String key = entries.get(row).key;
        if (screen.control()) {
            setOthersOpposite(key);
        } else {
            EditorModFilter.setShown(Collections.singleton(key), !EditorModFilter.isShown(key));
        }
        Compat.playClick();
    }

    /**
     * Gives every other mod the opposite of this mod's state, like showing only this one. If they all have it already,
     * gives them this mod's state back, so a second Ctrl+click undoes the first.
     */
    private void setOthersOpposite(String key) {
        boolean shown = EditorModFilter.isShown(key);
        List<String> others = new ArrayList<>();
        boolean allOpposite = true;
        for (Entry entry : entries) {
            if (!entry.key.equals(key)) {
                others.add(entry.key);
                allOpposite &= EditorModFilter.isShown(entry.key) != shown;
            }
        }
        EditorModFilter.setShown(others, allOpposite ? shown : !shown);
    }

    private static final class Entry {

        private final String key;
        private final String name;

        private Entry(String key, String name) {
            this.key = key;
            this.name = name;
        }
    }
}
