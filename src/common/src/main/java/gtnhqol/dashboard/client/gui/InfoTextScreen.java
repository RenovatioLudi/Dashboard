package gtnhqol.dashboard.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import gtnhqol.dashboard.client.Colors;
import gtnhqol.dashboard.client.Compat;
import gtnhqol.dashboard.client.Draw;
import gtnhqol.dashboard.client.GuiHelpers;
import gtnhqol.dashboard.client.Icons;
import gtnhqol.dashboard.client.infotext.IgiImport;
import gtnhqol.dashboard.client.infotext.InfoTextElements;
import gtnhqol.dashboard.hud.HudBounds;
import gtnhqol.dashboard.hud.HudLayout;
import gtnhqol.dashboard.infotext.InfoTextBlock;
import gtnhqol.dashboard.infotext.InfoTextHistory;
import gtnhqol.dashboard.infotext.InfoTextRows;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Writes the active layout's Info Text: blocks on the left, the chosen block's lines on the right, its preview below.
 */
public final class InfoTextScreen extends DashboardScreen {

    private static final int TITLE_Y = 8;
    private static final int TOP = 28;
    private static final int MARGIN = 10;
    private static final int GAP = 6;
    private static final int ROW_HEIGHT = GuiHelpers.BUTTON_HEIGHT + 3;
    private static final int BLOCK_LIST_WIDTH = 110;
    private static final int ALIGN_WIDTH = 80;
    private static final int SMALL_BUTTON = 20;
    private static final int LABEL_PADDING = 6;
    private static final int PREVIEW_PADDING = 4;
    private static final int BOTTOM_HEIGHT = 30;
    private static final int BOTTOM_BUTTON_WIDTH = 100;
    /** Per if a row sits inside, in the Expanded view. */
    private static final int INDENT = 12;
    private static final int BACKGROUND_TOP = 0xC0101010;
    private static final int BACKGROUND_BOTTOM = 0xD0101010;
    // Limits
    private static final int MAX_LENGTH = 10000;
    private static final int MAX_NAME_LENGTH = 32;
    private static final int MAX_LINES = 100;
    private static final int MAX_BLOCKS = 20;
    private static final Panel[] PANELS = Panel.values();

    private static boolean expandedView;
    private static boolean previewShown = true;
    private static boolean syntaxHighlight = true;

    private final Screen parent;
    private final List<Entry> buttons = new ArrayList<>();
    private final List<RowField> rowFields = new ArrayList<>();
    private final List<List<String>> lineRows = new ArrayList<>();
    private final Map<String, InfoTextHistory> histories = new HashMap<>();
    private boolean typedSinceSplit;
    private Map<String, InfoTextBlock> blocks;
    private List<String> blockIds = new ArrayList<>();
    private String selectedId;
    /** Only while renaming, in place of the block's title. */
    private InfoTextField nameField;
    private boolean renaming;
    private String shownTitle;
    private final Scrollbar blocksScrollbar = new Scrollbar();
    private final Scrollbar linesScrollbar = new Scrollbar();
    private int shownFirstBlock;
    private int shownFirstRow;
    private int shownFirstLine;
    private boolean showSelectedBlock;
    /** The other layouts' blocks while one is picked to copy, else null. */
    private List<CopySource> copySources;
    private String message;
    private boolean messageFailed;
    private String shownMessage;
    private HudBounds messageBounds;
    private int rightX;
    private int rightWidth;
    private int separatorX;
    private int viewSeparatorX;
    private int previewTop;
    private int previewLines;
    private int previewWidth;
    /** Null while closed, then the preview takes the whole width. */
    private Panel openPanel = Panel.TAGS;
    private InfoTextTagsBox tagsBox;
    private InfoTextPresetsBox presetsBox;
    private InfoTextColorGrid colorGrid;
    private boolean colorGridShown;
    private int focusLine = -1;
    private boolean rebuildNeeded;
    /** Kept through rebuilds, since the click that starts the hold causes one. */
    private final HoldButton removeHold = new HoldButton();
    private Entry removeEntry;
    private int dragX;

    public InfoTextScreen(Screen parent) {
        this.parent = parent;
    }

    /** The text in gray, a line per line break. */
    static void addGrayLines(List<String> lines, String text) {
        for (String line : text.split("\n")) {
            lines.add("§7" + line);
        }
    }

    @Override
    protected void init() {
        build();
    }

