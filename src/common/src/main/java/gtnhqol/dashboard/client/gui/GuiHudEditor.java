package gtnhqol.dashboard.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import gtnhqol.dashboard.Dashboard;
import gtnhqol.dashboard.client.Colors;
import gtnhqol.dashboard.client.Compat;
import gtnhqol.dashboard.hud.ImageView;
import gtnhqol.dashboard.hud.ElementOpacity;
import gtnhqol.dashboard.client.ImagePan;
import gtnhqol.dashboard.client.ImageElements;
import gtnhqol.dashboard.client.ArmorHud;
import gtnhqol.dashboard.client.Draw;
import gtnhqol.dashboard.client.GuiHelpers;
import gtnhqol.dashboard.client.Icons;
import gtnhqol.dashboard.client.Keys;
import gtnhqol.dashboard.client.ModHud;
import gtnhqol.dashboard.client.TextFit;
import gtnhqol.dashboard.hud.AvoidOverlap;
import gtnhqol.dashboard.hud.AvoidSide;
import gtnhqol.dashboard.hud.DashboardConfig;
import gtnhqol.dashboard.hud.EditorModFilter;
import gtnhqol.dashboard.hud.ElementSnap;
import gtnhqol.dashboard.hud.HudBounds;
import gtnhqol.dashboard.hud.HudElement;
import gtnhqol.dashboard.hud.HudLayout;
import gtnhqol.dashboard.hud.HudRegistry;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BooleanSupplier;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/** The HUD editor: a box per element, so players can see and grab elements even while they are not showing. */
public class GuiHudEditor extends DashboardScreen {

    private static final int BUTTON_GAP = 3;
    private static final int SNAP_DISTANCE = 4;
    private static final int CENTER_MARK_LENGTH = 3;
    private static final float POSITION_TEXT_SCALE = 0.75f;
    private static final int OUTSIDE_NAME_PADDING = 1;
    private static final int HELP_ICON_SIZE = 12;
    private static final int HELP_CLICKS_TO_GIVE_UP = 10;
    private static final int TITLE_ROW_HEIGHT = HELP_ICON_SIZE;
    private static final int TITLE_ROW_GAP = 4;
    private static final int MENU_PADDING = 6;
    private static final int GRID_SIZE = 20;
    private static final int SAME_SPOT_OVERLAP_PERCENT = 75;

    /**
     * Where boxes overlap, elements that are showing come first, then smaller boxes, so small elements on top of big
     * ones can still be grabbed.
     */
    private static final Comparator<ElementBox> PICK_PRIORITY = Comparator
            .comparing((ElementBox box) -> !box.showing)
            .thenComparingInt(box -> box.bounds.getArea());

    /** Every element's box for the current frame, most important first. */
    private final List<ElementBox> boxes = new ArrayList<>();
    private final Map<HudElement, HudBounds> boxBounds = new IdentityHashMap<>();
    private final List<List<Button>> buttonRows = new ArrayList<>();
    private final Map<Button, Runnable> actions = new IdentityHashMap<>();
    private final Map<Button, Toggle> toggles = new IdentityHashMap<>();
    private Button customizeButton;
    private Button resetButton;
    private final HoldButton resetHold = new HoldButton();
    private Button infoTextButton;
    private Button modsButton;
    private ModFilterDropdown modFilter;
    private Button elementsButton;
    private ElementListDropdown elementList;
    private String title;
    private int menuWidth;
    private int menuHeight;
    private HudElement draggedElement;
    private boolean carryingElement;
    private HudElement attachingElement;
    private HudElement avoidingElement;
    private int grabOffsetX;
    private int grabOffsetY;
    private ElementSnap elementSnap;
    /** How far the menu was dragged from its default spot. Not saved. */
    private int menuOffsetX;
    private int menuOffsetY;
    private boolean draggingMenu;
    private boolean menuHidden;
    private int helpClicks;
    private final ImagePan imagePan = new ImagePan();
    private int menuGrabOffsetX;
    private int menuGrabOffsetY;

    @Override
    protected void init() {
        ImageElements.ensureLoaded();
        buttonRows.clear();
        actions.clear();
        toggles.clear();

        List<Button> toggleRow = new ArrayList<>();
        toggleRow.add(toggleButton("grid", () -> DashboardConfig.get().showGrid,
                () -> DashboardConfig.get().showGrid = !DashboardConfig.get().showGrid));
        toggleRow.add(toggleButton("preview", () -> DashboardConfig.get().showPreview,
                () -> DashboardConfig.get().showPreview = !DashboardConfig.get().showPreview));
        toggleRow.add(toggleButton("labels", () -> DashboardConfig.get().showLabels,
                () -> DashboardConfig.get().showLabels = !DashboardConfig.get().showLabels));
        toggleRow.add(toggleButton("positions", () -> DashboardConfig.get().showPositions,
                () -> DashboardConfig.get().showPositions = !DashboardConfig.get().showPositions));
        buttonRows.add(toggleRow);

        List<Button> screenRow = new ArrayList<>();
        customizeButton = button("customize", () -> Compat.setScreen(new CustomizeScreen(this)));
        screenRow.add(customizeButton);
        infoTextButton = button("info_text", () -> Compat.setScreen(new InfoTextScreen(this)));
        screenRow.add(infoTextButton);
        buttonRows.add(screenRow);

        List<Button> actionRow = new ArrayList<>();
        actionRow.add(button("done", this::onClose));
        resetButton = button("reset", GuiHudEditor::resetShownMods);
        actionRow.add(resetButton);
        elementsButton = button("elements", () -> elementList.toggle());
        actionRow.add(elementsButton);
        modsButton = button("mods", () -> modFilter.toggle());
        actionRow.add(modsButton);
        buttonRows.add(actionRow);
        modFilter = new ModFilterDropdown(this);
        elementList = new ElementListDropdown(this, this::carry);

        title = Compat.translate("dashboard.editor.title");
        menuWidth = calculateMenuWidth();
        menuHeight = calculateMenuHeight();
        updateToggleStates();
        positionButtons();
        setMenuHidden(menuHidden);
    }

    private Button button(String name, Runnable action) {
        String text = Compat.translate("dashboard.editor.button." + name);
        int width = Math.max(GuiHelpers.BUTTON_HEIGHT, Draw.font().width(text) + 12);
        Button button = Button.builder(Component.literal(text), pressed -> { })
                .bounds(0, 0, width, GuiHelpers.BUTTON_HEIGHT).build();
        actions.put(button, action);
        return button;
    }

