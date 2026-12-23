package gtnhqol.dashboard.mixin;

import java.util.List;
import net.minecraft.client.gui.components.ChatComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
//#if <=1.21.1
import net.minecraft.client.GuiMessage;
//#else
import net.minecraft.client.multiplayer.chat.GuiMessage;
//#endif

@Mixin(ChatComponent.class)
public interface ChatAccessor {

    /** Newest first. */
    @Accessor("trimmedMessages")
    List<GuiMessage.Line> dashboard$lines();
}
