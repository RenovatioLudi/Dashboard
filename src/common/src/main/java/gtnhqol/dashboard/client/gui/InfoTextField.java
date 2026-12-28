package gtnhqol.dashboard.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import gtnhqol.dashboard.client.Colors;
import gtnhqol.dashboard.client.Draw;
import gtnhqol.dashboard.infotext.InfoTextHighlight;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;

/**
 * A text box for the Info Text editor, working and looking like 1.7.10's: it fills in braces while typing, selects
 * text with the mouse, and can color tags, ifs, formats and mistakes.
 */
final class InfoTextField {

    private static final int DOUBLE_CLICK_MILLIS = 300;
    private static final int LETTERS_PER_SCROLL = 4;
    private static final int PADDING = 4;
    private static final int BORDER_COLOR = 0xFFA0A0A0;
    private static final int BACKGROUND_COLOR = 0xFF000000;
    private static final int CURSOR_COLOR = 0xFFD0D0D0;
    private static final int BLINK_MILLIS = 300;

    int x;
    int y;
    int width;
    int height;
    /** A box for a line, which fills in braces. The others are plain text boxes. */
    private final boolean lineBox;
    private final boolean highlighted;
    private String text = "";
    private int maxLength = 32;
    private int cursor;
    private int selectionEnd;
    private String firstHalf = "";
    /** The first character shown. */
    private int scroll;
    private boolean focused;
    private long focusedAt;
    private String highlightText;
    private InfoTextHighlight.Result highlight;
    private boolean dragging;
    private long lastClickTime;
    private int lastClickIndex = -1;