    /** Looks pressed (greyed) while off, but can still be clicked to switch it back. */
    private Button toggleButton(String name, BooleanSupplier on, Runnable flip) {
        Button button = button(name, () -> {
            flip.run();
            DashboardConfig.save();
            updateToggleStates();
        });
        toggles.put(button, new Toggle(name, on));
        return button;
    }

    private void updateToggleStates() {
        toggles.forEach((button, toggle) -> button.active = toggle.on.getAsBoolean());
    }

    private void setMenuHidden(boolean hidden) {
        menuHidden = hidden;
        draggingMenu = false;
        modFilter.close();
        elementList.close();
        for (Button button : actions.keySet()) {
            //#if <=26.3
            button.visible = !hidden;
            //#else
            button.setVisible(!hidden);
            //#endif
        }
    }

    /** The menu and its lists, which take clicks and scrolling before the elements under them. */
    private boolean isOverMenu(int mouseX, int mouseY) {
        return !menuHidden && (getMenuBounds().contains(mouseX, mouseY) || modFilter.contains(mouseX, mouseY)
                || elementList.contains(mouseX, mouseY));
    }

    /** Greyed toggles count too. */
    private static boolean isOver(Button button, int mouseX, int mouseY) {
        //#if <=26.3
        boolean shown = button.visible;
        //#else
        boolean shown = button.isVisible();
        //#endif
        return shown && new HudBounds(button.getX(), button.getY(), button.getWidth(), button.getHeight())
                        .contains(mouseX, mouseY);
    }

    private Button findButtonAt(int mouseX, int mouseY) {
        for (List<Button> row : buttonRows) {
            for (Button button : row) {
                if (isOver(button, mouseX, mouseY)) {
                    return button;
                }
            }
        }
        return null;
    }

    private void positionButtons() {
        HudBounds menu = getMenuBounds();
        int centerX = menu.x + menu.width / 2;
        int y = menu.y + MENU_PADDING + TITLE_ROW_HEIGHT + TITLE_ROW_GAP;
        for (List<Button> row : buttonRows) {
            int x = centerX - getRowWidth(row) / 2;
            for (Button button : row) {
                button.setX(x);
                button.setY(y);
                x += button.getWidth() + BUTTON_GAP;
            }
            y += GuiHelpers.BUTTON_HEIGHT + BUTTON_GAP;
        }
    }

    private static int getRowWidth(List<Button> row) {
        int rowWidth = -BUTTON_GAP;
        for (Button button : row) {
            rowWidth += button.getWidth() + BUTTON_GAP;
        }
        return rowWidth;
    }

    /** Starts in the middle of the screen and can be dragged from there. */
    private HudBounds getMenuBounds() {
        int x = HudLayout.clampToScreen(getMenuDefaultX() + menuOffsetX, menuWidth, width);
        int y = HudLayout.clampToScreen(getMenuDefaultY() + menuOffsetY, menuHeight, height);
        return new HudBounds(x, y, menuWidth, menuHeight);
    }

    private int calculateMenuWidth() {
        int contentWidth = Draw.font().width(title) + BUTTON_GAP * 2 + HELP_ICON_SIZE;
        for (List<Button> row : buttonRows) {
            contentWidth = Math.max(contentWidth, getRowWidth(row));
        }
        return contentWidth + MENU_PADDING * 2;
    }

    private int calculateMenuHeight() {
        int rowsHeight = buttonRows.size() * (GuiHelpers.BUTTON_HEIGHT + BUTTON_GAP) - BUTTON_GAP;
        return MENU_PADDING * 2 + TITLE_ROW_HEIGHT + TITLE_ROW_GAP + rowsHeight;
    }

    private int getMenuDefaultX() {
        return width / 2 - menuWidth / 2;
    }

    private int getMenuDefaultY() {
        return (height - menuHeight) / 2;
    }

    private void dragMenuTo(int mouseX, int mouseY) {
        menuOffsetX = HudLayout.clampToScreen(mouseX - menuGrabOffsetX, menuWidth, width) - getMenuDefaultX();
        menuOffsetY = HudLayout.clampToScreen(mouseY - menuGrabOffsetY, menuHeight, height) - getMenuDefaultY();
        positionButtons();
    }

    @Override
    protected void draw(Draw draw, int mouseX, int mouseY, float partialTick) {
        boolean leftDown = isMouseDown(InputConstants.MOUSE_BUTTON_LEFT);
        if (imagePan.isActive()) {
            imagePan.update(isMouseDown(InputConstants.MOUSE_BUTTON_MIDDLE), mouseX, mouseY, width, height);
        }
        if (draggedElement != null) {
            if (carryingElement || leftDown) {
                dragTo(mouseX, mouseY);
            } else {
                draggedElement = null;
            }
        }
        if (draggingMenu) {
            if (leftDown) {
                dragMenuTo(mouseX, mouseY);
            } else {
                draggingMenu = false;
            }
        }

        if (resetHold.update(isOver(resetButton, mouseX, mouseY), isMouseDown(InputConstants.MOUSE_BUTTON_LEFT))) {
            actions.get(resetButton).run();
        }
        updateBoxes();
        if (modFilter.isOpen()) {
            modFilter.placeAt(modsButton, width, height);
            modFilter.updateHandleDrag(mouseY, leftDown);
        }
        if (elementList.isOpen()) {
            elementList.placeAt(elementsButton, width, height);
            elementList.updateHandleDrag(mouseY, leftDown);
        }
        boolean overMenu = draggingMenu || isOverMenu(mouseX, mouseY);
        HudElement highlighted = draggedElement;
        if (highlighted == null && !overMenu) {
            ElementBox hovered = findBoxAt(mouseX, mouseY);
            highlighted = hovered != null ? hovered.element : null;
        }
        // Only the box lights up, its tooltip would cover the list
        HudElement hoveredInList = elementList.getElementAt(mouseX, mouseY);

        if (DashboardConfig.get().showGrid) {
            drawGrid(draw);
        }
        if (DashboardConfig.get().showPreview) {
            drawPreviews(draw);
        }

        draw.startLayer();
        HudElement focused = hoveredInList != null ? hoveredInList : highlighted;
        drawElementBoxes(draw, focused);
        draw.startLayer();
        if (draggedElement != null && elementSnap != null) {
            for (HudBounds guide : elementSnap.getGuides()) {
                draw.fill(guide.x, guide.y, guide.getRight(), guide.getBottom(), Colors.AVOID_LINE);
            }
        }
        if (attachingElement != null) {
            drawLinkLine(draw, attachingElement, mouseX, mouseY, Colors.ATTACH_LINE, false);
        } else if (avoidingElement != null) {
            drawLinkLine(draw, avoidingElement, mouseX, mouseY, Colors.AVOID_LINE, false);
        } else if (focused != null) {
            drawAttachLines(draw, focused);
            drawAvoidLines(draw, focused);
            drawAvoidPreview(draw, focused);
        }
        if (!menuHidden) {
            drawMenuPanel(draw, mouseX, mouseY);
        }
        for (List<Button> row : buttonRows) {
            for (Button button : row) {
                renderWidget(draw, button, mouseX, mouseY, partialTick);
            }
        }
        if (!menuHidden) {
            resetHold.draw(draw, resetButton);
        }
        draw.startLayer();
        if (modFilter.isOpen()) {
            modFilter.draw(draw, mouseX, mouseY, partialTick);
        }
        if (elementList.isOpen()) {
            elementList.draw(draw, mouseX, mouseY, partialTick);
        }

        draw.startLayer();
        if (highlighted != null && draggedElement == null) {
            List<String> tooltip = getTooltip(highlighted);
            GuiHelpers.wrapTooltip(tooltip, mouseX, width);
            draw.tooltip(tooltip, mouseX, mouseY);
        } else if (!draggingMenu) {
            List<String> menuTooltip = getMenuTooltip(mouseX, mouseY);
            if (!menuTooltip.isEmpty()) {
                draw.tooltip(menuTooltip, mouseX, mouseY);
            }
        }
        draw.endLayer();
        draw.endLayer();
        draw.endLayer();
        draw.endLayer();
    }

