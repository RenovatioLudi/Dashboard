package gtnhqol.dashboard.client;

import gtnhqol.dashboard.hud.DashboardConfig;
import java.util.HashSet;
import java.util.Set;
//#if <=1.21.1
import net.minecraft.resources.ResourceLocation;
//#else
import net.minecraft.resources.Identifier;
//#endif
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Items listed in the settings as modid:name are drawn as an empty hand when held. */
public final class HiddenHeldItems {

    private static final Set<Item> HIDDEN = new HashSet<>();
    private static String[] parsedList;

    private HiddenHeldItems() {
    }

    /** What to draw in the hand for this stack. Called every tick, so the list is only parsed when it changes. */
    public static ItemStack shown(ItemStack stack) {
        String[] list = DashboardConfig.get().hiddenHeldItems;
        if (list.length == 0 || stack.isEmpty()) {
            return stack;
        }
        // The settings give a new list whenever it changes
        if (list != parsedList) {
            parsedList = list;
            HIDDEN.clear();
            for (String entry : list) {
                Item item = parse(entry);
                if (item != null) {
                    HIDDEN.add(item);
                }
            }
        }
        return HIDDEN.contains(stack.getItem()) ? ItemStack.EMPTY : stack;
    }

    /** The entry for a stack, the other way around from {@link #parse}. */
    public static String toEntry(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    /** Null if no such item exists. */
    public static Item parse(String entry) {
        //#if <=1.21.1
        ResourceLocation id = ResourceLocation.tryParse(entry.trim());
        //#else
        Identifier id = Identifier.tryParse(entry.trim());
        //#endif
        return id == null ? null : BuiltInRegistries.ITEM.getOptional(id).orElse(null);
    }
}
