package gtnhqol.dashboard.mixin;

import org.spongepowered.asm.mixin.Mixin;
//#if >=26.1.2
import gtnhqol.dashboard.client.ModHud;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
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
    //#if >=26.1.2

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
}
