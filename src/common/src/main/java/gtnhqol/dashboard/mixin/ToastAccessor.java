package gtnhqol.dashboard.mixin;

import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
//#if <=1.21.1
import net.minecraft.client.gui.components.toasts.ToastComponent;
//#else
import net.minecraft.client.gui.components.toasts.ToastManager;
//#endif

//#if <=1.21.1
@Mixin(ToastComponent.class)
//#else
@Mixin(ToastManager.class)
//#endif
public interface ToastAccessor {

    //#if <=1.21.1
    @Accessor("visible")
    List<?> dashboard$visibleToasts();
    //#else
    @Accessor("visibleToasts")
    List<?> dashboard$visibleToasts();
    //#endif
}
