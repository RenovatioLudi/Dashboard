package gtnhqol.dashboard.client.infotext;

import gtnhqol.dashboard.client.Colors;
import gtnhqol.dashboard.client.Compat;
import gtnhqol.dashboard.client.Draw;
import gtnhqol.dashboard.client.Hud;
import gtnhqol.dashboard.hud.HudBounds;
import gtnhqol.dashboard.hud.HudElement;
import gtnhqol.dashboard.hud.HudLayout;
import gtnhqol.dashboard.hud.HudRegistry;
import gtnhqol.dashboard.infotext.IgiConverter;
import gtnhqol.dashboard.infotext.InfoTags;
import gtnhqol.dashboard.infotext.InfoTextBlock;
import gtnhqol.dashboard.infotext.InfoTextIcon;
import gtnhqol.dashboard.infotext.InfoTextLine;
import gtnhqol.dashboard.infotext.InfoTextMistake;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.screens.ChatScreen;

/**
 * The player's Info Text blocks. Each is an element that lives in the layout file, so every layout has its own. An
 * element stays registered once seen, and is only active while the current layout has its block.
 */
public final class InfoTextElements {

    public static final int LINE_HEIGHT = 10;
    static final int ICON_SIZE = InfoTextLine.ICON_SIZE;
    private static final int MARGIN = 2;
    private static final int EMPTY_WIDTH = 40;
    private static final int MAX_READ_LINES = 4096;

    /** Every block seen in any layout, by element id. */
    private static final Map<String, Block> BLOCKS = new LinkedHashMap<>();
    /** Forgets the line used longest ago once full. */
    private static final Map<String, InfoTextLine> READ_LINES = new LinkedHashMap<>(16, 0.75F, true) {

        @Override
        protected boolean removeEldestEntry(Map.Entry<String, InfoTextLine> eldest) {
            return size() > MAX_READ_LINES;
        }
    };

    private InfoTextElements() {
    }

    /** Set when AppleSkin is installed, which lets {exhaustion} be read. */
    public static void setAppleSkin(boolean installed) {
        VanillaInfoTags.appleSkin = installed;
    }

    /** Once all mods have added their effects. */
    public static void register() {
        InfoTags.tick = Compat::guiTicks;
        InfoTextLine.width = InfoTextDraw::width;
        InfoTextLine.spaceWidth = () -> Draw.font().width(" ");
        InfoTextLine.icons = InfoTextIcons::find;
        IgiConverter.translate = Compat::translate;
        VanillaInfoTags.register();
        NearbyPlayerInfoTags.register();
        ServerInfoTags.register();
        PotionInfoTags.register();
        HudRegistry.addLayoutListener(InfoTextElements::refresh);
        refresh();
    }

    private static void refresh() {
        // Read first, since loading another layout calls this again
        Map<String, InfoTextBlock> active = HudLayout.getInfoTextBlocks();
        for (Block block : BLOCKS.values()) {
            block.text = null;
        }
        List<String> shownLines = new ArrayList<>();
        for (Map.Entry<String, InfoTextBlock> entry : active.entrySet()) {
            Block block = BLOCKS.computeIfAbsent(entry.getKey(), Block::new);
            block.text = entry.getValue();
            if (HudLayout.isVisible(block.element)) {
                shownLines.addAll(block.text.lines);
            }
        }
        ServerInfoTags.updateNeeded(shownLines);
    }

    /** The server let you into a world. */
    public static void onLogin() {
        ServerInfoTags.reset();
    }

    /** Every client tick. */
    public static void tick() {
        VanillaInfoTags.tick();
        ServerInfoTags.tick();
    }

    public static void render(Draw draw) {
        for (Block block : BLOCKS.values()) {
            if (block.text != null && HudRegistry.shouldRender(block.element)) {
                int screenWidth = Hud.screenWidth();
                int screenHeight = Hud.screenHeight();
                draw.push(HudRegistry.getTransform(block.element, screenWidth, screenHeight));
                draw(draw, block.text, block.element.getDefaultBounds(screenWidth, screenHeight), false);
                draw.pop();
            }
        }
    }