    /** Makes the buttons and boxes again, keeping what is being typed in, the cursor and the selection. */
    private void build() {
        RowField focused = getFocusedField();
        int keptLine = focusLine >= 0 ? focusLine : focused != null ? focused.line : -1;
        int keptRow = focusLine < 0 && focused != null ? focused.row : 0;
        // Counted in the whole line, since its rows can be cut differently after the rebuild
        int keptCursor = -1;
        int keptSelection = -1;
        if (focusLine < 0 && focused != null) {
            int rowStart = getRowStart(focused.line, focused.row);
            keptCursor = rowStart + focused.box.getCursor();
            keptSelection = rowStart + focused.box.getSelectionEnd();
        }
        String typedName = nameField != null ? nameField.getText() : null;
        buttons.clear();
        rowFields.clear();
        nameField = null;
        colorGridShown = false;
        blocks = HudLayout.getInfoTextBlocks();
        if (selectedId == null || !blocks.containsKey(selectedId)) {
            selectedId = blocks.isEmpty() ? null : blocks.keySet().iterator().next();
        }

        // The block buttons stay at the bottom, the list grows down towards them, then scrolls
        int removeBlockY = height - BOTTOM_HEIGHT - GuiHelpers.BUTTON_HEIGHT;
        int newBlockY = removeBlockY - ROW_HEIGHT;
        int importY = newBlockY - ROW_HEIGHT;
        int copyY = importY - ROW_HEIGHT;
        int roomForBlocks = copyY - GAP - TOP + ROW_HEIGHT - GuiHelpers.BUTTON_HEIGHT;
        boolean copying = copySources != null;
        int listSize = copying ? copySources.size() : blocks.size();
        int visibleBlocks = Math.min(listSize, Math.max(1, roomForBlocks / ROW_HEIGHT));
        blocksScrollbar.place(MARGIN + BLOCK_LIST_WIDTH - Scrollbar.WIDTH, TOP,
                visibleBlocks * ROW_HEIGHT - (ROW_HEIGHT - GuiHelpers.BUTTON_HEIGHT), listSize, visibleBlocks);
        blockIds = new ArrayList<>(blocks.keySet());
        if (showSelectedBlock && !copying) {
            blocksScrollbar.scrollTo(blockIds.indexOf(selectedId));
            showSelectedBlock = false;
        }
        shownFirstBlock = blocksScrollbar.getFirst();
        int blockWidth = BLOCK_LIST_WIDTH - (blocksScrollbar.isNeeded() ? Scrollbar.WIDTH + 2 : 0);
        int y = TOP;
        for (int index = shownFirstBlock; index < shownFirstBlock + visibleBlocks; index++) {
            CopySource source = copying ? copySources.get(index) : null;
            String id = copying ? null : blockIds.get(index);
            String name = copying ? Compat.translate("dashboard.info_text.copy.entry", source.layout(), source.name())
                    : getBlockName(id);
            Entry entry = addButton(MARGIN, y, blockWidth, name, wasRenaming -> {
                if (source != null) {
                    copyBlock(source);
                } else {
                    selectedId = id;
                    linesScrollbar.scrollToTop();
                }
            });
            entry.widget.active = copying || !id.equals(selectedId);
            entry.tooltip = () -> CustomizeScreen.fitToWidth(name, blockWidth - LABEL_PADDING * 2).equals(name) ? null
                    : new ArrayList<>(List.of(name));
            y += ROW_HEIGHT;
        }
        Entry layout = addButton(MARGIN, (TOP - GuiHelpers.BUTTON_HEIGHT) / 2, BLOCK_LIST_WIDTH,
                Compat.translate("dashboard.info_text.layout", HudLayout.getActiveLayout(), HudLayout.LAYOUT_COUNT),
                wasRenaming -> switchLayout());
        layout.tooltip = () -> titledTooltip("layout");
        boolean hasRoom = blocks.size() < MAX_BLOCKS;
        Entry copy = addButton(MARGIN, copyY, BLOCK_LIST_WIDTH, translate(copying ? "copy.cancel" : "copy"),
                wasRenaming -> toggleCopying());
        copy.widget.active = copying || hasRoom;
        copy.tooltip = () -> copySources == null ? titledTooltip("copy") : null;
        Entry imports = addButton(MARGIN, importY, BLOCK_LIST_WIDTH, translate("import"), wasRenaming -> importIgi());
        imports.widget.active = hasRoom && !copying;
        imports.tooltip = () -> titledTooltip("import");
        addButton(MARGIN, newBlockY, BLOCK_LIST_WIDTH, translate("new_block"), wasRenaming -> addBlock())
                .widget.active = hasRoom && !copying;
        removeEntry = addButton(MARGIN, removeBlockY, BLOCK_LIST_WIDTH, translate("remove_block"),
                wasRenaming -> removeBlock());
        removeEntry.widget.active = selectedId != null && !copying;
        // Not while held, since it would cover the button filling up
        removeEntry.tooltip = () -> removeHold.isHeld() ? null : titledTooltip("remove_block");
        String done = Compat.translate("dashboard.editor.button.done");
        int doneWidth = getButtonWidth(done, BOTTOM_BUTTON_WIDTH);
        addButton(width / 2 - doneWidth / 2,
                height - BOTTOM_HEIGHT + (BOTTOM_HEIGHT - GuiHelpers.BUTTON_HEIGHT) / 2, doneWidth, done,
                wasRenaming -> onClose());

        int messageWidth = width / 2 - doneWidth / 2 - GAP - MARGIN;
        messageBounds = new HudBounds(MARGIN, height - BOTTOM_HEIGHT, messageWidth, BOTTOM_HEIGHT);
        shownMessage = message != null ? CustomizeScreen.fitToWidth(message, messageWidth) : null;

        rightX = MARGIN + BLOCK_LIST_WIDTH + GAP * 2;
        rightWidth = width - rightX - MARGIN;
        InfoTextBlock block = getSelected();
        if (block == null) {
            renaming = false;
            linesScrollbar.place(0, 0, 0, 0, 0);
            shownFirstRow = 0;
            shownFirstLine = 0;
            lineRows.clear();
            return;
        }
        buildLines(block, typedName, focused, keptLine, keptRow, keptCursor, keptSelection);
        focusLine = -1;
    }

