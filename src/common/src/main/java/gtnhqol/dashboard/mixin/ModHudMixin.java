package gtnhqol.dashboard.mixin;

import gtnhqol.dashboard.client.ModHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//#if <=1.21.1
import com.mojang.blaze3d.vertex.PoseStack;
import gtnhqol.dashboard.hud.HudBounds;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
//#else
import net.minecraft.client.gui.navigation.ScreenRectangle;
import org.joml.Matrix3x2f;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.state.gui.GuiItemRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.state.gui.GuiTextRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
//#endif

/** Reports what another mod's part of the HUD draws, so it can have a box in the editor. */
//#if <=1.21.1
// Before ImmediatelyFast and Sodium Extra, which take some draws over and end the method
@Mixin(value = GuiGraphics.class, priority = 500)
public abstract class ModHudMixin {

    @Shadow
    @Final
    private PoseStack pose;

    @Unique
    private void dashboard$drawn(float x0, float y0, float x1, float y1) {
        ModHud.drawn(pose.last().pose(), x0, y0, x1, y1);
    }

    @Inject(method = "fill(Lnet/minecraft/client/renderer/RenderType;IIIIII)V", at = @At("HEAD"))
    private void dashboard$fill(RenderType type, int x0, int y0, int x1, int y1, int z, int color, CallbackInfo ci) {
        // Xaero's minimap clears depth over an area much larger than itself, which shows nothing
        if (ModHud.isDrawing() && !type.toString().contains("depth_clear")) {
            dashboard$drawn(x0, y0, x1, y1);
        }
    }

    @Inject(method = "fillGradient(Lnet/minecraft/client/renderer/RenderType;IIIIIII)V", at = @At("HEAD"))
    private void dashboard$gradient(RenderType type, int x0, int y0, int x1, int y1, int from, int to, int z,
            CallbackInfo ci) {
        if (ModHud.isDrawing()) {
            dashboard$drawn(x0, y0, x1, y1);
        }
    }

    @Inject(method = "innerBlit(Lnet/minecraft/resources/ResourceLocation;IIIIIFFFF)V", at = @At("HEAD"))
    private void dashboard$blit(ResourceLocation texture, int x0, int x1, int y0, int y1, int z, float u0, float u1,
            float v0, float v1, CallbackInfo ci) {
        if (ModHud.isDrawing()) {
            dashboard$drawn(x0, y0, x1, y1);
        }
    }

    @Inject(method = "innerBlit(Lnet/minecraft/resources/ResourceLocation;IIIIIFFFFFFFF)V", at = @At("HEAD"))
    private void dashboard$tintedBlit(ResourceLocation texture, int x0, int x1, int y0, int y1, int z, float u0,
            float u1, float v0, float v1, float red, float green, float blue, float alpha, CallbackInfo ci) {
        if (ModHud.isDrawing()) {
            dashboard$drawn(x0, y0, x1, y1);
        }
    }

    @Inject(method = "renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/level/Level;"
            + "Lnet/minecraft/world/item/ItemStack;IIII)V", at = @At("HEAD"))
    private void dashboard$item(LivingEntity entity, Level level, ItemStack stack, int x, int y, int seed, int z,
            CallbackInfo ci) {
        if (ModHud.isDrawing() && !stack.isEmpty()) {
            dashboard$drawn(x, y, x + 16, y + 16);
        }
    }

    /** What a scissor cuts off doesn't count towards the box. 26.x bounds are already cut. */
    @Inject(method = "applyScissor", at = @At("HEAD"))
    private void dashboard$clip(ScreenRectangle area, CallbackInfo ci) {
        if (area == null) {
            ModHud.clip(null);
        } else {
            ModHud.clip(new HudBounds(area.left(), area.top(), area.width(), area.height()));
        }
    }

    // Before 26.1 a scissor ignores the pose, so it has to be moved by hand
    @ModifyVariable(method = "enableScissor(IIII)V", at = @At("HEAD"), ordinal = 0, argsOnly = true)
    private int dashboard$scissorLeft(int x) {
        return ModHud.movedX(x);
    }

    @ModifyVariable(method = "enableScissor(IIII)V", at = @At("HEAD"), ordinal = 1, argsOnly = true)
    private int dashboard$scissorTop(int y) {
        return ModHud.movedY(y);
    }

    @ModifyVariable(method = "enableScissor(IIII)V", at = @At("HEAD"), ordinal = 2, argsOnly = true)
    private int dashboard$scissorRight(int x) {
        return ModHud.movedX(x);
    }

    @ModifyVariable(method = "enableScissor(IIII)V", at = @At("HEAD"), ordinal = 3, argsOnly = true)
    private int dashboard$scissorBottom(int y) {
        return ModHud.movedY(y);
    }
}
//#else
@Mixin(GuiRenderState.class)
public abstract class ModHudMixin {

    @Inject(method = "addGuiElement", at = @At("HEAD"))
    private void dashboard$element(GuiElementRenderState state, CallbackInfo ci) {
        if (ModHud.isDrawing()) {
            dashboard$drawn(state.bounds());
        }
    }

    @Inject(method = "addText", at = @At("HEAD"))
    private void dashboard$text(GuiTextRenderState state, CallbackInfo ci) {
        if (ModHud.isDrawing()) {
            dashboard$drawn(state.bounds());
        }
    }

    @Inject(method = "addItem", at = @At("HEAD"))
    private void dashboard$item(GuiItemRenderState state, CallbackInfo ci) {
        if (ModHud.isDrawing()) {
            dashboard$drawn(state.bounds());
        }
    }

    @Inject(method = "addPicturesInPictureState", at = @At("HEAD"))
    private void dashboard$picture(PictureInPictureRenderState state, CallbackInfo ci) {
        // Only the models ModHudModelMixin moved: measuring one that stays put would send the box away
        if (ModHud.takeMovedModel()) {
            dashboard$drawn(state.bounds());
        } else if (!state.getClass().getName().startsWith("net.minecraft.")) {
            if (new Matrix3x2f(state.pose()).equals(new Matrix3x2f())) {
                // A mod's own kind of picture that ignores the GUI's pose: ModHudPictureMixin moves it when the
                // game places it
                ModHud.picture(state, state.x0(), state.y0(), state.x1(), state.y1());
            } else {
                // It took the pose with it, so it has moved already
                dashboard$drawn(state.bounds());
            }
        }
    }

    @org.spongepowered.asm.mixin.Unique
    private static void dashboard$drawn(ScreenRectangle bounds) {
        if (bounds != null) {
            ModHud.drawn(bounds.left(), bounds.top(), bounds.right(), bounds.bottom());
        }
    }
}
//#endif
