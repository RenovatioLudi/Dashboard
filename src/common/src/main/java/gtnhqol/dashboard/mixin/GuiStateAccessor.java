package gtnhqol.dashboard.mixin;

import org.spongepowered.asm.mixin.Mixin;
//#if <=1.21.1
import net.minecraft.client.gui.GuiGraphics;
//#else
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import org.spongepowered.asm.mixin.gen.Accessor;
//#endif

/** Where newer versions collect what a screen draws, which Counting Sheep adds its picture to. */
//#if <=1.21.1
@Mixin(GuiGraphics.class)
public interface GuiStateAccessor {
}
//#else
@Mixin(GuiGraphicsExtractor.class)
public interface GuiStateAccessor {

    @Accessor("guiRenderState")
    GuiRenderState dashboard$guiState();
}
//#endif