    private void buildLines(InfoTextBlock block, String typedName, RowField focused, int keptLine, int keptRow,
            int keptCursor, int keptSelection) {
        int addLineX = rightX + rightWidth - SMALL_BUTTON;
        separatorX = addLineX - GAP - 1;
        int syntaxX = separatorX - GAP - SMALL_BUTTON;
        int viewX = syntaxX - 2 - SMALL_BUTTON;
        int previewX = viewX - 2 - SMALL_BUTTON;
        viewSeparatorX = previewX - GAP - 1;
        int alignWidth = ALIGN_WIDTH;
        for (InfoTextBlock.Alignment alignment : InfoTextBlock.Alignment.values()) {
            alignWidth = getButtonWidth(getAlignLabel(alignment), alignWidth);
        }
        int alignX = viewSeparatorX - GAP - alignWidth;
        int renameX = alignX - 2 - SMALL_BUTTON;
        int titleWidth = renameX - GAP - rightX;
        shownTitle = CustomizeScreen.fitToWidth(getBlockName(selectedId), titleWidth);
        if (renaming) {
            nameField = new InfoTextField(rightX, TOP, titleWidth, GuiHelpers.BUTTON_HEIGHT, false, false);
            nameField.setMaxLength(MAX_NAME_LENGTH);
            nameField.setText(typedName != null ? typedName : InfoTextElements.getName(selectedId, block));
            nameField.setFocused(true);
        }
        Entry rename = addIconButton(renameX, TOP, Icons.RENAME, wasRenaming -> renaming = !wasRenaming);
        rename.tooltip = () -> tooltip("rename");
        addToggle(previewX, Icons.PREVIEW_VIEW, previewShown, "preview", () -> previewShown = !previewShown);
        addToggle(viewX, Icons.EXPANDED_VIEW, expandedView, "view", () -> expandedView = !expandedView);
        addToggle(syntaxX, Icons.SYNTAX_VIEW, syntaxHighlight, "syntax", () -> syntaxHighlight = !syntaxHighlight);
        addButton(alignX, TOP, alignWidth, getAlignLabel(block.alignment), wasRenaming -> {
            InfoTextBlock.Alignment[] alignments = InfoTextBlock.Alignment.values();
            block.alignment = alignments[Math.floorMod(block.alignment.ordinal() + (shift() ? -1 : 1),
                    alignments.length)];
            HudLayout.markChanged();
        });
        Entry addLine = addIconButton(addLineX, TOP, Icons.ADD_LINE,
                wasRenaming -> addLine(block, block.lines.size(), ""));
        addLine.widget.active = canAddLine(block);
        addLine.tooltip = () -> tooltip("add_line");

        // The editing half on top. Below, the preview, sharing the width with the open panel. The preview starts at
        // the same line, so one scrollbar moves both
        int linesBottom = previewShown ? TOP + (height - BOTTOM_HEIGHT - TOP) / 2 : height - BOTTOM_HEIGHT;
        int linesTop = TOP + ROW_HEIGHT + GAP;
        int roomForRows = linesBottom - linesTop + ROW_HEIGHT - GuiHelpers.BUTTON_HEIGHT;
        List<RowPlace> rows = splitLines(block);
        int visibleRows = Math.min(rows.size(), Math.max(1, roomForRows / ROW_HEIGHT));
        if (tagsBox == null) {
            tagsBox = new InfoTextTagsBox(this::insertTag);
            presetsBox = new InfoTextPresetsBox(this::insertPreset);
            colorGrid = new InfoTextColorGrid(this::insertTag);
        }
        if (previewShown) {
            buildPanel(linesBottom + GAP);
        }
        linesScrollbar.place(rightX + rightWidth - Scrollbar.WIDTH, linesTop,
                visibleRows * ROW_HEIGHT - (ROW_HEIGHT - GuiHelpers.BUTTON_HEIGHT), rows.size(), visibleRows);
        if (focusLine >= 0) {
            linesScrollbar.scrollTo(getFirstRowOf(rows, focusLine));
        }
        shownFirstRow = linesScrollbar.getFirst();
        shownFirstLine = rows.isEmpty() ? 0 : rows.get(shownFirstRow).line;
        if (keptLine >= 0 && keptLine < lineRows.size()) {
            keptRow = keptCursor >= 0 ? getRowAt(keptLine, keptCursor, keptRow)
                    : Math.min(keptRow, lineRows.get(keptLine).size() - 1);
        }

        int fieldWidth = rightWidth - (SMALL_BUTTON + 2) * 3
                - (linesScrollbar.isNeeded() ? Scrollbar.WIDTH + 2 : 0);
        int y = linesTop;
        for (int index = shownFirstRow; index < shownFirstRow + visibleRows; index++) {
            RowPlace place = rows.get(index);
            int indent = Math.min((place.indent + (place.row > 0 ? 1 : 0)) * INDENT, fieldWidth - SMALL_BUTTON);
            HudBounds bounds = new HudBounds(rightX + indent, y, Math.max(SMALL_BUTTON, fieldWidth - indent),
                    GuiHelpers.BUTTON_HEIGHT);
            String rowText = lineRows.get(place.line).get(place.row);
            InfoTextField box = new InfoTextField(bounds.x, y, bounds.width, GuiHelpers.BUTTON_HEIGHT, true,
                    syntaxHighlight);
            // A line typed into the file by hand can already be over the limit, and keeps its text
            box.setMaxLength(Math.max(rowText.length(),
                    MAX_LENGTH - block.lines.get(place.line).length() + rowText.length()));
            box.setText(rowText);
            if (place.line == keptLine && place.row == keptRow) {
                box.setFocused(true);
                if (keptCursor >= 0) {
                    int rowStart = getRowStart(place.line, place.row);
                    int length = box.getText().length();
                    box.setCursor(Math.max(0, Math.min(keptCursor - rowStart, length)));
                    box.setSelection(Math.max(0, Math.min(keptSelection - rowStart, length)));
                    box.takeMouseState(focused.box);
                }
            }
            rowFields.add(new RowField(box, place.line, place.row, bounds));
            // The line's buttons only on its first row
            if (place.row == 0) {
                addLineButtons(block, place.line, rightX + fieldWidth + 2, y);
            }
            y += ROW_HEIGHT;
        }
    }