    /** Samples for elements that are not showing, so players see what they are moving. */
    private void drawPreviews(Draw draw) {
        List<HudBounds> taken = new ArrayList<>();
        for (ElementBox box : boxes) {
            if (box.showing) {
                taken.add(box.bounds);
            }
        }
        List<HudElement> onTop = new ArrayList<>();
        for (ElementBox box : boxes) {
            if (box.showing || box.element.getPreview() == null || !HudLayout.isVisible(box.element)) {
                continue;
            }
            if (box.element.isPreviewOnTop()) {
                onTop.add(box.element);
            } else if (taken.stream().noneMatch(other -> isSameSpot(box.bounds, other))) {
                drawPreview(draw, box.element);
                taken.add(box.bounds);
            }
        }
        for (HudElement element : onTop) {
            drawPreview(draw, element);
        }
    }

    /** A preview that breaks is turned off, so one broken mod can not break the whole editor. */
    private void drawPreview(Draw draw, HudElement element) {
        HudElement.PreviewRenderer preview = element.getPreview();
        if (preview == null) {
            return;
        }
        HudRegistry.setDrawingPreview(true);
        try {
            preview.drawPreview(draw, width, height);
        } catch (RuntimeException e) {
            Dashboard.LOGGER.error("HUD preview of {} failed, turning it off", element.getId(), e);
            element.setPreview(null);
        } finally {
            HudRegistry.setDrawingPreview(false);
        }
    }

    /** Measured against the bigger box. */
    private static boolean isSameSpot(HudBounds a, HudBounds b) {
        int biggerArea = Math.max(a.getArea(), b.getArea());
        return biggerArea > 0 && a.getOverlapArea(b) >= biggerArea * SAME_SPOT_OVERLAP_PERCENT / 100;
    }

    /** Lines start from the screen center, so centered elements sit on a line. */
    private void drawGrid(Draw draw) {
        int centerX = width / 2;
        int centerY = height / 2;
        for (int x = centerX % GRID_SIZE; x < width; x += GRID_SIZE) {
            draw.fill(x, 0, x + 1, height, x == centerX ? Colors.GRID_CENTER : Colors.GRID);
        }
        for (int y = centerY % GRID_SIZE; y < height; y += GRID_SIZE) {
            draw.fill(0, y, width, y + 1, y == centerY ? Colors.GRID_CENTER : Colors.GRID);
        }
    }

    private void drawMenuPanel(Draw draw, int mouseX, int mouseY) {
        HudBounds menu = getMenuBounds();
        draw.fill(menu.x, menu.y, menu.getRight(), menu.getBottom(), Colors.MENU_BACKGROUND);
        int titleY = menu.y + MENU_PADDING + (TITLE_ROW_HEIGHT - Draw.font().lineHeight) / 2 + 1;
        draw.textShadow(title, menu.x + MENU_PADDING, titleY, Colors.TEXT);

        HudBounds help = getHelpIconBounds(menu);
        boolean hovered = help.contains(mouseX, mouseY) && !draggingMenu;
        Icons.drawCentered(draw, Icons.HELP, help.x + help.width / 2, help.y + help.height / 2,
                hovered ? Colors.BUTTON_TEXT_HOVERED : Colors.BUTTON_TEXT);
    }

    private static HudBounds getHelpIconBounds(HudBounds menu) {
        return new HudBounds(menu.getRight() - MENU_PADDING - HELP_ICON_SIZE, menu.y + MENU_PADDING, HELP_ICON_SIZE,
                HELP_ICON_SIZE);
    }

    /** The first line is the title. The keys are the ones bound in Controls, so the text follows rebinding. */
    private void addHelpLines(List<String> lines) {
        String reset = Compat.keyName(Keys.reset);
        lines.add(translate(getHelpTitleKey()));
        lines.add(noteLine("help_tooltip.point"));
        lines.add(helpLine("move", Compat.keyName(Keys.freeMoveModifier)));
        lines.add(helpLine("nudge"));
        lines.add(helpLine("toggle"));
        lines.add(helpLine("reset", reset));
        String size = Compat.keyName(Keys.sizeModifier);
        lines.add(helpLine("resize", size));
        // Left out where the reset key is bound with that modifier, which then resets the position
        if (!Compat.isModifierOf(Keys.sizeModifier, Keys.reset)) {
            lines.add(helpLine("reset_size", size, reset));
        }
        String opacity = Compat.keyName(Keys.opacityModifier);
        lines.add(helpLine("opacity", opacity));
        if (!Compat.isModifierOf(Keys.opacityModifier, Keys.reset)) {
            lines.add(helpLine("reset_opacity", opacity, reset));
        }
        lines.add(helpLine("lock", Compat.keyName(Keys.lock)));
        String attach = Compat.keyName(Keys.attach);
        lines.add(helpLine("attach", attach, attach));
        lines.add(helpLine("snap", Compat.keyName(Keys.snap)));
        String avoid = Compat.keyName(Keys.avoid);
        lines.add(helpLine("avoid", avoid, avoid));
        lines.add(helpLine("avoid_direction", Compat.keyName(Keys.avoidDirection)));
    }

    private String getHelpTitleKey() {
        if (helpClicks >= 7) {
            return "help_tooltip.title_7";
        }
        if (helpClicks >= 5) {
            return "help_tooltip.title_5";
        }
        return helpClicks >= 3 ? "help_tooltip.title_3" : "help_tooltip.title";
    }

