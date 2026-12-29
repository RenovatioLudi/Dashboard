package gtnhqol.dashboard.forge;

import gtnhqol.dashboard.server.DashboardNetwork;
import gtnhqol.dashboard.server.ServerConfig;
import gtnhqol.dashboard.server.ServerTagSender;
import gtnhqol.dashboard.server.StayAwake;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/** The values only the server knows, on both sides. Either side can do without Dashboard. */
final class ForgeNetwork {

    private static final String PROTOCOL = "1";
    static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation("dashboard", "server_values"), () -> PROTOCOL,
            NetworkRegistry.acceptMissingOr(PROTOCOL), NetworkRegistry.acceptMissingOr(PROTOCOL));

    /** A channel of its own, so either side can have a Dashboard without Counting Sheep. */
    static final SimpleChannel SHEEP_CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation("dashboard", "stay_awake"), () -> PROTOCOL,
            NetworkRegistry.acceptMissingOr(PROTOCOL), NetworkRegistry.acceptMissingOr(PROTOCOL));

    private ForgeNetwork() {
    }

    static void register() {
        ServerConfig.directory = FMLPaths.CONFIGDIR.get().resolve("dashboard").toFile();
        CHANNEL.messageBuilder(DashboardNetwork.Subscribe.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder(DashboardNetwork.Subscribe::write)
                .decoder(DashboardNetwork.Subscribe::read)
                .consumerMainThread((message, context) -> ServerTagSender.subscribe(context.get().getSender(),
                        message.names()))
                .add();
        CHANNEL.messageBuilder(DashboardNetwork.Values.class, 1, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(DashboardNetwork.Values::write)
                .decoder(DashboardNetwork.Values::read)
                .consumerMainThread((message, context) -> DashboardNetwork.receiver.accept(message.values()))
                .add();
        SHEEP_CHANNEL.messageBuilder(DashboardNetwork.Awake.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder(DashboardNetwork.Awake::write)
                .decoder(DashboardNetwork.Awake::read)
                .consumerMainThread((message, context) -> StayAwake.set(context.get().getSender(), message.stayAwake()))
                .add();
        DashboardNetwork.playerListens = player -> CHANNEL.isRemotePresent(player.connection.connection);
        DashboardNetwork.sendToPlayer = (player, message) -> CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                message);
        MinecraftForge.EVENT_BUS.addListener((ServerStartedEvent e) -> ServerTagSender.onServerStarted());
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent e) -> {
            if (e.phase == TickEvent.Phase.END) ServerTagSender.onServerTick(e.getServer());
        });
    }
}
