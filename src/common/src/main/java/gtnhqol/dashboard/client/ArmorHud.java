package gtnhqol.dashboard.client;

import gtnhqol.dashboard.hud.AvoidOverlap;
import gtnhqol.dashboard.hud.DashboardConfig;
import gtnhqol.dashboard.hud.HudBounds;
import gtnhqol.dashboard.hud.HudElement;
import gtnhqol.dashboard.hud.HudLayout;
import gtnhqol.dashboard.hud.HudRegistry;
import gtnhqol.dashboard.hud.NumberStyle;
import gtnhqol.dashboard.hud.NumberText;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/** The worn armor, one element per piece, each in a hotbar-like slot, and its durability as a number. */
public final class ArmorHud {

    private static final int SLOT_SIZE = 22;
    private static final int BODY_U = 21;
    private static final int BODY_V = 1;
    private static final int BODY_SIZE = 20;
    private static final int OUTLINE_U = 22;
    private static final int OUTLINE_V = 0;
    private static final int ITEM_OFFSET = 3;
    private static final int HOTBAR_GAP = 46;
    private static final int HOTBAR_WIDTH = 182;
    private static final int JOIN_OVERLAP = SLOT_SIZE - BODY_SIZE;
    private static final int LEFT = 0;
    private static final int RIGHT = 1;
    private static final int TOP = 2;
    private static final int BOTTOM = 3;
    private static final int TEXT_HEIGHT = 8;
    private static final int TEXT_GAP = 1;
    private static final int SAMPLE_CURRENT = 200;
    private static final int SAMPLE_MAX = 240;

    /** In order from the top. */
    private enum Piece {

        HELMET("helmet", EquipmentSlot.HEAD),
        CHESTPLATE("chestplate", EquipmentSlot.CHEST),
        LEGGINGS("leggings", EquipmentSlot.LEGS),
        BOOTS("boots", EquipmentSlot.FEET);

        private final String name;
        private final EquipmentSlot slot;
        private final HudElement element;
        private final HudElement durability;

        Piece(String name, EquipmentSlot slot) {
            this.name = name;
            this.slot = slot;
            element = new HudElement("dashboard:armor_" + name,
                    (screenWidth, screenHeight) -> slotBounds(ordinal(), screenWidth, screenHeight));
            durability = new HudElement("dashboard:armor_" + name + "_durability",
                    (screenWidth, screenHeight) -> durabilityBounds(this, screenWidth, screenHeight));
        }
    }

    private static final Piece[] PIECES = Piece.values();

    private ArmorHud() {
    }

    static void register() {
        for (Piece piece : PIECES) {
            piece.element.setHiddenByDefault()
                    .setDisplayName(() -> Compat.translate("dashboard.element.armor." + piece.name))
                    .setDescription(() -> Compat.translate("dashboard.element.armor.description",
                            Compat.keyName(Keys.snap), Compat.keyName(Keys.attach)));
            piece.durability.setHiddenByDefault().setDisplayName(
                    () -> Compat.translate("dashboard.element.armor." + piece.name + "_durability"));
            OwnElements.preview(piece.element, (draw, bounds) -> draw(draw, piece, bounds));
            preview(piece);
            HudRegistry.register(piece.element);
            HudRegistry.register(piece.durability);
            if (piece != Piece.HELMET) {
                piece.element.setAttachedByDefault(Piece.HELMET.element.getId());
            }
            piece.durability.setAttachedByDefault(piece.element.getId());
            HudLayout.sizeByDefault(piece.durability, -1);
        }
    }

    /** The durability is as wide as its own text, so it is placed from that. */
    private static void preview(Piece piece) {
        piece.durability.setPreview((canvas, screenWidth, screenHeight) -> {
            Draw draw = (Draw) canvas;
            draw.push(HudRegistry.getTransform(piece.durability, screenWidth, screenHeight));
            drawDurability(draw, piece, screenWidth, screenHeight, durabilityText(piece, true));
            draw.pop();
        });
    }

    /** The durability text elements, helmet first. */
    public static HudElement[] getDurabilityElements() {
        HudElement[] elements = new HudElement[PIECES.length];
        for (int i = 0; i < PIECES.length; i++) {
            elements[i] = PIECES[i].durability;
        }
        return elements;
    }