    /** The name the player gave it, or the number from its id. */
    public static String getName(String elementId, InfoTextBlock text) {
        return text != null && text.name != null && !text.name.isEmpty() ? text.name
                : elementId.substring(HudLayout.INFO_TEXT_PREFIX.length());
    }

    /** As wide as the longest shown line and as tall as the shown lines, at the given top left corner. */
    public static HudBounds measure(InfoTextBlock text, int x, int y) {
        int width = 0;
        int shownLines = 0;
        if (text != null) {
            for (String line : text.lines) {
                InfoTextLine.Shown shown = read(line).getShown(false);
                if (shown != null) {
                    width = Math.max(width, shown.getWidth());
                    shownLines++;
                }
            }
        }
        if (shownLines == 0) {
            return new HudBounds(x, y, EMPTY_WIDTH, LINE_HEIGHT - 1);
        }
        return new HudBounds(x, y, Math.max(width, 1), shownLines * LINE_HEIGHT - 1);
    }

    private static InfoTextLine read(String line) {
        InfoTextLine read = READ_LINES.get(line);
        if (read == null) {
            read = InfoTextLine.read(line);
            READ_LINES.put(line, read);
        }
        return read;
    }

    public static boolean hasMistakes(String line) {
        return !read(line).getMistakes().isEmpty();
    }

    /** What is written wrong in the line. */
    public static List<String> getMistakes(String line) {
        List<String> texts = new ArrayList<>();
        for (InfoTextMistake mistake : read(line).getMistakes()) {
            texts.add(getText(mistake));
        }
        return texts;
    }

    public static String getText(InfoTextMistake mistake) {
        return Compat.translate("dashboard.info_text.mistake." + mistake.getKey(), mistake.getDetail());
    }

    /** How many of the first lines are shown right now, leaving out those an if hides. */
    public static int countShownLines(InfoTextBlock text, int lines, boolean markMistakes) {
        int shown = 0;
        for (int i = 0; i < Math.min(lines, text.lines.size()); i++) {
            if (read(text.lines.get(i)).getShown(markMistakes) != null) {
                shown++;
            }
        }
        return shown;
    }

    /**
     * What a click in chat would copy or run, and where it is on the screen.
     *
     * @param command null for a value to copy
     */
    public record ClickSpot(String text, String command, HudBounds bounds) {
    }

    /**
     * The value with |copy or |run= at this spot on the screen. Null when there is none.
     *
     * @param wholeLine for a value with |copy, the line it is in instead
     */
    public static ClickSpot findClickSpot(int mouseX, int mouseY, int screenWidth, int screenHeight,
            boolean wholeLine) {
        ClickSpot found = null;
        for (Block block : BLOCKS.values()) {
            if (block.text == null || !HudRegistry.shouldRender(block.element)) {
                continue;
            }
            HudBounds placed = HudLayout.getBounds(block.element, screenWidth, screenHeight);
            if (!placed.contains(mouseX, mouseY)) {
                continue;
            }
            float scale = HudLayout.getScale(block.element);
            HudBounds unscaled = measure(block.text, 0, 0);
            int y = 0;
            for (String typed : block.text.lines) {
                InfoTextLine.Shown shown = read(typed).getShown(false);
                if (shown == null) {
                    continue;
                }
                int lineWidth = shown.getWidth();
                int x = getLineX(block.text, unscaled, lineWidth);
                for (InfoTextLine.ClickPlace place : shown.getClickPlaces()) {
                    HudBounds value = getScreenBounds(placed, scale, x + place.left(), y,
                            place.right() - place.left());
                    if (value.contains(mouseX, mouseY)) {
                        found = wholeLine && place.command() == null
                                ? new ClickSpot(shown.getPlainText(), null,
                                        getScreenBounds(placed, scale, x, y, lineWidth))
                                : new ClickSpot(shown.getPlainText(place), place.command(), value);
                    }
                }
                y += LINE_HEIGHT;
            }
        }
        return found;
    }

