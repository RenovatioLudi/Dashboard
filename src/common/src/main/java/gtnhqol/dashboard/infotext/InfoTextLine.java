package gtnhqol.dashboard.infotext;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.function.Function;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;
import java.util.regex.Pattern;

/**
 * One Info Text line, read once into pieces: plain text, and the parts in { } that are filled in when drawn. A
 * backslash before a brace keeps it as text.
 */
public final class InfoTextLine {

    static final String BROKEN = "{?}";
    /** Also as \u00A7R, which |uppercase makes of it. */
    private static final Pattern RESET = Pattern.compile("\u00A7[rR]");
    private static final Pattern FORMATTING = Pattern.compile("\u00A7.");
    /** As wide as a half size icon. */
    public static final int ICON_SIZE = 8;
    private static final String EFFECT_PREFIX = "effect:";
    private static final String TEXTURE_PREFIX = "texture:";

    /** What {icon:name} shows each time it is drawn, or null for an unknown name. Set by the client. */
    public static Function<String, Supplier<List<InfoTextIcon>>> icons = name -> null;
    /** How wide text with its codes is drawn. Set by the client. */
    public static ToIntFunction<String> width = String::length;
    /** Set by the client. */
    public static IntSupplier spaceWidth = () -> 4;

    private final List<Piece> pieces;
    private final List<InfoTextMistake> mistakes;
    /** Lines with an if are hidden while it leaves them empty. Lines typed empty stay, as spacers. */
    private final boolean hasIf;
    private final Shown[] kept = new Shown[2];
    private final int[] keptTicks = new int[2];
    private final boolean[] isKept = new boolean[2];

    private InfoTextLine(List<Piece> pieces, List<InfoTextMistake> mistakes, boolean hasIf) {
        this.pieces = pieces;
        this.mistakes = mistakes;
        this.hasIf = hasIf;
    }

    public static InfoTextLine read(String line) {
        List<Piece> pieces = new ArrayList<>();
        List<InfoTextMistake> mistakes = new ArrayList<>();
        Deque<IfPiece> openIfs = new ArrayDeque<>();
        boolean hasIf = false;
        StringBuilder text = new StringBuilder();
        int index = 0;
        while (index < line.length()) {
            char current = line.charAt(index);
            if (current == '\\' && index + 1 < line.length() && isBrace(line.charAt(index + 1))) {
                text.append(line.charAt(index + 1));
                index += 2;
            } else if (current == '{') {
                List<Piece> target = openIfs.isEmpty() ? pieces : openIfs.peek().current;
                addText(target, text);
                int end = findPartEnd(line, index);
                String part = end < 0 ? null
                    : line.substring(index + 1, end)
                        .trim();
                index = end < 0 ? line.length() : end + 1;
                if (part != null && startsWithWord(part, "if")) {
                    IfPiece block = new IfPiece();
                    block.addBranch(part.substring(2), mistakes);
                    target.add(block);
                    openIfs.push(block);
                    hasIf = true;
                } else if (part != null && (startsWithWord(part, "else_if") || "else".equals(part))) {
                    String mistake = openIfs.isEmpty() ? "else_without_if"
                        : openIfs.peek().otherwise != null ? "after_else" : null;
                    if (mistake != null) {
                        target.add(brokenPiece(mistakes, mistake));
                    } else if ("else".equals(part)) {
                        openIfs.peek()
                            .startOtherwise();
                    } else {
                        openIfs.peek()
                            .addBranch(part.substring(7), mistakes);
                    }
                } else if ("end_if".equals(part)) {
                    if (openIfs.isEmpty()) {
                        target.add(brokenPiece(mistakes, "end_if_without_if"));
                    } else {
                        openIfs.pop();
                    }
                } else if (part != null && part.startsWith("icon:")) {
                    target.add(
                        readIcon(
                            part.substring("icon:".length())
                                .trim(),
                            mistakes));
                } else {
                    target.add(readPart(part, mistakes));
                }
            } else {
                text.append(current);
                index++;
            }
        }
        addText(openIfs.isEmpty() ? pieces : openIfs.peek().current, text);
        if (!openIfs.isEmpty()) {
            mistakes.add(new InfoTextMistake("unclosed_if"));
        }
        for (IfPiece block : openIfs) {
            block.broken = true;
        }
        return new InfoTextLine(pieces, mistakes, hasIf);
    }