    static void render(Draw draw) {
        if (Minecraft.getInstance().player == null) {
            return;
        }
        for (Piece piece : PIECES) {
            if (hasSlotContent(piece)) {
                OwnElements.render(draw, piece.element, (d, bounds) -> draw(d, piece, bounds));
            }
            String text = durabilityText(piece, false);
            if (text != null) {
                OwnElements.render(draw, piece.durability,
                        (d, bounds) -> drawDurability(d, piece, Hud.screenWidth(), Hud.screenHeight(), text));
            }
        }
    }

    /** Worn armor, or the background or empty slot icon to show in its place. */
    private static boolean hasSlotContent(Piece piece) {
        DashboardConfig config = DashboardConfig.get();
        return config.armorSlotBackground || config.armorEmptyIcon || !worn(piece).isEmpty();
    }

    private static ItemStack worn(Piece piece) {
        LocalPlayer player = Minecraft.getInstance().player;
        return player == null ? ItemStack.EMPTY : player.getItemBySlot(piece.slot);
    }

    /**
     * For snapping side by side: armor slots of the same size overlap so they join, other elements keep 1 pixel apart.
     * Differently sized slots, or slots without a background, have nothing to join, so they get the normal spacing.
     */
    public static int getSideGap(HudElement element, HudElement other) {
        boolean joinable = DashboardConfig.get().armorSlotBackground && AvoidOverlap.isPiece(element)
                && AvoidOverlap.isPiece(other) && HudLayout.getScale(element) == HudLayout.getScale(other);
        return joinable ? -joinOverlap(element) : 1;
    }

    /** Both outlines, as wide as they are drawn at the slot's size. */
    private static int joinOverlap(HudElement element) {
        return Math.round(JOIN_OVERLAP * HudLayout.getScale(element));
    }

    /** In a joined row at the bottom, left of the hotbar, helmet first. */
    private static HudBounds slotBounds(int place, int screenWidth, int screenHeight) {
        int rowWidth = BODY_SIZE * PIECES.length + JOIN_OVERLAP;
        int hotbarLeft = screenWidth / 2 - HOTBAR_WIDTH / 2;
        int rowX = Math.max(0, hotbarLeft - HOTBAR_GAP - rowWidth);
        int rowY = rowX + rowWidth > hotbarLeft ? screenHeight - SLOT_SIZE * 2 : screenHeight - SLOT_SIZE;
        return new HudBounds(rowX + place * BODY_SIZE, rowY, SLOT_SIZE, SLOT_SIZE);
    }

    private static void draw(Draw draw, Piece piece, HudBounds bounds) {
        DashboardConfig config = DashboardConfig.get();
        if (config.armorSlotBackground) {
            drawSlot(draw, bounds.x, bounds.y, findJoins(piece, Hud.screenWidth(), Hud.screenHeight()));
        }
        ItemStack stack = worn(piece);
        int itemX = bounds.x + ITEM_OFFSET;
        int itemY = bounds.y + ITEM_OFFSET;
        if (!stack.isEmpty()) {
            if (config.armorDamageBar) {
                draw.item(stack, itemX, itemY);
            } else {
                draw.itemOnly(stack, itemX, itemY);
            }
        } else if (config.armorEmptyIcon) {
            drawEmptyIcon(draw, piece, itemX, itemY);
        }
    }

    private static void drawEmptyIcon(Draw draw, Piece piece, int x, int y) {
        //#if <=1.21.1
        draw.texture(Draw.id("minecraft", "textures/item/empty_armor_slot_" + piece.name + ".png"), x, y, 0, 0, 16,
                16, 16, 16, -1);
        //#else
        draw.sprite("container/slot/" + piece.name, x, y, 16, 16);
        //#endif
    }

    /** Centered above its slot, as wide as the text. */
    private static HudBounds durabilityBounds(Piece piece, int screenWidth, int screenHeight) {
        return durabilityBounds(piece, screenWidth, screenHeight, durabilityText(piece, true));
    }

