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

    private static List<InfoTextIcon> effects() {
        List<InfoTextIcon> icons = new ArrayList<>();
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            for (MobEffectInstance instance : StatusEffects.activeEffects(player)) {
                //#if 1.20.1
                icons.add(effect(instance.getEffect()));
                //#else
                icons.add(effect(instance.getEffect().value()));
                //#endif
            }
        }
        return icons;
    }
}
