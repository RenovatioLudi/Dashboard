package gtnhqol.dashboard.mixin;

import gtnhqol.dashboard.client.HiddenHeldItems;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Hidden held items: what the first person hands are told they hold. */
//#if <=26.2
@Mixin(net.minecraft.client.renderer.ItemInHandRenderer.class)
//#else
@Mixin(net.minecraft.client.player.FirstPersonHandsAndItems.class)
//#endif
public abstract class HeldItemMixin {

    @ModifyVariable(method = "tick", at = @At("STORE"), ordinal = 0)
    private ItemStack dashboard$mainHand(ItemStack held) {
        return HiddenHeldItems.shown(held);
    }

    @ModifyVariable(method = "tick", at = @At("STORE"), ordinal = 1)
    private ItemStack dashboard$offHand(ItemStack held) {
        return HiddenHeldItems.shown(held);
    }
}