    /** One control in the help tooltip's bullet list. */
    private static String helpLine(String name, Object... keys) {
        return "§7" + GuiHelpers.BULLET + translate("help_tooltip." + name, keys);
    }

    /** A gray line under a tooltip's first line. */
    private static String noteLine(String key, Object... args) {
        return "§7" + translate(key, args);
    }

    private static String translate(String key, Object... args) {
        return Compat.translate("dashboard.editor." + key, args);
    }

    /** Turns the empty lines into a line across the tooltip, drawn with struck through dashes. */
    private static void fillSeparators(List<String> lines, int maxWidth) {
        int width = 0;
        for (String line : lines) {
            width = Math.max(width, Draw.font().width(line));
        }
        // Rounded up, so the line reaches the right edge. Not past the width lines are wrapped at, or the loader wraps
        // the dashes onto a line of their own
        int dashWidth = Math.max(1, Draw.font().width("-"));
        char[] dashes = new char[Math.min((width + dashWidth - 1) / dashWidth, maxWidth / dashWidth)];
        Arrays.fill(dashes, '-');
        String separator = "§8§m" + new String(dashes);
        lines.replaceAll(line -> line.isEmpty() ? separator : line);
    }

    private List<String> getMenuTooltip(int mouseX, int mouseY) {
        List<String> lines = new ArrayList<>();
        if (!menuHidden && getHelpIconBounds(getMenuBounds()).contains(mouseX, mouseY)) {
            if (helpClicks >= HELP_CLICKS_TO_GIVE_UP) {
                lines.add(translate("help_tooltip.give_up"));
                return lines;
            }
            addHelpLines(lines);
            lines.add("");
            lines.add(noteLine("help_tooltip.menu", Compat.keyName(Keys.hideMenu)));
            lines.add(noteLine("help_tooltip.change_keys"));
            lines.add(noteLine("help_tooltip.layout", HudLayout.getActiveLayout(), HudLayout.LAYOUT_COUNT,
                    Compat.keyName(Keys.nextLayout)));
        }
        toggles.forEach((button, toggle) -> {
            if (isOver(button, mouseX, mouseY)) {
                lines.add(translate("button." + toggle.name + (toggle.on.getAsBoolean() ? ".on" : ".off")));
            }
        });
        // Not while held, since it would cover the button filling up
        if (!resetHold.isHeld() && isOver(resetButton, mouseX, mouseY)) {
            lines.add(translate("reset_tooltip"));
            lines.add(noteLine("reset_tooltip.locked"));
        }
        if (isOver(customizeButton, mouseX, mouseY)) {
            lines.add(translate("customize_tooltip"));
            lines.add(noteLine("customize_tooltip.bars"));
            lines.add(noteLine("customize_tooltip.sections"));
        }
        if (isOver(infoTextButton, mouseX, mouseY)) {
            lines.add(translate("info_text_tooltip"));
            lines.add(noteLine("info_text_tooltip.content"));
        }
        if (!elementList.isOpen() && isOver(elementsButton, mouseX, mouseY)) {
            lines.add(translate("elements_tooltip"));
            lines.add(noteLine("elements_tooltip.hover"));
            lines.add(noteLine("elements_tooltip.grab"));
            lines.add(noteLine("elements_tooltip.toggle"));
        }
        if (!modFilter.isOpen() && isOver(modsButton, mouseX, mouseY)) {
            lines.add(translate("mods_tooltip"));
            lines.add(noteLine("mods_tooltip.game"));
            lines.add(noteLine("mods_tooltip.ctrl"));
        }
        GuiHelpers.wrapTooltip(lines, mouseX, width);
        fillSeparators(lines, GuiHelpers.getTooltipWidth(mouseX, width));
        return lines;
    }

    /**
     * The most important boxes are drawn last, so they end up on top. Names that do not fit their box go outside it,
     * after every box so no box covers them, and the highlighted one last.
     */
    private void drawElementBoxes(Draw draw, HudElement highlighted) {
        float smallScale = getSmallTextScale();
        List<ElementBox> namesOutside = new ArrayList<>();
        ElementBox highlightedNameOutside = null;
        boolean labels = DashboardConfig.get().showLabels;
        for (int i = boxes.size() - 1; i >= 0; i--) {
            ElementBox box = boxes.get(i);
            boolean isHighlighted = box.element == highlighted;
            drawElementBox(draw, box, isHighlighted);
            if (labels && !drawNameInside(draw, box.element, box.bounds, smallScale)) {
                if (isHighlighted) {
                    highlightedNameOutside = box;
                } else {
                    namesOutside.add(box);
                }
            }
        }
        if (highlightedNameOutside != null) {
            namesOutside.add(highlightedNameOutside);
        }
        for (ElementBox box : namesOutside) {
            drawNameOutside(draw, box.element.getDisplayName(), box.bounds, smallScale);
        }
    }

    /** About half size, but only at sizes where each font pixel is whole screen pixels, so the text stays sharp. */
    private static float getSmallTextScale() {
        int guiScale = HudLayout.getGameGuiScale();
        return (float) ((guiScale + 1) / 2) / guiScale;
    }

    private void drawElementBox(Draw draw, ElementBox box, boolean highlighted) {
        HudElement element = box.element;
        HudBounds bounds = box.bounds;

        int fillColor;
        int borderColor;
        if (!HudLayout.isVisible(element)) {
            fillColor = Colors.HIDDEN_FILL;
            borderColor = Colors.HIDDEN_BORDER;
        } else if (box.showing) {
            fillColor = Colors.SHOWING_FILL;
            borderColor = Colors.SHOWING_BORDER;
        } else {
            fillColor = Colors.NOT_SHOWING_FILL;
            borderColor = Colors.NOT_SHOWING_BORDER;
        }
        if (highlighted) {
            borderColor = Colors.HIGHLIGHT_BORDER;
        }

        draw.fill(bounds.x, bounds.y, bounds.getRight(), bounds.getBottom(), fillColor);
        draw.outline(bounds, borderColor);
        int centerX = bounds.x + bounds.width / 2;
        draw.fill(centerX, bounds.y, centerX + 1, bounds.y + CENTER_MARK_LENGTH, borderColor);
        drawStateIcons(draw, element, bounds.getRight(), bounds.y);
        if (DashboardConfig.get().showPositions) {
            drawPosition(draw, bounds);
        }
    }

