package gtnhqol.dashboard.mixin;

import java.util.List;
import net.minecraft.client.gui.components.SubtitleOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(SubtitleOverlay.class)
public interface SubtitleAccessor {

    //#if 1.20.1
    @Accessor("subtitles")
    List<?> dashboard$audibleSubtitles();
    //#else
    @Accessor("audibleSubtitles")
    List<?> dashboard$audibleSubtitles();
    //#endif
}
