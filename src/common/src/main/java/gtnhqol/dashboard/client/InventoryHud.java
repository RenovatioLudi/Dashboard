package gtnhqol.dashboard.client;

import gtnhqol.dashboard.hud.ElementOpacity;
import gtnhqol.dashboard.hud.HudBounds;
import gtnhqol.dashboard.hud.HudElement;
import gtnhqol.dashboard.hud.HudRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * The 27 storage slots of the player's inventory on the HUD, on the inventory screen's own background, so resource
 * packs change it too. See-through with the see-through key and scroll in the editor.
 */
public final class InventoryHud {

    /** The storage rows in the inventory texture, with a 1 pixel border around them. */
    private static final int TEXTURE_X = 6;
    private static final int TEXTURE_Y = 82;
    private static final int WIDTH = 164;
    private static final int HEIGHT = 56;
    private static final int FIRST_ITEM = 2;
    private static final int SLOT_SIZE = 18;
    private static final int COLUMNS = 9;
    private static final int SLOTS = 27;
    /** The storage slots come after the 9 hotbar slots. */
    private static final int FIRST_SLOT = 9;
    private static final int DEFAULT_OPACITY = 30;
    private static final int BELOW_MIDDLE = 129;

    private static final HudElement ELEMENT = new HudElement("dashboard:inventory",
            (screenWidth, screenHeight) -> new HudBounds(screenWidth / 2 - WIDTH / 2,
                    screenHeight / 2 + BELOW_MIDDLE - HEIGHT / 2, WIDTH, HEIGHT));

    private InventoryHud() {
    }

    static void register() {
        ELEMENT.setHiddenByDefault()
                .setDisplayName(() -> Compat.translate("dashboard.element.inventory"))
                .setDescription(() -> Compat.translate("dashboard.element.inventory.description",
                        Compat.keyName(Keys.opacityModifier)));
        ElementOpacity.allow(ELEMENT, DEFAULT_OPACITY);
        OwnElements.preview(ELEMENT, InventoryHud::draw);
        HudRegistry.register(ELEMENT);
    }

    static void render(Draw draw) {
        if (Minecraft.getInstance().player != null) {
            OwnElements.render(draw, ELEMENT, InventoryHud::draw);
        }
    }

    private static void draw(Draw draw, HudBounds bounds) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        int tint = Math.round(ElementOpacity.get(ELEMENT) * 255) << 24 | 0xFFFFFF;
        draw.texture(Draw.id("minecraft", "textures/gui/container/inventory.png"), bounds.x, bounds.y, TEXTURE_X,
                TEXTURE_Y, WIDTH, HEIGHT, 256, 256, tint);
        for (int slot = 0; slot < SLOTS; slot++) {
            ItemStack stack = player.getInventory().getItem(FIRST_SLOT + slot);
            if (!stack.isEmpty()) {
                draw.item(stack, bounds.x + FIRST_ITEM + slot % COLUMNS * SLOT_SIZE,
                        bounds.y + FIRST_ITEM + slot / COLUMNS * SLOT_SIZE);
            }
        }
    }
}