    /** The element's middle, measured from the middle of the screen. */
    private void drawPosition(Draw draw, HudBounds bounds) {
        int fromCenterX = bounds.x + bounds.width / 2 - width / 2;
        int fromCenterY = height / 2 - (bounds.y + bounds.height / 2);
        String text = fromCenterX + ", " + fromCenterY;
        float textWidth = Draw.font().width(text) * POSITION_TEXT_SCALE;
        float textHeight = Draw.font().lineHeight * POSITION_TEXT_SCALE;
        float x = bounds.getRight() - textWidth;
        float y = bounds.y - textHeight - 1;
        if (y < 0) {
            y = bounds.y + 1;
        }
        drawScaledText(draw, text, x, y, POSITION_TEXT_SCALE, Colors.TEXT_POSITION);
    }

    private static void drawScaledText(Draw draw, String text, float x, float y, float scale, int color) {
        draw.push();
        draw.translate(x, y);
        draw.scale(scale);
        draw.textShadow(text, 0, 0, color);
        draw.pop();
    }

    /**
     * Centered inside the box, trying full size, then sideways for tall boxes, then both smaller. Wrapped onto several
     * lines if it is too long. False when it does not fit any way.
     */
    private boolean drawNameInside(Draw draw, HudElement element, HudBounds bounds, float smallScale) {
        String name = element.getDisplayName();
        // These two are narrow in modern Minecraft, and their names would break mid-word
        boolean wholeWords = element.getId().equals("minecraft:status_effects")
                || element.getId().equals("minecraft:offhand");
        boolean tall = bounds.height > bounds.width;
        boolean canShrink = smallScale < 1;
        return drawNameInside(draw, name, bounds, 1, false, wholeWords)
                || tall && drawNameInside(draw, name, bounds, 1, true, wholeWords)
                || canShrink && drawNameInside(draw, name, bounds, smallScale, false, wholeWords)
                || tall && canShrink && drawNameInside(draw, name, bounds, smallScale, true, wholeWords);
    }

    private boolean drawNameInside(Draw draw, String name, HudBounds bounds, float scale, boolean sideways,
            boolean wholeWords) {
        int roomAlongLines = sideways ? bounds.height : bounds.width;
        int roomForLines = sideways ? bounds.width : bounds.height;
        int maxWidth = (int) ((roomAlongLines - 2) / scale);
        int lineHeight = Draw.font().lineHeight;
        if (maxWidth < Draw.font().width("W") || (lineHeight - 2) * scale > roomForLines) {
            return false;
        }
        List<String> lines = TextFit.wrap(Draw.font()::width, name, maxWidth);
        // The last line's gap and shadow may touch the border
        if ((lines.size() * lineHeight - 2) * scale > roomForLines) {
            return false;
        }
        // A broken word would show up as two words here
        if (wholeWords && !TextFit.plain(String.join(" ", lines)).equals(TextFit.plain(name))) {
            return false;
        }
        draw.push();
        // Whole pixels, like the old integer translate
        draw.translate(bounds.x + bounds.width / 2, bounds.y + bounds.height / 2);
        if (sideways) {
            draw.rotate((float) -Math.PI / 2);
        }
        draw.scale(scale);
        int y = -lines.size() * lineHeight / 2 + 1;
        for (String line : lines) {
            draw.centered(line, 0, y, Colors.TEXT);
            y += lineHeight;
        }
        draw.pop();
        return true;
    }

    /** Smaller, on a dark backing above the box (and its position), or under it at the top of the screen. */
    private void drawNameOutside(Draw draw, String name, HudBounds bounds, float scale) {
        int textWidth = (int) Math.ceil(Draw.font().width(name) * scale);
        int textHeight = (int) Math.ceil((Draw.font().lineHeight - 1) * scale);
        int backingWidth = textWidth + OUTSIDE_NAME_PADDING * 2;
        int backingHeight = textHeight + OUTSIDE_NAME_PADDING * 2;
        int x = HudLayout.clampToScreen(bounds.x + (bounds.width - backingWidth) / 2, backingWidth, width);
        int y = bounds.y - 2 - backingHeight;
        if (DashboardConfig.get().showPositions) {
            y -= (int) Math.ceil(Draw.font().lineHeight * POSITION_TEXT_SCALE) + 1;
        }
        if (y < 0) {
            y = Math.min(bounds.getBottom() + 2, height - backingHeight);
        }
        draw.fill(x, y, x + backingWidth, y + backingHeight, Colors.MENU_BACKGROUND);
        drawScaledText(draw, name, x + OUTSIDE_NAME_PADDING, y + OUTSIDE_NAME_PADDING, scale, Colors.TEXT);
    }

    /**
     * Lock, attach and avoid icons, ending at the right edge, the lock rightmost. The avoid icon only shows for an
     * element with its own avoid list. Also used by the Elements list.
     */
    static void drawStateIcons(Draw draw, HudElement element, int right, int y) {
        int x = right - Icons.SMALL_SIZE;
        if (HudLayout.isLocked(element)) {
            Icons.drawSmall(draw, Icons.SMALL_LOCK, x, y, Colors.TEXT);
            x -= Icons.SMALL_SIZE;
        }
        if (HudLayout.getAttachedTo(element) != null) {
            Icons.drawSmall(draw, Icons.SMALL_ATTACH, x, y, Colors.TEXT);
            x -= Icons.SMALL_SIZE;
        }
        if (HudLayout.getAvoid(element).length > 0) {
            Icons.drawSmall(draw, Icons.SMALL_AVOID, x, y, Colors.TEXT);
        }
    }

    /** To the element this one follows, and from the ones following it. */
    private void drawAttachLines(Draw draw, HudElement element) {
        HudElement parent = HudLayout.getAttachedTo(element);
        if (parent != null) {
            drawAttachLine(draw, element, parent);
        }
        for (ElementBox box : boxes) {
            if (HudLayout.getAttachedTo(box.element) == element) {
                drawAttachLine(draw, box.element, element);
            }
        }
    }

    /** Dashed line for elements that are both attached and avoided. */
    private void drawAttachLine(Draw draw, HudElement from, HudElement to) {
        drawLinkLine(draw, from, to, Colors.ATTACH_LINE, false);
        if (HudLayout.avoids(from, to) || HudLayout.avoids(to, from)) {
            drawLinkLine(draw, from, to, Colors.AVOID_LINE, true);
        }
    }

    /** To the elements this one makes room for, and from the ones making room for it. */
    private void drawAvoidLines(Draw draw, HudElement element) {
        for (ElementBox box : boxes) {
            HudElement other = box.element;
            if (HudLayout.isAttachedPair(element, other)) {
                continue;
            }
            if (HudLayout.avoids(element, other)) {
                drawLinkLine(draw, element, other, Colors.AVOID_LINE, false);
            } else if (HudLayout.avoids(other, element)) {
                drawLinkLine(draw, other, element, Colors.AVOID_LINE, false);
            }
        }
    }