    private void addLineButtons(InfoTextBlock block, int line, int x, int y) {
        Entry up = addIconButton(x, y, Icons.ARROW_UP, wasRenaming -> {
            getHistory().beforeChange(block.lines, line);
            Collections.swap(block.lines, line, line - 1);
            HudLayout.markChanged();
        });
        up.widget.active = line > 0;
        up.tooltip = () -> tooltip("line_up");
        Entry down = addIconButton(x + SMALL_BUTTON + 2, y, Icons.ARROW_DOWN, wasRenaming -> {
            getHistory().beforeChange(block.lines, line);
            Collections.swap(block.lines, line, line + 1);
            HudLayout.markChanged();
        });
        down.widget.active = line < block.lines.size() - 1;
        down.tooltip = () -> tooltip("line_down");
        Entry remove = addIconButton(x + (SMALL_BUTTON + 2) * 2, y, Icons.REMOVE, wasRenaming -> {
            getHistory().beforeChange(block.lines, line);
            block.lines.remove(line);
            HudLayout.markChanged();
        });
        remove.tooltip = () -> tooltip("line_remove");
    }

    /** The tabs, color squares, preview place and the open box below the lines. */
    private void buildPanel(int y) {
        // Right-aligned in a row, the open one greyed
        int x = rightX + rightWidth;
        for (int i = PANELS.length - 1; i >= 0; i--) {
            Panel panel = PANELS[i];
            String label = panel.getLabel();
            int tabWidth = getButtonWidth(label, 0);
            x -= tabWidth;
            Entry tab = addButton(x, y, tabWidth, label, wasRenaming -> openPanel = panel == openPanel ? null : panel);
            tab.widget.active = panel != openPanel;
            tab.clickableWhenGrey = true;
            tab.tooltip = () -> {
                List<String> lines = new ArrayList<>();
                lines.add(translate(panel.getKey() + ".tooltip"));
                addGrayLines(lines, translate(panel.getKey() + ".tooltip.content"));
                return lines;
            };
            x -= 2;
        }
        int gridX = x + 2 - GAP - InfoTextColorGrid.WIDTH;
        colorGridShown = gridX >= rightX + Draw.font().width(translate("preview")) + GAP;
        colorGrid.place(gridX, y);
        previewTop = y + ROW_HEIGHT;
        previewWidth = openPanel == null ? rightWidth : (rightWidth - GAP) / 2;
        InfoTextListBox<?> box = getOpenBox();
        if (box != null) {
            int panelX = getPanelX();
            box.place(panelX, previewTop, rightX + rightWidth - panelX, height - BOTTOM_HEIGHT - previewTop);
        }
        int roomForPreview = height - BOTTOM_HEIGHT - previewTop - PREVIEW_PADDING * 2 + 1;
        previewLines = Math.max(1, roomForPreview / InfoTextElements.LINE_HEIGHT);
    }

    /** Fills {@link #lineRows} from the lines, and gives every row in order. */
    private List<RowPlace> splitLines(InfoTextBlock block) {
        lineRows.clear();
        typedSinceSplit = false;
        List<RowPlace> rows = new ArrayList<>();
        for (int line = 0; line < block.lines.size(); line++) {
            String text = block.lines.get(line);
            List<String> texts = new ArrayList<>();
            if (expandedView) {
                for (InfoTextRows.Row row : InfoTextRows.split(text)) {
                    rows.add(new RowPlace(line, texts.size(), row.indent));
                    texts.add(row.text);
                }
            } else {
                rows.add(new RowPlace(line, 0, 0));
                texts.add(text);
            }
            lineRows.add(texts);
        }
        return rows;
    }

    /** Where the row starts in its whole line. */
    private int getRowStart(int line, int row) {
        int start = 0;
        for (String text : lineRows.get(line).subList(0, row)) {
            start += text.length();
        }
        return start;
    }

    /** The row holding that place in the line. A place between two rows stays in the preferred row when it can. */
    private int getRowAt(int line, int place, int preferredRow) {
        List<String> texts = lineRows.get(line);
        if (preferredRow < texts.size()) {
            int start = getRowStart(line, preferredRow);
            if (place >= start && place <= start + texts.get(preferredRow).length()) {
                return preferredRow;
            }
        }
        int end = 0;
        for (int row = 0; row < texts.size(); row++) {
            end += texts.get(row).length();
            if (place <= end) {
                return row;
            }
        }
        return texts.size() - 1;
    }

    private static int getFirstRowOf(List<RowPlace> rows, int line) {
        for (int index = 0; index < rows.size(); index++) {
            if (rows.get(index).line == line) {
                return index;
            }
        }
        return 0;
    }

    private RowField getFocusedField() {
        for (RowField field : rowFields) {
            if (field.box.isFocused()) {
                return field;
            }
        }
        return null;
    }

    private int getFocusedLine() {
        RowField focused = getFocusedField();
        return focused != null ? focused.line : -1;
    }

    /**
     * Saves the row's text into its line, which joins all of the line's rows again. Only when the text changed, and
     * then first lets the history remember the line as it was.
     */
    private void saveRow(InfoTextBlock block, RowField field, Consumer<InfoTextHistory> remember) {
        List<String> texts = lineRows.get(field.line);
        texts.set(field.row, field.box.getText());
        String joined = InfoTextRows.join(texts);
        if (joined.equals(block.lines.get(field.line))) {
            return;
        }
        remember.accept(getHistory());
        block.lines.set(field.line, joined);
        typedSinceSplit = true;
        HudLayout.markChanged();
    }