    private static HudBounds durabilityBounds(Piece piece, int screenWidth, int screenHeight, String text) {
        HudBounds slot = slotBounds(piece.ordinal(), screenWidth, screenHeight);
        int width = Math.max(1, Draw.font().width(text));
        return new HudBounds(slot.x + (slot.width - width) / 2, slot.y - TEXT_GAP - TEXT_HEIGHT, width, TEXT_HEIGHT);
    }

    private static void drawDurability(Draw draw, Piece piece, int screenWidth, int screenHeight, String text) {
        HudBounds bounds = durabilityBounds(piece, screenWidth, screenHeight, text);
        draw.textShadow(text, bounds.x, bounds.y, 0xFFFFFF);
    }

    /** Null for an empty slot or armor without durability, unless the sample is wanted then. */
    private static String durabilityText(Piece piece, boolean sampleIfNone) {
        ItemStack stack = worn(piece);
        if (!stack.isEmpty() && stack.isDamageableItem()) {
            int max = stack.getMaxDamage();
            return format(max - stack.getDamageValue(), max);
        }
        return sampleIfNone ? getSampleDurability() : null;
    }

    public static String getSampleDurability() {
        return format(SAMPLE_CURRENT, SAMPLE_MAX);
    }

    private static String format(int current, int max) {
        NumberStyle style = DashboardConfig.get().armorDurabilityStyle;
        return NumberText.plain(style, current, max);
    }

    /** Which sides another shown armor slot is joined to, from where they are placed. */
    private static boolean[] findJoins(Piece piece, int screenWidth, int screenHeight) {
        boolean[] joins = new boolean[4];
        HudBounds own = HudLayout.getBounds(piece.element, screenWidth, screenHeight);
        int overlap = joinOverlap(piece.element);
        for (Piece other : PIECES) {
            if (other == piece || !HudLayout.isVisible(other.element)) {
                continue;
            }
            HudBounds bounds = HudLayout.getBounds(other.element, screenWidth, screenHeight);
            if (bounds.width != own.width || bounds.height != own.height) {
                continue;
            }
            if (bounds.y == own.y) {
                joins[LEFT] |= bounds.getRight() - own.x == overlap;
                joins[RIGHT] |= own.getRight() - bounds.x == overlap;
            }
            if (bounds.x == own.x) {
                joins[TOP] |= bounds.getBottom() - own.y == overlap;
                joins[BOTTOM] |= own.getBottom() - bounds.y == overlap;
            }
        }
        return joins;
    }

    /** A hotbar slot. Joined sides have no outline, so joined slots look like one strip. */
    private static void drawSlot(Draw draw, int x, int y, boolean[] joins) {
        draw.hotbarPart(x + 1, y + 1, BODY_U, BODY_V, BODY_SIZE, BODY_SIZE);
        int right = x + SLOT_SIZE - 1;
        int bottom = y + SLOT_SIZE - 1;
        if (!joins[TOP]) {
            outline(draw, x + 1, y, BODY_SIZE, 1);
        }
        if (!joins[BOTTOM]) {
            outline(draw, x + 1, bottom, BODY_SIZE, 1);
        }
        if (!joins[LEFT]) {
            outline(draw, x, y + 1, 1, BODY_SIZE);
        }
        if (!joins[RIGHT]) {
            outline(draw, right, y + 1, 1, BODY_SIZE);
        }
        corner(draw, x, y, joins[TOP], joins[LEFT]);
        corner(draw, right, y, joins[TOP], joins[RIGHT]);
        corner(draw, x, bottom, joins[BOTTOM], joins[LEFT]);
        corner(draw, right, bottom, joins[BOTTOM], joins[RIGHT]);
    }

    private static void corner(Draw draw, int x, int y, boolean joinedOneWay, boolean joinedOtherWay) {
        if (!joinedOneWay && !joinedOtherWay) {
            outline(draw, x, y, 1, 1);
        }
    }

    /** The outline pixel stretched into a line. */
    private static void outline(Draw draw, int x, int y, int width, int height) {
        draw.push();
        draw.translate(x, y);
        draw.scale(width, height);
        draw.hotbarPart(0, 0, OUTLINE_U, OUTLINE_V, 1, 1);
        draw.pop();
    }
}
