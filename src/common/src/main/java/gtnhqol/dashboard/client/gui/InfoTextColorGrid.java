package gtnhqol.dashboard.client.gui;

import gtnhqol.dashboard.client.Colors;
import gtnhqol.dashboard.client.Compat;
import gtnhqol.dashboard.client.Draw;
import gtnhqol.dashboard.hud.HudBounds;
import gtnhqol.dashboard.infotext.InfoTextColors;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;

/** Small squares for the 16 colors and a few styles, each adding its tag to the line, like a tag in the Tags box. */
final class InfoTextColorGrid {

    private static final int CELL = 9;
    private static final int CELL_GAP = 2;
    private static final int COLOR_COLUMNS = 8;
    private static final float LETTER_SCALE = 0.75F;
    private static final int CAPITAL_HEIGHT = 7;
    private static final InfoTextColors.Format[] STYLES = { InfoTextColors.Format.BOLD, InfoTextColors.Format.ITALIC,
            InfoTextColors.Format.UNDERLINE, InfoTextColors.Format.RESET };
    /** Each written in its own style. */
    private static final String[] STYLE_LETTERS = { "§lB", "§oI", "§nU", "R" };
    static final int WIDTH = (COLOR_COLUMNS + STYLES.length / 2) * (CELL + CELL_GAP) - CELL_GAP;

    private final Consumer<String> onPick;
    private final List<Cell> cells = new ArrayList<>();

    InfoTextColorGrid(Consumer<String> onPick) {
        this.onPick = onPick;
    }

    /** Two rows from the top left, the dark colors above the bright ones. */
    void place(int x, int y) {
        cells.clear();
        int index = 0;
        for (InfoTextColors.Format format : InfoTextColors.Format.values()) {
            if (format.isColor()) {
                cells.add(new Cell(format, null, x, y, index % COLOR_COLUMNS, index / COLOR_COLUMNS));
                index++;
            }
        }
        for (int i = 0; i < STYLES.length; i++) {
            cells.add(new Cell(STYLES[i], STYLE_LETTERS[i], x, y, COLOR_COLUMNS + i / 2, i % 2));
        }
    }

    void draw(Draw draw, int mouseX, int mouseY) {
        Cell hovered = getCellAt(mouseX, mouseY);
        for (Cell cell : cells) {
            HudBounds bounds = cell.bounds;
            if (cell.letter == null) {
                draw.fill(bounds.x, bounds.y, bounds.getRight(), bounds.getBottom(), 0xFF000000 | cell.format.getRgb());
            } else {
                draw.fill(bounds.x, bounds.y, bounds.getRight(), bounds.getBottom(), Colors.SECTION_HEADER);
                draw.push();
                draw.translate(bounds.x + (CELL - (Draw.font().width(cell.letter) - 1) * LETTER_SCALE) / 2,
                        bounds.y + (CELL - CAPITAL_HEIGHT * LETTER_SCALE) / 2);
                draw.scale(LETTER_SCALE);
                draw.textShadow(cell.letter, 0, 0,
                        cell == hovered ? Colors.BUTTON_TEXT_HOVERED : Colors.BUTTON_TEXT);
                draw.pop();
            }
            if (cell == hovered) {
                draw.outline(bounds, 0xFF000000 | Colors.BUTTON_TEXT_HOVERED);
            }
        }
    }

    /** True when the click hit a square. Shift+click copies the tag, like in the Tags box. */
    boolean click(int mouseX, int mouseY, boolean left, boolean shift) {
        Cell cell = getCellAt(mouseX, mouseY);
        if (cell == null || !left) {
            return false;
        }
        Compat.playClick();
        String tag = cell.format.getTag();
        if (shift) {
            Minecraft.getInstance().keyboardHandler.setClipboard(tag);
        } else {
            onPick.accept(tag);
        }
        return true;
    }

    /** The tag, then what it does. Null when the mouse is not on a square. */
    List<String> getTooltip(int mouseX, int mouseY) {
        Cell cell = getCellAt(mouseX, mouseY);
        if (cell == null) {
            return null;
        }
        List<String> lines = new ArrayList<>();
        lines.add(cell.format.getTag());
        InfoTextScreen.addGrayLines(lines, Compat.translate(cell.format.getTooltipKey()));
        return lines;
    }

    private Cell getCellAt(int mouseX, int mouseY) {
        for (Cell cell : cells) {
            if (cell.bounds.contains(mouseX, mouseY)) {
                return cell;
            }
        }
        return null;
    }

    private static final class Cell {

        private final InfoTextColors.Format format;
        /** Null for a color, drawn as a plain square. */
        private final String letter;
        private final HudBounds bounds;

        private Cell(InfoTextColors.Format format, String letter, int x, int y, int column, int row) {
            this.format = format;
            this.letter = letter;
            bounds = new HudBounds(x + column * (CELL + CELL_GAP), y + row * (CELL + CELL_GAP), CELL, CELL);
        }
    }
}