    /** A button as wide as its label needs, at least the given width. */
    private static int getButtonWidth(String label, int atLeast) {
        return Math.max(atLeast, Draw.font().width(label) + LABEL_PADDING * 2);
    }

    /** The action gets whether a rename was open, which every click first closes. */
    private Entry addButton(int x, int y, int buttonWidth, String label, Consumer<Boolean> action) {
        String shown = label.isEmpty() ? label : CustomizeScreen.fitToWidth(label, buttonWidth - LABEL_PADDING * 2);
        Button widget = Button.builder(Component.literal(shown), pressed -> { })
                .bounds(x, y, buttonWidth, GuiHelpers.BUTTON_HEIGHT).build();
        Entry entry = new Entry(widget, action);
        buttons.add(entry);
        return entry;
    }

    private Entry addIconButton(int x, int y, int icon, Consumer<Boolean> action) {
        Entry entry = addButton(x, y, SMALL_BUTTON, "", action);
        entry.icon = icon;
        return entry;
    }

    private void addToggle(int x, int icon, boolean on, String key, Runnable flip) {
        Entry entry = addIconButton(x, TOP, icon, wasRenaming -> flip.run());
        entry.widget.active = on;
        entry.clickableWhenGrey = true;
        entry.tooltip = () -> {
            List<String> lines = new ArrayList<>();
            lines.add(translate(key) + ": " + CustomizeScreen.onOff(on));
            addGrayLines(lines, translate(key + ".tooltip.content"));
            return lines;
        };
    }

    private void addBlock() {
        if (blocks.size() >= MAX_BLOCKS) {
            return;
        }
        selectedId = HudLayout.addInfoTextBlock();
        showSelectedBlock = true;
        InfoTextBlock added = HudLayout.getInfoTextBlocks().get(selectedId);
        added.name = Compat.translate("dashboard.info_text.block_name",
                selectedId.substring(HudLayout.INFO_TEXT_PREFIX.length()));
        linesScrollbar.scrollToTop();
    }

    private void removeBlock() {
        if (selectedId == null) {
            return;
        }
        // A later block can get the same id
        histories.remove(selectedId);
        HudLayout.removeInfoTextBlock(selectedId, width, height);
        selectedId = null;
    }

    /** Adds the blocks and shows the first one, or tells why nothing was added. */
    private void importIgi() {
        try {
            IgiImport.Result result = IgiImport.importFiles(MAX_BLOCKS);
            showBlock(result.ids().get(0));
            showMessage(result.message(), false);
        } catch (IgiImport.Failure e) {
            showMessage(e.getMessage(), true);
        }
    }

    /** Shows the next layout's blocks from the first, back with shift. */
    private void switchLayout() {
        HudLayout.switchLayout(shift() ? -1 : 1);
        histories.clear();
        copySources = null;
        selectedId = null;
        message = null;
        blocksScrollbar.scrollToTop();
        linesScrollbar.scrollToTop();
    }

    /** Lists the other layouts' blocks to pick one, or goes back to this layout's. */
    private void toggleCopying() {
        if (copySources != null) {
            copySources = null;
            return;
        }
        List<CopySource> sources = new ArrayList<>();
        for (int layout = 1; layout <= HudLayout.LAYOUT_COUNT; layout++) {
            if (layout == HudLayout.getActiveLayout()) {
                continue;
            }
            for (Map.Entry<String, InfoTextBlock> entry : HudLayout.getInfoTextBlocks(layout).entrySet()) {
                sources.add(new CopySource(layout, entry.getKey(),
                        InfoTextElements.getName(entry.getKey(), entry.getValue())));
            }
        }
        if (sources.isEmpty()) {
            showMessage(translate("copy.none"), true);
            return;
        }
        copySources = sources;
        blocksScrollbar.scrollToTop();
    }

    private void copyBlock(CopySource source) {
        copySources = null;
        String id = HudLayout.copyInfoTextBlock(source.layout(), source.id());
        if (id == null) {
            return;
        }
        showBlock(id);
        showMessage(Compat.translate("dashboard.info_text.copy.done", source.name(), source.layout()), false);
    }

    private void showBlock(String id) {
        selectedId = id;
        showSelectedBlock = true;
        linesScrollbar.scrollToTop();
    }

    /** At the bottom left, in red when something could not be done. */
    private void showMessage(String text, boolean failed) {
        message = text;
        messageFailed = failed;
    }

    /** A key's tooltip title, then its content. */
    private static List<String> titledTooltip(String key) {
        List<String> lines = new ArrayList<>();
        lines.add(translate(key + ".tooltip"));
        addGrayLines(lines, translate(key + ".tooltip.content"));
        return lines;
    }

    private String getBlockName(String id) {
        return InfoTextElements.getName(id, blocks.get(id));
    }

    private static boolean canAddLine(InfoTextBlock block) {
        return block.lines.size() < MAX_LINES;
    }

    private InfoTextBlock getSelected() {
        return selectedId != null ? blocks.get(selectedId) : null;
    }

    private static String translate(String key) {
        return Compat.translate("dashboard.info_text." + key);
    }

    private static List<String> tooltip(String key) {
        return new ArrayList<>(List.of(translate(key)));
    }

    private static String getAlignLabel(InfoTextBlock.Alignment alignment) {
        return translate("align") + ": " + translate("align." + alignment.name().toLowerCase(Locale.ROOT));
    }

