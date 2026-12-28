package gtnhqol.dashboard.client.infotext;

import gtnhqol.dashboard.client.Draw;
import gtnhqol.dashboard.client.StatusEffects;
import gtnhqol.dashboard.infotext.InfoTextIcon;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
//#if <=1.21.1
import net.minecraft.resources.ResourceLocation;
//#else
import net.minecraft.resources.Identifier;
//#endif

/** What {icon:name} shows: items and effects at half size, so they fit a text line. */
final class InfoTextIcons {

    private static final String EFFECT_PREFIX = "effect:";
    /** Every effect on you, side by side. */
    private static final String LIVE_EFFECTS = "effects";
    private static final float EFFECT_SCALE = InfoTextElements.ICON_SIZE / (float) StatusEffects.ICON_SIZE;
    private static final String TEXTURE_PREFIX = "texture:";
    /** One effect on you by its place, like effect_1. */
    private static final String LIVE_EFFECT_NUMBER = "effect_[1-9]\\d?";
    private static final String LIVE_PING = "ping";
    private static final int PING_WIDTH = 10;
    private static final int PING_HEIGHT = 8;
    //#if 1.20.1
    private static final int PING_V = 176;
    //#else
    private static final String[] PING_SPRITES = { "icon/ping_5", "icon/ping_4", "icon/ping_3", "icon/ping_2",
            "icon/ping_1", "icon/ping_unknown" };
    //#endif

    private InfoTextIcons() {
    }

    /** An icon that can be drawn. */
    interface Drawn extends InfoTextIcon {

        void draw(Draw draw, int x, int y);
    }

    /**
     * One of your own items, like held or hotbar_1, or the effects on you, which change as they do. Otherwise an item
     * by its id, like minecraft:clock, or an effect by its name or id, like effect:speed. Null for an unknown name.
     */
    static Supplier<List<InfoTextIcon>> find(String name) {
        if (LIVE_EFFECTS.equals(name)) {
            return InfoTextIcons::effects;
        }
        if (name.matches(LIVE_EFFECT_NUMBER)) {
            int number = Integer.parseInt(name.substring(name.indexOf('_') + 1));
            return () -> {
                LocalPlayer player = Minecraft.getInstance().player;
                MobEffectInstance instance = player != null ? PotionInfoTags.getEffectAt(player, number) : null;
                return instance != null ? List.of(effect(PotionInfoTags.type(instance))) : List.of();
            };
        }
        if (LIVE_PING.equals(name)) {
            return () -> {
                LocalPlayer player = Minecraft.getInstance().player;
                Integer ping = player != null ? VanillaInfoTags.getPing(player) : null;
                return ping != null ? List.of(ping(ping)) : List.of();
            };
        }
        Function<LocalPlayer, ItemStack> live = findLive(name);
        if (live != null) {
            return () -> {
                LocalPlayer player = Minecraft.getInstance().player;
                ItemStack stack = player != null ? live.apply(player) : null;
                return stack != null && !stack.isEmpty() ? List.of(item(stack)) : List.of();
            };
        }
        InfoTextIcon icon = findFixed(name);
        if (icon == null) {
            return null;
        }
        List<InfoTextIcon> icons = List.of(icon);
        return () -> icons;
    }

    private static InfoTextIcon findFixed(String name) {
        if (name.startsWith(EFFECT_PREFIX)) {
            MobEffect effect = PotionInfoTags.findEffect(name.substring(EFFECT_PREFIX.length()));
            return effect != null ? effect(effect) : null;
        }
        if (name.startsWith(TEXTURE_PREFIX)) {
            return texture(name.substring(TEXTURE_PREFIX.length()));
        }
        ItemStack stack = findItem(name);
        return stack != null ? item(stack) : null;
    }