    /** A faint outline where it would move to in game while the elements it makes room for show. */
    private void drawAvoidPreview(Draw draw, HudElement element) {
        HudBounds bounds = getBoxBounds(element);
        HudBounds moved = AvoidOverlap.preview(element, bounds, boxBounds, width, height);
        if (moved == bounds) {
            return;
        }
        int color = Colors.AVOID_LINE & 0xFFFFFF | 0x80000000;
        drawLinkLine(draw, element, moved.x + moved.width / 2, moved.y + moved.height / 2, color, false);
        draw.outline(moved, color);
    }

    private void drawLinkLine(Draw draw, HudElement from, HudElement to, int color, boolean dashed) {
        HudBounds bounds = getBoxBounds(to);
        drawLinkLine(draw, from, bounds.x + bounds.width / 2, bounds.y + bounds.height / 2, color, dashed);
    }

    /** From the element's middle. */
    private void drawLinkLine(Draw draw, HudElement from, int toX, int toY, int color, boolean dashed) {
        HudBounds bounds = getBoxBounds(from);
        draw.line(bounds.x + bounds.width / 2, bounds.y + bounds.height / 2, toX, toY,
                HudLayout.getGameGuiScale() * 1.5f, color, dashed);
    }

    /** Measured once this frame, or now for an element without a box, like one of an unticked mod. */
    private HudBounds getBoxBounds(HudElement element) {
        HudBounds bounds = boxBounds.get(element);
        return bounds != null ? bounds : HudLayout.getBounds(element, width, height);
    }

    /** The names of the elements it makes room for, leaving out the ones whose mod is not loaded. */
    private static String getAvoidedNames(HudElement element) {
        List<String> names = new ArrayList<>();
        for (String id : HudLayout.getAvoid(element)) {
            HudElement avoided = HudRegistry.getElement(id);
            if (avoided != null) {
                names.add(avoided.getDisplayName());
            }
        }
        return String.join(", ", names);
    }

    private static String getSizeText(HudElement element) {
        int step = HudLayout.getSizeStep(element);
        int guiScale = HudLayout.getElementGuiScale(element);
        String key = "element_tooltip.size";
        if (guiScale == 1) {
            key += "_smallest";
        } else if (step == HudLayout.MAX_SIZE_STEP) {
            key += "_largest";
        }
        return translate(key, step > 0 ? "+" + step : String.valueOf(step), guiScale);
    }

    /** The name and the element's state first, then what it is and where its own settings are, then its mod. */
    private List<String> getTooltip(HudElement element) {
        List<String> lines = new ArrayList<>();
        lines.add(element.getDisplayName());
        if (!HudLayout.isVisible(element)) {
            lines.add("§c" + translate("element_tooltip.hidden"));
        }
        if (HudLayout.isLocked(element)) {
            lines.add(noteLine("element_tooltip.locked", Compat.keyName(Keys.lock)));
        }
        HudElement attachedTo = HudLayout.getAttachedTo(element);
        if (attachedTo != null) {
            lines.add(noteLine("element_tooltip.attached", attachedTo.getDisplayName(), Compat.keyName(Keys.attach)));
        }
        String avoided = getAvoidedNames(element);
        if (!avoided.isEmpty()) {
            lines.add(noteLine("element_tooltip.avoids", avoided, Compat.keyName(Keys.avoid)));
        }
        AvoidSide firstSide = HudLayout.getAvoidFirstSide(element);
        if (firstSide != null && !avoided.isEmpty()) {
            lines.add(noteLine("element_tooltip.avoid_direction",
                    translate("avoid_side." + firstSide.name().toLowerCase(Locale.ROOT)),
                    Compat.keyName(Keys.avoidDirection)));
        }
        lines.add("§7" + getSizeText(element));
        if (ElementOpacity.isAllowed(element)) {
            lines.add("§7" + translate("element_tooltip.background", ElementOpacity.getPercent(element)));
        }
        if (!element.isCurrentlyShowing()) {
            lines.add(noteLine("element_tooltip.not_showing"));
        }
        String description = element.getDescription();
        String ownSettings = element.getOwnSettings();
        if (description != null || ownSettings != null) {
            lines.add("");
        }
        if (description != null) {
            for (String line : description.split("\n")) {
                lines.add("§7" + line);
            }
        }
        if (ownSettings != null) {
            lines.add(noteLine("element_tooltip.own_settings", ownSettings));
            if (HudLayout.isMoved(element)) {
                lines.add(noteLine("element_tooltip.own_settings_moved"));
            }
        }
        lines.add("§9§o" + element.getDisplayModName());
        return lines;
    }

    private void updateBoxes() {
        boxes.clear();
        boxBounds.clear();
        for (HudElement element : HudRegistry.getElements()) {
            if (!EditorModFilter.isInEditor(element)) {
                continue;
            }
            HudBounds bounds = HudLayout.getBounds(element, width, height);
            boxes.add(new ElementBox(element, bounds, element.isDrawnNow()));
            boxBounds.put(element, bounds);
        }
        boxes.sort(PICK_PRIORITY);
    }

    /** The box picked with a left click while choosing an element to attach to or avoid, or null. */
    private ElementBox findChosenBox(int mouseX, int mouseY, int mouseButton) {
        return isLeft(mouseButton) && !isOverMenu(mouseX, mouseY) ? findBoxAt(mouseX, mouseY) : null;
    }

    /** The most important box under the mouse. */
    private ElementBox findBoxAt(int mouseX, int mouseY) {
        for (ElementBox box : boxes) {
            if (box.bounds.contains(mouseX, mouseY)) {
                return box;
            }
        }
        return null;
    }