    /** Like "if y < 40": the word, then a space or the end. */
    static boolean startsWithWord(String part, String word) {
        return part.startsWith(word) && (part.length() == word.length() || part.charAt(word.length()) == ' ');
    }

    /**
     * The first mistake inside one closed part, like "if y < 40" or "x|round", read the same way as in a line. Null
     * when
     * it reads fine. Mistakes between parts, like an {else} without an {if}, are left out.
     */
    static InfoTextMistake findMistake(String part) {
        List<InfoTextMistake> mistakes = new ArrayList<>();
        if (startsWithWord(part, "if")) {
            new IfPiece().addBranch(part.substring(2), mistakes);
        } else if (startsWithWord(part, "else_if")) {
            new IfPiece().addBranch(part.substring(7), mistakes);
        } else if (part.startsWith("icon:")) {
            readIcon(
                part.substring("icon:".length())
                    .trim(),
                mistakes);
        } else if (!"else".equals(part) && !"end_if".equals(part)) {
            readPart(part, mistakes);
        }
        return mistakes.isEmpty() ? null : mistakes.get(0);
    }

    private static Piece brokenPiece(List<InfoTextMistake> mistakes, InfoTextMistake mistake) {
        mistakes.add(mistake);
        return (out, tick, markMistakes) -> out.appendBroken(markMistakes);
    }

    private static Piece brokenPiece(List<InfoTextMistake> mistakes, String key) {
        return brokenPiece(mistakes, new InfoTextMistake(key));
    }

    static boolean isBrace(char character) {
        return character == '{' || character == '}';
    }

    /**
     * Where the part starting at this { ends. A } inside "quotes" does not count, unless the quote is never closed,
     * like while it is still being typed. -1 when the part has no end.
     */
    static int findPartEnd(String text, int open) {
        boolean inText = false;
        for (int i = open + 1; i < text.length(); i++) {
            char character = text.charAt(i);
            if (character == '"') {
                inText = !inText;
            } else if (character == '}' && !inText) {
                return i;
            }
        }
        return text.indexOf('}', open + 1);
    }

    private static void addText(List<Piece> pieces, StringBuilder text) {
        if (text.length() > 0) {
            String finished = text.toString();
            pieces.add((out, tick, markMistakes) -> out.text.append(finished));
            text.setLength(0);
        }
    }

    /**
     * Null when the part was never closed. A color or plain tag goes straight to its value, anything else is maths or a
     * check.
     */
    private static Piece readPart(String part, List<InfoTextMistake> mistakes) {
        if (part == null) {
            return brokenPiece(mistakes, "unclosed_part");
        }
        InfoTextColors.Code color = InfoTextColors.read(part);
        if (color != null) {
            if (color.isBroken()) {
                return brokenPiece(mistakes, color.getMistake());
            }
            return (out, tick, markMistakes) -> out.addFormatting(color);
        }
        InfoTextFormat format = InfoTextFormat.PLAIN;
        int formatStart = InfoTextFormat.findStart(part);
        if (formatStart >= 0) {
            format = InfoTextFormat.read(part.substring(formatStart + 1));
            if (format.isBroken()) {
                return brokenPiece(mistakes, format.getMistake());
            }
            part = part.substring(0, formatStart)
                .trim();
        }
        InfoTextFormat shownAs = format;
        InfoTag tag = InfoTags.find(part);
        if (tag != null) {
            return (out, tick, markMistakes) -> appendValue(out, tag.getValue(tick), shownAs);
        }
        InfoTextExpression expression = InfoTextExpression.read(part);
        if (expression.isBroken()) {
            return brokenPiece(mistakes, expression.getMistake());
        }
        return (out, tick, markMistakes) -> appendValue(out, expression.evaluate(tick), shownAs);
    }

    /** A reset inside the value goes back to the line's own color. */
    private static void appendValue(Shown out, Object value, InfoTextFormat format) {
        String text = format.apply(value);
        if (text == null) {
            out.text.append(BROKEN);
            return;
        }
        int start = out.text.length();
        out.text.append(RESET.matcher(text).replaceAll("$0" + out.formatting));
        if ((format.isCopyable() || format.getCommand() != null) && hasVisibleText(text)) {
            out.clickPlaces.add(new ClickPlace(start, out.text.length(), format.getCommand()));
        }
    }

