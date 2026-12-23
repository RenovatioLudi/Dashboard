package gtnhqol.dashboard.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** The temperature at a height, for Info Text. */
@Mixin(Biome.class)
public interface BiomeAccessor {

    //#if <=1.21.1
    @Invoker("getTemperature")
    float dashboard$getTemperature(BlockPos pos);
    //#else
    @Invoker("getTemperature")
    float dashboard$getTemperature(BlockPos pos, int seaLevel);
    //#endif
}
