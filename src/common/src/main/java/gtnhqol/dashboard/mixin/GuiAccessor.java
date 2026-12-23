package gtnhqol.dashboard.mixin;

import net.minecraft.client.gui.components.SubtitleOverlay;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
//#if <=26.1.2
import net.minecraft.client.gui.Gui;
//#else
import net.minecraft.client.gui.Hud;
//#endif

//#if <=26.1.2
@Mixin(Gui.class)
//#else
@Mixin(Hud.class)
//#endif
public interface GuiAccessor {

    @Accessor("toolHighlightTimer")
    int dashboard$toolHighlightTimer();

    @Accessor("lastToolHighlight")
    ItemStack dashboard$lastToolHighlight();

    @Accessor("overlayMessageTime")
    int dashboard$overlayMessageTime();

    @Accessor("titleTime")
    int dashboard$titleTime();

    @Accessor("title")
    Component dashboard$title();

    @Accessor("subtitleOverlay")
    SubtitleOverlay dashboard$subtitleOverlay();
}