    /** An icon's name, and maybe the command a click on it runs, like clock|run=/time set day. */
    private static Piece readIcon(String typed, List<InfoTextMistake> mistakes) {
        int formatStart = InfoTextFormat.findStart(typed);
        if (formatStart < 0) {
            return readIconName(typed, mistakes);
        }
        String formats = typed.substring(formatStart + 1);
        if (formats.indexOf('|') >= 0 || !formats.replace(" ", "").startsWith("run=")) {
            return brokenPiece(mistakes, "icon_format");
        }
        InfoTextFormat format = InfoTextFormat.read(formats);
        if (format.isBroken()) {
            return brokenPiece(mistakes, format.getMistake());
        }
        Piece icon = readIconName(typed.substring(0, formatStart).trim(), mistakes);
        return (out, tick, markMistakes) -> {
            int start = out.text.length();
            int iconsBefore = out.getIconCount();
            icon.appendTo(out, tick, markMistakes);
            if (out.getIconCount() > iconsBefore) {
                out.clickPlaces.add(new ClickPlace(start, out.text.length(), format.getCommand()));
            }
        };
    }

    /**
     * A live icon, like held or effect_1, which changes as it does. Otherwise an item by its id, like
     * minecraft:clock, an effect by its name or id, like effect:speed, or a picture by its path.
     */
    private static Piece readIconName(String name, List<InfoTextMistake> mistakes) {
        Supplier<List<InfoTextIcon>> found = icons.apply(name);
        if (found == null) {
            InfoTextMistake mistake;
            if (name.startsWith(EFFECT_PREFIX)) {
                mistake = new InfoTextMistake("unknown_effect", name.substring(EFFECT_PREFIX.length()));
            } else if (name.startsWith(TEXTURE_PREFIX)) {
                mistake = new InfoTextMistake("unknown_texture", name.substring(TEXTURE_PREFIX.length()));
            } else {
                mistake = new InfoTextMistake("unknown_item", name);
            }
            return brokenPiece(mistakes, mistake);
        }
        return (out, tick, markMistakes) -> found.get().forEach(out::addIcon);
    }

    /** What {icon:name} shows right now. Null for an unknown name or an empty slot. */
    public static InfoTextIcon findIcon(String name) {
        Supplier<List<InfoTextIcon>> found = icons.apply(name);
        List<InfoTextIcon> shown = found != null ? found.get() : null;
        return shown != null && !shown.isEmpty() ? shown.get(0) : null;
    }

    /**
     * The line as it is drawn right now, or null while an if leaves it empty. Marking makes the {?} of mistakes red.
     */
    public Shown getShown(boolean markMistakes) {
        return getShown(markMistakes, InfoTags.getTick());
    }

    Shown getShown(boolean markMistakes, int tick) {
        int slot = markMistakes ? 1 : 0;
        if (isKept[slot] && keptTicks[slot] == tick) {
            return kept[slot];
        }
        Shown out = new Shown();
        appendAll(pieces, out, tick, markMistakes);
        kept[slot] = hasIf && out.icons.isEmpty() && !hasVisibleText(out.text) ? null : out;
        keptTicks[slot] = tick;
        isKept[slot] = true;
        return kept[slot];
    }

