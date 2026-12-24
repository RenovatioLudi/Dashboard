package gtnhqol.dashboard.mixin;

//#if <=1.21.1
import net.minecraft.client.gui.GuiGraphics;
//#else
import gtnhqol.dashboard.client.ModHud;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import org.joml.Matrix3x2f;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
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

    @Redirect(method = "blitTexture", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/state/gui/pip/PictureInPictureRenderState;"
                    + "pose()Lorg/joml/Matrix3x2f;"))
    private Matrix3x2f dashboard$placed(PictureInPictureRenderState state) {
        return ModHud.placed(state, state.pose());
    }
    //#elif >=26.2

    @Redirect(method = "blitTexture", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/state/gui/pip/PictureInPictureRenderState;"
                    + "pose()Lorg/joml/Matrix3x2fc;"))
    private Matrix3x2fc dashboard$placed(PictureInPictureRenderState state) {
        return ModHud.placed(state, new Matrix3x2f(state.pose()));
    }
    //#endif
}
