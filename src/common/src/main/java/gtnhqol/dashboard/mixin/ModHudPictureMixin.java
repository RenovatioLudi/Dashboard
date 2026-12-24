package gtnhqol.dashboard.mixin;

//#if <=1.21.1
import net.minecraft.client.gui.GuiGraphics;
//#else
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import gtnhqol.dashboard.client.ModHud;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import org.joml.Matrix3x2f;
import org.spongepowered.asm.mixin.injection.At;
//#endif
//#if >=26.2
import org.joml.Matrix3x2fc;
//#endif
import org.spongepowered.asm.mixin.Mixin;

/** Moves another mod's off screen picture with its part, see ModHud.picture. Before 26.x there are none. */
//#if <=1.21.1
@Mixin(GuiGraphics.class)
//#else
@Mixin(PictureInPictureRenderer.class)
//#endif
public abstract class ModHudPictureMixin {
    //#if 26.1.2

    @WrapOperation(method = "blitTexture", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/state/gui/pip/PictureInPictureRenderState;"
                    + "pose()Lorg/joml/Matrix3x2f;"))
    private Matrix3x2f dashboard$placed(PictureInPictureRenderState state, Operation<Matrix3x2f> pose) {
        return ModHud.placed(state, pose.call(state));
    }
    //#elif >=26.2

    @WrapOperation(method = "blitTexture", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/state/gui/pip/PictureInPictureRenderState;"
                    + "pose()Lorg/joml/Matrix3x2fc;"))
    private Matrix3x2fc dashboard$placed(PictureInPictureRenderState state, Operation<Matrix3x2fc> pose) {
        return ModHud.placed(state, new Matrix3x2f(pose.call(state)));
    }
    //#endif
}