    /** Null when no item has that id. Ids without a mod, like clock, are Minecraft's. */
    private static ItemStack findItem(String name) {
        //#if <=1.21.1
        ResourceLocation id = ResourceLocation.tryParse(name);
        //#else
        Identifier id = Identifier.tryParse(name);
        //#endif
        if (id == null || !BuiltInRegistries.ITEM.containsKey(id)) {
            return null;
        }
        //#if <=1.21.1
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(id));
        //#else
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.getValue(id));
        //#endif
        return stack.getItem() == Items.AIR ? null : stack;
    }

    /** Null when the name is not one of your own items. */
    private static Function<LocalPlayer, ItemStack> findLive(String name) {
        if (name.matches("hotbar_[1-9]")) {
            int slot = name.charAt(name.length() - 1) - '1';
            return player -> player.getInventory().getItem(slot);
        }
        return switch (name) {
            case "held" -> LocalPlayer::getMainHandItem;
            case "look_block" -> VanillaInfoTags::getLookedBlock;
            case "helmet" -> player -> player.getItemBySlot(EquipmentSlot.HEAD);
            case "chestplate" -> player -> player.getItemBySlot(EquipmentSlot.CHEST);
            case "leggings" -> player -> player.getItemBySlot(EquipmentSlot.LEGS);
            case "boots" -> player -> player.getItemBySlot(EquipmentSlot.FEET);
            default -> null;
        };
    }

    private static Drawn item(ItemStack stack) {
        return (draw, x, y) -> {
            draw.push();
            draw.translate(x, y);
            draw.scale(0.5f);
            draw.itemOnly(stack, 0, 0);
            draw.pop();
        };
    }

    private static Drawn effect(MobEffect type) {
        return (draw, x, y) -> {
            draw.push();
            draw.translate(x, y);
            draw.scale(EFFECT_SCALE);
            StatusEffects.drawIcon(draw, type, 0, 0, -1);
            draw.pop();
        };
    }

    /**
     * The whole picture squeezed into an item icon's square. Null when no mod or resource pack has a file there, so a
     * typo shows as a mistake instead of the missing texture. Paths without a mod are Minecraft's.
     */
    private static Drawn texture(String path) {
        //#if <=1.21.1
        ResourceLocation id = ResourceLocation.tryParse(path);
        //#else
        Identifier id = Identifier.tryParse(path);
        //#endif
        if (path.isEmpty() || id == null || Minecraft.getInstance().getResourceManager().getResource(id).isEmpty()) {
            return null;
        }
        return (draw, x, y) -> draw.stretched(id, x, y, InfoTextElements.ICON_SIZE, InfoTextElements.ICON_SIZE, 0,
                1, -1);
    }

    /** The Tab list's signal bars, shrunk to an item's width and kept on the line's bottom. */
    private static Drawn ping(int ping) {
        int row = ping < 0 ? 5 : ping < 150 ? 0 : ping < 300 ? 1 : ping < 600 ? 2 : ping < 1000 ? 3 : 4;
        float scale = InfoTextElements.ICON_SIZE / (float) PING_WIDTH;
        return (draw, x, y) -> {
            draw.push();
            draw.translate(x, y + InfoTextElements.ICON_SIZE - PING_HEIGHT * scale);
            draw.scale(scale);
            //#if 1.20.1
            draw.texture(Draw.id("minecraft", "textures/gui/icons.png"), 0, 0, 0, PING_V + row * PING_HEIGHT,
                    PING_WIDTH, PING_HEIGHT, 256, 256, -1);
            //#else
            draw.sprite(PING_SPRITES[row], 0, 0, PING_WIDTH, PING_HEIGHT);
            //#endif
            draw.pop();
        };
    }

    private static List<InfoTextIcon> effects() {
        List<InfoTextIcon> icons = new ArrayList<>();
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            for (MobEffectInstance instance : PotionInfoTags.getEffects(player)) {
                icons.add(effect(PotionInfoTags.type(instance)));
            }
        }
        return icons;
    }
}