    @Override
    protected void click(int mouseX, int mouseY, int mouseButton) {
        if (carryingElement) {
            carryingElement = false;
            draggedElement = null;
            return;
        }
        // Any click ends choosing, a left click on another element also attaches to it
        if (attachingElement != null) {
            ElementBox target = findChosenBox(mouseX, mouseY, mouseButton);
            if (target != null && HudLayout.attach(attachingElement, target.element, width, height)) {
                Compat.playClick();
            }
            attachingElement = null;
            return;
        }
        // The same for avoiding, where a left click on another element makes room for it
        if (avoidingElement != null) {
            ElementBox target = findChosenBox(mouseX, mouseY, mouseButton);
            if (target != null && target.element != avoidingElement) {
                HudLayout.addAvoid(avoidingElement, target.element);
                Compat.playClick();
            }
            avoidingElement = null;
            return;
        }
        if (modFilter.click(mouseX, mouseY, mouseButton) || elementList.click(mouseX, mouseY, mouseButton)) {
            return;
        }
        // A click anywhere else closes the lists, except on their own button, which toggles them
        if (!isOver(modsButton, mouseX, mouseY)) {
            modFilter.close();
        }
        if (!isOver(elementsButton, mouseX, mouseY)) {
            elementList.close();
        }
        Button button = findButtonAt(mouseX, mouseY);
        if (button != null) {
            if (isLeft(mouseButton)) {
                // Reset runs once held long enough, and clicks then
                if (button == resetButton) {
                    resetHold.start();
                } else {
                    Compat.playClick();
                    actions.get(button).run();
                }
            }
            return;
        }

        HudBounds menu = getMenuBounds();
        if (!menuHidden && isLeft(mouseButton) && getHelpIconBounds(menu).contains(mouseX, mouseY)) {
            clickHelp();
            return;
        }
        if (!menuHidden && menu.contains(mouseX, mouseY)) {
            if (isLeft(mouseButton)) {
                draggingMenu = true;
                menuGrabOffsetX = mouseX - menu.x;
                menuGrabOffsetY = mouseY - menu.y;
            }
            return;
        }

        ElementBox box = findBoxAt(mouseX, mouseY);
        if (box == null || HudLayout.isLocked(box.element)) {
            return;
        }

        HudElement element = box.element;
        if (isLeft(mouseButton)) {
            draggedElement = element;
            grabOffsetX = mouseX - box.bounds.x;
            grabOffsetY = mouseY - box.bounds.y;
        } else if (isRight(mouseButton)) {
            HudLayout.setVisible(element, !HudLayout.isVisible(element));
            Compat.playClick();
        } else if (isMiddle(mouseButton) && ImageElements.isImage(element)) {
            imagePan.start(element, true, mouseX, mouseY);
        }
    }

    /** Angernoisemaker machine 3000, patent pending */
    private void clickHelp() {
        // Gives up for as many clicks as it took, then starts over
        helpClicks = (helpClicks + 1) % (HELP_CLICKS_TO_GIVE_UP * 2);
        Compat.playVillager(Math.min(2, 0.8f + helpClicks * 0.12f));
    }

    /** Held by its middle, since it may be far from the mouse. */
    private void carry(HudElement element) {
        HudBounds bounds = HudLayout.getBounds(element, width, height);
        draggedElement = element;
        carryingElement = true;
        grabOffsetX = bounds.width / 2;
        grabOffsetY = bounds.height / 2;
    }

    private void dragTo(int mouseX, int mouseY) {
        HudBounds bounds = HudLayout.getBounds(draggedElement, width, height);
        // Elements following it move along, so the whole group has to stay on screen, not only the dragged one
        HudBounds group = getGroupBounds(draggedElement);
        int minX = bounds.x - group.x;
        int minY = bounds.y - group.y;
        int maxX = width - group.getRight() + bounds.x;
        int maxY = height - group.getBottom() + bounds.y;
        int x = mouseX - grabOffsetX;
        int y = mouseY - grabOffsetY;
        boolean snappedX = false;
        boolean snappedY = false;
        elementSnap = null;
        if (Compat.isHeld(Keys.snap)) {
            elementSnap = new ElementSnap(new HudBounds(x, y, bounds.width, bounds.height), SNAP_DISTANCE, minX, minY,
                    maxX, maxY);
            for (ElementBox box : boxes) {
                if (!follows(box.element, draggedElement)) {
                    elementSnap.consider(box.bounds, ArmorHud.getSideGap(draggedElement, box.element));
                }
            }
            x = elementSnap.getX();
            y = elementSnap.getY();
            snappedX = elementSnap.snappedX();
            snappedY = elementSnap.snappedY();
        }
        if (!Compat.isHeld(Keys.freeMoveModifier)) {
            boolean grid = DashboardConfig.get().showGrid;
            x = snappedX ? x : ElementSnap.snapToScreen(x, bounds.width, width, SNAP_DISTANCE, GRID_SIZE, grid);
            y = snappedY ? y : ElementSnap.snapToScreen(y, bounds.height, height, SNAP_DISTANCE, GRID_SIZE, grid);
        }
        HudLayout.moveTo(draggedElement, Math.max(minX, Math.min(x, maxX)), Math.max(minY, Math.min(y, maxY)), width,
                height);
    }

    /** The leader itself, or an element attached to it, directly or through others. */
    private boolean follows(HudElement element, HudElement leader) {
        HudElement follows = element;
        // A chain without a loop is never longer than all boxes
        for (int depth = 0; follows != null && depth <= boxes.size(); depth++) {
            if (follows == leader) {
                return true;
            }
            follows = HudLayout.getAttachedTo(follows);
        }
        return false;
    }

    /** Around the element and every element following it, as their boxes are now. */
    private HudBounds getGroupBounds(HudElement leader) {
        int left = Integer.MAX_VALUE;
        int top = Integer.MAX_VALUE;
        int right = Integer.MIN_VALUE;
        int bottom = Integer.MIN_VALUE;
        for (ElementBox box : boxes) {
            if (follows(box.element, leader)) {
                left = Math.min(left, box.bounds.x);
                top = Math.min(top, box.bounds.y);
                right = Math.max(right, box.bounds.getRight());
                bottom = Math.max(bottom, box.bounds.getBottom());
            }
        }
        if (left > right) {
            return HudLayout.getBounds(leader, width, height);
        }
        return new HudBounds(left, top, right - left, bottom - top);
    }

    @Override
    protected void wheel(int mouseX, int mouseY, int direction) {
        if (modFilter.contains(mouseX, mouseY)) {
            modFilter.scroll(-direction);
        } else if (elementList.contains(mouseX, mouseY)) {
            elementList.scroll(-direction);
        } else if (menuHidden || !getMenuBounds().contains(mouseX, mouseY)) {
            ElementBox box = findBoxAt(mouseX, mouseY);
            if (box != null && !HudLayout.isLocked(box.element)) {
                scrollOver(box.element, box.bounds, mouseX, mouseY, direction);
            }
        }
    }

    /** Resize key + scroll resizes, see-through key + scroll changes the background, plain scroll zooms a picture. */
    private static void scrollOver(HudElement element, HudBounds bounds, int mouseX, int mouseY, int steps) {
        if (Compat.isHeld(Keys.sizeModifier)) {
            resize(element, steps);
        } else if (Compat.isHeld(Keys.opacityModifier)) {
            if (ElementOpacity.isAllowed(element)) {
                ElementOpacity.change(element, steps);
            }
        } else if (ImageElements.isImage(element)) {
            ImageView.zoom(element, bounds, mouseX, mouseY, steps);
        }
    }

