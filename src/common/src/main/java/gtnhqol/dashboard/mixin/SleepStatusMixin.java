package gtnhqol.dashboard.mixin;

import gtnhqol.dashboard.server.StayAwake;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.SleepStatus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The night is not skipped while someone in bed still counts sheep. */
@Mixin(SleepStatus.class)
public class SleepStatusMixin {

    @Inject(method = "areEnoughDeepSleeping", at = @At("RETURN"), cancellable = true)
    private void dashboard$stayAwake(int percentage, List<ServerPlayer> players,
            CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && !StayAwake.canSkipNight(players)) {
            cir.setReturnValue(false);
        }
    }
}
