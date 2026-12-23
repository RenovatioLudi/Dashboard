package gtnhqol.dashboard.mixin;

import gtnhqol.dashboard.client.Draw;
import gtnhqol.dashboard.client.Hud;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//#if 1.20.1
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
//#elif 1.21.1
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
//#elif 26.1.2
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
//#elif <=26.3
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
//#else
import net.minecraft.client.gui.GuiGraphicsExtractor;
//#endif

/**
 * The off-hand slot is part of the hotbar in vanilla. It is left out of the hotbar here and drawn right after it, so it
 * can be moved on its own.
 */
//#if <=26.1.2
@Mixin(Gui.class)
//#else
@Mixin(net.minecraft.client.gui.Hud.class)
//#endif
public abstract class OffhandMixin {

    //#if 1.20.1
    @Shadow
    private void renderSlot(GuiGraphics graphics, int x, int y, float partialTick, Player player, ItemStack stack,
            int seed) {
    }

    @ModifyVariable(method = "renderHotbar", at = @At("STORE"), ordinal = 0)
    private ItemStack dashboard$leaveOut(ItemStack offhand) {
        return ItemStack.EMPTY;
    }

    @Inject(method = "renderHotbar", at = @At("RETURN"))
    private void dashboard$draw(float partialTick, GuiGraphics graphics, CallbackInfo ci) {
        Player player = dashboard$player();
        if (player == null) {
            return;
        }
        ItemStack offhand = player.getOffhandItem();
        Draw draw = new Draw(graphics);
        if (offhand.isEmpty() || !Hud.begin(draw, "offhand")) {
            return;
        }
        boolean left = player.getMainArm().getOpposite() == HumanoidArm.LEFT;
        draw.offhandSlot(left, Hud.screenWidth(), Hud.screenHeight());
        renderSlot(graphics, left ? Hud.screenWidth() / 2 - 117 : Hud.screenWidth() / 2 + 101,
                Hud.screenHeight() - 19, partialTick, player, offhand, 10);
        Hud.end(draw, "offhand");
    }
    //#elif 1.21.1
    @Shadow
    private void renderSlot(GuiGraphics graphics, int x, int y, DeltaTracker delta, Player player, ItemStack stack,
            int seed) {
    }

    @ModifyVariable(method = "renderItemHotbar", at = @At("STORE"), ordinal = 0)
    private ItemStack dashboard$leaveOut(ItemStack offhand) {
        return ItemStack.EMPTY;
    }

    @Inject(method = "renderItemHotbar", at = @At("RETURN"))
    private void dashboard$draw(GuiGraphics graphics, DeltaTracker delta, CallbackInfo ci) {
        Player player = dashboard$player();
        if (player == null) {
            return;
        }
        ItemStack offhand = player.getOffhandItem();
        Draw draw = new Draw(graphics);
        if (offhand.isEmpty() || !Hud.begin(draw, "offhand")) {
            return;
        }
        boolean left = player.getMainArm().getOpposite() == HumanoidArm.LEFT;
        draw.offhandSlot(left, Hud.screenWidth(), Hud.screenHeight());
        renderSlot(graphics, left ? Hud.screenWidth() / 2 - 117 : Hud.screenWidth() / 2 + 101,
                Hud.screenHeight() - 19, delta, player, offhand, 10);
        Hud.end(draw, "offhand");
    }
    //#elif <=26.3
    @Shadow
    private void extractSlot(GuiGraphicsExtractor graphics, int x, int y, DeltaTracker delta, Player player,
            ItemStack stack, int seed) {
    }

    @ModifyVariable(method = "extractItemHotbar", at = @At("STORE"), ordinal = 0)
    private ItemStack dashboard$leaveOut(ItemStack offhand) {
        return ItemStack.EMPTY;
    }

    @Inject(method = "extractItemHotbar", at = @At("RETURN"))
    private void dashboard$draw(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo ci) {
        Player player = dashboard$player();
        if (player == null) {
            return;
        }
        ItemStack offhand = player.getOffhandItem();
        Draw draw = new Draw(graphics);
        if (offhand.isEmpty() || !Hud.begin(draw, "offhand")) {
            return;
        }
        boolean left = player.getMainArm().getOpposite() == HumanoidArm.LEFT;
        draw.offhandSlot(left, Hud.screenWidth(), Hud.screenHeight());
        extractSlot(graphics, left ? Hud.screenWidth() / 2 - 117 : Hud.screenWidth() / 2 + 101,
                Hud.screenHeight() - 19, delta, player, offhand, 10);
        Hud.end(draw, "offhand");
    }
    //#else
    @Shadow
    private void extractSlot(GuiGraphicsExtractor graphics, int x, int y, Player player,
            ItemStack stack, int seed) {
    }

    @ModifyVariable(method = "extractItemHotbar", at = @At("STORE"), ordinal = 0)
    private ItemStack dashboard$leaveOut(ItemStack offhand) {
        return ItemStack.EMPTY;
    }

    @Inject(method = "extractItemHotbar", at = @At("RETURN"))
    private void dashboard$draw(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        Player player = dashboard$player();
        if (player == null) {
            return;
        }
        ItemStack offhand = player.getOffhandItem();
        Draw draw = new Draw(graphics);
        if (offhand.isEmpty() || !Hud.begin(draw, "offhand")) {
            return;
        }
        boolean left = player.getMainArm().getOpposite() == HumanoidArm.LEFT;
        draw.offhandSlot(left, Hud.screenWidth(), Hud.screenHeight());
        extractSlot(graphics, left ? Hud.screenWidth() / 2 - 117 : Hud.screenWidth() / 2 + 101,
                Hud.screenHeight() - 19, player, offhand, 10);
        Hud.end(draw, "offhand");
    }
    //#endif

    private static Player dashboard$player() {
        return Minecraft.getInstance().getCameraEntity() instanceof Player player ? player : null;
    }
}
