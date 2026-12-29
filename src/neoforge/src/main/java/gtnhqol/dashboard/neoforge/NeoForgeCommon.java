package gtnhqol.dashboard.neoforge;

import gtnhqol.dashboard.Dashboard;
import gtnhqol.dashboard.server.DashboardNetwork;
import gtnhqol.dashboard.server.ServerConfig;
import gtnhqol.dashboard.server.ServerTagSender;
import gtnhqol.dashboard.server.StayAwake;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * The NeoForge entry point of the server side, which also runs in your own world: it sends the values only the server
 * knows to players who ask.
 */
@Mod(Dashboard.MODID)
public final class NeoForgeCommon {

    public NeoForgeCommon(IEventBus modBus) {
        ServerConfig.directory = FMLPaths.CONFIGDIR.get().resolve("dashboard").toFile();
        modBus.addListener((RegisterPayloadHandlersEvent e) -> {
            // Optional, so either side can do without Dashboard
            PayloadRegistrar registrar = e.registrar("1").optional();
            registrar.playToServer(DashboardNetwork.Subscribe.TYPE, DashboardNetwork.Subscribe.CODEC,
                    (message, context) -> ServerTagSender.subscribe((ServerPlayer) context.player(), message.names()));
            registrar.playToClient(DashboardNetwork.Values.TYPE, DashboardNetwork.Values.CODEC,
                    (message, context) -> DashboardNetwork.receiver.accept(message.values()));
            registrar.playToServer(DashboardNetwork.Awake.TYPE, DashboardNetwork.Awake.CODEC,
                    (message, context) -> StayAwake.set((ServerPlayer) context.player(), message.stayAwake()));
        });
        DashboardNetwork.playerListens = player -> player.connection.hasChannel(DashboardNetwork.Values.TYPE);
        DashboardNetwork.sendToPlayer = (player, message) -> PacketDistributor.sendToPlayer(player, message);
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent e) -> ServerTagSender.onServerStarted());
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> ServerTagSender.onServerTick(e.getServer()));
    }
}
