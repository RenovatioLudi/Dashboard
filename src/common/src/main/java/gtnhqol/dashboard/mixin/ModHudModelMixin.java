package gtnhqol.dashboard.mixin;

import org.spongepowered.asm.mixin.Mixin;
//#if >=26.1.2
import gtnhqol.dashboard.client.ModHud;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//#else
import net.minecraft.client.gui.GuiGraphics;
//#endif

/**
 * On 26.x, 3D models like a player doll take screen positions and ignore the pose, so another mod's moved part has to
 * move and resize them here. Before that they are drawn through the pose, and this has nothing to do.
 */
//#if >=26.1.2
@Mixin(GuiGraphicsExtractor.class)
//#else
@Mixin(GuiGraphics.class)
//#endif
public abstract class ModHudModelMixin {
    //#if >=26.3

    @ModifyVariable(method = {"entity", "skin", "book", "bannerPattern"}, at = @At("HEAD"),
            ordinal = 0, argsOnly = true)
    private int dashboard$left(int x) {
        ModHud.movingModel();
        return ModHud.movedX(x);
    }

    @ModifyVariable(method = {"entity", "skin", "book", "bannerPattern"}, at = @At("HEAD"),
            ordinal = 1, argsOnly = true)
    private int dashboard$top(int y) {
        return ModHud.movedY(y);
    }

    @ModifyVariable(method = {"entity", "skin", "book", "bannerPattern"}, at = @At("HEAD"),
            ordinal = 2, argsOnly = true)
    private int dashboard$right(int x) {
        return ModHud.movedX(x);
    }

    @ModifyVariable(method = {"entity", "skin", "book", "bannerPattern"}, at = @At("HEAD"),
            ordinal = 3, argsOnly = true)
    private int dashboard$bottom(int y) {
        return ModHud.movedY(y);
    }

    @ModifyVariable(method = {"entity", "skin", "book"}, at = @At("HEAD"), ordinal = 0, argsOnly = true)
    private float dashboard$scale(float scale) {
        return ModHud.movedScale(scale);
    }

    // The profiler chart goes through the pose from 26.3 on, so it only has to be measured
    @Inject(method = "profilerChart", at = @At("HEAD"))
    private void dashboard$chart(CallbackInfo ci) {
        ModHud.movingModel();
    }
    //#elif >=26.1.2

    @ModifyVariable(method = {"entity", "skin", "book", "bannerPattern", "profilerChart"}, at = @At("HEAD"),
            ordinal = 0, argsOnly = true)
    private int dashboard$left(int x) {
        ModHud.movingModel();
        return ModHud.movedX(x);
    }

    @ModifyVariable(method = {"entity", "skin", "book", "bannerPattern", "profilerChart"}, at = @At("HEAD"),
            ordinal = 1, argsOnly = true)
    private int dashboard$top(int y) {
        return ModHud.movedY(y);
    }

    @ModifyVariable(method = {"entity", "skin", "book", "bannerPattern", "profilerChart"}, at = @At("HEAD"),
            ordinal = 2, argsOnly = true)
    private int dashboard$right(int x) {
        return ModHud.movedX(x);
    }

    @ModifyVariable(method = {"entity", "skin", "book", "bannerPattern", "profilerChart"}, at = @At("HEAD"),
            ordinal = 3, argsOnly = true)
    private int dashboard$bottom(int y) {
        return ModHud.movedY(y);
    }

    @ModifyVariable(method = {"entity", "skin", "book"}, at = @At("HEAD"), ordinal = 0, argsOnly = true)
    private float dashboard$scale(float scale) {
        return ModHud.movedScale(scale);
    }
    //#endif
    //#if 26.1.2

    // Only 26.1 draws signs this way
    @ModifyVariable(method = "sign", at = @At("HEAD"), ordinal = 0, argsOnly = true)
    private int dashboard$signLeft(int x) {
        ModHud.movingModel();
        return ModHud.movedX(x);
    }

    @ModifyVariable(method = "sign", at = @At("HEAD"), ordinal = 1, argsOnly = true)
    private int dashboard$signTop(int y) {
        return ModHud.movedY(y);
    }

    @ModifyVariable(method = "sign", at = @At("HEAD"), ordinal = 2, argsOnly = true)
    private int dashboard$signRight(int x) {
        return ModHud.movedX(x);
    }

    @ModifyVariable(method = "sign", at = @At("HEAD"), ordinal = 3, argsOnly = true)
    private int dashboard$signBottom(int y) {
        return ModHud.movedY(y);
    }

    @ModifyVariable(method = "sign", at = @At("HEAD"), ordinal = 0, argsOnly = true)
    private float dashboard$signScale(float scale) {
        return ModHud.movedScale(scale);
    }
    //#endif
}
