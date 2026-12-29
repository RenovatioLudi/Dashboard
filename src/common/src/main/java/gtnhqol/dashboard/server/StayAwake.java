package gtnhqol.dashboard.server;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Players who lie in bed counting sheep. The night is not skipped while there are any. */
public final class StayAwake {

    /** Time for a player's game to ask, since sleep percentage mods can skip the night right after lying down. */
    private static final int TICKS_TO_ASK = 20;
    /** A bit longer than counting all the sheep takes, so nobody can hold back the night for longer. */
    private static final long MAX_NANOS = 4L * 60 * 1_000_000_000;
    private static final Map<UUID, Long> AWAKE_UNTIL = new HashMap<>();

    private StayAwake() {
    }

    public static void set(ServerPlayer player, boolean stayAwake) {
        if (!stayAwake) {
            // Kept as asked, so asking again does not start the time over
            AWAKE_UNTIL.replace(player.getUUID(), System.nanoTime());
        } else if (player.isSleeping()) {
            AWAKE_UNTIL.putIfAbsent(player.getUUID(), System.nanoTime() + MAX_NANOS);
        }
    }

    /** Only with someone in bed, since sleep percentage mods can still want to skip it after everyone got up. */
    public static boolean canSkipNight(List<ServerPlayer> players) {
        boolean anyoneInBed = false;
        for (ServerPlayer player : players) {
            if (!player.isSleeping()) {
                continue;
            }
            Long until = AWAKE_UNTIL.get(player.getUUID());
            if (player.getSleepTimer() < TICKS_TO_ASK || until != null && System.nanoTime() - until < 0) {
                return false;
            }
            anyoneInBed = true;
        }
        return anyoneInBed;
    }

    /** Whoever got up or left starts over the next time. */
    static void onServerTick(MinecraftServer server) {
        if (!AWAKE_UNTIL.isEmpty()) {
            AWAKE_UNTIL.keySet().removeIf(id -> {
                ServerPlayer player = server.getPlayerList().getPlayer(id);
                return player == null || !player.isSleeping();
            });
        }
    }

    static void clear() {
        AWAKE_UNTIL.clear();
    }
}