    InfoTextField(int x, int y, int width, int height, boolean lineBox, boolean highlighted) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.lineBox = lineBox;
        this.highlighted = highlighted;
    }

    private static Font font() {
        return Draw.font();
    }

    private int innerWidth() {
        return width - PADDING * 2;
    }

    String getText() {
        return text;
    }

    void setText(String value) {
        text = cut(value, maxLength);
        setCursor(text.length());
    }

    void setMaxLength(int length) {
        maxLength = length;
        if (text.length() > length) {
            text = cut(text, length);
        }
    }

    int getCursor() {
        return cursor;
    }

    int getSelectionEnd() {
        return selectionEnd;
    }

    boolean isFocused() {
        return focused;
    }

    void setFocused(boolean value) {
        if (value && !focused) {
            focusedAt = System.currentTimeMillis();
        }
        focused = value;
    }

    boolean contains(int mouseX, int mouseY) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    private String selected() {
        return text.substring(Math.min(cursor, selectionEnd), Math.max(cursor, selectionEnd));
    }

    /** Typed or pasted text, in place of the selection. Characters the game leaves out are dropped. */
    private void write(String added) {
        StringBuilder filtered = new StringBuilder();
        added.chars()
                .filter(c -> c != 167 && c >= ' ' && c != 127)
                .forEach(c -> filtered.append((char) c));
        int start = Math.min(cursor, selectionEnd);
        int end = Math.max(cursor, selectionEnd);
        int room = Math.max(0, maxLength - text.length() + end - start);
        String inserted = cut(filtered.toString(), room);
        text = text.substring(0, start) + inserted + text.substring(end);
        setCursor(start + inserted.length());
    }

    /** At most this long, without leaving half of a pair like an emoji. */
    private static String cut(String text, int length) {
        if (text.length() <= length) {
            return text;
        }
        if (length > 0 && Character.isHighSurrogate(text.charAt(length - 1))) {
            length--;
        }
        return text.substring(0, length);
    }

    /** Moves by whole characters, so a pair like an emoji is never cut in half. */
    private int step(int place, int steps) {
        for (; steps > 0 && place < text.length(); steps--) {
            place += Character.charCount(text.codePointAt(place));
        }
        for (; steps < 0 && place > 0; steps++) {
            place -= Character.charCount(text.codePointBefore(place));
        }
        return place;
    }

    private void moveCursorBy(int steps) {
        setCursor(step(selectionEnd, steps));
    }

    private void delete(int steps) {
        if (text.isEmpty()) {
            return;
        }
        if (selectionEnd != cursor) {
            write("");
            return;
        }
        boolean back = steps < 0;
        int start = back ? step(cursor, steps) : cursor;
        int end = back ? cursor : step(cursor, steps);
        text = text.substring(0, start) + text.substring(end);
        if (back) {
            setCursor(start);
        } else {
            // Scrolls back when the text now ends before the scrolled place
            setSelection(selectionEnd);
        }
    }

    private void deleteWords(int words) {
        if (selectionEnd != cursor) {
            write("");
        } else {
            delete(wordFrom(words, cursor) - cursor);
        }
    }

    /** Where the next word starts, or the one before, like vanilla with Ctrl. */
    private int wordFrom(int words, int place) {
        int index = place;
        for (int i = 0; i < Math.abs(words); i++) {
            if (words > 0) {
                index = text.indexOf(' ', index);
                if (index < 0) {
                    index = text.length();
                } else {
                    while (index < text.length() && text.charAt(index) == ' ') {
                        index++;
                    }
                }
            } else {
                while (index > 0 && text.charAt(index - 1) == ' ') {
                    index--;
                }
                while (index > 0 && text.charAt(index - 1) != ' ') {
                    index--;
                }
            }
        }
        return index;
    }

    void setCursor(int place) {
        cursor = Math.max(0, Math.min(place, text.length()));
        setSelection(cursor);
    }

    /** Moves the selection's other end, scrolling so it shows. */
    void setSelection(int place) {
        int length = text.length();
        selectionEnd = Math.max(0, Math.min(place, length));
        scroll = Math.min(scroll, length);
        String shown = font().plainSubstrByWidth(text.substring(scroll), innerWidth());
        int shownEnd = shown.length() + scroll;
        if (selectionEnd == scroll) {
            scroll -= font().plainSubstrByWidth(text, innerWidth(), true).length();
        }
        if (selectionEnd > shownEnd) {
            scroll += selectionEnd - shownEnd;
        } else if (selectionEnd <= scroll) {
            scroll -= scroll - selectionEnd;
        }
        scroll = Math.max(0, Math.min(scroll, length));
        // 1.7.10 stops here, and draws a white box when wide letters still push the end out of view
        while (selectionEnd > scroll + font().plainSubstrByWidth(text.substring(scroll), innerWidth()).length()) {
            scroll++;
        }
    }

    /** Sideways, leaving the cursor where it is. Stops once the last letter is at the right edge. */
    void scroll(int steps) {
        int lastScroll = text.length() - font().plainSubstrByWidth(text, innerWidth(), true).length();
        scroll = Math.max(0, Math.min(scroll + steps * LETTERS_PER_SCROLL, lastScroll));
    }

    /** Clicking inside focuses and places the cursor. Shift extends the selection, a double click selects a word. */
    void click(int mouseX, int mouseY, boolean left, boolean shift) {
        boolean wasFocused = focused;
        int anchor = cursor;
        setFocused(contains(mouseX, mouseY));
        dragging = false;
        if (!focused || !left) {
            return;
        }
        String shown = font().plainSubstrByWidth(text.substring(scroll), innerWidth());
        setCursor(font().plainSubstrByWidth(shown, Math.max(0, mouseX - x - PADDING)).length() + scroll);
        int index = cursor;
        long now = System.currentTimeMillis();
        boolean doubleClick = index == lastClickIndex && now - lastClickTime < DOUBLE_CLICK_MILLIS;
        lastClickTime = now;
        lastClickIndex = index;
        if (doubleClick) {
            selectWordAt(index);
        } else if (wasFocused && shift) {
            setCursor(anchor);
            setSelection(index);
        } else {
            dragging = true;
        }
    }

    /** Moves the selection's end with the mouse, scrolling when it goes past either side. */
    void drag(int mouseX) {
        if (dragging) {
            setSelection(indexAt(mouseX));
        }
    }

    void release() {
        dragging = false;
    }

    /** Carries a drag and the last click over from the box this one replaces, like when the editor rebuilds. */
    void takeMouseState(InfoTextField replaced) {
        dragging = replaced.dragging;
        lastClickTime = replaced.lastClickTime;
        lastClickIndex = replaced.lastClickIndex;
    }

    /** The character place under the mouse. One past the shown text off the sides. */
    private int indexAt(int mouseX) {
        int offset = mouseX - x - PADDING;
        if (offset < 0) {
            return Math.max(0, scroll - 1);
        }
        String shown = font().plainSubstrByWidth(text.substring(scroll), innerWidth());
        if (offset > font().width(shown)) {
            return Math.min(text.length(), scroll + shown.length() + 1);
        }
        return scroll + font().plainSubstrByWidth(shown, offset).length();
    }

    /** A whole part in { } when the place is inside one, otherwise the letters and digits around it. */
    private void selectWordAt(int index) {
        if (text.isEmpty()) {
            return;
        }
        int place = Math.min(index, text.length() - 1);
        int open = text.lastIndexOf('{', place);
        int close = text.indexOf('}', place);
        if (open >= 0 && close >= 0 && text.lastIndexOf('}', place - 1) < open) {
            setCursor(open);
            setSelection(close + 1);
            return;
        }
        if (!isWordChar(text.charAt(place)) && place > 0 && isWordChar(text.charAt(place - 1))) {
            place--;
        }
        if (!isWordChar(text.charAt(place))) {
            return;
        }
        int start = place;
        while (start > 0 && isWordChar(text.charAt(start - 1))) {
            start--;
        }
        int end = place + 1;
        while (end < text.length() && isWordChar(text.charAt(end))) {
            end++;
        }
        setCursor(start);
        setSelection(end);
    }

    private static boolean isWordChar(char character) {
        return Character.isLetterOrDigit(character) || character == '_';
    }

    /** Editing keys while focused. In a line, Backspace in an empty {} removes both. */
    void key(int key, boolean ctrl, boolean shift) {
        if (!focused) {
            return;
        }
        if (ctrl && key == InputConstants.KEY_A) {
            setCursor(text.length());
            setSelection(0);
        } else if (ctrl && key == InputConstants.KEY_C) {
            Minecraft.getInstance().keyboardHandler.setClipboard(selected());
        } else if (ctrl && key == InputConstants.KEY_V) {
            write(Minecraft.getInstance().keyboardHandler.getClipboard());
        } else if (ctrl && key == InputConstants.KEY_X) {
            Minecraft.getInstance().keyboardHandler.setClipboard(selected());
            write("");
        } else if (key == InputConstants.KEY_BACKSPACE) {
            if (lineBox && !ctrl && selected().isEmpty() && cursor > 0 && cursor < text.length() && text.charAt(cursor - 1) == '{'
                    && text.charAt(cursor) == '}') {
                setCursor(cursor + 1);
                delete(-2);
            } else if (ctrl) {
                deleteWords(-1);
            } else {
                delete(-1);
            }
        } else if (key == InputConstants.KEY_DELETE) {
            if (ctrl) {
                deleteWords(1);
            } else {
                delete(1);
            }
        } else if (key == InputConstants.KEY_HOME) {
            move(0, shift);
        } else if (key == InputConstants.KEY_END) {
            move(text.length(), shift);
        } else if (key == InputConstants.KEY_LEFT || key == InputConstants.KEY_RIGHT) {
            int direction = key == InputConstants.KEY_LEFT ? -1 : 1;
            if (shift) {
                setSelection(ctrl ? wordFrom(direction, selectionEnd) : step(selectionEnd, direction));
            } else if (ctrl) {
                setCursor(wordFrom(direction, cursor));
            } else {
                moveCursorBy(direction);
            }
        }
    }

    private void move(int place, boolean select) {
        if (select) {
            setSelection(place);
        } else {
            setCursor(place);
        }
    }

    /**
     * In a line, typing { writes {} with the cursor inside, or wraps the selected text, and typing } steps over the
     * } after the cursor.
     */
    void type(String typed) {
        if (!focused) {
            return;
        }
        // Before 26.1 an emoji arrives one half at a time, and the two must be written together
        if (typed.length() == 1 && Character.isHighSurrogate(typed.charAt(0))) {
            firstHalf = typed;
            return;
        }
        if (typed.length() == 1 && Character.isLowSurrogate(typed.charAt(0))) {
            typed = firstHalf + typed;
        }
        firstHalf = "";
        String before = text;
        int place = cursor;
        int start = Math.min(cursor, selectionEnd);
        String selected = selected();
        write(typed);
        boolean typedOne = lineBox && cursor == start + 1 && text.length() == before.length() - selected.length() + 1;
        if (!typedOne) {
            return;
        }
        char character = text.charAt(start);
        if (character == '{' && text.length() + selected.length() + 1 <= maxLength) {
            write(selected + "}");
            setCursor(start + 1 + selected.length());
            setSelection(start + 1);
        } else if (character == '}' && selected.isEmpty() && place < before.length() && before.charAt(place) == '}') {
            delete(1);
        }
    }

    /** At the cursor, like a tag clicked in the list. */
    void insert(String added) {
        write(added);
    }

    void draw(Draw draw) {
        draw.fill(x - 1, y - 1, x + width + 1, y + height + 1, BORDER_COLOR);
        draw.fill(x, y, x + width, y + height, BACKGROUND_COLOR);
        String shown = font().plainSubstrByWidth(text.substring(scroll), innerWidth());
        int shownCursor = cursor - scroll;
        int selection = selectionEnd - scroll;
        boolean cursorShown = shownCursor >= 0 && shownCursor <= shown.length();
        int textX = x + PADDING;
        int textY = y + (height - 8) / 2;
        drawText(draw, shown, textX, textY);

        if (focused && cursorShown && (System.currentTimeMillis() - focusedAt) / BLINK_MILLIS % 2 == 0) {
            int cursorX = textX + font().width(shown.substring(0, shownCursor));
            // Like 1.7.10: a line between characters, or an underscore after the last one
            if (cursor < text.length() || text.length() >= maxLength) {
                draw.fill(cursorX, textY - 1, cursorX + 1, textY + 1 + font().lineHeight, CURSOR_COLOR);
            } else {
                draw.textShadow("_", shown.isEmpty() ? cursorX : cursorX + 1, textY, Colors.TEXT_INPUT);
            }
        }
        // Only the part in view, since either end can be scrolled out of it
        int start = Math.max(0, Math.min(Math.min(shownCursor, selection), shown.length()));
        int end = Math.max(0, Math.min(Math.max(shownCursor, selection), shown.length()));
        if (start < end) {
            draw.selection(textX + font().width(shown.substring(0, start)), textY - 1,
                    textX + font().width(shown.substring(0, end)) - 1, textY + 1 + font().lineHeight);
        }
    }

    /** One piece per run of the same color. */
    private void drawText(Draw draw, String shown, int textX, int textY) {
        if (shown.isEmpty()) {
            return;
        }
        if (!highlighted) {
            draw.textShadow(shown, textX, textY, Colors.TEXT_INPUT);
            return;
        }
        if (!text.equals(highlightText)) {
            highlightText = text;
            highlight = InfoTextHighlight.read(text);
        }
        int pieceStart = 0;
        int pieceColor = color(scroll);
        for (int i = 1; i <= shown.length(); i++) {
            int color = i < shown.length() ? color(scroll + i) : 0;
            if (i == shown.length() || color != pieceColor) {
                String piece = shown.substring(pieceStart, i);
                draw.textShadow(piece, textX, textY, pieceColor);
                textX += font().width(piece);
                pieceStart = i;
                pieceColor = color;
            }
        }
    }

    /** Of the character at that place in the whole text. */
    private int color(int index) {
        if (index >= highlight.kinds.length) {
            return Colors.TEXT_INPUT;
        }
        InfoTextHighlight.Kind kind = highlight.kinds[index];
        return switch (kind) {
            case SYMBOL -> Colors.SYNTAX_SYMBOL;
            case TAG -> Colors.SYNTAX_TAG;
            case KEYWORD -> Colors.SYNTAX_KEYWORD;
            case NUMBER -> Colors.SYNTAX_NUMBER;
            case QUOTED -> Colors.SYNTAX_QUOTED;
            case FORMAT -> Colors.SYNTAX_FORMAT;
            case ICON -> Colors.SYNTAX_ICON;
            case MISTAKE -> Colors.SYNTAX_MISTAKE;
            case COLOR -> highlight.colors[index];
            case TEXT -> Colors.TEXT_INPUT;
        };
    }
}