    /** Ends renaming, keeping the typed name or going back to the old one. */
    private void finishRename(boolean keep) {
        if (!renaming) {
            return;
        }
        InfoTextBlock block = getSelected();
        if (keep && block != null && nameField != null) {
            block.name = nameField.getText();
            HudLayout.markChanged();
        }
        renaming = false;
        rebuildNeeded = true;
    }

    /** Before each frame, click and key. */
    private void rebuildIfNeeded() {
        if (rebuildNeeded || blocksScrollbar.getFirst() != shownFirstBlock
                || linesScrollbar.getFirst() != shownFirstRow) {
            rebuildNeeded = false;
            build();
        }
    }

    @Override
    protected void click(int mouseX, int mouseY, int button) {
        rebuildIfNeeded();
        boolean left = isLeft(button);
        dragX = mouseX;
        InfoTextListBox<?> box = getOpenBox();
        if (box != null && box.click(mouseX, mouseY, left, isRight(button), shift())
                || colorGridShown && colorGrid.click(mouseX, mouseY, left, shift())) {
            return;
        }
        if (left) {
            for (Scrollbar scrollbar : new Scrollbar[] { blocksScrollbar, linesScrollbar }) {
                if (scrollbar.contains(mouseX, mouseY)) {
                    scrollbar.grab(mouseX, mouseY);
                    return;
                }
            }
            for (Entry entry : buttons) {
                if (entry.isOver(mouseX, mouseY) && (entry.widget.active || entry.clickableWhenGrey)) {
                    // Saved first, so Done keeps the name and switching blocks mid-rename can not rename the next one
                    boolean wasRenaming = renaming;
                    finishRename(true);
                    // Removing runs once held long enough, and clicks then
                    if (entry == removeEntry) {
                        removeHold.start();
                    } else {
                        Compat.playClick();
                        entry.action.accept(wasRenaming);
                    }
                    rebuildNeeded = true;
                    break;
                }
            }
        }
        if (Compat.screen() != this) {
            return;
        }
        if (renaming && nameField != null) {
            nameField.click(mouseX, mouseY, left, shift());
            if (!nameField.isFocused()) {
                finishRename(true);
            }
        }
        for (RowField field : rowFields) {
            field.box.click(mouseX, mouseY, left, shift());
        }
        // Clicking away from a typed row cuts its line into rows again, as it now reads
        if (expandedView && typedSinceSplit) {
            rebuildNeeded = true;
        }
    }

    @Override
    protected void release(int button) {
        if (isLeft(button)) {
            if (nameField != null) {
                nameField.release();
            }
            for (RowField field : rowFields) {
                field.box.release();
            }
        }
    }

    @Override
    protected boolean key() {
        rebuildIfNeeded();
        boolean ctrl = control() && !alt();
        int key = ctrl ? shortcutKey() : keyCode();
        boolean enter = key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER;
        if (renaming && nameField != null) {
            if (key == InputConstants.KEY_ESCAPE) {
                finishRename(false);
            } else if (enter) {
                finishRename(true);
            } else {
                nameField.key(key, ctrl, shift());
            }
            return true;
        }
        InfoTextListBox<?> box = getOpenBox();
        if (box != null && box.isSearching()) {
            if (key == InputConstants.KEY_ESCAPE) {
                box.stopSearching();
            } else {
                box.key(key, ctrl, shift());
            }
            return true;
        }
        if (key == InputConstants.KEY_ESCAPE) {
            return false;
        }
        InfoTextBlock block = getSelected();
        if (block == null) {
            return true;
        }
        if (ctrl && (key == InputConstants.KEY_Z || key == InputConstants.KEY_Y)) {
            undoOrRedo(block, key == InputConstants.KEY_Y || shift());
            return true;
        }
        RowField field = getFocusedField();
        if (field == null) {
            return true;
        }
        // Enter starts a new line below, like in a text editor
        if (enter) {
            addLine(block, field.line + 1, "");
        } else {
            field.box.key(key, ctrl, shift());
            saveRow(block, field, history -> history.beforeTyping(block.lines, field.line, false));
        }
        return true;
    }

    @Override
    protected void typed() {
        rebuildIfNeeded();
        String typed = typedText();
        if (renaming && nameField != null) {
            nameField.type(typed);
            return;
        }
        InfoTextListBox<?> box = getOpenBox();
        if (box != null && box.isSearching()) {
            box.type(typed);
            return;
        }
        InfoTextBlock block = getSelected();
        RowField field = getFocusedField();
        if (block != null && field != null) {
            field.box.type(typed);
            saveRow(block, field, history -> history.beforeTyping(block.lines, field.line, typed.equals(" ")));
        }
    }

    private InfoTextHistory getHistory() {
        return histories.computeIfAbsent(selectedId, id -> new InfoTextHistory());
    }

    /** Puts the block's lines back as they were, and goes to the line that changed. */
    private void undoOrRedo(InfoTextBlock block, boolean redo) {
        InfoTextHistory history = getHistory();
        int line = getFocusedLine();
        InfoTextHistory.Step step = redo ? history.redo(block.lines, line) : history.undo(block.lines, line);
        if (step == null) {
            return;
        }
        block.lines.clear();
        block.lines.addAll(step.lines);
        focusLine = Math.min(step.line, block.lines.size() - 1);
        HudLayout.markChanged();
        rebuildNeeded = true;
    }

