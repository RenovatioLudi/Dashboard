package gtnhqol.dashboard.mixin;

import net.minecraft.client.multiplayer.ClientPacketListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The view distance the server sends, for Info Text. */
@Mixin(ClientPacketListener.class)
public interface ConnectionAccessor {

    @Accessor("serverChunkRadius")
    int dashboard$serverChunkRadius();
}
