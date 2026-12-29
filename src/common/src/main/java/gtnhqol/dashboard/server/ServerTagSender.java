package gtnhqol.dashboard.server;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
//#if >=26.1.2
import net.minecraft.server.permissions.Permissions;
//#endif

/**
 * Sends each player the server tags their Info Text shows, on its own timer instead of answering every ask, and only
 * the values that changed. Players are forgotten when they leave.
 */
public final class ServerTagSender {

    private static final int SEND_EVERY_TICKS = 20;

    private static final Map<UUID, Subscription> SUBSCRIPTIONS = new HashMap<>();
    private static int ticks;

    private ServerTagSender() {
    }

    /** Called by the loader when a server starts, which is your own world's in singleplayer. */
    public static void onServerStarted() {
        SUBSCRIPTIONS.clear();
        StayAwake.clear();
        ServerTag.onServerStarted();
        ServerConfig.reload();
    }

    public static void subscribe(ServerPlayer player, List<String> names) {
        Set<ServerTag> tags = EnumSet.noneOf(ServerTag.class);
        for (String name : names) {
            ServerTag tag = ServerTag.find(name);
            if (tag != null) {
                tags.add(tag);
            }
        }
        if (tags.isEmpty()) {
            SUBSCRIPTIONS.remove(player.getUUID());
            return;
        }
        Subscription subscription = SUBSCRIPTIONS.get(player.getUUID());
        // A player who joined again has nothing yet, so everything is sent to them again
        if (subscription == null || subscription.connection != player.connection) {
            subscription = new Subscription();
            subscription.connection = player.connection;
            SUBSCRIPTIONS.put(player.getUUID(), subscription);
        }
        subscription.tags = tags;
        subscription.sent.keySet().retainAll(tags);
    }

    /** Called by the loader at the end of every server tick. */
    public static void onServerTick(MinecraftServer server) {
        StayAwake.onServerTick(server);
        if (SUBSCRIPTIONS.isEmpty() || ++ticks % SEND_EVERY_TICKS != 0) {
            return;
        }
        // Each value is worked out once a round, however many players ask for it
        Map<ServerLevel, Map<ServerTag, Object>> values = new HashMap<>();
        Iterator<Map.Entry<UUID, Subscription>> entries = SUBSCRIPTIONS.entrySet().iterator();
        while (entries.hasNext()) {
            Map.Entry<UUID, Subscription> entry = entries.next();
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player == null || player.connection != entry.getValue().connection
                    || !DashboardNetwork.playerListens.test(player)) {
                entries.remove();
            } else {
                send(server, player, entry.getValue(),
                        values.computeIfAbsent((ServerLevel) player.level(), level -> new EnumMap<>(ServerTag.class)));
            }
        }
    }

    private static void send(MinecraftServer server, ServerPlayer player, Subscription subscription,
            Map<ServerTag, Object> values) {
        Map<String, Object> changed = null;
        for (ServerTag tag : subscription.tags) {
            Object value = null;
            if (isAllowed(server, player, tag)) {
                if (!values.containsKey(tag)) {
                    values.put(tag, tag.read((ServerLevel) player.level()));
                }
                value = values.get(tag);
            }
            if (!subscription.sent.containsKey(tag) || tag.hasChanged(subscription.sent.get(tag), value)) {
                subscription.sent.put(tag, value);
                if (changed == null) {
                    changed = new HashMap<>();
                }
                changed.put(tag.getName(), value);
            }
        }
        if (changed != null) {
            DashboardNetwork.sendToPlayer.accept(player, new DashboardNetwork.Values(changed));
        }
    }

    private static boolean isAllowed(MinecraftServer server, ServerPlayer player, ServerTag tag) {
        ServerConfig config = ServerConfig.get();
        if (!config.serverTags) {
            return false;
        }
        return switch (tag.getAccess()) {
            case ANYONE -> true;
            case DEBUG -> config.debugTags && (!config.debugTagsOpsOnly || isOp(player));
            // Whoever may type /seed anyway: ops, and everyone in singleplayer and LAN worlds
            case SEED -> config.shareSeed || !server.isDedicatedServer() || isOp(player);
        };
    }

    /** Permission level 2, which command blocks and game masters have. */
    private static boolean isOp(ServerPlayer player) {
        //#if <=1.21.1
        return player.hasPermissions(2);
        //#else
        return player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
        //#endif
    }

    private static final class Subscription {

        private Object connection;
        private Set<ServerTag> tags = EnumSet.noneOf(ServerTag.class);
        /** The last value sent for each tag, to only send changes. */
        private final Map<ServerTag, Object> sent = new EnumMap<>(ServerTag.class);
    }
}
