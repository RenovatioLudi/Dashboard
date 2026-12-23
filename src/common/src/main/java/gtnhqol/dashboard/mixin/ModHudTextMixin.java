package gtnhqol.dashboard.mixin;

import net.minecraft.client.gui.Font;
import org.spongepowered.asm.mixin.Mixin;
//#if <=1.21.1
import gtnhqol.dashboard.client.ModHud;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//#endif

/**
 * The text part of ModHudMixin on 1.20.1 and 1.21.1, where all text goes through Font. On 26.x it has nothing to do.
 */
@Mixin(Font.class)
public abstract class ModHudTextMixin {
    //#if <=1.21.1

    @Inject(method = "drawInternal(Ljava/lang/String;FFIZLorg/joml/Matrix4f;"
            + "Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;IIZ)I",
            at = @At("HEAD"))
    private void dashboard$string(String text, float x, float y, int color, boolean shadow, Matrix4f matrix,
            MultiBufferSource buffer, Font.DisplayMode mode, int background, int light, boolean bidirectional,
            CallbackInfoReturnable<Integer> cir) {
        if (ModHud.isDrawing() && !text.isEmpty()) {
            dashboard$drawn(matrix, x, y, ((Font) (Object) this).width(text));
        }
    }

    @Inject(method = "drawInternal(Lnet/minecraft/util/FormattedCharSequence;FFIZLorg/joml/Matrix4f;"
            + "Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;II)I",
            at = @At("HEAD"))
    private void dashboard$styled(FormattedCharSequence text, float x, float y, int color, boolean shadow,
            Matrix4f matrix, MultiBufferSource buffer, Font.DisplayMode mode, int background, int light,
            CallbackInfoReturnable<Integer> cir) {
        if (ModHud.isDrawing()) {
            int width = ((Font) (Object) this).width(text);
            if (width > 0) {
                dashboard$drawn(matrix, x, y, width);
            }
        }
    }

    @Unique
    private static void dashboard$drawn(Matrix4f matrix, float x, float y, int width) {
        Vector3f corner = new Vector3f();
        for (int i = 0; i < 4; i++) {
            matrix.transformPosition(i < 2 ? x : x + width, i % 2 == 0 ? y : y + 9, 0, corner);
            ModHud.drawn(corner.x, corner.y, corner.x, corner.y);
        }
    }
    //#endif
}
