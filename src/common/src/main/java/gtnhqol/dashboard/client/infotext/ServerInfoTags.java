package gtnhqol.dashboard.client.infotext;

import gtnhqol.dashboard.infotext.InfoTags;
import gtnhqol.dashboard.server.DashboardNetwork;
import gtnhqol.dashboard.server.ServerTag;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;

/**
 * Tags the server works out, like {tps}. {?} until a server with Dashboard sends them, which it only does for the ones
 * shown blocks of the active layout use.
 */
final class ServerInfoTags {

    private static final String PREFIX = "minecraft:";
    private static final int TICKS_PER_SECOND = 20;
    private static final Map<ServerTag, Pattern> USES = new EnumMap<>(ServerTag.class);
    private static final Pattern PART = Pattern.compile("\\{([^}]*)\\}");
    private static final Pattern QUOTED = Pattern.compile("\"[^\"]*\"");
    private static final Map<String, Object> VALUES = new HashMap<>();

    private static Set<String> needed = Set.of();
    private static Set<String> sent = Set.of();
    /** The connection the values came over, to start over on the next one. */
    private static Object connection;

    private ServerInfoTags() {
    }

    static void register() {
        for (ServerTag tag : ServerTag.values()) {
            String name = tag.getName();
            InfoTags.register(PREFIX + name, tag.getGroup(), tag.isCountdown() ? TICKS_PER_SECOND : 1,
                    tag.isCountdown() ? () -> getSecondsLeft(VALUES.get(name)) : () -> VALUES.get(name));
            String names = "(" + name + getAlsoUsedBy(tag) + ")";
            // The name alone or with its prefix, but not inside a longer name like my_tps
            USES.put(tag, Pattern.compile("(?<![\\w:])(" + PREFIX + ")?" + names + "(?![\\w:])"));
        }
        InfoTags.register(PREFIX + "next_rain", "world", TICKS_PER_SECOND, ServerInfoTags::getNextRain);
        DashboardNetwork.receiver = ServerInfoTags::receive;
    }

    /** Client tags worked out from a server tag, so lines using them need it too. */
    private static String getAlsoUsedBy(ServerTag tag) {
        return switch (tag) {
            case SEED -> "|slime_chunk";
            case RAIN_TIME -> "|next_rain";
            default -> "";
        };
    }

    /** The seed the server sent, null when it did not. */
    static Long getSeed() {
        Object seed = VALUES.get(ServerTag.SEED.getName());
        try {
            return seed != null ? Long.parseLong(seed.toString()) : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** From the world tick it ends at, rounded up so it shows 0 only once it ended. */
    private static Object getSecondsLeft(Object endTick) {
        ClientLevel level = Minecraft.getInstance().level;
        if (!(endTick instanceof Number end) || level == null) {
            return null;
        }
        double ticksLeft = end.doubleValue() - level.getGameTime();
        return (long) Math.max(0, Math.ceil(ticksLeft / TICKS_PER_SECOND));
    }

    /** The rain timer as text, so lines can check it: 45s, 12m or 2h, none where it can not rain, ? while not known. */
    private static String getNextRain() {
        ClientLevel level = Minecraft.getInstance().level;
        LocalPlayer player = Minecraft.getInstance().player;
        if (level == null || player == null) {
            return "?";
        }
        BlockPos pos = player.blockPosition();
        if (!level.getChunkSource().hasChunk(pos.getX() >> 4, pos.getZ() >> 4)) {
            return "?";
        }
        //#if <=1.21.1
        if (!level.dimensionType().hasSkyLight() || level.dimensionType().hasCeiling()) {
            return "none";
        }
        //#else
        if (!level.canHaveWeather()) {
            return "none";
        }
        //#endif
        Object secondsLeft = getSecondsLeft(VALUES.get(ServerTag.RAIN_TIME.getName()));
        if (!(secondsLeft instanceof Long seconds)) {
            return "?";
        }
        if (seconds < 60) {
            return seconds + "s";
        }
        return seconds < 3600 ? seconds / 60 + "m" : seconds / 3600 + "h";
    }

    /** The lines of the shown blocks changed, so the server may need to send other tags. */
    static void updateNeeded(Collection<String> lines) {
        List<String> codes = new ArrayList<>();
        for (String line : lines) {
            codes.add(getCode(line));
        }
        Set<String> names = new TreeSet<>();
        for (Map.Entry<ServerTag, Pattern> entry : USES.entrySet()) {
            for (String code : codes) {
                if (entry.getValue().matcher(code).find()) {
                    names.add(entry.getKey().getName());
                    break;
                }
            }
        }
        needed = names;
    }

    /** Only the code inside { }, so plain words never count as tag names. */
    private static String getCode(String line) {
        StringBuilder code = new StringBuilder();
        Matcher part = PART.matcher(line);
        while (part.find()) {
            code.append(' ').append(QUOTED.matcher(part.group(1)).replaceAll(""));
        }
        return code.toString();
    }

    /**
     * Every client tick. Asks only when what is needed changed since the last time, so typing in the editor does not
     * send anything, and only once the server has said it listens. The next server starts without values.
     */
    static void tick() {
        Object current = Minecraft.getInstance().getConnection();
        if (current != connection) {
            connection = current;
            sent = Set.of();
            VALUES.clear();
        }
        if (current != null && !needed.equals(sent) && DashboardNetwork.serverListens.getAsBoolean()) {
            sent = needed;
            // Only now: a layout loaded and left again, as an import does, must keep what was already sent
            VALUES.keySet().retainAll(sent);
            DashboardNetwork.sendToServer.accept(new DashboardNetwork.Subscribe(List.copyOf(needed)));
        }
    }

    /** A new server, also when a proxy moved you there over the same connection: ask and fill in again. */
    static void reset() {
        sent = Set.of();
        VALUES.clear();
    }

    private static void receive(Map<String, Object> values) {
        for (Map.Entry<String, Object> entry : values.entrySet()) {
            if (!sent.contains(entry.getKey())) {
                continue;
            }
            if (entry.getValue() != null) {
                VALUES.put(entry.getKey(), entry.getValue());
            } else {
                VALUES.remove(entry.getKey());
            }
        }
    }
}
