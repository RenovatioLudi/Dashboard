package gtnhqol.dashboard.mixin;

import gtnhqol.dashboard.server.TickTimed;
import java.util.function.BooleanSupplier;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Times each dimension's ticks, which Minecraft only does for the whole server. */
@Mixin(ServerLevel.class)
public class ServerLevelMixin implements TickTimed {

    @Unique
    private final long[] dashboard$tickTimes = new long[100];
    @Unique
    private long dashboard$tickStart;
    @Unique
    private int dashboard$ticks;

    @Inject(method = "tick", at = @At("HEAD"))
    private void dashboard$startTick(BooleanSupplier hasTimeLeft, CallbackInfo info) {
        dashboard$tickStart = System.nanoTime();
    }

    @Inject(method = "tick", at = @At("RETURN"))
    private void dashboard$endTick(BooleanSupplier hasTimeLeft, CallbackInfo info) {
        dashboard$tickTimes[Math.floorMod(dashboard$ticks++, dashboard$tickTimes.length)] =
                System.nanoTime() - dashboard$tickStart;
    }

    @Override
    public long[] dashboard$getTickTimes() {
        return dashboard$tickTimes;
    }
}