    @Override
    protected void wheel(int mouseX, int mouseY, int direction) {
        InfoTextListBox<?> box = getOpenBox();
        if (shift()) {
            for (RowField field : rowFields) {
                if (field.bounds.contains(mouseX, mouseY)) {
                    field.box.scroll(-direction);
                    return;
                }
            }
        }
        if (mouseX < rightX - GAP) {
            blocksScrollbar.scroll(-direction);
        } else if (box != null && box.contains(mouseX, mouseY)) {
            box.scroll(-direction);
        } else {
            linesScrollbar.scroll(-direction);
        }
    }

    @Override
    protected void draw(Draw draw, int mouseX, int mouseY, float partialTick) {
        boolean leftDown = isMouseDown(InputConstants.MOUSE_BUTTON_LEFT);
        blocksScrollbar.updateDrag(mouseY, leftDown);
        linesScrollbar.updateDrag(mouseY, leftDown);
        rebuildIfNeeded();
        // Only when the mouse moved, so a selection dragged past a side does not keep scrolling on its own
        if (leftDown && mouseX != dragX) {
            dragX = mouseX;
            for (RowField field : rowFields) {
                field.box.drag(mouseX);
            }
        }
        if (removeHold.update(removeEntry.isOver(mouseX, mouseY),
                isMouseDown(InputConstants.MOUSE_BUTTON_LEFT))) {
            removeEntry.action.accept(false);
            rebuildNeeded = true;
        }
        InfoTextListBox<?> openBox = getOpenBox();
        wantText(renaming || getFocusedField() != null || openBox != null && openBox.isSearching());
        draw.fillGradient(0, 0, width, height, BACKGROUND_TOP, BACKGROUND_BOTTOM);
        draw.centered(translate("title"), width / 2, TITLE_Y, Colors.TEXT);
        int dividerX = rightX - GAP;
        draw.fill(dividerX, TOP, dividerX + 1, height - BOTTOM_HEIGHT, Colors.SECTION_HEADER);
        blocksScrollbar.draw(draw, mouseX, mouseY);

        InfoTextBlock block = getSelected();
        if (block == null) {
            draw.centered(translate("empty"), rightX + rightWidth / 2, height / 2, Colors.TEXT_STATE);
        } else {
            drawLines(draw, block, mouseX, mouseY, leftDown);
        }
        for (Entry entry : buttons) {
            renderWidget(draw, entry.widget, mouseX, mouseY, partialTick);
            if (entry.icon >= 0) {
                int color = !entry.widget.active ? Colors.TEXT_STATE
                        : entry.isOver(mouseX, mouseY) ? Colors.BUTTON_TEXT_HOVERED : Colors.BUTTON_TEXT;
                Icons.drawCentered(draw, entry.icon, entry.widget.getX() + entry.widget.getWidth() / 2,
                        entry.widget.getY() + GuiHelpers.BUTTON_HEIGHT / 2, color);
            }
        }
        removeHold.draw(draw, removeEntry.widget);
        if (shownMessage != null) {
            draw.text(shownMessage, messageBounds.x,
                    CustomizeScreen.textY(messageBounds.y + (BOTTOM_HEIGHT - GuiHelpers.BUTTON_HEIGHT) / 2),
                    messageFailed ? Colors.TEXT_UNKNOWN : Colors.TEXT, false);
        }
        List<String> tooltip = getTooltip(block, mouseX, mouseY);
        if (tooltip == null && shownMessage != null && !shownMessage.equals(message)
                && messageBounds.contains(mouseX, mouseY)) {
            tooltip = new ArrayList<>(List.of(message));
        }
        if (tooltip != null) {
            GuiHelpers.wrapTooltip(tooltip, mouseX, width);
            draw.startLayer();
            draw.tooltip(tooltip, mouseX, mouseY);
            draw.endLayer();
        }
    }

    private void drawLines(Draw draw, InfoTextBlock block, int mouseX, int mouseY, boolean leftDown) {
        if (renaming && nameField != null) {
            nameField.draw(draw);
        } else {
            draw.text(shownTitle, rightX, CustomizeScreen.textY(TOP), Colors.TEXT, false);
        }
        for (int x : new int[] { viewSeparatorX, separatorX }) {
            draw.fill(x, TOP, x + 1, TOP + GuiHelpers.BUTTON_HEIGHT, Colors.SECTION_HEADER);
        }
        for (RowField field : rowFields) {
            field.box.draw(draw);
            if (field.line < block.lines.size() && InfoTextElements.hasMistakes(block.lines.get(field.line))) {
                draw.outline(field.bounds, Colors.MISTAKE_BORDER);
            }
        }
        linesScrollbar.draw(draw, mouseX, mouseY);
        if (previewShown) {
            drawPreview(draw, block);
            InfoTextListBox<?> box = getOpenBox();
            if (box != null) {
                draw.fill(getPanelX(), previewTop, rightX + rightWidth, height - BOTTOM_HEIGHT, Colors.BAR_SETTINGS);
                box.draw(draw, mouseX, mouseY, leftDown);
            }
        }
        if (colorGridShown) {
            colorGrid.draw(draw, mouseX, mouseY);
        }
    }

    private List<String> getTooltip(InfoTextBlock block, int mouseX, int mouseY) {
        for (Entry entry : buttons) {
            if (entry.tooltip != null && entry.isOver(mouseX, mouseY)) {
                List<String> tooltip = entry.tooltip.get();
                if (tooltip != null) {
                    return tooltip;
                }
            }
        }
        if (block == null) {
            return null;
        }
        for (RowField field : rowFields) {
            if (field.line >= block.lines.size()) {
                continue;
            }
            String line = block.lines.get(field.line);
            if (field.bounds.contains(mouseX, mouseY) && InfoTextElements.hasMistakes(line)) {
                List<String> lines = new ArrayList<>();
                lines.add("§c" + translate("mistakes"));
                for (String mistake : InfoTextElements.getMistakes(line)) {
                    lines.add("§7" + mistake);
                }
                return lines;
            }
        }
        InfoTextListBox<?> box = getOpenBox();
        List<String> tooltip = box != null ? box.getTooltip(mouseX, mouseY) : null;
        if (tooltip == null && colorGridShown) {
            tooltip = colorGrid.getTooltip(mouseX, mouseY);
        }
        return tooltip != null ? new ArrayList<>(tooltip) : null;
    }