    /** Stops shrinking at GUI scale 1, since nothing smaller can be drawn. */
    private static void resize(HudElement element, int change) {
        if (change < 0 && HudLayout.getElementGuiScale(element) <= 1) {
            return;
        }
        HudLayout.setSizeStep(element, HudLayout.getSizeStep(element) + change);
    }

    @Override
    protected void release(int button) {
        if (isLeft(button)) {
            if (!carryingElement) {
                draggedElement = null;
            }
            draggingMenu = false;
        }
    }

    @Override
    protected boolean key() {
        boolean escape = keyCode() == InputConstants.KEY_ESCAPE;
        boolean attachPressed = pressed(Keys.attach) && !isRepeat();
        if (attachingElement != null && (escape || attachPressed)) {
            attachingElement = null;
            return true;
        }
        boolean avoidPressed = pressed(Keys.avoid) && !isRepeat();
        if (avoidingElement != null && (escape || avoidPressed)) {
            avoidingElement = null;
            return true;
        }
        // Esc closes the open list instead of the editor, and while typing in its search box every key goes there
        if (elementList.isOpen() && escape) {
            elementList.close();
            return true;
        }
        if (elementList.isTyping()) {
            elementList.keyTyped();
            return true;
        }
        if (pressed(Keys.openEditor)) {
            onClose();
            return true;
        }
        boolean resetPressed = pressed(Keys.reset);
        if (draggedElement == null && (resetPressed || pressed(Keys.lock)) && !isRepeat()) {
            HudElement element = findElementUnderMouse();
            if (element == null) {
                return true;
            }
            if (!resetPressed) {
                HudLayout.setLocked(element, !HudLayout.isLocked(element));
                Compat.playClick();
            } else if (!HudLayout.isLocked(element)) {
                // The size, the see-through background, or without a modifier key the position
                if (Compat.isHeld(Keys.sizeModifier) && !Compat.isModifierOf(Keys.sizeModifier, Keys.reset)) {
                    HudLayout.resetSizeStep(element);
                } else if (Compat.isHeld(Keys.opacityModifier)
                        && !Compat.isModifierOf(Keys.opacityModifier, Keys.reset)) {
                    if (!ElementOpacity.isAllowed(element)) {
                        return true;
                    }
                    ElementOpacity.reset(element);
                } else {
                    HudLayout.resetPosition(element);
                }
                Compat.playClick();
            }
            return true;
        }
        // Attached ones come loose, others wait for a click on the element to attach to
        if (draggedElement == null && attachPressed) {
            HudElement element = findElementUnderMouse();
            if (element == null || HudLayout.isLocked(element)) {
                return true;
            }
            if (HudLayout.getAttachedTo(element) != null) {
                HudLayout.detach(element, width, height);
                Compat.playClick();
            } else {
                attachingElement = element;
            }
            return true;
        }
        // Like attach: one that makes room already stops, others wait for a click on the element to make room for
        if (draggedElement == null && avoidPressed) {
            HudElement element = findElementUnderMouse();
            if (element == null || HudLayout.isLocked(element)) {
                return true;
            }
            if (HudLayout.getAvoid(element).length > 0) {
                HudLayout.clearAvoid(element);
                Compat.playClick();
            } else {
                avoidingElement = element;
            }
            return true;
        }
        if (draggedElement == null && pressed(Keys.avoidDirection) && !isRepeat()) {
            HudElement element = findElementUnderMouse();
            if (element != null && !HudLayout.isLocked(element) && HudLayout.getAvoid(element).length > 0) {
                HudLayout.cycleAvoidFirstSide(element);
                Compat.playClick();
            }
            return true;
        }
        int nudgeX = keyCode() == InputConstants.KEY_LEFT ? -1 : keyCode() == InputConstants.KEY_RIGHT ? 1 : 0;
        int nudgeY = keyCode() == InputConstants.KEY_UP ? -1 : keyCode() == InputConstants.KEY_DOWN ? 1 : 0;
        if (draggedElement == null && (nudgeX != 0 || nudgeY != 0)) {
            nudge(nudgeX, nudgeY);
            return true;
        }
        if (pressed(Keys.hideMenu) && !isRepeat()) {
            setMenuHidden(!menuHidden);
            return true;
        }
        return false;
    }

    private void nudge(int nudgeX, int nudgeY) {
        HudElement element = findElementUnderMouse();
        if (element == null || HudLayout.isLocked(element)) {
            return;
        }
        HudBounds bounds = HudLayout.getBounds(element, width, height);
        HudBounds group = getGroupBounds(element);
        boolean fitsX = group.x + nudgeX >= 0 && group.getRight() + nudgeX <= width;
        boolean fitsY = group.y + nudgeY >= 0 && group.getBottom() + nudgeY <= height;
        if (fitsX && fitsY) {
            HudLayout.moveTo(element, bounds.x + nudgeX, bounds.y + nudgeY, width, height);
            // The next repeat of the key works on the new place, even before the next frame
            updateBoxes();
        }
    }

    @Override
    protected void typed() {
        if (elementList.isTyping()) {
            elementList.charTyped();
        }
    }

    /** For key presses, which come without a mouse position. Null over the menu or empty space. */
    private HudElement findElementUnderMouse() {
        if (isOverMenu(mouseX, mouseY)) {
            return null;
        }
        ElementBox box = findBoxAt(mouseX, mouseY);
        return box != null ? box.element : null;
    }

    /** Locked elements and mods left out of the editor are left alone, so they can not be reset by accident. */
    private static void resetShownMods() {
        List<HudElement> shown = new ArrayList<>();
        for (HudElement element : HudRegistry.getElements()) {
            if (EditorModFilter.isShown(element) && !HudLayout.isLocked(element)) {
                shown.add(element);
            }
        }
        HudLayout.reset(shown);
    }

    //#if 1.20.1
    @Override
    public void tick() {
        elementList.tick();
    }
    //#endif

    @Override
    public void removed() {
        super.removed();
        draggedElement = null;
        carryingElement = false;
        attachingElement = null;
        avoidingElement = null;
        draggingMenu = false;
        HudLayout.save();
        ModHud.save();
    }

    private static final class Toggle {

        private final String name;
        private final BooleanSupplier on;

        private Toggle(String name, BooleanSupplier on) {
            this.name = name;
            this.on = on;
        }
    }

    private static final class ElementBox {

        private final HudElement element;
        private final HudBounds bounds;
        private final boolean showing;

        private ElementBox(HudElement element, HudBounds bounds, boolean showing) {
            this.element = element;
            this.bounds = bounds;
            this.showing = showing;
        }
    }
}