    /** Anything but \u00A7 codes. */
    private static boolean hasVisibleText(CharSequence text) {
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) == '\u00A7') {
                i++;
            } else {
                return true;
            }
        }
        return false;
    }

    public List<InfoTextMistake> getMistakes() {
        return mistakes;
    }

    private static void appendAll(List<Piece> pieces, Shown out, int tick, boolean markMistakes) {
        for (Piece piece : pieces) {
            piece.appendTo(out, tick, markMistakes);
        }
    }

    /** A line as drawn: its text, with room left at each icon's place. */
    public static final class Shown {

        private final StringBuilder text = new StringBuilder();
        private final List<InfoTextIcon> icons = new ArrayList<>(0);
        private final List<Integer> iconPlaces = new ArrayList<>(0);
        private final List<ClickPlace> clickPlaces = new ArrayList<>(0);
        private final StringBuilder formatting = new StringBuilder();
        private String finished;
        private int measured = -1;
        private int[] iconXs;
        private boolean clickPlacesMeasured;

        /** Like Minecraft, a color also ends the styles before it. */
        private void addFormatting(InfoTextColors.Code added) {
            String code = added.get();
            text.append(code);
            if (added.startsOver()) {
                formatting.setLength(0);
            }
            formatting.append(code);
        }

        private void appendBroken(boolean markMistakes) {
            if (markMistakes) {
                text.append(InfoTextColors.Format.RED.getCode())
                    .append(BROKEN)
                    .append(InfoTextColors.Format.RESET.getCode())
                    .append(formatting);
            } else {
                text.append(BROKEN);
            }
        }

        private void addIcon(InfoTextIcon icon) {
            icons.add(icon);
            iconPlaces.add(text.length());
            appendIconRoom();
        }

        /** Spaces at least as wide as an icon. */
        private void appendIconRoom() {
            int space = Math.max(1, spaceWidth.getAsInt());
            for (int room = 0; room < ICON_SIZE; room += space) {
                text.append(' ');
            }
        }

        public String getText() {
            if (finished == null) {
                finished = text.toString();
            }
            return finished;
        }

        /** Measured once, since the same line is measured and drawn many times a tick. */
        public int getWidth() {
            if (measured < 0) {
                measured = InfoTextLine.width.applyAsInt(getText());
            }
            return measured;
        }

        public int getIconCount() {
            return icons.size();
        }

        public InfoTextIcon getIcon(int index) {
            return icons.get(index);
        }

        /** From the line's left edge. */
        public int getIconX(int index) {
            if (iconXs == null) {
                iconXs = new int[icons.size()];
                for (int i = 0; i < iconXs.length; i++) {
                    iconXs[i] = InfoTextLine.width.applyAsInt(getText().substring(0, iconPlaces.get(i)));
                }
            }
            return iconXs[index];
        }

        /** Each value with |copy or |run=, measured. */
        public List<ClickPlace> getClickPlaces() {
            if (!clickPlacesMeasured) {
                for (ClickPlace place : clickPlaces) {
                    place.left = InfoTextLine.width.applyAsInt(getText().substring(0, place.start));
                    place.right = InfoTextLine.width.applyAsInt(getText().substring(0, place.end));
                }
                clickPlacesMeasured = true;
            }
            return clickPlaces;
        }

        /** The value without colors. */
        public String getPlainText(ClickPlace place) {
            return removeFormatting(getText().substring(place.start, place.end));
        }

        /** The whole line without colors, and without the room its icons take up. */
        public String getPlainText() {
            return removeFormatting(getText()).replaceAll(" {2,}", " ").trim();
        }

        private static String removeFormatting(String text) {
            return FORMATTING.matcher(text).replaceAll("");
        }
    }

    /** A value you can click while chat is open. */
    public static final class ClickPlace {

        private final int start;
        private final int end;
        /** Null when a click copies the value. */
        private final String command;
        private int left;
        private int right;

        private ClickPlace(int start, int end, String command) {
            this.start = start;
            this.end = end;
            this.command = command;
        }

        public String command() {
            return command;
        }

        /** From the line's left edge. */
        public int left() {
            return left;
        }

        public int right() {
            return right;
        }
    }

    private interface Piece {

        void appendTo(Shown out, int tick, boolean markMistakes);
    }

    /** An {if} block with its {else_if} and {else} parts. Shows the first part whose check is true. */
    private static final class IfPiece implements Piece {

        private final List<InfoTextExpression> checks = new ArrayList<>();
        private final List<List<Piece>> branches = new ArrayList<>();
        private List<Piece> otherwise;
        private List<Piece> current;
        private boolean broken;

        private void addBranch(String check, List<InfoTextMistake> mistakes) {
            InfoTextExpression expression = InfoTextExpression.read(check);
            if (expression.isBroken()) {
                mistakes.add(expression.getMistake());
                broken = true;
            } else if (!expression.canBeCheck()) {
                mistakes.add(new InfoTextMistake("not_a_check", check.trim()));
                broken = true;
            }
            checks.add(expression);
            current = new ArrayList<>();
            branches.add(current);
        }

        private void startOtherwise() {
            otherwise = new ArrayList<>();
            current = otherwise;
        }

        @Override
        public void appendTo(Shown out, int tick, boolean markMistakes) {
            if (broken) {
                out.appendBroken(markMistakes);
                return;
            }
            for (int i = 0; i < checks.size(); i++) {
                Object result = checks.get(i)
                    .evaluate(tick);
                if (!(result instanceof Boolean)) {
                    out.appendBroken(markMistakes && result != null);
                    return;
                }
                if ((Boolean) result) {
                    appendAll(branches.get(i), out, tick, markMistakes);
                    return;
                }
            }
            if (otherwise != null) {
                appendAll(otherwise, out, tick, markMistakes);
            }
        }
    }
}
