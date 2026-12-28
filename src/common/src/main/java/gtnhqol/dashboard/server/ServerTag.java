package gtnhqol.dashboard.server;

import gtnhqol.dashboard.mixin.ChunkMapAccessor;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
//#if <=1.21.1
import net.minecraft.world.level.storage.ServerLevelData;
//#else
import net.minecraft.world.level.saveddata.WeatherData;
//#endif

/** A value only the server knows. Both sides list the same ones, so the client can ask for them by name. */
public enum ServerTag {

    TPS("tps", "server", 0.1, Access.DEBUG, false, player -> getTps(getServerTickTimes(player))),
    MSPT("mspt", "server", 0.1, Access.DEBUG, false, player -> getMspt(getServerTickTimes(player))),
    DIMENSION_TPS("dimension_tps", "server", 0.1, Access.DEBUG, false,
            player -> getTps(((TickTimed) getLevel(player)).dashboard$getTickTimes())),
    DIMENSION_MSPT("dimension_mspt", "server", 0.1, Access.DEBUG, false,
            player -> getMspt(((TickTimed) getLevel(player)).dashboard$getTickTimes())),
    SERVER_CHUNKS("server_chunks", "server", 1, Access.DEBUG, false,
            player -> countChunks(getLevel(player))),
    SERVER_ENTITIES("server_entities", "server", 1, Access.DEBUG, false, player -> countEntities(getLevel(player))),
    SERVER_TILE_ENTITIES("server_tile_entities", "server", 1, Access.DEBUG, false,
            player -> countBlockEntities(getLevel(player))),
    SERVER_MEMORY_USED("server_memory_used", "server", 1, Access.DEBUG, false, player -> getMemoryUsed()),
    SERVER_MEMORY_MAX("server_memory_max", "server", 1, Access.DEBUG, false, player -> getMemoryMax()),
    SERVER_UPTIME("server_uptime", "server", 1, Access.DEBUG, false, player -> getUptime()),
    SEED("seed", "world", 0, Access.SEED, false, player -> Long.toString(getLevel(player).getSeed())),
    RAIN_TIME("rain_time", "world", 20, Access.ANYONE, true, player -> getEndTick(getLevel(player), false)),
    THUNDER_TIME("thunder_time", "world", 20, Access.ANYONE, true, player -> getEndTick(getLevel(player), true));

    /** Who may get a tag. The server config decides for debug tags and the seed. */
    enum Access {
        ANYONE,
        DEBUG,
        SEED
    }

    private static final Map<String, ServerTag> BY_NAME = new HashMap<>();
    private static final double MAX_TPS = 20;
    private static final double NANOS_PER_MILLI = 1_000_000;
    private static final long BYTES_PER_MB = 1024 * 1024;

    private static long startedAt = System.currentTimeMillis();

    static {
        for (ServerTag tag : values()) {
            BY_NAME.put(tag.name, tag);
        }
    }

    private final String name;
    private final String group;
    private final double minChange;
    private final Access access;
    private final boolean countdown;
    private final Function<ServerPlayer, Object> value;

    ServerTag(String name, String group, double minChange, Access access, boolean countdown,
            Function<ServerPlayer, Object> value) {
        this.name = name;
        this.group = group;
        this.minChange = minChange;
        this.access = access;
        this.countdown = countdown;
        this.value = value;
    }

    public String getName() {
        return name;
    }

    /** Where the Tags box lists it. */
    public String getGroup() {
        return group;
    }

    /**
     * Sent as the world tick it ends at, which stays the same while it counts down, so it is only sent again when
     * something like /weather changes it. The client works out the seconds left.
     */
    public boolean isCountdown() {
        return countdown;
    }

    Access getAccess() {
        return access;
    }