    /** Where a part of a line is on the screen, from its place in a block that is not moved or resized. */
    private static HudBounds getScreenBounds(HudBounds placed, float scale, int x, int y, int width) {
        int left = placed.x + (int) Math.floor(x * scale);
        int top = placed.y + (int) Math.floor(y * scale);
        // Without the gap after the last letter
        int right = placed.x + (int) Math.ceil((x + width - 1) * scale);
        int bottom = placed.y + (int) Math.ceil((y + LINE_HEIGHT - 1) * scale);
        return new HudBounds(left, top, right - left, bottom - top);
    }

    private static int getLineX(InfoTextBlock text, HudBounds bounds, int lineWidth) {
        return switch (text.alignment) {
            case CENTER -> bounds.x + (bounds.width - lineWidth) / 2;
            case RIGHT -> bounds.getRight() - lineWidth;
            default -> bounds.x;
        };
    }

    /**
     * Each shown line aligned inside the bounds. Also the editor's preview, so both always look the same, except that
     * the preview marks mistakes red.
     */
    public static void draw(Draw draw, InfoTextBlock text, HudBounds bounds, boolean markMistakes) {
        if (text == null) {
            return;
        }
        boolean inChat = Compat.screen() instanceof ChatScreen;
        int y = bounds.y;
        for (String typed : text.lines) {
            InfoTextLine.Shown shown = read(typed).getShown(markMistakes);
            if (shown == null) {
                continue;
            }
            int x = getLineX(text, bounds, shown.getWidth());
            InfoTextDraw.draw(draw, shown.getText(), x, y);
            for (int i = 0; i < shown.getIconCount(); i++) {
                ((InfoTextIcons.Drawn) shown.getIcon(i)).draw(draw, x + shown.getIconX(i), y);
            }
            if (inChat) {
                // Under each value with |copy or |run=, without the gap after the last letter
                for (InfoTextLine.ClickPlace place : shown.getClickPlaces()) {
                    draw.fill(x + place.left(), y + 8, x + place.right() - 1, y + 9,
                            place.command() != null ? Colors.RUN_LINE : Colors.COPY_LINE);
                }
            }
            y += LINE_HEIGHT;
        }
    }

    /** What {icon:name} shows right now, at half size. Nothing for an unknown name or an empty slot. */
    public static void drawIcon(Draw draw, String name, int x, int y) {
        InfoTextIcon icon = InfoTextLine.findIcon(name);
        if (icon != null) {
            ((InfoTextIcons.Drawn) icon).draw(draw, x, y);
        }
    }

    /** Text with color codes, as it looks in a block. For the editor. */
    public static void drawText(Draw draw, String text, int x, int y) {
        InfoTextDraw.draw(draw, text, x, y);
    }

    public static int textWidth(String text) {
        return InfoTextDraw.width(text);
    }

    private static final class Block {

        private final HudElement element;
        private InfoTextBlock text;

        private Block(String elementId) {
            element = new HudElement(elementId, this::getDefaultBounds)
                    .setActiveCheck(() -> text != null)
                    .setDisplayName(() -> Compat.translate("dashboard.element.info_text", getName(elementId, text)));
            element.setPreview((canvas, screenWidth, screenHeight) -> {
                Draw draw = (Draw) canvas;
                draw.push(HudRegistry.getTransform(element, screenWidth, screenHeight));
                InfoTextElements.draw(draw, text, element.getDefaultBounds(screenWidth, screenHeight), false);
                draw.pop();
            });
            HudRegistry.register(element);
        }

        /** In the top left corner. */
        private HudBounds getDefaultBounds(int screenWidth, int screenHeight) {
            return measure(text, MARGIN, MARGIN);
        }
    }
}
