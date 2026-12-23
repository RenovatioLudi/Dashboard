package gtnhqol.dashboard.client.gui;

import gtnhqol.dashboard.client.Colors;
import gtnhqol.dashboard.client.Compat;
import gtnhqol.dashboard.client.Draw;
import gtnhqol.dashboard.client.Icons;
import gtnhqol.dashboard.hud.EditorModFilter;
import gtnhqol.dashboard.hud.HudBounds;
import gtnhqol.dashboard.hud.HudElement;
import gtnhqol.dashboard.hud.HudLayout;
import gtnhqol.dashboard.hud.HudRegistry;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

/** The HUD editor's list of elements, under a heading per mod, for finding hidden, small or covered ones. */
final class ElementListDropdown extends ScrollingDropdown {

    private static final int INDENT = 6;
    private static final int ICON_GAP = 3;

    private static final Comparator<HudElement> ORDER = Comparator
            .comparingInt((HudElement element) -> EditorModFilter.getModRank(EditorModFilter.getModKey(element)))
            .thenComparing(HudElement::getDisplayModName, String.CASE_INSENSITIVE_ORDER)
            .thenComparing(HudElement::getDisplayName, String.CASE_INSENSITIVE_ORDER);

    private static final int SEARCH_HEIGHT = 14;
    private static final int SEARCH_GAP = 2;
    private static final int MIN_WIDTH = 100;

    private final DashboardScreen screen;
    private final List<HudElement> elements = new ArrayList<>();
    /** The elements matching the search, a mod heading where the element is null. */
    private final List<Row> rows = new ArrayList<>();
    private final Consumer<HudElement> grab;
    private final EditBox search;
    private int width;

    /** Grab is called with the element left-clicked in the list, to pick it up. */
    ElementListDropdown(DashboardScreen screen, Consumer<HudElement> grab) {
        this.screen = screen;
        this.grab = grab;
        search = new EditBox(Draw.font(), 0, 0, 100, SEARCH_HEIGHT, Component.empty());
        search.setMaxLength(50);
        search.setResponder(text -> updateRows());
    }

    /** After the search box was clicked. Every key goes to it then. */
    boolean isTyping() {
        return isOpen() && search.isFocused();
    }

    void keyTyped() {
        screen.keyWidget(search);
    }

    void charTyped() {
        screen.typeWidget(search);
    }

    //#if 1.20.1
    void tick() {
        search.tick();
    }
    //#endif

    /** The element on the row under the mouse, null over headings or outside the list. */
    HudElement getElementAt(int mouseX, int mouseY) {
        int row = getRowAt(mouseX, mouseY);
        return row >= 0 ? rows.get(row).element : null;
    }

    /** The same elements as the editor shows, with an empty search. As wide as all of them, so typing keeps it. */
    @Override
    void onOpen() {
        elements.clear();
        int textWidth = 0;
        for (HudElement element : HudRegistry.getElements()) {
            if (EditorModFilter.isInEditor(element)) {
                elements.add(element);
                textWidth = Math.max(textWidth, Draw.font().width(element.getDisplayModName()));
                textWidth = Math.max(textWidth, INDENT + Draw.font().width(element.getDisplayName()));
            }
        }
        elements.sort(ORDER);
        width = Math.max(MIN_WIDTH, PADDING * 2 + textWidth + ICON_GAP + Icons.SMALL_SIZE * 2);
        search.setWidth(width - PADDING * 2);
        search.setValue("");
        search.setFocused(false);
        updateRows();
    }

    /** Matches the element's name or its mod's name, ignoring case. Starts at the top, where the best matches are. */
    private void updateRows() {
        String query = search.getValue().trim().toLowerCase(Locale.ROOT);
        rows.clear();
        scrollToTop();
        String lastModKey = null;
        for (HudElement element : elements) {
            if (!query.isEmpty() && !contains(element.getDisplayName(), query)
                    && !contains(element.getDisplayModName(), query)) {
                continue;
            }
            String modKey = EditorModFilter.getModKey(element);
            if (!modKey.equals(lastModKey)) {
                lastModKey = modKey;
                rows.add(new Row(null, element.getDisplayModName()));
            }
            rows.add(new Row(element, element.getDisplayName()));
        }
    }

    private static boolean contains(String text, String lowerCaseQuery) {
        return text.toLowerCase(Locale.ROOT).contains(lowerCaseQuery);
    }

    /** Clicking the search box starts typing, right-clicking it also empties it. Clicking elsewhere stops typing. */
    @Override
    void clickTop(int mouseX, int mouseY, int mouseButton) {
        boolean overSearch = new HudBounds(search.getX(), search.getY(), search.getWidth(), SEARCH_HEIGHT)
                .contains(mouseX, mouseY);
        if (screen.isRight(mouseButton) && overSearch) {
            search.setValue("");
            search.setFocused(true);
        } else if (overSearch) {
            screen.clickWidget(search);
        } else {
            search.setFocused(false);
        }
    }

    @Override
    int getTopHeight() {
        return rows.isEmpty() ? SEARCH_HEIGHT : SEARCH_HEIGHT + SEARCH_GAP;
    }

    @Override
    void drawTop(Draw draw, int topX, int topY, int mouseX, int mouseY, float partialTick) {
        search.setX(topX);
        search.setY(topY);
        DashboardScreen.renderWidget(draw, search, mouseX, mouseY, partialTick);
        if (!search.isFocused() && search.getValue().isEmpty()) {
            draw.textShadow(Compat.translate("dashboard.search.hint"), topX + 4,
                    topY + (SEARCH_HEIGHT - Draw.font().lineHeight) / 2 + 1, Colors.TEXT_STATE);
        }
    }

    @Override
    int getRowCount() {
        return rows.size();
    }

    @Override
    int getRowsWidth() {
        return width;
    }

    @Override
    boolean isClickable(int row) {
        return rows.get(row).element != null;
    }

    @Override
    void drawRow(Draw draw, int row, int rowX, int rowY, boolean hovered) {
        Row entry = rows.get(row);
        int textY = rowY + (ROW_HEIGHT - Draw.font().lineHeight) / 2 + 1;
        if (entry.element == null) {
            draw.fill(rowX - PADDING, rowY, rowX - PADDING + width, rowY + ROW_HEIGHT, Colors.SECTION_HEADER);
            draw.textShadow(entry.text, rowX, textY, Colors.TEXT);
            return;
        }
        int textColor = HudLayout.isVisible(entry.element) ? Colors.TEXT : Colors.TEXT_STATE;
        draw.textShadow(entry.text, rowX + INDENT, textY, textColor);
        GuiHudEditor.drawStateIcons(draw, entry.element, rowX - PADDING + width - PADDING, rowY + 1);
    }

    /** Left-click picks the element up, right-click shows or hides it, like on its box. Locked ones stay. */
    @Override
    void clickRow(int row, int mouseButton) {
        HudElement element = rows.get(row).element;
        if (HudLayout.isLocked(element)) {
            return;
        }
        if (screen.isLeft(mouseButton)) {
            close();
            grab.accept(element);
        } else if (screen.isRight(mouseButton)) {
            HudLayout.setVisible(element, !HudLayout.isVisible(element));
            Compat.playClick();
        }
    }

    private static final class Row {

        private final HudElement element;
        private final String text;

        private Row(HudElement element, String text) {
            this.element = element;
            this.text = text;
        }
    }
}