    /** Null when it fails, so one broken tag only shows {?}. */
    Object read(ServerPlayer player) {
        try {
            return value.apply(player);
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** Numbers only count once they moved by at least its smallest change, so small wobbles are not sent. */
    boolean hasChanged(Object sent, Object now) {
        if (sent instanceof Number before && now instanceof Number after) {
            return Math.abs(after.doubleValue() - before.doubleValue()) >= minChange;
        }
        return !Objects.equals(sent, now);
    }

    /** Null when there is no such tag, like one from a newer Dashboard. */
    static ServerTag find(String name) {
        return BY_NAME.get(name);
    }

    /** For {server_uptime}. In singleplayer, when your world opened. */
    static void onServerStarted() {
        startedAt = System.currentTimeMillis();
    }

    private static ServerLevel getLevel(ServerPlayer player) {
        return (ServerLevel) player.level();
    }

    private static long[] getServerTickTimes(ServerPlayer player) {
        //#if 1.20.1
        return getLevel(player).getServer().tickTimes;
        //#else
        return getLevel(player).getServer().getTickTimesNanos();
        //#endif
    }

    /** From the time the last ticks took, in nanoseconds. */
    private static double getTps(long[] tickTimes) {
        double millis = getAverageMillis(tickTimes);
        return roundToHundredths(millis > 0 ? Math.min(MAX_TPS, 1000 / millis) : MAX_TPS);
    }

    private static double getMspt(long[] tickTimes) {
        return roundToHundredths(getAverageMillis(tickTimes));
    }

    private static double getAverageMillis(long[] tickTimes) {
        double total = 0;
        for (long time : tickTimes) {
            total += time;
        }
        return total / tickTimes.length / NANOS_PER_MILLI;
    }

    private static double roundToHundredths(double value) {
        return Math.round(value * 100) / 100.0;
    }

    private static int countEntities(ServerLevel level) {
        int count = 0;
        for (Entity ignored : level.getAllEntities()) {
            count++;
        }
        return count;
    }

    /** The chunks that are fully loaded, without the half generated ones around them. */
    private static int countChunks(ServerLevel level) {
        return getLoadedChunks(level).size();
    }

    /** Every loaded one, not only those that tick, so chests count too. */
    private static int countBlockEntities(ServerLevel level) {
        int count = 0;
        for (LevelChunk chunk : getLoadedChunks(level)) {
            count += chunk.getBlockEntities().size();
        }
        return count;
    }

    private static List<LevelChunk> getLoadedChunks(ServerLevel level) {
        ServerChunkCache chunks = level.getChunkSource();
        List<LevelChunk> loaded = new ArrayList<>();
        for (long position : ((ChunkMapAccessor) chunks.chunkMap).dashboard$getVisibleChunkMap().keySet()
                .toLongArray()) {
            LevelChunk chunk = chunks.getChunkNow(ChunkPos.getX(position), ChunkPos.getZ(position));
            if (chunk != null) {
                loaded.add(chunk);
            }
        }
        return loaded;
    }

    private static long getMemoryUsed() {
        Runtime runtime = Runtime.getRuntime();
        return (runtime.totalMemory() - runtime.freeMemory()) / BYTES_PER_MB;
    }

    private static long getMemoryMax() {
        return Runtime.getRuntime().maxMemory() / BYTES_PER_MB;
    }

    /** In seconds. */
    private static long getUptime() {
        return (System.currentTimeMillis() - startedAt) / 1000;
    }

    /**
     * The world tick when the ticks left run out. The client's world counts the same ticks. Null in dimensions without
     * weather. While /weather clear lasts, the timers only start once it ends.
     */
    private static Long getEndTick(ServerLevel level, boolean thunder) {
        //#if <=1.21.1
        if (!level.dimensionType().hasSkyLight() || level.dimensionType().hasCeiling()) {
            return null;
        }
        ServerLevelData weather = (ServerLevelData) level.getLevelData();
        //#else
        if (!level.canHaveWeather()) {
            return null;
        }
        WeatherData weather = level.getWeatherData();
        //#endif
        int ticksLeft = thunder ? weather.getThunderTime() : weather.getRainTime();
        return level.getGameTime() + weather.getClearWeatherTime() + ticksLeft;
    }
}
