package gtnhqol.dashboard.mixin;

import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
//#if >=26.1.2
import net.minecraft.client.input.MouseButtonInfo;
//#endif

/** The mouse button held down in a screen. */
@Mixin(MouseHandler.class)
public interface MouseHandlerAccessor {

    //#if <=1.21.1
    @Accessor("activeButton")
    int dashboard$activeButton();
    //#else
    @Accessor("activeButton")
    MouseButtonInfo dashboard$activeButton();
    //#endif
}