    /** Drawn by the same code as on the HUD, so it always looks the same. Shows the same lines as the text boxes. */
    private void drawPreview(Draw draw, InfoTextBlock block) {
        draw.text(translate("preview"), rightX, CustomizeScreen.textY(previewTop - ROW_HEIGHT), Colors.TEXT_STATE,
                false);
        draw.fill(rightX, previewTop, rightX + previewWidth, height - BOTTOM_HEIGHT, Colors.BAR_SETTINGS);
        int textTop = previewTop + PREVIEW_PADDING;
        int linesAbove = InfoTextElements.countShownLines(block, shownFirstLine, true);
        draw.clip(rightX, textTop, previewWidth, previewLines * InfoTextElements.LINE_HEIGHT);
        InfoTextElements.draw(draw, block, InfoTextElements.measure(block, rightX + PREVIEW_PADDING,
                textTop - linesAbove * InfoTextElements.LINE_HEIGHT), true);
        draw.endClip();
    }

    private int getPanelX() {
        return rightX + previewWidth + GAP;
    }

    /** Null while no panel is open, the preview is hidden, or no block is chosen to write in. */
    private InfoTextListBox<?> getOpenBox() {
        if (!previewShown || openPanel == null || tagsBox == null || getSelected() == null) {
            return null;
        }
        return switch (openPanel) {
            case TAGS -> tagsBox;
            case PRESET_LINES -> presetsBox;
        };
    }

    /**
     * At the cursor of the line being typed in, or as a new line when none is. A format right after a } goes inside
     * it, so clicking {x} then |round gives {x|round}.
     */
    private void insertTag(String tag) {
        InfoTextBlock block = getSelected();
        RowField field = getFocusedField();
        if (field == null) {
            addLine(block, block.lines.size(), tag);
            return;
        }
        InfoTextField box = field.box;
        int cursor = box.getCursor();
        if (tag.startsWith("|") && cursor > 0 && box.getText().charAt(cursor - 1) == '}') {
            box.setCursor(cursor - 1);
            box.insert(tag);
            box.setCursor(cursor + tag.length());
        } else {
            box.insert(tag);
        }
        saveRow(block, field, history -> history.beforeChange(block.lines, field.line));
    }

    /** Fills the line being typed in when it is empty, or goes below it, or at the end when none is typed in. */
    private void insertPreset(String preset) {
        InfoTextBlock block = getSelected();
        int line = getFocusedLine();
        if (line >= 0 && block.lines.get(line).isEmpty()) {
            getHistory().beforeChange(block.lines, line);
            block.lines.set(line, preset);
            focusLine = line;
            HudLayout.markChanged();
            rebuildNeeded = true;
        } else {
            addLine(block, line >= 0 ? line + 1 : block.lines.size(), preset);
        }
    }

    private void addLine(InfoTextBlock block, int index, String text) {
        if (canAddLine(block)) {
            getHistory().beforeChange(block.lines, index);
            block.lines.add(index, text);
            focusLine = index;
            HudLayout.markChanged();
            rebuildNeeded = true;
        }
    }

    @Override
    public void onClose() {
        finishRename(true);
        HudLayout.save();
        Compat.setScreen(parent);
    }

    @Override
    public void removed() {
        super.removed();
        finishRename(true);
        HudLayout.save();
    }

    @Override
    public boolean isPauseScreen() {
        return parent != null && parent.isPauseScreen();
    }

    /** A block of another layout that can be copied. */
    private record CopySource(int layout, String id, String name) {
    }

    /** A button with what it does. */
    private static final class Entry {

        private final Button widget;
        private final Consumer<Boolean> action;
        private int icon = -1;
        private Supplier<List<String>> tooltip;
        /** Greyed out but still clickable, like the toggles while off. */
        private boolean clickableWhenGrey;

        private Entry(Button widget, Consumer<Boolean> action) {
            this.widget = widget;
            this.action = action;
        }

        private boolean isOver(int mouseX, int mouseY) {
            return new HudBounds(widget.getX(), widget.getY(), widget.getWidth(), widget.getHeight())
                    .contains(mouseX, mouseY);
        }
    }

    /** Which row of which line, and how many ifs deep it sits. */
    private static final class RowPlace {

        private final int line;
        private final int row;
        private final int indent;

        private RowPlace(int line, int row, int indent) {
            this.line = line;
            this.row = row;
            this.indent = indent;
        }
    }

    /** A shown row's text box. */
    private static final class RowField {

        private final InfoTextField box;
        private final int line;
        private final int row;
        private final HudBounds bounds;

        private RowField(InfoTextField box, int line, int row, HudBounds bounds) {
            this.box = box;
            this.line = line;
            this.row = row;
            this.bounds = bounds;
        }
    }

    /** The boxes below the lines, one per tab, only one open at a time. */
    private enum Panel {

        TAGS,
        PRESET_LINES;

        private String getKey() {
            return "panel." + name().toLowerCase(Locale.ROOT);
        }

        private String getLabel() {
            return translate(getKey());
        }
    }
}
